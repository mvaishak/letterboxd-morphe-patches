"""Check compile-only extension type references against authorized stock APKs."""
import argparse
import io
import json
from pathlib import Path
import struct
import zipfile


def dex_types(data):
    count, offset = struct.unpack_from('<II', data, 56)
    strings = []
    for index in range(count):
        position = struct.unpack_from('<I', data, offset + index * 4)[0]
        while data[position] & 128:
            position += 1
        position += 1
        strings.append(data[position:data.index(0, position)].decode('utf8', 'replace'))
    count, offset = struct.unpack_from('<II', data, 64)
    types = [strings[struct.unpack_from('<I', data, offset + i * 4)[0]] for i in range(count)]
    count, offset = struct.unpack_from('<II', data, 96)
    defined = {types[struct.unpack_from('<I', data, offset + i * 32)[0]] for i in range(count)}
    return {name.lstrip('[') for name in types}, defined


def check(bundle, apks):
    with zipfile.ZipFile(bundle) as archive:
        data = archive.read('extensions/extension.mpe')
    types, own = dex_types(data)
    prefixes = ('Lkotlin/', 'Landroidx/', 'Lcom/google/android/material/', 'Lorg/jetbrains/')
    required = {name for name in types - own if name.startswith(prefixes)}
    results = []
    for path in apks:
        with zipfile.ZipFile(path) as outer:
            nested = zipfile.ZipFile(io.BytesIO(outer.read('base.apk'))) if 'base.apk' in outer.namelist() else None
            archive = nested or outer
            provided = set()
            for name in archive.namelist():
                if name.startswith('classes') and name.endswith('.dex') and '/' not in name:
                    provided.update(dex_types(archive.read(name))[1])
            if nested:
                nested.close()
        missing = sorted(required - provided)
        results.append({'apk': str(path), 'missing': missing})
    report = {'extension_bytes': len(data), 'extension_classes': len(own),
              'compile_only_types_checked': len(required), 'hosts': results}
    if any(item['missing'] for item in results):
        raise ValueError(json.dumps(report, indent=2))
    return report


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('bundle', type=Path)
    parser.add_argument('apk', nargs='+', type=Path)
    args = parser.parse_args()
    print(json.dumps(check(args.bundle, args.apk), indent=2))
