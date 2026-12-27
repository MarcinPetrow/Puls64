#!/usr/bin/env python3
# SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
# SPDX-License-Identifier: GPL-3.0-or-later
"""Check file hashes, the ROM inventory and optional APK/AAB asset set."""
import argparse
import gzip
import hashlib
from pathlib import Path
import struct
import zipfile

root = Path(__file__).resolve().parents[1]
def sha(data):
    return hashlib.sha256(data).hexdigest()

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument('artifacts', nargs='*', type=Path, help='optional built APK/AAB files')
args = parser.parse_args()
expected = {}
for line in (root/'verification/assets.sha256').read_text().splitlines():
    digest, name = line.split('  ', 1)
    expected[name] = digest
actual = {str(p.relative_to(root)) for d in ('assets','res') for p in (root/'app/src/main'/d).rglob('*') if p.is_file()}
assert set(expected) == actual, 'Asset listing changed'
for name,digest in expected.items():
    assert sha((root/name).read_bytes()) == digest, name
print('PASS asset inventory', len(expected))
roms = {p.name:p.read_bytes() for p in (root/'app/src/main/assets/rom').glob('*.rom')}
assert set(roms) == {'basic_generic.rom','kernal_generic.rom','chargen_openroms.rom'}
for name in ('tests/fixtures/state-v5.p64','tests/fixtures/orbita-v6.p64','tests/fixtures/start-v7.p64','app/src/test/resources/snake-v5.p64'):
    data = (root/name).read_bytes()
    assert data[:4] == b'P64S'
    version, length = struct.unpack('>II', data[4:12])
    assert 1 <= version <= 3
    body = gzip.decompress(data[12:-4])
    assert len(body) == length
    for rom in roms.values():
        assert body.count(rom) == 1, name
    print('PASS known ROMs in state', name, 'v'+str(version))
for archive in args.artifacts:
    prefix = 'base/assets/' if archive.suffix == '.aab' else 'assets/'
    assets = {name.split('app/src/main/assets/',1)[1]:digest for name,digest in expected.items() if name.startswith('app/src/main/assets/')}
    with zipfile.ZipFile(archive) as z:
        names = {name[len(prefix):] for name in z.namelist() if name.startswith(prefix) and not name.endswith('/')}
        assert names == set(assets), (archive,names^set(assets))
        for name,digest in assets.items():
            assert sha(z.read(prefix+name)) == digest, (archive,name)
        assert not any(n.startswith(('lib/','base/lib/')) for n in z.namelist())
    print('PASS', archive.name, 'exact assets', len(assets), 'no native libraries')
