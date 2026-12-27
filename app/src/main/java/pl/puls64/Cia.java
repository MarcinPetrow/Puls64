// SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
// SPDX-License-Identifier: GPL-3.0-or-later

package pl.puls64;

import java.util.Arrays;

/** 6526 registers. CIA2 port A can be attached to a serial device. Timer B can count Timer A underflows. */
final class Cia {
    final int[] reg=new int[16], alarm=new int[4], latched=new int[4];
    int timerA,timerB,latchA,latchB,mask,pending,todTicks;
    boolean irq,latchedTime,stopped;
    private int pipeA,pipeB,loadA,loadB,toggles,pulses,shiftTicks;
    private boolean buffered;
    long keys;
    int joy1,joy2;
    Iec iec;
    final boolean keyboard;
    Cia(boolean keyboard) { this.keyboard=keyboard; reset(); }
    void reset() {
        Arrays.fill(reg,0); Arrays.fill(alarm,0);
        reg[11]=1;
        pipeA=pipeB=loadA=loadB=toggles=pulses=shiftTicks=0;buffered=false;
        keys=0; joy1=joy2=mask=pending=todTicks=0;
        timerA=timerB=latchA=latchB=65535;
        irq=latchedTime=stopped=false;
    }
    int pins(int port) {
        int pa=(reg[0]|~reg[2])&255;
        int pb=(reg[1]|~reg[3])&255;
        // PBON overrides the DDR and output latch. Each timer has a hidden
        // toggle flip-flop even when its output is currently disconnected.
        if((reg[14]&2)!=0)pb=(pb&~64)|(((reg[14]&4)!=0?toggles:pulses)&64);
        if((reg[15]&2)!=0)pb=(pb&~128)|(((reg[15]&4)!=0?toggles:pulses)&128);
        if(!keyboard) {
            // IEC clock/data outputs pass through inverters on the C64 board.
            if ((reg[2]&reg[0]&16)!=0) pa&=~64;
            if ((reg[2]&reg[0]&32)!=0) pa&=~128;
            if(iec!=null)pa&=~iec.lowInputs();
            return port==0?pa:pb;
        }
        pa&=~joy2; pb&=~joy1;
        if(keys!=0) {
            // Propagate low connections in both directions. This also covers
            // reverse scans, multiple simultaneous keys and ghosting.
            int prev;
            do {
                prev=(pa<<8)|pb;
                for(long left=keys;left!=0;left&=left-1) {
                    int bit=Long.numberOfTrailingZeros(left);
                    int col=1<<(bit>>3), row=1<<(bit&7);
                    if((pa&col)==0) pb&=~row;
                    if((pb&row)==0) pa&=~col;
                }
            } while(prev!=((pa<<8)|pb));
        }
        return port==0?pa:pb;
    }
    int read(int i) {
        switch(i) {
            case 0: case 1:return pins(i);
            case 4:return timerA&255; case 5:return timerA>>8;
            case 6:return timerB&255; case 7:return timerB>>8;
            case 8: case 9: case 10: case 11:
                if(i==11 && !latchedTime){
                    System.arraycopy(reg,8,latched,0,4); latchedTime=true;
                }
                int t=latchedTime?latched[i-8]:reg[i];
                if(i==8) latchedTime=false;
                return t;
            case 13:
                int bits=pending|(irq?128:0); pending=0; irq=false; return bits;
            default:return reg[i];
        }
    }
    void write(int i,int val){
        switch(i) {
            case 4:latchA=(latchA&65280)|val; return;
            case 5:latchA=(latchA&255)|(val<<8); if((reg[14]&1)==0) timerA=latchA; return;
            case 6:latchB=(latchB&65280)|val; return;
            case 7:latchB=(latchB&255)|(val<<8); if((reg[15]&1)==0) timerB=latchB; return;
            case 8: case 9: case 10: case 11:
                val&=i==8?15:i==11?159:127;
                if((reg[15]&128)!=0) { alarm[i-8]=val; return; }
                if(i==11) stopped=true;
                if(i==8) { stopped=false; todTicks=0; }
                break;
            case 12:
                if((reg[14]&64)!=0){
                    if(shiftTicks==0)shiftTicks=16;else buffered=true;
                }
                break;
            case 13:
                if ((val&128)!=0) mask|=(val&31); else mask&=~val;
                if((pending&mask)!=0) irq=true;
                return;
            case 14: case 15:
                if((val&1)!=0&&(reg[i]&1)==0)toggles|=i==14?64:128;
                if(i==14&&(val&64)==0){shiftTicks=0;buffered=false;}
                if ((val&16)!=0) {
                    if(i==14)loadA=2;else loadB=2;
                }
                val&=~16; break;
        }
        reg[i]=val;
        if(iec!=null && (i==0||i==2))iec.outputs(reg[2]&reg[0]);
    }
    void tick(int cycles) {
        while(cycles-->0){
            if((pending&mask)!=0)irq=true;
            pulses=0;
            int a=reg[14],b=reg[15];
            // Two count stages. Reload consumes the next count. In
            // cascaded mode B can stay at zero until another A pulse arrives.
            int pa=pipeA;
            pipeA=((pa&1)<<1)|((a&33)==1?1:0);
            if((pa&2)!=0 && timerA>0)timerA--;
            boolean underA=timerA==0&&(pa&1)!=0;
            if(underA){
                pending|=1;pulses|=64;toggles^=64;
                if((a&8)!=0){reg[14]&=~1;pipeA=0;}
                if(shiftTicks>0&&--shiftTicks==0){
                    pending|=8;
                    if(buffered){shiftTicks=16;buffered=false;}
                }
            }
            if(loadA>0&&--loadA==0||underA){timerA=latchA;pipeA&=1;}
            int pb=pipeB,source=b&96;
            // External CNT is pulled high without a user-port peripheral.
            boolean countB=(b&1)!=0 && (source==0||source>=64&&underA);
            pipeB=((pb&1)<<1)|(countB?1:0);
            if((pb&2)!=0&&timerB>0)timerB--;
            boolean underB=timerB==0&&(pb&1)!=0;
            if(underB){
                pending|=2;pulses|=128;toggles^=128;
                if((b&8)!=0){reg[15]&=~1;pipeB=0;}
            }
            if(loadB>0&&--loadB==0||underB){timerB=latchB;pipeB&=1;}
        }
    }
    void timing(StateIO s)throws java.io.IOException{
        pipeA=s.range(pipeA,0,3);pipeB=s.range(pipeB,0,3);loadA=s.range(loadA,0,2);loadB=s.range(loadB,0,2);
        toggles=s.i(toggles);pulses=s.i(pulses);shiftTicks=s.range(shiftTicks,0,16);buffered=s.b(buffered);
    }
    void resumeLegacy(){
        pipeA=(reg[14]&33)==1?3:0;pipeB=(reg[15]&97)==1?3:0;
        toggles=((reg[14]&1)<<6)|((reg[15]&1)<<7);
    }
    private int incBCD(int value) {return value+((value&15)>=9?7:1);}
    void mainsPulse() {
        if(stopped || ++todTicks<((reg[14]&128)!=0?5:6)) return;
        todTicks=0;
        if(++reg[8]>=10) {
            reg[8]=0;
            if((reg[9]=incBCD(reg[9]))>=0x60) {
                reg[9]=0;
                if((reg[10]=incBCD(reg[10]))>=0x60) {
                    reg[10]=0;
                    int h=reg[11]&31,pm=reg[11]&128;
                    if(h==0x11) pm^=128;
                    reg[11]=pm|(h==0x12?1:incBCD(h));
                }
            }
        }
        for(int i=0;i<4;i++) if(reg[8+i]!=alarm[i]) return;
        pending|=4;
    }
    void state(StateIO s)throws java.io.IOException{
        s.ints(reg);s.ints(alarm);s.ints(latched);
        timerA=s.i(timerA);timerB=s.i(timerB);latchA=s.i(latchA);latchB=s.i(latchB);mask=s.i(mask);pending=s.i(pending);todTicks=s.i(todTicks);
        irq=s.b(irq);latchedTime=s.b(latchedTime);stopped=s.b(stopped);
        keys=s.l(keys);
        joy1=s.i(joy1);joy2=s.i(joy2);
    }
}
