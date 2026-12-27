# SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
# SPDX-License-Identifier: GPL-3.0-or-later
"""Translate local SingleStepTests 6502/v1 vectors for CpuVectors. No network needed."""
import json,sys,struct
from pathlib import Path
from itertools import islice
folder=Path(sys.argv[1])
limit=int(sys.argv[2]) if len(sys.argv)>2 else 100
def cpu(t):
    return struct.pack('>H6B',t['pc'],t['s'],t['a'],t['x'],t['y'],t['p'],len(t['ram']))+b''.join(
        struct.pack('>HB',a,v) for a,v in t['ram'])
def rows(f):
    yield from json.load(f)
for op in range(256):
    path=folder/('%02x.json'%op)
    if not path.is_file():raise SystemExit('missing '+str(path))
    with path.open() as f:
        n=0
        for row in islice(rows(f),limit):
            log=row['cycles']
            sys.stdout.buffer.write(bytes([op])+cpu(row['initial'])+cpu(row['final'])+bytes([len(log)])+
                b''.join(struct.pack('>BHB',int(action=='write'),a,v) for a,v,action in log))
            n+=1
        if n!=limit:raise SystemExit('expected %d tests in %s'%(limit,path))
