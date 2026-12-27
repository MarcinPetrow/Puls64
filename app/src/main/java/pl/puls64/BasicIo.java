// SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
// SPDX-License-Identifier: GPL-3.0-or-later

package pl.puls64;

import java.util.Arrays;

/**
 * File statements for the bundled BASIC. The actual work, including byte and
 * bit handshakes, runs on the 6510 through the ROM's serial entry points.
 * Each call returns to the BASIC dispatch loop before the next one is made.
 */
final class BasicIo {
    private static final int LISTEN=0xffb1, SECOND=0xff93, CIOUT=0xffa8, UNLSN=0xffae;
    private static final int TALK=0xffb4, TKSA=0xff96, ACPTR=0xffa5, UNTLK=0xffab;
    private final Machine m;
    private final int[] files=new int[256];
    private final StringBuilder data=new StringBuilder();
    private int count,stage,secondary,index,generation;
    private String payload;
    private String[] targets;
    private boolean single;
    int status;
    BasicIo(Machine machine){m=machine;clear();}
    void clear(){
        Arrays.fill(files,-1);status=count=stage=0;
        targets=null;data.setLength(0);payload=null;
    }
    boolean active(){return stage!=0;}
    private void refresh(){
        if(generation!=m.drive.mediaGeneration){clear();generation=m.drive.mediaGeneration;}
    }
    private void start(int command,String bytes){
        secondary=command;payload=bytes;targets=null;stage=1;index=status=0;
        m.ram[0x90]=0;
    }
    private int channel(int number){
        refresh();
        if(files[number]<0)throw new IllegalArgumentException("FILE NOT OPEN");
        return files[number];
    }
    void open(int number,int device,int sa,String filename){
        refresh();
        if(device!=8)throw new IllegalArgumentException("DEVICE NOT PRESENT");
        if(number==0)throw new IllegalArgumentException("ILLEGAL QUANTITY");
        if(count>=10)throw new IllegalArgumentException("TOO MANY FILES");
        if(files[number]!=-1)throw new IllegalArgumentException("FILE OPEN");
        if(filename.isEmpty() && sa!=15)throw new IllegalArgumentException("MISSING FILE NAME");
        files[number]=sa;count++;
        if(!filename.isEmpty())start(0xf0|sa,filename);
    }
    void close(int number){
        refresh();
        if(files[number]<0)return;
        start(0xe0|files[number],"");
        files[number]=-1;count--;
    }
    void print(int number,String text){start(0x60|channel(number),text);}
    void read(int number,String[] names,boolean get){
        start(0x60|channel(number),"");targets=names;single=get;data.setLength(0);
    }
    private void call(int address,int arg){
        // This build buffers CIOUT at $95, but transmits from $A4. Supply the
        // pending byte for both the next CIOUT and the final UNLSN flush.
        if((address==CIOUT || address==UNLSN) && m.ram[0x94]!=0)m.ram[0xa4]=m.ram[0x95];
        m.cpu.a=arg&255;m.cpu.call(address);
    }
    void step(Basic basic){
        boolean input=targets!=null;
        switch(stage){
            case 1:
                stage=2;call(input?TALK:LISTEN,8);return;
            case 2:
                stage=3;call(input?TKSA:SECOND,secondary);return;
            case 3:
                if(input){stage=4;call(ACPTR,0);return;}
                if(index<payload.length()){call(CIOUT,payload.charAt(index++));return;}
                stage=5;call(UNLSN,0);return;
            case 4:
                int ch=m.cpu.a&255;
                status=m.ram[0x90]&255;
                if(single || ch!=13)data.append((char)ch);
                if(status==0 && (single?data.length()<targets.length:ch!=13 && data.length()<=255)){
                    call(ACPTR,0);return;
                }
                stage=5;call(UNTLK,0);return;
            case 5:
                stage=0;
                if(input){
                    if(data.length()>255)throw new IllegalArgumentException("STRING TOO LONG");
                    basic.fields(targets,data.toString(),single);
                }
                targets=null;payload=null;
                break;
            default:throw new IllegalStateException();
        }
    }
    void state(StateIO s)throws java.io.IOException{
        s.ints(files);
        s.buffer(data);
        count=s.i(count);stage=s.i(stage);secondary=s.i(secondary);index=s.i(index);generation=s.i(generation);status=s.i(status);
        payload=s.str(payload);
        targets=s.strings(targets);
        single=s.b(single);
    }
}
