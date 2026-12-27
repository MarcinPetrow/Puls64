# SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
# SPDX-License-Identifier: GPL-3.0-or-later
"""Build a two-bank C64 Magic Desk demo with a tiny 6510 assembler.
No host-side rendering at runtime. Both copies of the loop have identical PCs.
"""
from pathlib import Path
from struct import pack
from random import Random
from math import sin
base=Path(__file__).resolve().parents[1]
font=(base/'app/src/main/assets/rom/chargen_openroms.rom').read_bytes()
bitmap=bytearray(8192)
screen=bytearray([0x10]*1024)
def dot(x,y,c=1):
    if 0<=x<320 and 0<=y<200:
        pos=40*(y//8)+x//8
        screen[pos]=c*16
        bitmap[8*pos+y%8]|=128>>(x%8)
def line(a,b,c=1):
    x,y=a
    dx,dy=b[0]-x,b[1]-y
    n=max(abs(dx),abs(dy),1)
    for i in range(n+1):
        dot(round(x+dx*i/n),round(y+dy*i/n),c)
def text(s,y,c=1):
    x=160-4*len(s)
    for ch in s:
        for j in range(8):
            bits=font[(ord(ch)&63)*8+j]
            for i in range(8):
                if bits&(128>>i):dot(x+i,y+j,c)
        x+=8
rng=Random(64)
for _ in range(90):
    x,y=rng.randrange(320),rng.randrange(16,123)
    if abs(x-160)>64 or y<42:dot(x,y,11 if x%2 else 12)
text("P U L S   6 4    /    C R T",8,15)
# Faceted crystal floating over a coloured waveform
for x in range(320):
    for n in range(5):
        h=sin(x/24+n/2)*9+sin(x/14+n)*4
        y=int(67+h+8*n)
        dot(x,y);dot(x,y+1)
        if x%4==0:dot(x,y+3)
for y in range(30,124):
    for x in range(110,210):
        if abs(x-160)*1.12+abs(y-77)<56:
            bitmap[(40*(y//8)+x//8)*8+y%8]&=255^(128>>(x%8))
a,b,c,d,e,f,g,h=(160,29),(200,75),(160,121),(120,75),(160,47),(184,75),(160,102),(136,75)
for u,v in [(a,b),(b,c),(c,d),(d,a),(e,f),(f,g),(g,h),(h,e),(a,e),(c,g),(d,h),(b,f),(e,g)]:
    line(u,v)
for j in range(2,27,3):
    line((160+j,48+j),(160+j,101-j),3)
for j in range(3,18,3):line((160-j,29+j),(160-j,46+j),14)
for x,y in [(53,37),(262,114),(216,40),(88,97),(110,50)]:
    line((x-3,y),(x+3,y));line((x,y-3),(x,y+3))
glyphs={'P':[30,17,17,30,16,16,16],'R':[30,17,17,30,20,18,17],
        'Y':[17,17,10,4,4,4,4],'Z':[31,1,2,4,8,16,31],
        'M':[17,27,21,21,17,17,17],'A':[14,17,17,31,17,17,17],
        'T':[31,4,4,4,4,4,4],'6':[14,16,16,30,17,17,14],
        '4':[2,6,10,18,31,2,2]}
for k,ch in enumerate("PRYZMAT64"):
    for j,row in enumerate(glyphs[ch]):
        for i in range(5):
            if row&(16>>i):
                for v in range(4):
                    for u in range(4):
                        yy=136+j*4+v
                        dot(41+k*26+i*4+u+(8 if k>=7 else 0)+(164-yy)//5,yy,
                            (7 if yy<152 else 8) if k>=7 else (1 if yy<152 else 3))
text("FIRE  /  ZMIANA PALETY",184,15)
rom=bytearray(pack('<HH',0x8009,0x8009)+bytes.fromhex("c3 c2 cd 38 30"))
def put(*data):rom.extend(data)
def addr(op,x):put(op,x&255,x>>8)
def setbyte(x,y):put(0xa9,y);addr(0x8d,x)
def bne(to): 
    off=to-len(rom)-2
    assert -128<=off<128
    put(0xd0,off&255)
def copy(src,dest,pages):
    put(0xa2,0)
    start=len(rom)
    for j in range(pages):
        addr(0xbd,src+j*256);addr(0x9d,dest+j*256)
    put(0xe8);bne(start)
put(0x78,0xd8) # SEI, CLD
for reg,val in [(0xd011,11),(0xd020,0),(0xd021,0),(0xd016,8),(0xd018,0x18),(0xdc02,0),
                (0xdd02,3),(0xdd00,3),(2,0),(3,0),(4,16)]:
    setbyte(reg,val)
copy(0x8300,0x0400,4)
# 24 pages copied in two loops so that the branch fits
copy(0x8800,0x2000,12);copy(0x9400,0x2c00,12)
setbyte(0xde00,1);copy(0x8800,0x3800,8);setbyte(0xde00,0)
setbyte(0xd011,59)
loop=len(rom)
addr(0xad,0xd012);put(0xc9,250);bne(loop)
put(0xe6,2,0xa5,2,0x29,3,0xd0,2,0xe6,5)
# Detect falling edge of CIA1 PA4 (fire), flip the bank and continue at same offset.
addr(0xad,0xdc00);put(0x29,16,0xaa,0xc5,4,0xf0,14,0x86,4,0x8a,0xd0,9,
    0xa5,3,0x49,1,0x85,3);addr(0x8d,0xde00)
put(0xa6,5,0xa0,39)
colorloop=len(rom)
addr(0xbd,0x8700)
for y in range(6,14):addr(0x99,1024+40*y)
put(0xe8,0x88,0xc0,255);bne(colorloop)
addr(0x4c,loop+0x8000)
assert len(rom)<0x300
crt=bytearray(pack('>16sIHHBB6x32s',b'C64 CARTRIDGE   ',64,0x0100,19,0,1,b'PRYZMAT 64'))
for bank,palette in enumerate([[6,14,3,13,7,8,10,4],[4,10,8,7,1,7,8,10]]):
    page=bytearray([0xff]*8192)
    page[:len(rom)]=rom
    page[0x300:0x700]=screen
    for i in range(256):page[0x700+i]=16*palette[(i//4)%8]
    block=bitmap[:6144] if bank==0 else bitmap[6144:]
    page[0x800:0x800+len(block)]=block
    crt+=pack('>4sIHHHH',b'CHIP',8208,0,bank,0x8000,8192)+page
for folder in ['samples','app/src/main/assets']:
    (base/folder/'pryzmat64.crt').write_bytes(crt)
