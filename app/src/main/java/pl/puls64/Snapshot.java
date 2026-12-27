// SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
// SPDX-License-Identifier: GPL-3.0-or-later

package pl.puls64;

import java.io.*;
import java.util.zip.*;

/**
 * Private save slot, written only between PAL frames. The first compressed
 * record doubles as the gallery thumbnail. One CRC covers the entire file,
 * including its format version. Never mutate the live machine when decoding.
 */
final class Snapshot {
    private static final int MAGIC=0x50363453,VERSION=4,END=0x454e4421;
    private static final int MAX_RAW=12*1024*1024;
    static final int MAX_FILE=MAX_RAW+32768;
    static final class Preview {
        String title;
        long time,frames;
        int[] pixels;
        boolean joystick;
        int port;
        void state(StateIO s)throws IOException{
            time=s.l(time);frames=s.l(frames);title=s.str(title);joystick=s.b(joystick);port=s.range(port,1,2);
            StateIO.require(title!=null&&title.length()<=1024&&frames>=0);
            if(s.reading)pixels=new int[Vic.WIDTH*Vic.HEIGHT];
            // VIC-II outputs just 16 colours. Store two pixels per byte, losslessly.
            byte[] data=new byte[pixels.length/2];
            if(!s.reading){
                int[] palette=new int[256];
                // Some colours share a blue component, so use the full colour for equality.
                int last=-1,idx=0;
                for(int n=0;n<pixels.length;n++){
                    int color=pixels[n];
                    if(color!=last){
                        idx=palette[color&255];
                        if(Vic.RGB[idx]!=color){
                            for(idx=0;idx<16 && Vic.RGB[idx]!=color;idx++);
                            StateIO.require(idx<16);palette[color&255]=idx;
                        }
                        last=color;
                    }
                    data[n>>1]|=(byte)(idx<<((n&1)*4));
                }
            }
            s.bytes(data);
            if(s.reading)for(int n=0;n<pixels.length;n++)pixels[n]=Vic.RGB[(data[n>>1]>>>((n&1)*4))&15];
        }
    }
    final Machine machine;
    final Preview info;
    private Snapshot(Machine m,Preview preview){machine=m;info=preview;}
    static byte[] encode(Machine m,boolean joystick,int port)throws IOException{
        Preview info=new Preview();
        info.time=System.currentTimeMillis();info.frames=m.frames;info.joystick=joystick;info.port=port;
        info.title=m.cart!=null?m.cart.name:m.programName!=null?m.programName:m.rom.custom?"C64  /  ROM użytkownika":"C64  /  BASIC";
        if(info.title.length()>256)info.title=info.title.substring(0,256);
        info.pixels=m.vic.frame;
        ByteArrayOutputStream body=new ByteArrayOutputStream();
        DataOutputStream raw=new DataOutputStream(body);
        StateIO s=new StateIO(raw);
        info.state(s);
        // Keep the ROMs local, so a change of firmware cannot invalidate a slot.
        s.b(m.rom.custom);s.bytes(m.rom.basic);s.bytes(m.rom.kernal);s.bytes(m.rom.font);
        m.state(s);m.timing(s);m.vic.sequencer(s);m.peripheralState(s);s.i(END);
        if(body.size()>MAX_RAW)throw new IOException("Stan przekracza limit 12 MB.");
        ByteArrayOutputStream buf=new ByteArrayOutputStream();
        DataOutputStream header=new DataOutputStream(buf);
        header.writeInt(MAGIC);header.writeInt(VERSION);header.writeInt(body.size());
        try(GZIPOutputStream zip=new GZIPOutputStream(buf)){body.writeTo(zip);}
        CRC32 crc=new CRC32();crc.update(buf.toByteArray());header.writeInt((int)crc.getValue());
        return buf.toByteArray();
    }
    static Preview preview(byte[] file)throws IOException{return read(file,false).info;}
    static Snapshot decode(byte[] file)throws IOException{return read(file,true);}
    private static Snapshot read(byte[] file,boolean full)throws IOException{
        try{
            StateIO.require(file.length>30 && file.length<=MAX_FILE);
            CRC32 crc=new CRC32();crc.update(file,0,file.length-4);
            int stored=new DataInputStream(new ByteArrayInputStream(file,file.length-4,4)).readInt();
            if(stored!=(int)crc.getValue())throw new IOException("Uszkodzony zapis stanu. Suma kontrolna jest niezgodna.");
            DataInputStream header=new DataInputStream(new ByteArrayInputStream(file,0,file.length-4));
            int magic=header.readInt(),version=header.readInt();
            if(magic!=MAGIC||version<1||version>VERSION)throw new IOException("Nieobsługiwana wersja zapisu.");
            int size=header.readInt();StateIO.require(size>0&&size<=MAX_RAW);
            try(GZIPInputStream zip=new GZIPInputStream(header)){
                byte[] raw=full?Media.limited(zip,size):null;
                if(full)StateIO.require(raw.length==size);
                DataInputStream in=new DataInputStream(full?new ByteArrayInputStream(raw):zip);
                StateIO s=new StateIO(in);
                Preview info=new Preview();info.state(s);
                if(!full)return new Snapshot(null,info);
                boolean custom=s.b(false);
                byte[] basic=new byte[8192],kernal=new byte[8192],font=new byte[4096];
                s.bytes(basic);s.bytes(kernal);s.bytes(font);
                Machine m=new Machine(new Roms(basic,kernal,font,custom));
                m.frames=info.frames;
                System.arraycopy(info.pixels,0,m.vic.frame,0,info.pixels.length);
                m.state(s);
                if(version==1)m.oldTiming();
                else{
                    m.timing(s);
                    if(version==2)m.vic.migrateV2();else m.vic.sequencer(s);
                }
                if(version>=4)m.peripheralState(s);
                StateIO.require(s.i(0)==END && in.read()==-1);
                return new Snapshot(m,info);
            }
        }catch(EOFException|IllegalArgumentException ex){
            throw new IOException("Zapis jest niepełny lub uszkodzony.",ex);
        }
    }
}
