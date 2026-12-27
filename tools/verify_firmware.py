#!/usr/bin/env python3
# SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
# SPDX-License-Identifier: GPL-3.0-or-later
"""Build bundled open firmware from corresponding source; compare exact bytes."""
import hashlib
import pathlib
import subprocess
import tempfile
import zipfile

root = pathlib.Path(__file__).resolve().parents[1]
rompath = root / 'app/src/main/assets/rom'
with tempfile.TemporaryDirectory(prefix='puls64-rom-') as tmp:
    with zipfile.ZipFile(root / 'firmware/open-roms-5192c683-source.zip') as archive:
        archive.extractall(tmp)
    src = pathlib.Path(tmp) / 'open-roms'
    # Prevent a host Git repository affecting the generated version.
    make = src / 'Makefile'
    code = make.read_text()
    code = '\n'.join('GIT_COMMIT:=5192C68' if line.startswith('GIT_COMMIT:=') else line for line in code.splitlines()) + '\n'
    make.write_text(code)
    names = ('basic_generic.rom', 'kernal_generic.rom', 'chargen_openroms.rom')
    subprocess.run(['make', '-j2', 'CXX=g++ -std=c++14 -include cstdint', *['build/' + name for name in names]], cwd=src, check=True)
    for name in names:
        actual = (src / 'build' / name).read_bytes()
        if name != 'chargen_openroms.rom':
            offset = {'basic_generic.rom': 0x1F55, 'kernal_generic.rom': 0x04BC}[name]
            assert actual[offset:offset+16] == b'(DEVEL SNAPSHOT)', (name, actual[offset:offset+16])
            actual = actual[:offset] + b'DEV.210823.FC.1\x00' + actual[offset+16:]
        expected = (rompath / name).read_bytes()
        assert actual == expected, name
        print('PASS', name, len(actual), hashlib.sha256(actual).hexdigest())
