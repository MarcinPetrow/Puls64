// SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
// SPDX-License-Identifier: GPL-3.0-or-later

package pl.puls64;

import java.io.ByteArrayOutputStream;

/**
 * Standard serial IEC on CIA2 PA3..PA7. The three output pins on the C64 go
 * through inverters. A set output pulls the corresponding bus line low.
 * CLOCK/DATA are wired-AND. Timing is in approximate PAL microseconds.
 */
final class Iec {
    private static final int ATN=8, CLK=16, DATA=32;
    private static final int IDLE=0, READY=1, WAIT_START=2, EOI_ACK=3, BITS=4,
        TURN=5, WAIT_READER=6, SEND_EOI=7, EOI_END=8, LEAD=9, SETUP=10,
        HIGH=11, ACK=12, FINISHED=13, RELEASE=14;
    private static final int NONE=0, LISTEN=1, TALK=2;
    private final Dos1541 dos;
    private final ByteArrayOutputStream name=new ByteArrayOutputStream();
    private int host,phase,role,channel=-1,count,value;
    private boolean dataLow,clockLow,opening,selected;
    int delay;
    volatile long sent,received;
    volatile boolean busy;
    volatile Unit1541 unit;
    Iec(Dos1541 d){dos=d;}
    void reset(){
        busy=dataLow=clockLow=opening=selected=false;
        phase=IDLE;role=NONE;channel=-1;
        host=delay=count=value=0;sent=received=0;
        name.reset();dos.reset();
    }
    int lowInputs(){if(unit!=null)return unit.lowInputs();return (clockLow?64:0)|(dataLow?128:0);}
    private void state(int next,int timeout){phase=next;delay=timeout;}
    private void command(int b){
        if(b==0x3f || b==0x5f){
            role=NONE;channel=-1;selected=false;
        }else if((b&0xe0)==0x20 || (b&0xe0)==0x40){
            role=(b&31)!=8?NONE:(b<0x40?LISTEN:TALK);
            selected=false;channel=-1;
        }else if(role!=NONE){
            channel=b&15;
            switch(b&0xf0){
                case 0xf0:
                    // Some KERNALs also OR the TALK secondary with $90.
                    opening=role==LISTEN;name.reset();selected=true;break;
                case 0x60:selected=true;break;
                case 0xe0:if(role==LISTEN)dos.close(channel);selected=false;break;
                default:selected=false;
            }
        }
    }
    private void endListen(){
        if(role!=LISTEN || !selected || channel<0)return;
        if(opening){
            dos.open(channel,Disk.decode(name.toByteArray(),0,name.size()));
            name.reset();opening=false;
        }else if(channel==15)dos.finishCommand();
        selected=false;
    }
    private void gotByte(){
        if((host&ATN)!=0){
            command(value);
            // Do not acknowledge LISTEN/TALK directed at an absent device.
            // Otherwise a host can wait forever for a non-existent talker.
            if(role==NONE && value>=0x20 && value<=0x5e && value!=0x3f){
                dataLow=busy=false;state(IDLE,0);return;
            }
        }else if(role==LISTEN && selected){
            received++;
            if(opening){if(name.size()<255)name.write(value);}
            else dos.write(channel,value);
        }
        dataLow=true;state(READY,0);
    }
    private void listenReady(){
        dataLow=false;count=value=0;
        state(WAIT_START,(host&ATN)==0?205:0);
    }
    void outputs(int outs){
        int next=outs&(ATN|CLK|DATA);
        if(unit!=null){unit.host(next);host=next;return;}
        if(next==host)return;
        int changed=host^next;
        host=next;
        boolean clkHigh=(host&CLK)==0;
        if((changed&ATN)!=0){
            if((host&ATN)!=0){
                endListen();
                clockLow=false;dataLow=true;
                state(READY,0);return;
            }
            busy=role!=NONE && selected;
            if(role==TALK && selected){
                dataLow=false;clockLow=true;state(TURN,90);
            }else if(role==LISTEN && selected){
                dataLow=true;clockLow=false;state(READY,0);
                if(clkHigh)listenReady();
            }else {
                dataLow=false;
                // Some ROMs perform a final turn-around on UNTALK.
                clockLow=value==0x5f && (host&DATA)!=0;
                state(clockLow?RELEASE:IDLE,clockLow?110:0);
            }
            return;
        }
        switch(phase){
            case READY:if((changed&CLK)!=0 && clkHigh)listenReady();break;
            case WAIT_START:if(!clkHigh)state(BITS,0);break;
            case BITS:
                if((changed&CLK)==0)break;
                if(clkHigh){
                    if((host&DATA)==0)value|=1<<count;
                    count++;
                }else if(count==8)gotByte();
                break;
            case WAIT_READER:if((host&DATA)==0 && clkHigh)beginSend();break;
            case SEND_EOI:if((host&DATA)!=0)state(EOI_END,0);break;
            case EOI_END:if((host&DATA)==0)state(LEAD,52);break;
            case ACK:if((host&DATA)!=0)acknowledge();break;
            default:break;
        }
    }
    private void beginSend(){
        count=0;value=dos.peek(channel);
        if(value==Dos1541.EMPTY)value=Dos1541.EOI;
        if((value&Dos1541.EOI)!=0)state(SEND_EOI,0);
        else state(LEAD,90);
    }
    private void setupBit(){
        clockLow=true;dataLow=(value&(1<<count))==0;
        state(SETUP,82);
    }
    private void acknowledge(){
        dos.read(channel);sent++;
        if((value&Dos1541.EOI)!=0)state(FINISHED,0);
        else state(TURN,90);
    }
    void tick(int cycles){
        if((delay-=cycles)>0)return;
        delay=0;
        switch(phase){
            case WAIT_START:dataLow=true;state(EOI_ACK,80);break;
            case EOI_ACK:dataLow=false;state(WAIT_START,0);break;
            case TURN:
                clockLow=false;dataLow=false;state(WAIT_READER,0);
                if((host&(DATA|CLK))==0)beginSend();
                break;
            case LEAD:setupBit();break;
            case SETUP:clockLow=false;state(HIGH,74);break;
            case HIGH:
                clockLow=true;
                if(++count<8)setupBit();
                else {
                    dataLow=false;state(ACK,0);
                    if((host&DATA)!=0)acknowledge();
                }
                break;
            case RELEASE:clockLow=false;state(IDLE,0);break;
            default:break;
        }
    }
    void state(StateIO s)throws java.io.IOException{
        host=s.i(host);phase=s.i(phase);role=s.i(role);channel=s.i(channel);count=s.i(count);value=s.i(value);delay=s.i(delay);
        dataLow=s.b(dataLow);clockLow=s.b(clockLow);opening=s.b(opening);selected=s.b(selected);busy=s.b(busy);
        sent=s.l(sent);received=s.l(received);
        s.stream(name,65536);
    }
}
