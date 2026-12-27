// SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
// SPDX-License-Identifier: GPL-3.0-or-later

package pl.puls64;

import java.io.IOException;
import java.util.Arrays;

/**
 * Device 8 on the same thread as the C64. Each drive bus transaction advances
 * both VIAs and the spindle. Carry the last instruction's time into the next
 * request, never resynchronise at a frame boundary.
 */
final class Unit1541 implements Cpu.Bus {
    private static final int PAL=985248;
    final Cpu cpu=new Cpu(this);
    final Via serial=new Via(),mechanism=new Via();
    final byte[] ram=new byte[2048],rom;
    private Disk disk;
    private byte[] ring;
    private int host,credit,offset,sub,ones,data,door;
    private boolean sync,executing,irq;
    long cycles,bytes,edges;
    volatile int halfTrack;
    volatile boolean motor,led;
    Unit1541(byte[] firmware,Disk image){
        validate(firmware);rom=firmware.clone();disk=image;reset();
    }
    static void validate(byte[] firmware){
        if(firmware==null||firmware.length!=16384||(firmware[16381]&255)<192||
                (firmware[16381]&firmware[16380]&255)==255)
            throw new IllegalArgumentException("Wybierz 16 KiB ROM-u stacji 1541 z prawidłowym wektorem RESET.");
    }
    void reset(){
        executing=false;
        Arrays.fill(ram,(byte)0);serial.reset();mechanism.reset();
        cycles=bytes=edges=0;host=credit=offset=sub=ones=door=0;data=255;
        motor=led=sync=irq=false;halfTrack=36;ring=null;
        mechanism.ca1(true,255);cpu.reset();
    }
    void exchange(Disk image){
        disk=image;ring=null;ones=0;sync=false;door=120000;
    }
    void host(int next){
        if(host==next)return;
        if(((host^next)&8)!=0)serial.ca1((next&8)!=0,255);
        host=next;edges++;
    }
    private boolean pullData(int out){
        return (out&2)!=0 || ((out&16)!=0)!=((host&8)!=0);
    }
    int lowInputs(){
        int out=serial.outputB();
        return ((out&8)!=0?64:0)|(pullData(out)?128:0);
    }
    private int serialPins(){
        int pins=lowInputs();
        return ((host&8)<<4)|((host&32)!=0||(pins&128)!=0?1:0)|
                ((host&16)!=0||(pins&64)!=0?4:0);
    }
    void tick(){
        credit+=1000000;
        while(credit>0){
            executing=true;int cost=cpu.step(irq);executing=false;
            credit-=cost*PAL;
        }
    }
    private void clock(){
        cycles++;irq=serial.irq()||mechanism.irq();
        serial.tick();mechanism.tick();
        if(door>0)door--;
        if(!motor)return;
        int track=halfTrack>>1;
        if(++sub<Gcr.period(track))return;
        sub=0;
        if(ring==null)ring=Gcr.track(disk,track);
        if(offset>=ring.length)offset=0;
        int b=ring[offset++]&255;
        if(disk==null||door>0){sync=false;return;}
        ones=b==255?Math.min(ones+1,3):0;
        sync=ones>=2;
        if(sync)return;
        data=b;bytes++;
        if((mechanism.control()&14)==14){
            mechanism.ca1(false,b);mechanism.ca1(true,b);
            cpu.flag(Cpu.V,true);
        }
    }
    public int read(int address){
        if(executing)clock();
        if(address>=0xc000)return rom[address&16383]&255;
        int a=address&0x1fff;
        if(a<2048)return ram[a]&255;
        if(a>=0x1c00){
            int pins=(sync?0:128)|(door>0&&door<=60000?16:0);
            return mechanism.read(a&15,data,pins);
        }
        if(a>=0x1800)return serial.read(a&15,255,serialPins());
        return address>>>8;
    }
    public void write(int address,int value){
        if(executing)clock();
        if(address>=0xc000)return;
        int a=address&0x1fff;
        if(a<2048){ram[a]=(byte)value;return;}
        if(a<0x1800)return;
        if(a<0x1c00){serial.write(a&15,value);return;}
        int last=mechanism.outputB();
        mechanism.write(a&15,value);
        int next=mechanism.outputB();
        if(next==last)return;
        if((last&~next&64)!=0)mechanism.pulsePB6();
        led=(next&8)!=0;motor=(next&4)!=0;
        if(motor && ((last^next)&3)!=0){
            int delta=(next-last)&3;
            int old=halfTrack>>1;
            halfTrack=Math.min(84,Math.max(2,halfTrack+(delta==1?1:delta==3?-1:0)));
            int track=halfTrack>>1;
            if(old!=track){
                offset=offset*Gcr.period(old)/Gcr.period(track);
                ring=null;sync=false;ones=0;
            }
        }
        if(!motor)sync=false;
    }
    void state(StateIO s)throws IOException{
        s.bytes(ram);cpu.state(s);cpu.delayedI=s.range(cpu.delayedI,-1,4);
        serial.state(s);mechanism.state(s);
        host=s.range(host,0,56);credit=s.range(credit,-8*PAL,0);
        halfTrack=s.range(halfTrack,2,84);offset=s.range(offset,0,8000);sub=s.range(sub,0,31);
        ones=s.range(ones,0,3);data=s.range(data,0,255);door=s.range(door,0,120000);
        sync=s.b(sync);irq=s.b(irq);
        cycles=s.l(cycles);bytes=s.l(bytes);edges=s.l(edges);
        motor=s.b(motor);led=s.b(led);
        if(s.reading)ring=null;
    }
}
