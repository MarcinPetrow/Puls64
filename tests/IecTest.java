// SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
// SPDX-License-Identifier: GPL-3.0-or-later

package pl.puls64;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;

public final class IecTest {
    private static int checks;
    private static void test(boolean ok,String name){
        if(!ok)throw new AssertionError(name);
        System.out.println("PASS "+name);checks++;
    }
    private static byte[] read(String file)throws Exception{return Files.readAllBytes(Paths.get(file));}
    private static void frames(Machine m,int n){
        for(int i=0;i<n;i++){m.frame();if(m.cpu.jam)throw new AssertionError("JAM at "+m.cpu.pc);}
    }
    private static void type(Machine m,String s){m.type(s+"\n");frames(m,4*s.length()+62);}
    private static void boot(Machine m){m.power();frames(m,32);}
    private static byte[] ascii(String s){return s.getBytes(StandardCharsets.US_ASCII);}
    private static void until(Machine m,String text,int max){
        while(!m.screen().contains(text) && max-->0)frames(m,1);
        if(!m.screen().contains(text))throw new AssertionError("Expected "+text+"\n"+m.screen());
    }
    private static void blocks(Disk factory)throws Exception{
        Disk empty=Disk.blank("NOWA");
        for(int len:new int[]{0,1,253,254,255,1100,70000}){
            byte[] data=new byte[len];for(int i=0;i<len;i++)data[i]=(byte)(i+29);
            Disk disk=Disk.open(empty.store("A",data,true).image());
            test(disk.writable && disk.files.size()==1 && disk.programs.isEmpty() &&
                    disk.freeBlocks==664-Math.max(1,(len+253)/254) && Arrays.equals(disk.find("A").data,data),
                    "SEQ round trip "+len);
        }
        Disk combo=factory.store("DATA",ascii("LINE\r"),true).save("TEST",factory.load("START").prg);
        Disk newer=combo.store("@0:DATA",ascii("NEW\r"),true);
        test(newer.files.size()==9 && newer.programs.size()==8 && newer.load("DATA")==null &&
                Arrays.equals(newer.find("DATA").data,ascii("NEW\r")) &&
                Arrays.equals(combo.find("DATA").data,ascii("LINE\r")),"mixed D64 and SEQ replacement");
        test(newer.readSector(18,0)[144]=='P' && newer.readSector(18,1)[5]=='S',"direct sector bytes");
        Drive drive=new Drive();drive.mount(newer);Dos1541 dos=drive.dos;
        dos.open(2,"data,s,w");test(dos.code()==63,"SEQ duplicate");
        dos.open(2,"DATA,P,R");test(dos.code()==64,"type mismatch");
        dos.open(2,"DATA,S,A");dos.write(2,90);
        test(drive.busy() && drive.state.disk==newer,"append staged until CLOSE");
        dos.open(3,"@0:DATA,S,W");test(dos.code()==60,"second writer refused");
        dos.close(2);test(!drive.busy() && Arrays.equals(drive.state.disk.find("DATA").data,ascii("NEW\rZ")),"append commit");
        Drive.State before=drive.state;
        drive.storage=state->{throw new IOException("test");};
        dos.open(3,"@0:DATA,S,W");dos.write(3,10);dos.close(3);
        test(dos.code()==25 && before==drive.state,"failed SEQ commit preserves previous image");
        drive.storage=null;
        dos.open(2,"#");dos.open(15,"U2:2,0,18,0");
        test(dos.code()==26 && drive.state==before,"raw sector writes blocked");
        dos.open(15,"B-P:2,256");test(dos.code()==30,"invalid buffer pointer");
        dos.open(15,":");test(dos.code()==30,"malformed command handled");
        dos.open(15,"I");test(dos.code()==0 && dos.peek(2)==Dos1541.EMPTY,"initialize channels");
        dos.open(4,"FOO,S,W");dos.write(4,123);drive.mount(empty);dos.close(4);
        test(drive.state.disk==empty && !drive.state.changed,"no stale write after media change");
        drive.mount(null);dos.open(2,"DATA");test(dos.code()==74,"drive not ready");
    }
    private static void wires(Machine m,Disk disk)throws Exception{
        m.drive.mount(disk);m.power();
        m.write(0xdd02,0x3f);m.write(0xdd00,3);
        test(m.read(0xdd00)==0xc3,"IEC released");
        m.write(0xdd00,3|8|16);
        test((m.read(0xdd00)&0xc0)==0,"ATN pulls DATA low and clock is low");
        m.write(0xdd00,3|8);
        test((m.read(0xdd00)&0xc0)==0xc0,"listener ready");
        m.write(0xdd00,3|16|32);
        test((m.read(0xdd00)&0xc0)==0 && (m.read(0xdd00)&3)==3,"open-collector loopback preserves VIC bank");
        m.drive.serial=true;m.enhanced=false;boot(m);
        m.directory();frames(m,135);
        test(m.screen().contains("568 BLOCKS FREE.") && m.screen().contains("REFLEKS") &&
                m.drive.iec.sent==disk.load("$").prg.length && m.drive.iec.received==1,
                "stock Open ROMs LOAD directory via CIA2, EOI and auto LIST");
        type(m,"LOAD\"KOLORY\",8");
        test(Arrays.equals(Media.saveBasic(m),disk.load("KOLORY").prg),"serial LOAD contents");
        type(m,"NEW");type(m,"10 PRINT \"TRANSMISJA\"");
        byte[] source=Media.saveBasic(m);
        long received=m.drive.iec.received;
        type(m,"SAVE\"WYJSCIE\",8");
        test(m.drive.iec.received-received==source.length+7 && Arrays.equals(source,m.drive.state.disk.load("WYJSCIE").prg),
                "serial SAVE through stock ROM");
        Drive.State saved=m.drive.state;
        type(m,"SAVE\"WYJSCIE\",8");
        test(m.drive.state==saved && m.drive.dos.code()==63 && m.drive.message.contains("already exists"),
                "duplicate serial SAVE reports failure without overwrite");
        type(m,"VERIFY\"WYJSCIE\",8");
        test((m.ram[0x90]&16)==0 && m.screen().contains("READY."),"serial VERIFY");
        type(m,"NEW");type(m,"LOAD\"WYJSCIE\",8");type(m,"RUN");
        test(m.screen().contains("\nTRANSMISJA "),"serial SAVE, NEW, LOAD, RUN through stock ROM");
        type(m,"LOAD\"NIE MA\",8");test(m.screen().contains("FILE NOT FOUND") && m.drive.dos.code()==62,"IEC missing file");
        type(m,"LOAD\"X\",9");
        test(m.screen().contains("DEVICE NOT PRESENT") && !m.drive.iec.busy,"unaddressed IEC device returns to BASIC");
        type(m,"LOAD\"KOLORY\",8");
        test(Arrays.equals(Media.saveBasic(m),disk.load("KOLORY").prg),"device 8 works after failure on 9");
        m.drive.mount(disk);m.openDisk(disk.load("START"),true);
        until(m,"O R B I T A",1550);frames(m,20);
        test(m.drive.iec.sent==disk.load("START").prg.length+disk.load("ORBITA").prg.length &&
                m.vic.reg[21]==1 && !m.drive.iec.busy && !m.waitingForLoad(),"serial two-stage machine-code load and launch");
        m.enhanced=true;m.drive.serial=false;boot(m);
        type(m,"LOAD\"KOLORY\",8");
        test(m.drive.iec.sent==0 && Arrays.equals(Media.saveBasic(m),disk.load("KOLORY").prg),"fast path still available");
    }
    private static void basic(Machine m,Disk disk)throws Exception{
        m.drive.mount(disk);boot(m);
        type(m,"OPEN2,8,2,\"DANE,S,W\"");type(m,"PRINT#2,\"ZABOR,42\"");
        test(m.drive.state.disk==disk && m.drive.dos.pendingFiles==1,"BASIC output staged");
        type(m,"CLOSE2");
        test(Arrays.equals(m.drive.state.disk.find("DANE").data,ascii("ZABOR,42\r")) && m.drive.iec.received==17,
                "BASIC OPEN, PRINT# and CLOSE via CIA2");
        type(m,"OPEN2,8,2,\"DANE,S,R\"");type(m,"INPUT#2,A$,B");type(m,"PRINT A$;B;ST");
        test(m.screen().contains("ZABOR 42  64") && m.drive.iec.sent==9,"INPUT# text, number, EOI and ST");
        type(m,"CLOSE2");type(m,"LOAD\"$\",8");type(m,"LIST");
        test(m.screen().contains("\"DANE\"") && m.screen().contains("SEQ"),"SEQ listed by LOAD directory");
        boot(m);type(m,"OPEN15,8,15");type(m,"INPUT#15,E,M$,T,S");type(m,"PRINT E;M$");
        test(m.screen().contains("73 CBM DOS V2.6 1541"),"power-on status via command channel");
        type(m,"OPEN2,8,2,\"#\"");type(m,"PRINT#15,\"U1:2 0 18 0\"");
        type(m,"PRINT#15,\"B-P:2 144\"");type(m,"GET#2,A$,B$,C$,D$");type(m,"PRINT A$;B$;C$;D$");
        test(m.screen().contains("\nPULS "),"U1, B-P and GET# read disk label");
        type(m,"PRINT#15,\"U1:2,0,45,20\"");type(m,"INPUT#15,E,M$,T,S");type(m,"PRINT E;M$;T;S");
        test(m.screen().contains("66 ILLEGAL TRACK OR SECTOR 45  20"),"channel 15 reports invalid sector");
        type(m,"CLOSE2");type(m,"GET#2,X$");
        test(m.screen().contains("FILE NOT OPEN"),"closed logical number rejected");
        m.drive.mount(disk);m.drive.serial=true;m.openDisk(disk.load("REFLEKS"),true);
        until(m,"TERAZ!",580);frames(m,10);
        test(m.drive.iec.sent>=disk.load("REFLEKS").prg.length && (m.vic.reg[32]&15)==5,"REFLEKS launched from serial drive");
        m.press(Keys.code("SPACE"));frames(m,90);
        Disk.Entry best=m.drive.state.disk.find("REFLEKS.REK");
        test(m.screen().contains("NOWY REKORD") && best!=null && best.seq && m.drive.state.changed,"high score written as SEQ");
        m.drive.mount(Disk.open(m.drive.state.disk.image()));
        m.openDisk(m.drive.state.disk.load("REFLEKS"),true);
        until(m,"CZEKAJ",370);
        test(m.screen().contains("REKORD"),"REFLEKS reads previous score from reopened D64");
        frames(m,12);m.press(Keys.code("SPACE"));frames(m,55);
        test(m.screen().contains("FALSTART") && !m.drive.state.changed,"false start leaves best score intact");
    }
    public static void main(String[] args)throws Exception{
        String base="app/src/main/assets/rom/";
        Machine m=new Machine(new Roms(read(base+"basic_generic.rom"),read(base+"kernal_generic.rom"),read(base+"chargen_openroms.rom"),false));
        Disk disk=Disk.open(read("samples/puls64.d64"));
        blocks(disk);wires(m,disk);basic(m,disk);
        System.out.println("Passed "+checks+" IEC and file checks.");
    }
}
