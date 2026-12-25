"""Share byte-identical image payloads; preserve resource IDs/configs and compressed code.

Run on an unsigned APK before zipalign/signing. Unsupported ARSC formats fail closed.
Only global file-path strings change; package/type/configuration chunks remain byte-identical.
"""
import argparse
import collections
import copy
import hashlib
import io
import json
from pathlib import Path
import re
import struct
import subprocess
import zipfile


def u32(data, offset):
    return struct.unpack_from('<I', data, offset)[0]


def chunks(data, start, end):
    while start < end:
        kind, header, size = struct.unpack_from('<HHI', data, start)
        if header < 8 or size < header or start + size > end:
            raise ValueError('Invalid resource chunk')
        yield start, kind, header, size
        start += size
    if start != end:
        raise ValueError('Unaligned resource chunks')


def length(data, offset, utf8):
    if utf8:
        value = data[offset]
        return (((value & 127) << 8) | data[offset + 1], offset + 2) if value & 128 else (value, offset + 1)
    value = struct.unpack_from('<H', data, offset)[0]
    return (((value & 32767) << 16) | struct.unpack_from('<H', data, offset + 2)[0], offset + 4) if value & 32768 else (value, offset + 2)


class Pool:
    def __init__(self, data, offset):
        kind, self.header, self.size = struct.unpack_from('<HHI', data, offset)
        if kind != 1 or self.header < 28:
            raise ValueError('Expected a string pool')
        self.data = data[offset:offset + self.size]
        self.count, self.styles, self.flags, self.start, self.style_start = struct.unpack_from('<IIIII', self.data, 8)
        self.utf8 = bool(self.flags & 256)
        self.records, self.texts = [], []
        for i in range(self.count):
            begin = self.start + u32(self.data, self.header + i * 4)
            size, position = length(self.data, begin, self.utf8)
            if self.utf8:
                size, position = length(self.data, position, True)
            end = position + size * (1 if self.utf8 else 2)
            terminator = 1 if self.utf8 else 2
            if end + terminator > self.size or any(self.data[end:end + terminator]):
                raise ValueError('Invalid string record')
            self.records.append(self.data[begin:end + terminator])
            try:
                self.texts.append(self.data[position:end].decode('utf8' if self.utf8 else 'utf-16le', 'surrogatepass'))
            except UnicodeError:
                self.texts.append(None) # Preserve non-path strings byte for byte.

    def rewrite(self, aliases):
        if self.flags & 1:
            raise ValueError('Sorted string pool requires a different optimizer; refusing a lookup-speed tradeoff')
        prefix = bytearray(self.data[:self.start])
        strings = bytearray()
        for i, record in enumerate(self.records):
            struct.pack_into('<I', prefix, self.header + i * 4, len(strings))
            replacement = aliases.get(self.texts[i])
            if replacement is not None:
                if i < self.styles and u32(self.data, self.header + self.count * 4 + i * 4) != 0xffffffff:
                    raise ValueError('Cannot alias a styled string')
                raw = replacement.encode('ascii')
                if len(raw) >= 128:
                    raise ValueError('Unexpected long resource path')
                record = bytes([len(raw), len(raw)]) + raw + b'\0' if self.utf8 else struct.pack('<H', len(raw)) + replacement.encode('utf-16le') + b'\0\0'
            strings.extend(record)
        strings.extend(b'\0' * (-len(strings) % 4))
        styles = self.data[self.style_start:] if self.style_start else b''
        struct.pack_into('<I', prefix, 24, len(prefix) + len(strings) if styles else 0)
        result = prefix + strings + styles
        struct.pack_into('<I', result, 4, len(result))
        return bytes(result)


def table(data):
    kind, header, size = struct.unpack_from('<HHI', data)
    if kind != 2 or size != len(data):
        raise ValueError('Invalid resource table')
    pools = [(p, s) for p, k, h, s in chunks(data, header, size) if k == 1]
    if len(pools) != 1:
        raise ValueError('Expected one global string pool')
    offset, pool_size = pools[0]
    return offset, pool_size, Pool(data, offset)


def string_uses(data):
    uses = collections.defaultdict(list)
    _, header, size = struct.unpack_from('<HHI', data)
    for package, kind, package_header, package_size in chunks(data, header, size):
        if kind != 0x200:
            continue
        if package_header < 284 or (package_header >= 288 and u32(data, package + 284)):
            raise ValueError('Unsupported resource package')
        names = Pool(data, package + u32(data, package + 268)).texts
        for block, kind, block_header, block_size in chunks(data, package + package_header, package + package_size):
            if kind != 0x201:
                continue
            type_id, flags = struct.unpack_from('<BB', data, block + 8)
            count, entries = struct.unpack_from('<II', data, block + 12)
            if not type_id or type_id > len(names) or flags & ~3:
                raise ValueError('Unsupported resource type')
            for i in range(count):
                if flags & 1:
                    offset = struct.unpack_from('<H', data, block + block_header + i * 4 + 2)[0] * 4
                elif flags & 2:
                    offset = struct.unpack_from('<H', data, block + block_header + i * 2)[0]
                    if offset == 0xffff:
                        continue
                    offset *= 4
                else:
                    offset = u32(data, block + block_header + i * 4)
                    if offset == 0xffffffff:
                        continue
                entry = block + entries + offset
                entry_size, entry_flags = struct.unpack_from('<HH', data, entry)
                if entry_flags & 8:
                    raise ValueError('Compact entries are deliberately unsupported')
                complex_entry = bool(entry_flags & 1)
                values = [entry + entry_size]
                if complex_entry:
                    values = [entry + entry_size + j * 12 + 4 for j in range(u32(data, entry + 12))]
                for value in values:
                    if value + 8 > block + block_size or struct.unpack_from('<H', data, value)[0] != 8:
                        raise ValueError('Invalid resource value')
                    if data[value + 3] == 3:
                        uses[u32(data, value + 4)].append((names[type_id - 1], complex_entry))
    return uses


def rewrite_table(data, aliases):
    offset, size, pool = table(data)
    replacement = pool.rewrite(aliases)
    result = bytearray(data[:offset] + replacement + data[offset + size:])
    struct.pack_into('<I', result, 4, len(result))
    new_offset, new_size, new_pool = table(result)
    if data[offset + size:] != result[new_offset + new_size:]:
        raise ValueError('Resource IDs/configuration chunks changed')
    if data[:4] != result[:4] or data[8:offset] != result[8:offset]:
        raise ValueError('Resource table metadata changed')
    for i, text in enumerate(pool.texts):
        if text in aliases:
            if new_pool.texts[i] != aliases[text]:
                raise ValueError('Alias was not applied')
        elif pool.records[i] != new_pool.records[i]:
            raise ValueError('An unrelated string changed')
    return bytes(result)


class RawInfo(zipfile.ZipInfo):
    __slots__ = ()

    def _encodeFilenameFlags(self):
        # Python 3.15 otherwise clears UTF-8 flags on ASCII names only in the central
        # directory, contradicting the raw-copied local header.
        return self.filename.encode("utf8" if self.flag_bits & 2048 else "cp437"), self.flag_bits

    @classmethod
    def preserving(cls, original):
        result = cls(original.filename, original.date_time)
        for slot in zipfile.ZipInfo.__slots__:
            if hasattr(original, slot):
                setattr(result, slot, getattr(original, slot))
        return result


def raw_entry(file, info):
    file.seek(info.header_offset)
    header = file.read(30)
    if header[:4] != b'PK\x03\x04' or max(info.file_size, info.compress_size) >= 0xffffffff:
        raise ValueError('Unsupported ZIP local entry')
    names, extra = struct.unpack_from('<HH', header, 26)
    body = file.read(names + extra + info.compress_size)
    descriptor = b''
    if info.flag_bits & 8:
        descriptor = file.read(4)
        descriptor += file.read(12 if descriptor == b'PK\x07\x08' else 8)
    return header + body + descriptor


def is_signature(name):
    folder, _, filename = name.rpartition("/")
    return folder.upper() == "META-INF" and (filename.upper() == "MANIFEST.MF"
            or filename.rsplit(".", 1)[-1].upper() in {"SF", "RSA", "DSA", "EC"})


def optimize(source, destination, aapt2=None):
    if source.resolve() == destination.resolve() or destination.exists():
        raise ValueError('Output must be a new file, separate from the input')
    with zipfile.ZipFile(source) as original:
        info = original.getinfo('resources.arsc')
        if info.compress_type != zipfile.ZIP_STORED:
            raise ValueError('Resource table must remain uncompressed')
        data = original.read(info)
        _, _, pool = table(data)
        uses = string_uses(data)
        paths = collections.defaultdict(list)
        for index, path in enumerate(pool.texts):
            if path is not None:
                paths[path].append(index)
        references = set()
        images = collections.defaultdict(list)
        for entry in original.infolist():
            name = entry.filename
            if name.startswith('res/') and Path(name).suffix.lower() in {'.png', '.jpg', '.jpeg', '.webp'}:
                images[(Path(name).suffix.lower(), hashlib.sha256(original.read(entry)).digest())].append(name)
            elif not name.startswith('res/') and name != 'resources.arsc' and not is_signature(name):
                content = original.read(entry)
                references.update(match.decode('ascii') for match in re.findall(rb'res/[A-Za-z0-9_./+\-]+', content))
                references.update(match.decode('utf-16le') for match in re.findall(rb'r\x00e\x00s\x00/\x00(?:[A-Za-z0-9_./+\-]\x00)+', content))
        aliases = {}
        for group in images.values():
            canonical = min(group)
            for name in group:
                values = [use for index in paths.get(name, []) for use in uses.get(index, [])]
                if name != canonical and name not in references and values and all(
                        kind in {'drawable', 'mipmap'} and not complex_entry for kind, complex_entry in values):
                    aliases[name] = canonical
        rewritten = rewrite_table(data, aliases)
        removed_signatures = []
        # Raw-copy existing compressed streams: no DEX/library/image recompression tradeoff.
        with source.open('rb') as file, zipfile.ZipFile(destination, 'w') as output:
            output.comment = original.comment
            for entry in original.infolist():
                name = entry.filename
                if name in aliases:
                    continue
                if is_signature(name):
                    removed_signatures.append(name)
                    continue
                if name == 'resources.arsc':
                    output.writestr(copy.copy(entry), rewritten)
                    continue
                raw = raw_entry(file, entry)
                target = RawInfo.preserving(entry)
                output.fp.seek(output.start_dir)
                target.header_offset = output.fp.tell()
                output.fp.write(raw)
                output.filelist.append(target)
                output.NameToInfo[name] = target
                output.start_dir = output.fp.tell()
                output._didModify = True
        with zipfile.ZipFile(destination) as result, destination.open('rb') as file, source.open('rb') as old_file:
            if result.testzip() is not None:
                raise ValueError('Output ZIP failed CRC verification')
            for entry in original.infolist():
                if entry.filename in aliases:
                    if original.read(entry) != result.read(aliases[entry.filename]):
                        raise ValueError('Aliased image content changed')
                elif entry.filename != 'resources.arsc' and entry.filename not in removed_signatures:
                    if raw_entry(old_file, entry) != raw_entry(file, result.getinfo(entry.filename)):
                        raise ValueError('An unchanged ZIP stream was modified')
        if aapt2:
            before = subprocess.check_output([str(aapt2), 'dump', 'resources', str(source)], text=True)
            after = subprocess.check_output([str(aapt2), 'dump', 'resources', str(destination)], text=True)
            if aliases:
                pattern = re.compile('|'.join(re.escape(name) for name in sorted(aliases, key=len, reverse=True)))
                before = pattern.sub(lambda match: aliases[match.group()], before)
            if before != after:
                raise ValueError('aapt2 resource values/configurations changed beyond file aliases')
        return {'aliases': aliases, 'image_payload_bytes_saved': sum(original.getinfo(n).compress_size for n in aliases),
                'removed_signatures': removed_signatures, 'input_bytes': source.stat().st_size,
                'output_bytes': destination.stat().st_size, 'package_chunks_unchanged': True,
                'unmodified_compressed_streams_unchanged': True, 'requires_zipalign_and_signing': True}


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('input', type=Path)
    parser.add_argument('output', type=Path)
    parser.add_argument('--aapt2', type=Path, required=True)
    parser.add_argument('--report', type=Path, required=True)
    args = parser.parse_args()
    report = optimize(args.input, args.output, args.aapt2)
    args.report.write_text(json.dumps(report, indent=2))
    print(f"Shared {len(report['aliases'])} image payloads; saved {report['image_payload_bytes_saved']} payload bytes. Zipalign and sign before installing.")
