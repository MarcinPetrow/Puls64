# SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
# SPDX-License-Identifier: GPL-3.0-or-later
"""Build a PAL test PRG. All raster effects and joystick reads execute on the C64."""
from pathlib import Path
import struct
base=Path(__file__).resolve().parents[1]
def word(n):return struct.pack("<H",n)
out=bytearray(word(2049)+word(2059)+word(10)+b'\x9e2064\0\0\0')
def pc():return len(out)+2047
def pad(n):
    assert pc()<=n,(hex(pc()),hex(n))
    out.extend(bytes(n-pc()))
def op(*b):out.extend(b)
def addr(cmd,n):op(cmd,n&255,n>>8)
def setbyte(a,value):op(0xa9,value);addr(0x8d,a)
def line(y):
    # Poll the current raster line, allow for the lost cycles on bad lines.
    addr(0xad,0xd012);op(0xc9,y,0x90,0xf9)
def text(row,col,s,ink=1):
    for i,c in enumerate(s):
        pos=row*40+col+i
        screen[pos]=ord(c)&63;colors[pos]=ink
pad(2064)
op(0x78,0xd8) # SEI and CLD
for a,n in [(0xd011,11),(0xd020,0),(0xd021,0),(0xd016,8),(0xd018,0x14),
            (0xdd02,3),(0xdd00,3),(0xdc02,0),(0xd015,0),(0xdc0d,127),(0xdd0d,127),
            (0xd01a,0),(0xd012,115),(2,0),(3,0)]:
    setbyte(a,n)
addr(0xad,0xdc0d);addr(0xad,0xdd0d)
op(0xa2,0)
start=pc()
for page in range(4):
    addr(0xbd,0x1400+256*page);addr(0x9d,0x400+256*page)
    addr(0xbd,0x1800+256*page);addr(0x9d,0xd800+256*page)
op(0xe8,0xd0,(start-pc()-3)&255)
for a,n in [(0xfffa,0xff),(0xfffb,8),(0xfffe,0),(0xffff,9),(1,0x35),
            (0xd011,27),(0xd019,15),(0xd01a,1)]:setbyte(a,n)
op(0x58);addr(0x4c,pc())
pad(0x8ff);op(0x40) # NMI -> RTI
# IRQ at line 115. INC acknowledges the VIC via the NMOS double write.
addr(0xee,0xd019)
addr(0xad,0xdc00);op(0x29,16,0xf0,6,0xe6,2,0xa9,48,0xd0,2,0xa9,49)
addr(0x8d,0x400+22*40+33)
op(0xa6,2)
for y in range(134,182):
    if (y&7)==3:continue
    line(y)
    for k in range(6):
        addr(0xbd,0x1c00+8*k)
        addr(0x8d,0xd021)
    setbyte(0xd021,0)
    op(0xe8)
# Update the IRQ heartbeat, one step every four frames.
op(0xe6,3,0xa5,3,0x4a,0x4a,0x29,31,0xaa)
for k in range(32):
    setbyte(0xd800+20*40+4+k,11)
op(0xa9,7);addr(0x9d,0xd800+20*40+4)
op(0x40)
screen=bytearray([32]*1024);colors=bytearray([1]*1024)
text(1,3,'P U L S   6 4',15);text(1,24,'T E S T   0 1',3)
glyphs=[[30,17,17,30,16,16,16],[14,17,17,31,17,17,17],[16,16,16,16,16,16,31],
        [14,16,16,30,17,17,14],[2,6,10,18,31,2,2]]
for x,glyph in zip([4,10,16,25,31],glyphs):
    for y,row in enumerate(glyph):
        for k in range(5):
            if row&(16>>k):
                p=(3+y)*40+x+k
                screen[p]=160;colors[p]=([1,1,1,3,3,14,6] if x<23 else [7,7,7,8,8,10,2])[y]
text(17,4,'6569',3);text(17,14,'312 LINII',15);text(17,28,'63 TAKTY',7)
for n in range(32):screen[20*40+4+n]=160
text(19,4,'IRQ',13);text(19,30,'50 HZ',13)
text(22,4,'CIA 1   /   JOY 2',15);text(22,27,'FIRE  0',7)
pad(0x1400);out.extend(screen);out.extend(colors)
palette=[6,14,3,13,7,8,10,4,2,4,10,8,7,13,3,14]
for i in range(320):
    out.append(palette[int(i/4)%16])
for folder in ['samples','app/src/main/assets']:(base/folder/'pal64.prg').write_bytes(out)
