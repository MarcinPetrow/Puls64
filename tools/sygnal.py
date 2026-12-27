# SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
# SPDX-License-Identifier: GPL-3.0-or-later
"""Sygnał 64, two standalone stages and a KERNAL loader for the second disk.
Run via examples.sh. The 6510 handles all gameplay and rendering.
"""
from pathlib import Path
import struct,sys,random
target=Path(sys.argv[1])
def word(v):return struct.pack('<H',v)
def chars(txt):return bytes(ord(c)&63 for c in txt)
def make(stage):
    rng=random.Random(822+stage)
    empty=32
    screen=bytearray([empty]*1024);ink=bytearray([1]*1024)
    sky=[11,12,15,14,1,3]
    warm=[2,10,8,7,1]
    cool=[6,14,3,13,1]
    palette=warm if stage==1 else cool
    def cell(x,y,c,color):
        screen[40*y+x]=c;ink[40*y+x]=color
    def text(x,y,txt,color):
        for i,b in enumerate(chars(txt)):cell(i+x,y,b,color)
    for i in range(108):
        cell(rng.randrange(40),rng.randrange(2,20),rng.choice((46,46,46,43,42)),rng.choice(sky))
    # Tiny custom alphabet of blocks, with a bright edge and a fading tail.
    letters=[
        (15,8,15,1,15),(9,9,15,2,2),(15,8,11,9,15),(9,13,11,9,9),(6,9,15,9,9),(8,8,8,8,15)]
    for i,letter in enumerate(letters):
        for y,b in enumerate(letter):
            for x in range(4):cell(5+5*i+x,3+y,160 if b&(8>>x) else empty,palette[4-y])
    text(1,0,'SEKTOR 0'+str(stage),3)
    text(15,0,'SYGNAL 64',1);text(29,0,'CELE 0/3',7)
    for y in (1,21):
        for x in range(40):cell(x,y,45,palette[2])
    for x in range(40):
        for y in range(21-rng.randrange(1,4),21):
            cell(x,y,160 if rng.random()<0.8 else 46,6 if stage==1 else 11)
        cell(x,17,45,sky[x%4])
    text(3,22,'USTAW STATEK POD SYGNALEM I STRZEL',1)
    text(7,24,'< LEWO    FIRE    PRAWO >',3)
    for i in range(40):ink[40*24+i]=3
    ship=['        **','       ****','       ****','      **  **','      **  **','  **  ******  **',
          '  ** ******** **','  ****  **  ****',' ****** ** ******','*****   **   *****','***   ******   ***',
          '*     **  **     *','      *    *']
    bell=['      *****','    **     **','  **         **',' **    ***    **','**    *****    **',
          '**   *******   **','**    *****    **',' **    ***    **','  **         **','    **     **',
          '      *****','       ***','        *']
    def sprite(rows):
        bits=bytearray()
        for row in rows:
            bits.extend(int(('   '+row).ljust(24).replace(' ','0').replace('*','1'),2).to_bytes(3,'big'))
        return bits+bytes(64-len(bits))
    screen[1016:1018]=bytes((42,43))
    out=bytearray(word(2049)+word(2059)+word(10)+b'\x9e2064\0\0\0')
    def pc():return len(out)+2047
    def emit(*data):out.extend(data)
    def pad(addr):
        assert pc()<=addr,(hex(pc()),hex(addr))
        out.extend(bytes(addr-pc()))
    labels={};fix=[]
    def label(name):labels[name]=pc()
    def ref(op,name,relative=True):
        emit(op,0);fix.append((len(out)-1,name,relative))
        if not relative:emit(0)
    def j(name):ref(0x4c,name,False)
    def call(name):ref(0x20,name,False)
    def mem(op,a):emit(op,a&255,a>>8)
    def setb(a,n):emit(0xa9,n);mem(0x8d,a)
    def copy(src,dst,n):
        emit(0xa2,0);mem(0xbd,src);mem(0x9d,dst);emit(0xe8,0xe0,n,0xd0,0xf5)
    def banner(a):
        copy(a,0x770,40);copy(a+40,0x7c0,40)
    def position(xreg,msb):
        # x = 16 + 8 * column. Only the last shift can carry.
        emit(0x18,0x69,2,0x0a,0x0a,0x0a);mem(0x8d,xreg)
        emit(0xa9,0,0x2a)
        if msb:emit(0x0a)
        mem(0x0d,0xd010);mem(0x8d,0xd010)
    def wait_fire(release):
        mem(0xad,0xdc00);emit(0x29,16,0xf0 if release else 0xd0,0xf9)
    # $c100 player, current goal, goals hit, horizontal repeat, fire latch, pulse counter
    X,T,N,R,F,A=range(0xc100,0xc106)
    pad(0x810)
    label('init')
    emit(0x78)
    for a,v in [(0xdc02,0),(0xd020,0),(0xd021,0),(0xd015,3),(0xd017,0),(0xd01d,0),
                (0xd027,3),(0xd001,167),(0xd003,130),(0xd418,12),(0xd405,7),(0xd406,0x6a),
                (X,19),(N,0),(R,0),(F,1),(A,0)]:setb(a,v)
    emit(0xa2,0);label('page')
    for i in range(4):
        for src,dst in [(0xc00,0x400),(0x1400,0xd800)]:
            mem(0xbd,src+i*256);mem(0x9d,dst+i*256)
    emit(0xe8);ref(0xd0,'page')
    label('goal')
    mem(0xae,N);mem(0xbd,0xb00);mem(0x8d,T)
    label('frame')
    mem(0xad,0xd012);emit(0xc9,250,0xd0,0xf9)
    mem(0xad,0xd012);emit(0xc9,250,0xf0,0xf9)
    setb(0xd010,0)
    mem(0xad,X);position(0xd000,False)
    mem(0xad,T);position(0xd002,True)
    mem(0xee,A);mem(0xad,A);emit(0x4a,0x4a,0x29,7,0xaa);mem(0xbd,0xb10);mem(0x8d,0xd028)
    mem(0xad,N);emit(0x18,0x69,48);mem(0x8d,0x422)
    mem(0xad,R);ref(0xf0,'move');mem(0xce,R);j('fire')
    label('move')
    mem(0xad,0xdc00);emit(0x29,4);ref(0xd0,'right')
    mem(0xad,X);emit(0xc9,2);ref(0xf0,'fire');mem(0xce,X);j('delay')
    label('right')
    mem(0xad,0xdc00);emit(0x29,8);ref(0xd0,'fire')
    mem(0xad,X);emit(0xc9,36);ref(0xf0,'fire');mem(0xee,X)
    label('delay');setb(R,3)
    label('fire')
    mem(0xad,0xdc00);emit(0x29,16);ref(0xf0,'shot')
    setb(F,0);setb(0xd404,0x10);j('frame')
    label('shot')
    mem(0xad,F);ref(0xf0,'test');j('frame')
    label('test')
    setb(F,1)
    mem(0xad,X);emit(0x38);mem(0xed,T);emit(0x18,0x69,1,0xc9,3)
    ref(0x90,'hit');setb(0xd401,4);setb(0xd404,0x11);j('frame')
    label('hit')
    setb(0xd401,32);setb(0xd404,0x11)
    mem(0xee,N);mem(0xad,N);emit(0xc9,3);ref(0xf0,'complete');j('goal')
    label('complete');setb(0x422,51);setb(0xd015,1)
    banner(0xb20)
    wait_fire(True);setb(0xd404,0x10);wait_fire(False)
    if stage==2:j('init')
    else:
        copy(0xa00,0xc000,128);mem(0x4c,0xc000)
        pad(0xa00)
        setb(0xdc02,255);emit(0x58)
        emit(0xa9,7,0xa2,0x60,0xa0,0xc0,0x20,0xbd,0xff)
        emit(0xa9,1,0xa2,8,0xa0,1,0x20,0xba,0xff)
        emit(0xa9,0,0xa2,1,0xa0,8,0x20,0xd5,0xff,0xb0,3,0x4c,0x10,8)
        # Missing disk. Retry on the next press, without touching the old file.
        emit(0x78);setb(0xdc02,0);copy(0xb70,0x770,40)
        wait_fire(True);wait_fire(False);mem(0x4c,0xc000)
        pad(0xa60);out.extend(b'BAZA 02')
    for at,name,rel in fix:
        if rel:
            off=labels[name]-(2047+at+1)
            assert -128<=off<128
            out[at]=off&255
        else:out[at:at+2]=word(labels[name])
    pad(0xb00);emit(*([9,29,17] if stage==1 else [34,4,26]))
    pad(0xb10);emit(*(palette+palette[1:4][::-1]))
    pad(0xb20)
    for msg in (['WLOZ DYSK 2 I NACISNIJ FIRE','DYSK 1/2   >   DYSK 2'] if stage==1 else
                ['MISJA WYKONANA','FIRE   >   JESZCZE RAZ']):
        out.extend(chars(msg.center(40)))
    out.extend(chars('BRAK DYSKU 2  /  ZMIEN I WCISNIJ FIRE'.center(40)))
    pad(0xc00);out.extend(screen);pad(0x1400);out.extend(ink)
    out[0xa80-2047:0xb00-2047]=sprite(ship)+sprite(bell)
    (target/f'sygnal{stage}.prg').write_bytes(out)
for stage in (1,2):make(stage)
