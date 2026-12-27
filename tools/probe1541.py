# SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
# SPDX-License-Identifier: GPL-3.0-or-later
"""Build a test-only pair of 6502 programs. No DOS ROM bytes are included.
The 6510 requests a real job from the drive, then receives one sector by a
private synchronous protocol on CLK and DATA (not KERNAL LOAD or IEC bytes).
"""
from pathlib import Path
class Code(bytearray):
    def branch(self,op,mark):
        assert -128<=mark-len(self)-2<128
        self.extend((op,(mark-len(self)-2)&255))
    def add(self,*values): self.extend(values)
d=Code()
# M-E $0500. Request track 18 sector 0 into buffer 0 at $0300.
d.add(0x58,0xa9,18,0x85,6,0xa9,0,0x85,7,0xa9,0x80,0x85,0)
job=len(d)
d.add(0xa5,0);d.branch(0x30,job)
d.add(0x78,0x8d,0xff,6,0xa9,2,0x8d,0,0x18,0xa0,0) # signal ready, Y=0
byte=len(d)
d.add(0xb9,0,3,0x8d,0xfe,6,0xa2,8)
bit=len(d)
d.add(0xad,0,0x18,0x29,4);d.branch(0xf0,bit) # wait CLK low
d.add(0x0e,0xfe,6,0xa9,0,0x2a,0x0a,0x8d,0,0x18) # send bit 7 via PB1
high=len(d)
d.add(0xad,0,0x18,0x29,4);d.branch(0xd0,high)
d.add(0xca);d.branch(0xd0,bit)
d.add(0xc8);d.branch(0xd0,byte)
d.add(0xa9,0,0x8d,0,0x18,0x58,0x60)
# Code at $c000. Use command channel over the regular serial bus first.
c=Code()
def send(data):
    c.add(0xa9,8,0x20,0xb1,0xff,0xa9,0x6f,0x20,0x93,0xff)
    for b in data:
        # Keep the two delayed-byte locations of the bundled Open ROMs in sync.
        c.add(0xa5,0x95,0x85,0xa4,0xa9,b,0x20,0xa8,0xff)
    c.add(0xa5,0x95,0x85,0xa4,0x20,0xae,0xff)
send(b'I')
for i in range(0,len(d),24):
    chunk=d[i:i+24]
    send(b'M-W'+bytes((i,5,len(chunk)))+chunk)
send(b'M-E'+bytes((0,5)))
c.add(0x78,0xa9,3,0x8d,0,0xdd)  # CLK released
wait=len(c)
c.add(0x2c,0,0xdd);c.branch(0x30,wait)
c.add(0xa0,0)
byte=len(c)
c.add(0xa2,8)
bit=len(c)
c.add(0xa9,19,0x8d,0,0xdd) # CLK low
c.extend([0xea]*25)
c.add(0xad,0,0xdd,0x49,255,0x0a,0x2e,0xfe,2,0xa9,3,0x8d,0,0xdd)
c.extend([0xea]*13)
c.add(0xca);c.branch(0xd0,bit)
c.add(0xad,0xfe,2,0x99,0,0x40,0xc8);c.branch(0xd0,byte)
c.add(0xa9,0x71,0x8d,0xff,2,0x58,0x60)
root=Path(__file__).resolve().parents[1]
(root/'tests/fixtures/link1541.prg').write_bytes(bytes((0,0xc0))+c)
