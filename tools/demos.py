# SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
# SPDX-License-Identifier: GPL-3.0-or-later
"""Generate five original C64 PRGs. Only Python's standard library is required."""
from pathlib import Path
import random, struct
from shutil import copyfile
base=Path(__file__).resolve().parents[1]
def word(n): return struct.pack('<H', n)
def write(name,data):
    f=base/'samples'/name
    f.write_bytes(data)
    copyfile(f,base/'app/src/main/assets'/name)
def basic(lines):
    out=bytearray(word(2049))
    for n,line in lines:
        out+=word(2049+len(out)-2+len(line)+5)+word(n)+line+bytes([0])
    return out+word(0)
write('kolory.prg',basic([
    (10,b'\x99\xc7(147)'),
    (20,b'\x81I\xb21\xa4' + b'13'),
    (30,b'\x97646,I'),
    (40,b'\x99"    P U L S   6 4       ";I\xacI'),
    (50,b'\x82I'),
    (60,b'\x97646,14'),
]))
# A BASIC stub, a small assembler with label fixups, screen data and two sprites.
out=basic([(10,b'\x9e2064')])
def current():return len(out)+2047
def pad(n):assert n>=current();out.extend(bytes(n-current()))
def emit(*values):out.extend(values)
def adr(op,addr):emit(op,addr&255,addr>>8)
def poke(addr,value):emit(0xa9,value);adr(0x8d,addr)
labels={};fix=[]
def label(name):labels[name]=current()
def branch(op,name):
    emit(op);fix.append((len(out),current()+1,name));emit(0)
pad(0x810)
emit(0x78,0xd8) # SEI, CLD
for addr,val in [(0xd020,0),(0xd021,0),(0xd011,27),(0xd016,8),(0xd018,21),
                 (0xdc02,0),(0xdc03,0),(0xd015,1),(0xd010,0),(0xd01c,0),(0xd017,0),(0xd01d,0),
                 (0xd000,150),(0xd001,163),(0xd027,3),(0x7f8,0xc0),
                 (0xd418,12),(0xd400,0x24),(0xd401,0x18),(0xd405,0x14),(0xd406,0xb6),(0xd404,0x20)]:
    poke(addr,val)
emit(0xa2,0)
label('copy')
for i in range(4):
    adr(0xbd,0x2000+256*i);adr(0x9d,0x400+256*i)
    adr(0xbd,0x2400+256*i);adr(0x9d,0xd800+256*i)
emit(0xe8);branch(0xd0,'copy')
label('main')
emit(0xa9,240)
label('sync')
adr(0xcd,0xd012);branch(0xd0,'sync')
label('wait')
adr(0xcd,0xd012);branch(0xf0,'wait')
adr(0xad,0xdc00);emit(0x85,0xfb)
for mask,reg,change,bound in [(1,0xd001,0xce,115),(2,0xd001,0xee,211),
                              (4,0xd000,0xce,35),(8,0xd000,0xee,255)]:
    emit(0xa5,0xfb,0x29,mask);branch(0xd0,'skip'+str(mask))
    adr(0xad,reg);emit(0xc9,bound);branch(0xf0,'skip'+str(mask))
    adr(change,reg)
    label('skip'+str(mask))
# The shorter horizontal range deliberately leaves a margin for the star trail.
emit(0xa5,0xfb,0x29,16);branch(0xd0,'idle')
poke(0x7f8,0xc1);poke(0xd027,7);poke(0xd404,0x21)
adr(0xad,0xd001);emit(0x4a,0x4a);adr(0x8d,0xd401)
emit(0xa9,1);branch(0xd0,'pulse')
label('idle')
poke(0x7f8,0xc0);poke(0xd027,3);poke(0xd404,0x20)
label('pulse')
adr(0xee,0x02fe);adr(0xad,0x02fe);emit(0x29,15,0xaa)
for i in range(5):
    adr(0xbd,0x2800+i*16);adr(0x8d,0xd800+40*(8+i)+36)
adr(0x4c,labels['main'])
for offset,pc,dest in fix:
    delta=labels[dest]-pc
    assert -128<=delta<=127
    out[offset]=delta&255
pad(0x2000)
rng=random.Random(6510)
screen=bytearray([32]*1024);colors=bytearray([14]*1024)
for i in range(100):
    k=rng.randrange(40*7,40*21)
    screen[k]=rng.choice([46,46,46,42,43])
    colors[k]=rng.choice([14,11,12,15,6])
def text(y,s,color):
    for i,c in enumerate(s):
        p=y*40+(40-len(s))//2+i
        screen[p]=ord(c)&63; colors[p]=color
text(1,'P U L S   /   6 4',15)
text(4,'-   O R B I T A   -',1)
text(22,'JOYSTICK 2     +     FIRE',3)
for x in range(6,34):
    for y in [2,20]:
        screen[y*40+x]=45
        colors[y*40+x]=[2,10,8,7,5,3,14][(x-6)//4]
for y in range(8,13):screen[y*40+36]=42
screen[1016]=192
out.extend(screen);out.extend(colors)
for i in range(5):out.extend(([6,14,3,1,7,3,14,6,6,6,6,6,6,6,6,6]*2)[i:i+16])
pad(0x3000)
rocket=[
 '           ##', '           ##','          ####','          ####',
 '         ######','         ##  ##','         #    #','        ##    ##',
 '        ########','        ########','      ############','     #### #### ####',
 '    ####  ####  ####','   ####   ####   ####','   ##     ####     ##','   #    ########    #',
]
for thrust in [[],['         # ## #','           ##','          ####','           ##','           #']]:
    for row in (rocket+thrust+['']*5)[:21]:
        out.extend(int(row.ljust(24).replace(' ','0').replace('#','1'),2).to_bytes(3,'big'))
    emit(0)
write('orbita.prg',out)

# A two-stage bootstrap. Copy the loader above the target program before
# executing KERNAL SETNAM, SETLFS and LOAD for the second file on device 8.
out=basic([(10,b'\x9e2064')])
pad(0x810)
# $0810: LDX #0 / LDA $0820,X / STA $C000,X / INX / CPX #64 / BNE / JMP $C000
emit(0xa2,0,0xbd,0x20,8,0x9d,0,0xc0,0xe8,0xe0,64,0xd0,0xf5,0x4c,0,0xc0)
assert current()==0x820
emit(0xa9,6,0xa2,0x30,0xa0,0xc0,0x20,0xbd,0xff) # SETNAM
emit(0xa9,1,0xa2,8,0xa0,1,0x20,0xba,0xff)       # SETLFS
emit(0xa9,0,0xa2,1,0xa0,8,0x20,0xd5,0xff)       # LOAD
emit(0xb0,0x03,0x4c,0x10,0x08)                  # BCS failure / JMP $0810
poke(0xd020,2)
emit(0x60)
pad(0x850);out.extend(b'ORBITA');pad(0x860)
write('start.prg',out)
write('liczba.prg',basic([
    (10,b'\x99\xc7(147)'),
    (20,b'\x99"    ZGADNIJ LICZBE OD 1 DO 20"'),
    (30,b'N\xb2\xb5(\xbb(1)\xac' + b'20)\xaa' + b'1'),
    (40,b'T\xb2' + b'0'),
    (50,b'\x85"TWOJ TYP";A'),
    (60,b'T\xb2T\xaa' + b'1'),
    (70,b'\x8bA\xb3N\xa7\x99"ZA MALO":\x89' + b'50'),
    (80,b'\x8bA\xb1N\xa7\x99"ZA DUZO":\x89' + b'50'),
    (90,b'\x99"BRAWO! LICZBA PROB";T'),
]))

# Tokenise the limited set of BASIC V2 commands used in the included listing.
tokens = {'END':128,'INPUT#':132,'GOTO':137,'IF':139,'POKE':151,'PRINT#':152,
          'PRINT':153,'OPEN':159,'CLOSE':160,'GET':161,'THEN':167,'+':170,
          '-':171,'*':172,'/':173,'>':177,'=':178,'<':179,'INT':181,
          'RND':187,'VAL':197,'CHR$':199}
def compile_line(line):
    code=bytearray()
    quoted=False
    while line:
        op=None if quoted else next((s for s in tokens if line.startswith(s)),None)
        if op:
            code.append(tokens[op])
            line=line[len(op):]
        else:
            c=line[0]
            if c=='"':quoted=not quoted
            # Keep source spacing inside PETSCII literals.
            if quoted or c!=' ':code.append(ord(c))
            line=line[1:]
    assert not quoted
    return bytes(code)
lines=[]
for line in (base/'samples/refleks.bas').read_text(encoding='ascii').splitlines():
    number,source=line.split(' ',1)
    lines.append((int(number),compile_line(source)))
write('refleks.prg',basic(lines))
