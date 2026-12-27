// SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
// SPDX-License-Identifier: GPL-3.0-or-later

package pl.puls64;

import java.io.IOException;
import java.util.Arrays;

/** MOS 6522. The 1541 uses parallel ports, timers and control-pin edges. */
final class Via {
    static final int CA1=2,CB1=16,T2=32,T1=64;
    private final int[] reg=new int[16];
    private int count1,count2,latch1,low2,flags,mask,pb7,latchedA,latchedB;
    private boolean armed1,armed2,reload,ca,cb;
    void reset(){
        Arrays.fill(reg,0);
        count1=count2=latch1=65535;low2=latchedA=latchedB=255;
        flags=mask=0;pb7=128;
        armed1=armed2=reload=ca=cb=false;
    }
    boolean irq(){return (flags&mask)!=0;}
    int outputB(){
        int v=reg[0]&reg[2];
        return (reg[11]&128)!=0?(v&127)|pb7:v;
    }
    int control(){return reg[12];}
    void ca1(boolean high,int data){
        if(high!=ca && high==((reg[12]&1)!=0)){
            flags|=CA1;latchedA=data;
        }
        ca=high;
    }
    void cb1(boolean high,int data){
        if(high!=cb && high==((reg[12]&16)!=0)){
            flags|=CB1;latchedB=data;
        }
        cb=high;
    }
    private void clearPort(int i){
        if(i==1)flags&=~(CA1|((reg[12]&2)==0?1:0));
        if(i==0)flags&=~(CB1|((reg[12]&32)==0?8:0));
    }
    int read(int i,int a,int b){
        switch(i){
            case 0:
                if((reg[11]&2)!=0 && (flags&CB1)!=0)b=latchedB;
                clearPort(i);
                return outputB()|(b&~(reg[2]|(reg[11]&128)));
            case 1:case 15:
                if((reg[11]&1)!=0 && (flags&CA1)!=0)a=latchedA;
                clearPort(i);return (reg[1]&reg[3])|(a&~reg[3]);
            case 4:flags&=~T1;return count1&255;
            case 5:return count1>>>8;
            case 6:return latch1&255;
            case 7:return latch1>>>8;
            case 8:flags&=~T2;return count2&255;
            case 9:return count2>>>8;
            case 10:flags&=~4;return reg[i];
            case 13:return flags|(irq()?128:0);
            case 14:return mask|128;
            default:return reg[i];
        }
    }
    void write(int i,int value){
        switch(i){
            case 0:case 1:clearPort(i);break;
            case 15:reg[1]=value;return;
            case 4:case 6:latch1=(latch1&0xff00)|value;return;
            case 5:case 7:
                latch1=(latch1&255)|(value<<8);flags&=~T1;
                if(i==5){count1=latch1;armed1=true;reload=false;pb7=0;}
                return;
            case 8:low2=value;return;
            case 9:count2=(value<<8)|low2;armed2=true;flags&=~T2;return;
            case 10:flags&=~4;break;
            case 13:flags&=~value;return;
            case 14:mask=(value&128)!=0?mask|(value&127):mask&~value;return;
        }
        reg[i]=value;
    }
    void pulsePB6(){if((reg[11]&32)!=0)timer2();}
    private void timer2(){
        if(--count2<0){count2=65535;if(armed2){flags|=T2;armed2=false;}}
    }
    void tick(){
        if(reload){count1=latch1;reload=false;}
        else if(--count1<0){
            count1=65535;reload=true;
            if(armed1){
                flags|=T1;pb7^=128;
                if((reg[11]&64)==0)armed1=false;
            }
        }
        if((reg[11]&32)==0)timer2();
    }
    void state(StateIO s)throws IOException{
        for(int i=0;i<16;i++)reg[i]=s.range(reg[i],0,255);
        count1=s.range(count1,0,65535);count2=s.range(count2,0,65535);
        latch1=s.range(latch1,0,65535);low2=s.range(low2,0,255);
        flags=s.range(flags,0,127);mask=s.range(mask,0,127);pb7=s.range(pb7,0,128);
        latchedA=s.range(latchedA,0,255);latchedB=s.range(latchedB,0,255);
        armed1=s.b(armed1);armed2=s.b(armed2);reload=s.b(reload);ca=s.b(ca);cb=s.b(cb);
    }
}
