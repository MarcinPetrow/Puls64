# SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
# SPDX-License-Identifier: GPL-3.0-or-later
"""Impuls 64. Original 6510 arcade game for a four-bank Super Games board."""
from pathlib import Path
from struct import pack
from random import Random
root=Path(__file__).resolve().parents[1]
screen=bytearray([32]*1024)
ink=bytearray([1]*1024)
def plot(x,y,c,color):
    assert 0<=x<40 and 0<=y<25
    screen[y*40+x]=c;ink[y*40+x]=color
def typeat(x,y,s,color):
    for i,c in enumerate(s):plot(x+i,y,ord(c)&63,color)
def banner(x,y,s):
    font={'I':[31,4,4,4,31],'M':[17,27,21,17,17],'P':[30,17,30,16,16],
          'U':[17,17,17,17,14],'L':[16,16,16,16,31],'S':[15,16,14,1,30]}
    for i,c in enumerate(s):
        for j,row in enumerate(font[c]):
            for k in range(5):
                if row&(16>>k):plot(x+6*i+k,y+j,160,[1,7,8,10,2][j])
rng=Random(64)
for j in range(75):
    x=rng.randrange(1,39);y=rng.randrange(9,22)
    if 11<=x<=28 and 13<=y<=17:continue
    plot(x,y,rng.choice([46,46,46,43,42]),rng.choice([6,14,11,12]))
for x in range(40):
    plot(x,22,160,[6,14,3,14,6][(x//2)%5])
    if x in range(4) or x>=36:plot(x,0,160,[2,8,7,1][min(x,39-x)])
typeat(6,0,'PKT  000',1);typeat(17,0,'LOT  01',3)
typeat(26,0,'ZYCIA  3',7)
banner(2,2,'IMPULS')
typeat(8,8,'P U L S   6 4    /    0 7',15)
typeat(12,15,'  FIRE  /  START',7)
typeat(5,24,'<  ZLAP KRYSZTAL  /  FIRE >>  >',3)
screen[1016]=192;screen[1017]=193
def sprite(rows):
    assert len(rows)==21 and all(len(r)==12 for r in rows)
    return b''.join(int(r,4).to_bytes(3,'big') for r in rows)+bytes(1)
ship=sprite([
'000003300000','000003300000','000032230000','000032230000',
'000032230000','000321123000','000321123000','003211112300',
'003212212300','032212212230','032211112230','322211112223',
'332233332233','322333333223','231331133132','110331133011',
'000023320000','000023320000','000002200000','000002200000','000001100000'])
gem=sprite([
'000000000000','000003300000','000032230000','000322223000',
'003222222300','032233222130','322333322113','333333333333',
'322322212113','032232122130','003221122300','000321123000',
'000321123000','000031130000','000031130000','000003300000',
'000000000000','000000000000','000000000000','000000000000','000000000000'])
# Each bank keeps the same machine code and provides a new palette, tone and speed table.
code=bytearray(pack('<HH',0x8009,0x8009)+bytes.fromhex('c3 c2 cd 38 30'))
labels={};fix=[]
def emit(*values):code.extend(values)
def adr(op,a):emit(op,a&255,a>>8)
def poke(a,v):emit(0xa9,v);adr(0x8d,a)
def label(name):labels[name]=len(code)
def branch(op,name):
    emit(op,0);fix.append((len(code)-1,name,1))
def jump(name,op=0x4c):
    emit(op,0,0);fix.append((len(code)-2,name,2))
def call(name):jump(name,0x20)
def copy(src,dst,pages,tag):
    emit(0xa2,0);label(tag)
    for n in range(pages):
        adr(0xbd,src+n*256);adr(0x9d,dst+n*256)
    emit(0xe8);branch(0xd0,tag)
emit(0x78,0xd8)
for a,v in [(0xd011,11),(0xd020,0),(0xd021,0),(0xd016,8),(0xd018,0x14),
            (0xdd02,3),(0xdd00,3),(0xdc02,0),(0xd015,0),(0xd017,0),(0xd01d,0),
            (0xd01b,0),(0xd01c,3),(0xd025,14),(0xd026,1),(0xd027,3),(0xd028,7),
            (0xd418,12),(0xd405,7),(0xd406,0x86),(0xd404,0x10),(0xd010,0),
            (0xd000,172),(0xd001,207),(0xd002,172),(0xd003,130),
            (2,0),(3,0),(4,16),(5,0),(6,0),(7,0),(8,0),(9,0),(10,0),(11,0)]:
    poke(a,v)
copy(0x8800,0x0400,4,'screen');copy(0x8c00,0xd800,4,'color');copy(0x9000,0x3000,1,'sprites')
poke(0xd011,27);poke(0xd015,3)
# $02 frame, $03 lives, $04 fire latch, $05 sound duration, $06 bank,
# $07 drop index, $08 player X /4, $09 pace, $0a round hits, $0b stage.
label('frame');adr(0xad,0xd012);emit(0xc9,252);branch(0xd0,'frame')
label('leave');adr(0xcd,0xd012);branch(0xf0,'leave')
emit(0xe6,2,0xa5,5);branch(0xf0,'controller')
emit(0xc6,5);branch(0xd0,'controller');poke(0xd404,16)
label('controller');adr(0xad,0xdc00);emit(0x29,16,0xaa,0x45,4,0x86,4,0x29,16)
branch(0xf0,'active');emit(0xe0,0);branch(0xd0,'active')
emit(0xa5,3);branch(0xd0,'active')
for a,v in [(3,3),(6,0),(7,0),(8,43),(10,0),(11,1),(0x400+11,48),(0x400+12,48),(0x400+13,48),
            (0x400+33,51),(0x400+22,48),(0x400+23,49),(0xd015,3)]:poke(a,v)
emit(0xa2,15,0xa9,32);label('erase');adr(0x9d,0x400+15*40+12);emit(0xca);branch(0x10,'erase')
call('spawn');adr(0xad,0xd01e);jump('position')
label('active');emit(0xa5,3);branch(0xd0,'running')
emit(0xa5,2,0x4a,0x4a,0x4a,0x29,7,0xaa);adr(0xbd,0x9100);emit(0xa2,15)
label('flash');adr(0x9d,0xd800+15*40+12);emit(0xca);branch(0x10,'flash');jump('frame')
label('running');adr(0xad,0xd01e);emit(0x29,3,0xc9,3);branch(0xd0,'fall')
# Decimal on-screen counter.
emit(0xa2,2);label('add');adr(0xfe,0x400+11);adr(0xbd,0x400+11);emit(0xc9,58)
branch(0xd0,'score');emit(0xa9,48);adr(0x9d,0x400+11);emit(0xca);branch(0x10,'add')
label('score');adr(0xad,0xa001);call('ping');emit(0xe6,10,0xa5,10,0xc9,4)
branch(0xd0,'next');emit(0xa9,0,0x85,10,0xa5,11,0xc9,9);branch(0xf0,'next')
emit(0xe6,11);adr(0xee,0x400+23)
label('next');emit(0xe6,7,0xa5,7,0x29,15,0x85,7,0x29,3,0x85,6)
call('spawn');jump('move')
label('fall');emit(0xa5,12,0x18,0x65,9,0x85,12);adr(0xad,0xd003);emit(0x69,1,0xc9,221);branch(0x90,'update')
emit(0xa9,7);call('ping');adr(0xce,0x400+33);emit(0xc6,3);branch(0xd0,'next')
poke(0xd015,1);emit(0xa2,15);label('lost');adr(0xbd,0x9110);adr(0x9d,0x400+15*40+12)
emit(0xca);branch(0x10,'lost');jump('frame')
label('update');adr(0x8d,0xd003)
label('move');emit(0xa2,1,0xa5,4);branch(0xd0,'slide');emit(0xe8)
label('slide');adr(0xad,0xdc00);emit(0x29,12,0xc9,8);branch(0xd0,'right')
emit(0xa5,8,0xc9,8);branch(0xf0,'position');emit(0xc6,8);jump('checkboost')
label('right');emit(0xc9,4);branch(0xd0,'position')
emit(0xa5,8,0xc9,78);branch(0xf0,'position');emit(0xe6,8)
label('checkboost');emit(0xca);branch(0xd0,'slide')
label('position');emit(0xa5,8,0x0a,0x0a);adr(0x8d,0xd000)
adr(0xad,0xd010);emit(0x29,2,0x69,0);adr(0x8d,0xd010);jump('frame')
label('spawn');emit(0xa5,6);adr(0x8d,0xdf00)
adr(0xad,0xa000);adr(0x8d,0xd028)
emit(0xa6,11);adr(0xbd,0xa010);emit(0x85,9,0xa6,7)
adr(0xbd,0x9120);adr(0x8d,0xd002);adr(0xbd,0x9130);adr(0x8d,0xd010)
poke(12,0);poke(0xd003,129);emit(0x60)
label('ping');adr(0x8d,0xd401);poke(0xd404,17);poke(5,6);emit(0x60)
for p,name,n in fix:
    if n==1:
        d=labels[name]-p-1
        assert -128<=d<128,(name,d)
        code[p]=d&255
    else:code[p:p+2]=pack('<H',0x8000+labels[name])
assert len(code)<0x800
positions=[172,108,236,136,300,172,80,224,140,204,52,108,248,200,80,228]
crt=bytearray(pack('>16sIHHBB6x32s',b'C64 CARTRIDGE   ',64,0x0100,8,0,0,b'IMPULS 64'))
for n,(color,tone) in enumerate([(7,54),(13,60),(10,68),(3,81)]):
    rom=bytearray([255]*16384);rom[:len(code)]=code
    rom[0x800:0xc00]=screen;rom[0xc00:0x1000]=ink;rom[0x1000:0x1080]=ship+gem
    rom[0x1100:0x1108]=bytes([1,7,8,10,8,7,1,1])
    rom[0x1110:0x1120]=bytes(ord(c)&63 for c in 'KONIEC  /  FIRE ')
    rom[0x1120:0x1130]=bytes(p&255 for p in positions)
    rom[0x1130:0x1140]=bytes((p>>8)*2 for p in positions)
    rom[0x2000:0x2002]=bytes([color,tone])
    rom[0x2010:0x201a]=bytes([0,0,24,48,72,100,128,160,192,224])
    assert len(rom)==16384
    crt+=pack('>4sIHHHH',b'CHIP',16400,0,n,0x8000,16384)+rom
for folder in ['samples','app/src/main/assets']:(root/folder/'impuls64.crt').write_bytes(crt)
