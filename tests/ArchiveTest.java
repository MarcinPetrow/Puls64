// SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
// SPDX-License-Identifier: GPL-3.0-or-later

package pl.puls64;

import java.io.*;
import java.util.*;
import java.util.zip.*;
import static pl.puls64.CartridgeTest.*;

public final class ArchiveTest {
    private static int checks;
    private static void test(boolean b,String label){
        if(!b)throw new AssertionError(label);
        System.out.println("PASS "+label);checks++;
    }
    private static byte[] zip(Object... entries)throws Exception{
        ByteArrayOutputStream buf=new ByteArrayOutputStream();
        try(ZipOutputStream z=new ZipOutputStream(buf)){
            for(int i=0;i<entries.length;i+=2){
                z.putNextEntry(new ZipEntry((String)entries[i]));z.write((byte[])entries[i+1]);z.closeEntry();
            }
        }
        return buf.toByteArray();
    }
    private static void reject(byte[] data,String label)throws Exception{
        try{GameFiles.read("test.zip",data);throw new AssertionError(label);}
        catch(IOException expected){test(true,label);}
    }
    private static void collection()throws Exception{
        byte[] raw=read("pal64.prg"),game=read("impuls64.crt");
        byte[] p00=new byte[26+raw.length];
        System.arraycopy("C64File\0PAL".getBytes("US-ASCII"),0,p00,0,11);
        System.arraycopy(raw,0,p00,26,raw.length);
        byte[] tape=new byte[94+raw.length];
        tape[0]='C';tape[1]='6';tape[2]='4';tape[34]=1;tape[64]=1;tape[66]=1;tape[67]=8;
        int end=2047+raw.length;tape[68]=(byte)end;tape[69]=(byte)(end>>8);tape[72]=96;tape[80]='P';
        System.arraycopy(raw,2,tape,96,raw.length-2);
        byte[] data=zip("a/",new byte[0],"a/Test.PrG",raw,"b/Test.PrG",raw,"__MACOSX/._foo.prg",raw,
            "plik.txt",new byte[80],"dane/impuls.CRT",game,"TEST.p00",p00,"PROGRAM.t64",tape,
            "X.bas","10 PRINT 123".getBytes("UTF-8"),"demo.d64",read("puls64.d64"),"bad.crt",new byte[3]);
        GameFiles list=GameFiles.read("file",data);
        test(list.items.size()==13&&list.problems.size()==1,"mixed ZIP with a malformed member and side files");
        test(list.items.get(0).matches("a/test")&&!list.items.get(1).matches("a/test"),"same leaf names distinguished by path");
        test(list.items.get(2).matches("super games")&&list.items.get(2).cart.type==8,"model search and CRT detection");
        test(Arrays.equals(raw,list.items.get(3).program.prg)&&Arrays.equals(raw,list.items.get(4).program.prg),"P00 and T64 extracted");
        test(GameFiles.read("one.zip",zip("A.BAS",read("fala.bas"))).items.size()==1,"single BAS archive");
        Machine m=init();m.drive.mount(Disk.blank("ORIGINAL"));
        list.items.get(5).start(m);frames(m,100);
        test(m.screen().contains(" 123"),"archived BASIC executes");
        Drive.State state=m.drive.state;
        list.items.get(7).start(m);frames(m,120);
        test(m.screen().contains("O R B I T A")&&m.drive.persistent()==state && m.drive.state.disk==list.items.get(7).disk(),"D64 selected with original disk parked");
        list.items.get(2).start(m);frames(m,20);test(m.ram[2]!=0&&m.drive.state==state,"CRT opened without replacing drive");
        byte[] packed=read("gry.zip");
        test(GameFiles.read("GRY.ZIP",packed).items.size()==6,"six entries in starter archive");
        reject(Arrays.copyOf(packed,packed.length-9),"truncated central directory");
        byte[] broken=packed.clone();broken[70]^=32;reject(broken,"member CRC or compression error");
        reject(zip("../bad.prg",raw),"relative path traversal");
        reject(zip("/root.prg",raw),"absolute entry");
        reject(zip("empty.txt",raw,"nested.zip",packed),"no supported direct member");
        reject(zip("bad.prg",new byte[2]),"all program entries invalid");
        reject(zip("f.txt",new byte[GameFiles.MAX_TOTAL+1],"a.prg",raw),"expanded byte limit includes non-game files");
        Object[] entries=new Object[(GameFiles.MAX_ENTRIES+1)*2];
        for(int i=0;i<entries.length;i+=2){entries[i]="file"+i+".prg";entries[i+1]=raw;}
        reject(zip(entries),"entry count limit");
        test(m.drive.state==state&&m.cart!=null,"rejected import leaves machine untouched");
    }
    private static void arcade()throws Exception{
        GameFiles.Item imp=GameFiles.read("gry.zip",read("gry.zip")).items.get(0);
        Machine m=init();imp.start(m);frames(m,40);
        test(m.screen().contains("FIRE  /  START")&&m.vic.reg[21]==3,"Impuls title and two sprites");
        m.cia1.joy2=16;frames(m,5);m.cia1.joy2=0;frames(m,70);
        test(m.screen().contains("PKT  001")&&m.read(0xa000)==13&&m.ram[6]==1,"VIC collision advances score and board bank");
        m.cia1.joy2=4;frames(m,16);m.cia1.joy2=0;
        test(m.vic.reg[0]==108,"Impuls left movement via port 2");
        Machine twin=Snapshot.decode(Snapshot.encode(m,true,2)).machine;
        frames(m,60);frames(twin,60);
        test(twin.cart.type==8&&twin.screen().contains("PKT  002")&&m.read(0xa000)==10&&
            Arrays.equals(m.vic.frame,twin.vic.frame)&&m.cpu.pc==twin.cpu.pc,"ZIP-independent Super Games state resumes through second catch");
        frames(m,300);test(m.screen().contains("KONIEC")&&m.ram[3]==0,"third miss ends round");
        m.cia1.joy2=16;frames(m,2);test(m.ram[3]==3&&m.ram[6]==0&&m.screen().contains("PKT  000"),"new round resets bank and score");
        boolean sound=false,cross=false;
        for(int f=0;f<2100&&m.ram[11]<9;f++){
            int ship=m.vic.reg[0]+((m.vic.reg[16]&1)<<8),gem=m.vic.reg[2]+((m.vic.reg[16]&2)<<7);
            int dx=gem-ship;
            m.cia1.joy2=dx==0?0:(dx<0?4:8)|(Math.abs(dx)>=8?16:0);
            frames(m,1);
            if(m.ram[3]==0)throw new AssertionError("unreachable crystal");
            cross|=ship>255;
            for(int n=0;n<m.sid.count;n++)sound|=m.sid.audio[n]!=0;
        }
        test(cross&&sound,"Impuls crosses X=255 and plays SID");
        test(m.ram[11]==9&&m.ram[3]==3&&m.screen().contains("032"),"all nine speed levels reachable with joystick only");
    }
    public static void main(String[] args)throws Exception{
        collection();arcade();System.out.println("Passed "+checks+" archive and arcade checks.");
    }
}
