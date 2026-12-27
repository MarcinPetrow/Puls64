# SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
# SPDX-License-Identifier: GPL-3.0-or-later
"""Deterministic, standalone game archive. Read by the same importer as local ZIPs."""
from pathlib import Path
from zipfile import ZipFile, ZipInfo, ZIP_DEFLATED
root=Path(__file__).resolve().parents[1]
assets=root/'app/src/main/assets'
with ZipFile(assets/'gry.zip','w') as z:
    for label,game in [('Impuls 64','impuls64.crt'),('Snake 64','snake64.prg'),('Orbita','orbita.prg'),
                       ('Pryzmat 64','pryzmat64.crt'),('Liczba','liczba.prg'),('Test PAL','pal64.prg')]:
        info=ZipInfo(label+Path(game).suffix,(2026,1,1,0,0,0))
        info.compress_type=ZIP_DEFLATED
        z.writestr(info,(root/'samples'/game).read_bytes())

import sys
if len(sys.argv)>1:
    with ZipFile(assets/'sygnal64.zip','w') as z:
        for i in [1,2]:
            info=ZipInfo(f'Sygnal 64 - dysk {i}.d64',(2026,1,1,0,0,0))
            info.compress_type=ZIP_DEFLATED
            z.writestr(info, (Path(sys.argv[1])/f'sygnal{i}.d64').read_bytes())
    (root/'samples/sygnal64.zip').write_bytes((assets/'sygnal64.zip').read_bytes())
