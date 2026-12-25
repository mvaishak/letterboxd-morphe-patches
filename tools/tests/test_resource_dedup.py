import struct
import tempfile
import unittest
from pathlib import Path
import zipfile

from tools.deduplicate_resources import Pool, is_signature, optimize, rewrite_table, string_uses, table


def pool(strings, utf8=True, sorted_pool=False):
    data, offsets = bytearray(), []
    for text in strings:
        offsets.append(len(data))
        if utf8:
            raw = text.encode('utf8')
            data.extend(bytes([len(text.encode('utf-16le')) // 2, len(raw)]) + raw + b'\0')
        else:
            data.extend(struct.pack('<H', len(text.encode('utf-16le')) // 2) + text.encode('utf-16le') + b'\0\0')
    data.extend(b'\0' * (-len(data) % 4))
    start = 28 + len(strings) * 4
    return struct.pack('<HHIIIIII', 1, 28, start + len(data), len(strings), 0,
                       (256 if utf8 else 0) | int(sorted_pool), start, 0) + struct.pack('<' + 'I' * len(offsets), *offsets) + data


def type_block(type_id, indices):
    header = 84
    start = header + len(indices) * 4
    entries = b''.join(struct.pack('<HHIHBBI', 8, 0, i, 8, 0, 3, value) for i, value in enumerate(indices))
    return (struct.pack('<HHIBBHII', 0x201, header, start + len(entries), type_id, 0, 0, len(indices), start)
            + struct.pack('<I', 64) + bytes(60)
            + struct.pack('<' + 'I' * len(indices), *(i * 16 for i in range(len(indices)))) + entries)


def resource_table(strings, literal_reference=False, utf8=True):
    types, keys = pool(['drawable', 'string']), pool(['a', 'b'])
    body = types + keys + type_block(1, [0, 1])
    if literal_reference:
        body += type_block(2, [1])
    package = bytearray(288)
    struct.pack_into('<HHII', package, 0, 0x200, 288, 288 + len(body), 127)
    struct.pack_into('<I', package, 268, 288)
    struct.pack_into('<I', package, 276, 288 + len(types))
    contents = pool(strings, utf8) + package + body
    return struct.pack('<HHII', 2, 12, 12 + len(contents), 1) + contents


class ForcedUtf8Info(zipfile.ZipInfo):
    def _encodeFilenameFlags(self):
        return self.filename.encode("utf8"), self.flag_bits | 2048


class ResourceDedupTest(unittest.TestCase):
    def test_pool_preserves_unicode_and_all_package_bytes(self):
        for utf8 in [True, False]:
            data = resource_table(['res/drawable/a.png', 'res/drawable/b.png', 'Café 🙂'], utf8=utf8)
            rewritten = rewrite_table(data, {'res/drawable/b.png': 'res/drawable/a.png'})
            before, old_size, old = table(data)
            after, new_size, new = table(rewritten)
            self.assertEqual(data[before + old_size:], rewritten[after + new_size:])
            self.assertEqual(old.records[2], new.records[2])
            self.assertEqual(new.texts[1], 'res/drawable/a.png')

    def test_sorted_pool_is_not_slowed_down(self):
        with self.assertRaisesRegex(ValueError, 'lookup-speed'):
            Pool(pool(['a', 'b'], sorted_pool=True), 0).rewrite({'b': 'a'})

    def test_resource_usage_distinguishes_file_and_literal_string(self):
        self.assertEqual(string_uses(resource_table(['a', 'b']))[1], [('drawable', False)])
        self.assertIn(('string', False), string_uses(resource_table(['a', 'b'], literal_reference=True))[1])

    def build_and_optimize(self, directory, direct=False, literal=False):
        source, output = directory / 'source.apk', directory / 'output.apk'
        with zipfile.ZipFile(source, 'w', compression=zipfile.ZIP_DEFLATED, compresslevel=1) as archive:
            info = zipfile.ZipInfo('resources.arsc')
            archive.writestr(info, resource_table(['res/drawable/a.png', 'res/drawable/b.png'], literal))
            archive.writestr('res/drawable/a.png', b'identical-image-payload' * 50)
            archive.writestr('res/drawable/b.png', b'identical-image-payload' * 50)
            archive.writestr(ForcedUtf8Info('classes.dex'), (b'res/drawable/b.png\0' if direct else b'bytecode') * 100)
            archive.writestr('META-INF/MANIFEST.MF', b'Name: res/drawable/b.png\n')
        return source, output, optimize(source, output)

    def test_safe_alias_and_signature_metadata_not_treated_as_code(self):
        with tempfile.TemporaryDirectory() as temp:
            source, output, result = self.build_and_optimize(Path(temp))
            self.assertEqual(result['aliases'], {'res/drawable/b.png': 'res/drawable/a.png'})
            with zipfile.ZipFile(source) as before, zipfile.ZipFile(output) as after:
                self.assertEqual(before.read('classes.dex'), after.read('classes.dex'))
                self.assertIsNone(after.testzip())
                with output.open("rb") as raw:
                    for entry in after.infolist():
                        raw.seek(entry.header_offset + 6)
                        self.assertEqual(struct.unpack("<H", raw.read(2))[0], entry.flag_bits)
                self.assertNotIn('res/drawable/b.png', after.namelist())
            with self.assertRaises(ValueError):
                optimize(source, output)
        self.assertTrue(is_signature('META-INF/CLONE.RSA'))
        self.assertFalse(is_signature('assets/CLONE.RSA'))

    def test_direct_code_path_and_literal_resource_are_preserved(self):
        for direct, literal in [(True, False), (False, True)]:
            with tempfile.TemporaryDirectory() as temp:
                _, _, result = self.build_and_optimize(Path(temp), direct, literal)
                self.assertEqual(result['aliases'], {})


if __name__ == '__main__':
    unittest.main()
