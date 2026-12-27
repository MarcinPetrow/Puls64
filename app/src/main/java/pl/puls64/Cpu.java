// SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
// SPDX-License-Identifier: GPL-3.0-or-later

package pl.puls64;

/**
 * NMOS 6502 and 6510. Each bus operation consumes one CPU cycle, including dummy reads. The host bus owns the two on-chip port registers.
 * Flags B and bit 5 have synthesized values on the stack. Decimal arithmetic
 * uses NMOS flags, including the uncorrected zero and overflow results.
 */
final class Cpu {
    interface Bus { int read(int address); void write(int address, int value); }
    private final Bus bus;
    static final int C=1, Z=2, I=4, D=8, B=16, U=32, V=64, N=128;
    int a,x,y,sp,pc,p;
    boolean nmi, jam;
    private int cost;
    // CLI, SEI and PLP alter I after the IRQ sampling point.
    int delayedI=-1;
    boolean shortBranch;

    Cpu(Bus bus) { this.bus=bus; }
    void reset() {
        delayedI=-1;shortBranch=false;a=x=y=0; sp=253; p=I|U; jam=nmi=false;
        pc=word(0xfffc);
    }
    private int r(int addr) { cost++;return bus.read(addr & 65535); }
    private void w(int addr,int v) { cost++;bus.write(addr & 65535,v & 255); }
    private int fetch() { int val=r(pc); pc=(pc+1)&65535; return val; }
    private int abs() { int lo=fetch(); return lo+(fetch()<<8); }
    private int word(int addr) { return r(addr)+(r(addr+1)<<8); }
    private int wrapWord(int addr) { return r(addr)+(r((addr&0xff00)|((addr+1)&255))<<8); }
    private void push(int v) { w(256+sp,v); sp=(sp-1)&255; }
    private int pop() { sp=(sp+1)&255; return r(256+sp); }
    void call(int address) { push((pc-1)>>>8); push(pc-1); pc=address&65535; }
    void ret() { pc=(pop()+(pop()<<8)+1)&65535; }
    private void interrupt(int vector,int extra) {
        push(pc>>>8); push(pc); push(p|U|extra); p|=I; pc=word(vector);
    }
    void flag(int mask, boolean value) { p=value ? p|mask : p&~mask; }
    int nz(int v) { v&=255; p=(p&~(N|Z))|(v&N)|(v==0?Z:0); return v; }
    private void compare(int lhs,int rhs) { flag(C,lhs>=rhs); nz(lhs-rhs); }

    private void adc(int v) {
        int c=p&C, binary=a+v+c;
        if ((p&D)==0) {
            flag(V,((a^binary)&(v^binary)&128)!=0);
            flag(C,binary>255); a=nz(binary);
        } else {
            int lo=(a&15)+(v&15)+c;
            if (lo>9) lo=((lo+6)&15)+16;
            int sum=(a&240)+(v&240)+lo;
            flag(Z,(binary&255)==0); flag(N,(sum&128)!=0);
            flag(V,((a^sum)&(v^sum)&128)!=0);
            if (sum>=160) sum+=96;
            flag(C,sum>255); a=sum&255;
        }
    }
    private void sbc(int v) {
        int borrow=1-(p&C), diff=a-v-borrow;
        flag(V,((a^v)&(a^diff)&128)!=0); flag(C,diff>=0); nz(diff);
        if ((p&D)!=0) {
            int lo=(a&15)-(v&15)-borrow;
            if (lo<0) lo=((lo-6)&15)-16;
            diff=(a&240)-(v&240)+lo;
            if (diff<0) diff-=96;
        }
        a=diff&255;
    }
    private int asl(int v) { flag(C,(v&128)!=0); return nz(v<<1); }
    private int lsr(int v) { flag(C,(v&1)!=0); return nz(v>>1); }
    private int rol(int v) { int c=p&C; flag(C,(v&128)!=0); return nz((v<<1)|c); }
    private int ror(int v) { int c=p&C; flag(C,(v&1)!=0); return nz((v>>1)|(c<<7)); }
    private void branch(boolean take) {
        int offset=(byte)fetch();
        if (take) {
            int dest=(pc+offset)&65535;
            r(pc);
            shortBranch=((dest^pc)&0xff00)==0;
            if(!shortBranch)r((pc&0xff00)|(dest&255));
            pc=dest;
        }
    }

    // One addressing mode per opcode. Bus accesses determine timing.
    // i implied, # immediate, z/x/y zero page, a absolute, X/Y indexed,
    // p (indirect,X), q (indirect),Y. Branch offsets are consumed separately.
    private static final String MODE=
        "ipipzzzz i#i#aaaa"+"iqiqxxxx iYiYXXXX"+
        "apipzzzz i#i#aaaa"+"iqiqxxxx iYiYXXXX"+
        "ipipzzzz i#i#aaaa"+"iqiqxxxx iYiYXXXX"+
        "ipipzzzz i#i#aaaa"+"iqiqxxxx iYiYXXXX"+
        "#p#pzzzz i#i#aaaa"+"iqiqxxyy iYiYXXYY"+
        "#p#pzzzz i#i#aaaa"+"iqiqxxyy iYiYXXYY"+
        "#p#pzzzz i#i#aaaa"+"iqiqxxxx iYiYXXXX"+
        "#p#pzzzz i#i#aaaa"+"iqiqxxxx iYiYXXXX";
    private static final char[] MODES=MODE.replace(" ","").toCharArray();
    // Unstable NMOS stores can drive the data byte onto the high address
    // lines during a page carry. Model the no-RDY-interference variant.
    private void unstable(int addr,int base,int value){
        value&=((base>>8)+1)&255;
        if(((addr^base)&0xff00)!=0)addr=(value<<8)|(addr&255);
        w(addr,value);
    }
    int step(boolean irq) {
        cost=0;shortBranch=false;
        if(jam){r(0xffff);return cost;}
        boolean accept=irq&&(delayedI<0?(p&I):delayedI)==0;
        delayedI=-1;
        if(nmi||accept){
            int vector=nmi?0xfffa:0xfffe;nmi=false;
            r(pc);r(pc);interrupt(vector,0);return cost;
        }
        int op=fetch(), addr=0, base=0, v, t;
        // JSR reads the high byte after pushing the return address. The
        // destination operand can itself be located in the stack page.
        if(op==0x20){
            int low=fetch();r(256+sp);push(pc>>>8);push(pc);
            pc=low|(r(pc)<<8);return cost;
        }
        char mode=MODES[op];
        switch (mode) {
            case '#': addr=pc; pc=(pc+1)&65535; break;
            case 'z': addr=fetch(); break;
            case 'x': case 'y':
                base=fetch();r(base);addr=(base+(mode=='x'?x:y))&255;break;
            case 'a': addr=abs(); break;
            case 'p': base=fetch();r(base);addr=wrapWord((base+x)&255);break;
            case 'q': case 'Y': case 'X':
                base=mode=='q'?wrapWord(fetch()):abs();
                addr=(base+(mode=='X'?x:y))&65535;
                boolean store=(op&0xe0)==0x80;
                boolean modify=(op&0xe0)!=0xa0 && ((op&3)==3 || (op&0x1f)==0x1e);
                if(store||modify||((base^addr)&0xff00)!=0)r((base&0xff00)|(addr&255));
                break;
            default:
                if((op&0x1f)!=0x10)r(pc);
        }
        switch (op) {
            case 0x00: pc=(pc+1)&65535; interrupt(0xfffe,B); break;
            case 0x40: r(256+sp);p=(pop()&~B)|U; pc=pop()+(pop()<<8); break;
            case 0x60: r(256+sp);pc=pop()+(pop()<<8);fetch();break;
            case 0x4c: pc=addr; break;
            case 0x6c: pc=wrapWord(addr); break;
            case 0x08: push(p|B|U); break;
            case 0x28: delayedI=p&I;r(256+sp);p=(pop()&~B)|U; break;
            case 0x48: push(a); break;
            case 0x68: r(256+sp);a=nz(pop()); break;
            case 0x10: branch((p&N)==0); break;
            case 0x30: branch((p&N)!=0); break;
            case 0x50: branch((p&V)==0); break;
            case 0x70: branch((p&V)!=0); break;
            case 0x90: branch((p&C)==0); break;
            case 0xb0: branch((p&C)!=0); break;
            case 0xd0: branch((p&Z)==0); break;
            case 0xf0: branch((p&Z)!=0); break;
            case 0x18: p&=~C; break; case 0x38: p|=C; break;
            case 0x58: delayedI=p&I;p&=~I; break; case 0x78: delayedI=p&I;p|=I; break;
            case 0xb8: p&=~V; break;
            case 0xd8: p&=~D; break; case 0xf8: p|=D; break;
            case 0x88: y=nz(y-1); break; case 0xc8: y=nz(y+1); break;
            case 0xca: x=nz(x-1); break; case 0xe8: x=nz(x+1); break;
            case 0x8a: a=nz(x); break; case 0xaa: x=nz(a); break;
            case 0x98: a=nz(y); break; case 0xa8: y=nz(a); break;
            case 0x9a: sp=x; break; case 0xba: x=nz(sp); break;
            case 0x0a: a=asl(a); break; case 0x2a: a=rol(a); break;
            case 0x4a: a=lsr(a); break; case 0x6a: a=ror(a); break;
            case 0x24: case 0x2c:
                v=r(addr); flag(Z,(a&v)==0); p=(p&63)|(v&192); break;
            case 0x84: case 0x94: case 0x8c: w(addr,y); break;
            case 0x86: case 0x96: case 0x8e: w(addr,x); break;
            case 0xa0: case 0xa4: case 0xb4: case 0xac: case 0xbc: y=nz(r(addr)); break;
            case 0xa2: case 0xa6: case 0xb6: case 0xae: case 0xbe: x=nz(r(addr)); break;
            case 0xc0: case 0xc4: case 0xcc: compare(y,r(addr)); break;
            case 0xe0: case 0xe4: case 0xec: compare(x,r(addr)); break;
            // Group 01: ALU, load and store.
            case 0x01: case 0x05: case 0x09: case 0x0d: case 0x11: case 0x15: case 0x19: case 0x1d: a=nz(a|r(addr)); break;
            case 0x21: case 0x25: case 0x29: case 0x2d: case 0x31: case 0x35: case 0x39: case 0x3d: a=nz(a&r(addr)); break;
            case 0x41: case 0x45: case 0x49: case 0x4d: case 0x51: case 0x55: case 0x59: case 0x5d: a=nz(a^r(addr)); break;
            case 0x61: case 0x65: case 0x69: case 0x6d: case 0x71: case 0x75: case 0x79: case 0x7d: adc(r(addr)); break;
            case 0x81: case 0x85: case 0x8d: case 0x91: case 0x95: case 0x99: case 0x9d: w(addr,a); break;
            case 0xa1: case 0xa5: case 0xa9: case 0xad: case 0xb1: case 0xb5: case 0xb9: case 0xbd: a=nz(r(addr)); break;
            case 0xc1: case 0xc5: case 0xc9: case 0xcd: case 0xd1: case 0xd5: case 0xd9: case 0xdd: compare(a,r(addr)); break;
            case 0xe1: case 0xe5: case 0xe9: case 0xed: case 0xf1: case 0xf5: case 0xf9: case 0xfd: case 0xeb: sbc(r(addr)); break;
            // NMOS read-modify-write instructions write the old value first.
            case 0x06: case 0x16: case 0x0e: case 0x1e: v=r(addr); w(addr,v); w(addr,asl(v)); break;
            case 0x26: case 0x36: case 0x2e: case 0x3e: v=r(addr); w(addr,v); w(addr,rol(v)); break;
            case 0x46: case 0x56: case 0x4e: case 0x5e: v=r(addr); w(addr,v); w(addr,lsr(v)); break;
            case 0x66: case 0x76: case 0x6e: case 0x7e: v=r(addr); w(addr,v); w(addr,ror(v)); break;
            case 0xc6: case 0xd6: case 0xce: case 0xde: v=r(addr); w(addr,v); w(addr,nz(v-1)); break;
            case 0xe6: case 0xf6: case 0xee: case 0xfe: v=r(addr); w(addr,v); w(addr,nz(v+1)); break;
            // Non-standard instructions. Electrically unstable stores are approximated.
            case 0x0b: case 0x2b: a=nz(a&r(addr)); flag(C,(a&128)!=0); break;
            case 0x4b: a=lsr(a&r(addr)); break;
            case 0x6b:
                v=a&r(addr); t=nz((v>>>1)|((p&C)<<7));
                flag(V,((t^(t<<1))&64)!=0);
                if ((p&D)!=0) {
                    if ((v&15)+(v&1)>5) t=(t&240)|((t+6)&15);
                    boolean carry=(v&240)+(v&16)>80;
                    flag(C,carry); if (carry) t+=96;
                } else flag(C,(t&64)!=0);
                a=t&255; break;
            case 0x8b: a=nz((a|238)&x&r(addr)); break;
            case 0xab: a=x=nz((a|238)&r(addr)); break;
            case 0xcb: v=r(addr); flag(C,(a&x)>=v); x=nz((a&x)-v); break;
            case 0x83: case 0x87: case 0x8f: case 0x97: w(addr,a&x); break;
            case 0xa3: case 0xa7: case 0xaf: case 0xb3: case 0xb7: case 0xbf: a=x=nz(r(addr)); break;
            case 0xbb: a=x=sp=nz(r(addr)&sp); break;
            case 0x9b: sp=a&x; unstable(addr,base,sp); break;
            case 0x93: case 0x9f: unstable(addr,base,a&x); break;
            case 0x9c: unstable(addr,base,y); break;
            case 0x9e: unstable(addr,base,x); break;
            case 0x02: case 0x12: case 0x22: case 0x32: case 0x42: case 0x52:
            case 0x62: case 0x72: case 0x92: case 0xb2: case 0xd2: case 0xf2:
                // KIL stops the sequencer. Trace the entry, then hold $ffff.
                r(0xffff);r(0xfffe);r(0xfffe);
                for(int k=0;k<6;k++)r(0xffff);
                jam=true;break;
            default:
                if ((op&3)==3) {
                    v=r(addr); w(addr,v);
                    switch (op>>>5) {
                        case 0: v=asl(v); a=nz(a|v); break;  // SLO
                        case 1: v=rol(v); a=nz(a&v); break;  // RLA
                        case 2: v=lsr(v); a=nz(a^v); break;  // SRE
                        case 3: v=ror(v); adc(v); break;     // RRA
                        case 6: v=(v-1)&255; compare(a,v); break;
                        case 7: v=(v+1)&255; sbc(v); break;
                    }
                    w(addr,v);
                } else if (mode!='i') r(addr); // NOP with operand
        }
        return cost;
    }
    void state(StateIO s)throws java.io.IOException{
        a=s.i(a);x=s.i(x);y=s.i(y);sp=s.i(sp);pc=s.i(pc);p=s.i(p);cost=s.i(cost);
        nmi=s.b(nmi);jam=s.b(jam);
    }
}
