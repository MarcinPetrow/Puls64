// SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
// SPDX-License-Identifier: GPL-3.0-or-later

package pl.puls64;

import java.io.*;
import java.util.Arrays;
import java.util.zip.GZIPInputStream;
import static pl.puls64.CartridgeTest.*;

public final class StateTest {
    private static int checks;
    private static void test(boolean b,String label){
        if(!b)throw new AssertionError(label);
        System.out.println("PASS "+label);checks++;
    }
    private static byte[] encode(Machine m)throws IOException{return Snapshot.encode(m,true,2);}
    private static byte[] canonical(Machine m)throws IOException{
        byte[] file=encode(m);
        byte[] full=Media.limited(new GZIPInputStream(new ByteArrayInputStream(file,12,file.length-16)),12<<20);
        Arrays.fill(full,0,8,(byte)0); // Save time is the only host timestamp.
        return full;
    }
    private static void rejects(byte[] file,String what)throws Exception{
        try{Snapshot.decode(file);throw new AssertionError(what);}
        catch(IOException expected){test(true,what);}
    }
    private static Machine restored(Machine m,String what)throws Exception{
        byte[] file=encode(m);
        Snapshot.Preview preview=Snapshot.preview(file);
        Snapshot snapshot=Snapshot.decode(file);
        Machine n=snapshot.machine;
        test(n!=m && n.drive!=m.drive && preview.frames==m.frames && preview.joystick && preview.port==2 &&
            Arrays.equals(preview.pixels,m.vic.frame) && Arrays.equals(canonical(m),canonical(n)),what+" exact state round trip");
        return n;
    }
    private static void replay(Machine m,Machine n,int count,String what)throws Exception{
        for(int i=1;i<=count;i++){
            frames(m,1);frames(n,1);
            if(m.cpu.pc!=n.cpu.pc||!Arrays.equals(m.vic.frame,n.vic.frame)||!Arrays.equals(m.sid.audio,n.sid.audio))
                throw new AssertionError(what+" diverged at frame "+i);
        }
        test(Arrays.equals(canonical(m),canonical(n)),what+" identical frames, audio and final state x"+count);
    }
    public static void main(String[] args)throws Exception{
        Machine m=init();
        Machine n=restored(m,"cold power");
        replay(m,n,65,"boot");
        m.type("PRINT 12+30\n");frames(m,8);n=restored(m,"queued keyboard");
        replay(m,n,92,"keyboard");test(n.screen().contains(" 42 "),"queued command completed");
        m.open(new Media.Program("Snake 64",read("snake64.prg")),true);frames(m,5);
        n=restored(m,"pending PRG");replay(m,n,185,"autoload");
        m.cia1.joy2=16;frames(m,7);m.cia1.joy2=0;frames(m,36);
        n=restored(m,"Snake 64 in motion");replay(m,n,78,"Snake 64");
        test(n.screen().contains("PKT 0010"),"Snake scores after restore");
        String listing="10 DIM A(3):DATA 5,7:DEF FN K(X)=X*X\n20 READ A(1):FOR I=1 TO 2:GOSUB 100:NEXT I\n"+
            "30 PRINT \"DONE\";X:END\n100 INPUT \"NUMBER\";N\n110 IF I=1 THEN READ A(2)\n"+
            "120 X=X+FN K(A(I))+N:Z=RND(1):RETURN";
        m.open(new Media.Program("variables",BasicText.compile(listing)),true);frames(m,90);m.type("2");frames(m,9);
        n=restored(m,"INPUT + GOSUB + DIM + DEF FN + DATA + FOR");
        m.type("\n3\n");n.type("\n3\n");replay(m,n,110,"INPUT / RND");
        test(n.screen().contains("DONE 79"),"interpreter continued "+(n.screen().contains("DONE 79")?"":n.screen()));
        Disk disk=Disk.open(read("puls64.d64"));m.drive.mount(disk);m.drive.serial=true;
        m.openDisk(disk.load("SNAKE64"),true);frames(m,300);
        test(m.drive.iec.sent>0 && m.drive.iec.sent<read("snake64.prg").length && m.waitingForLoad(),"IEC mid LOAD");
        n=restored(m,"IEC transfer");replay(m,n,940,"IEC bitstream");
        test(n.screen().contains("SPACJA / FIRE")&&Arrays.equals(Media.saveBasic(n),read("snake64.prg")),"IEC LOAD / RUN finished");
        m.drive.mount(Disk.blank("DANE"));m.drive.dos.open(2,"WYNIK,S,W");m.drive.dos.write(2,65);
        test(m.drive.dos.pendingFiles==1,"open SEQ file");
        n=restored(m,"DOS pending write");
        n.drive.dos.write(2,66);n.drive.dos.close(2);n.drive.dos.open(2,"WYNIK,S,R");
        test(n.drive.state.changed&&!m.drive.state.changed && n.drive.dos.read(2)==65&&(n.drive.dos.read(2)&255)==66,"independent SEQ file committed on CLOSE");
        m=init();m.insert(new Cartridge(read("pryzmat64.crt"),""));
        frames(m,15);m.cia1.joy2=16;frames(m,3);m.cia1.joy2=0;
        m.write(0xd405,0x14);m.write(0xd406,0xb6);m.write(0xd400,0xb9);m.write(0xd401,0x16);
        m.write(0xd418,0x1f);m.write(0xd404,0x21);frames(m,5);
        test(!Arrays.equals(m.sid.audio,new short[1024]),"non-silent SID");
        n=restored(m,"running Magic Desk / SID");
        test(m.ram[3]==1&&m.read(0x8700)==n.read(0x8700),"restored nonzero ROM bank");replay(m,n,125,"CRT and SID");
        byte[] file=encode(n);
        rejects(Arrays.copyOf(file,file.length-1),"truncated save");
        file[file.length/2]^=1;rejects(file,"bad checksum");
        test(n.cpu.pc>=0x8000&&n.cart!=null,"live machine unaffected");
        m=new Machine(new Roms(m.rom.basic,m.rom.kernal,m.rom.font,true));
        m.enhanced=false;m.cpu.nmi=true;m.ram[60000]=41;m.cia1.joy1=8;m.cia2.irq=true;
        n=restored(m,"custom ROM and interrupts");test(n.rom.custom&&!n.enhanced&&n.cpu.nmi&&n.cia2.irq&&n.ram[60000]==41&&n.cia1.joy1==8,"machine configuration");
        System.out.println("Passed "+checks+" full-machine state checks.");
    }
}
