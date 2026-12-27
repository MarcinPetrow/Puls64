// SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
// SPDX-License-Identifier: GPL-3.0-or-later

package pl.puls64;

import java.io.IOException;
import java.nio.file.*;
import java.util.Arrays;

public final class DriveTest {
    private static int checks;
    private static void test(boolean ok,String name){
        if(!ok)throw new AssertionError(name);
        System.out.println("PASS "+name);checks++;
    }
    private static void reject(Runnable op,String name){
        try{op.run();}catch(IllegalArgumentException ex){test(true,name);return;}
        throw new AssertionError(name);
    }
    private static byte[] read(String file)throws Exception{return Files.readAllBytes(Paths.get(file));}
    private static void frames(Machine m,int n){
        for(int i=0;i<n;i++){m.frame();if(m.cpu.jam)throw new AssertionError("JAM at "+m.cpu.pc);}
    }
    private static void type(Machine m,String s){m.type(s+"\n");frames(m,4*s.length()+32);}
    private static void boot(Machine m){m.power();frames(m,30);}
    private static byte[] data(int length){
        byte[] prg=new byte[length];for(int i=2;i<length;i++)prg[i]=(byte)(i*11+23);
        prg[0]=1;prg[1]=8;return prg;
    }
    public static void main(String[] args)throws Exception{
        String base="app/src/main/assets/rom/";
        Roms rom=new Roms(read(base+"basic_generic.rom"),read(base+"kernal_generic.rom"),read(base+"chargen_openroms.rom"),false);
        Machine m=new Machine(rom);
        Disk blank=Disk.blank("NOWA");
        test(blank.writable && blank.freeBlocks==664 && blank.programs.isEmpty(),"fresh disk and free space");
        Disk disk=Disk.open(read("samples/puls64.d64"));
        test(disk.writable && disk.programs.size()==7 && disk.freeBlocks==568,"packaged image");
        test(Arrays.equals(disk.load("0:OR*,P").prg,read("samples/orbita.prg")),"wildcard and drive prefix");
        test(disk.load("K?LORY").name.equals("KOLORY") && disk.load("K?LO")==null,"single-character wildcard");
        test(disk.load("NIE MA")==null,"missing file");
        for(int length:new int[]{3,253,254,255,508,509,61000}){
            Disk d=blank.save("TEST",data(length));Disk copy=Disk.open(d.image());
            test(copy.writable && copy.freeBlocks==664-(length+253)/254 &&
                    Arrays.equals(copy.load("TEST").prg,data(length)),"sector round trip "+length);
        }
        Disk more=blank;for(int i=0;i<17;i++)more=more.save("N"+i,data(20));
        final Disk entries=more;
        test(entries.programs.size()==17 && entries.freeBlocks==647 && entries.load("N16")!=null,"directory expansion");
        reject(()->entries.save("N0",data(6)),"implicit overwrite rejected");
        Disk updated=entries.save("@0:N0",data(510));
        test(updated.load("N0").prg.length==510 && entries.load("N0").prg.length==20 && updated.freeBlocks==645,"explicit overwrite on private copy");
        test(updated.save("@0:N0",data(10)).freeBlocks==647,"old chain freed");
        Disk almost=blank.save("A",data(63000)).save("B",data(63000));
        byte[] before=almost.image();reject(()->almost.save("C",data(63000)),"full disk");
        test(Arrays.equals(before,almost.image()),"failed save leaves image unchanged");
        byte[] bad=disk.image();bad[357*256+4]^=1;
        Disk inconsistent=Disk.open(bad);
        test(!inconsistent.writable && inconsistent.load("ORBITA")!=null,"inconsistent BAM is read-only");
        reject(()->inconsistent.save("UNSAFE",data(20)),"write protection");
        byte[] broken=disk.image();broken[358*256]=18;broken[358*256+1]=1;
        reject(()->Disk.open(broken),"directory loop rejected");
        byte[] locked=disk.image();locked[358*256+2]=(byte)194;
        reject(()->Disk.open(locked).save("@0:START",data(12)),"locked PRG protected");
        byte[] many=Arrays.copyOf(disk.image(),196608);
        test(!Disk.open(many).writable && Disk.open(many).tracks==40,"40-track read-only image");
        m.drive.mount(disk);boot(m);
        type(m,"LOAD\"$\",8");type(m,"LIST");
        test(m.screen().contains("568 BLOCKS FREE.") && m.screen().contains("\"ORBITA\"") && m.screen().contains("\"KOLORY\""),"LOAD directory and LIST through firmware");
        boot(m);type(m,"LOAD\"$:OR*\",8");type(m,"LIST");
        test(m.screen().contains("\"ORBITA\"") && !m.screen().contains("\"KOLORY\""),"filtered listing");
        boot(m);type(m,"10 PRINT \"ZABOR\"");type(m,"SAVE\"MOJE\",8");
        test(m.drive.state.changed && m.drive.state.disk.load("MOJE")!=null,"SAVE from BASIC");
        Drive.State saved=m.drive.state;
        type(m,"VERIFY\"MOJE\",8");
        test(m.drive.message.contains("matches memory"),"VERIFY matching data");
        type(m,"NEW");type(m,"VERIFY\"MOJE\",8");
        test(m.screen().contains("VERIFY ERROR") && m.get16(45)==2051,"VERIFY reports mismatch without loading data");
        type(m,"LOAD\"MOJE\",8");type(m,"RUN");
        test(m.screen().contains("\nZABOR "),"SAVE / NEW / LOAD / RUN");
        type(m,"SAVE\"MOJE\",8");test(m.drive.state==saved && m.screen().contains("FILE OPEN ERROR"),"duplicate file from BASIC");
        type(m,"SAVE\"@0:MOJE\",8");m.drive.exported(saved);
        test(m.drive.state!=saved && m.drive.state.changed,"export never clears a newer change");
        Drive.State still=m.drive.state;
        m.drive.storage=state->{throw new IOException("fake failure");};
        type(m,"SAVE\"FAIL\",8");
        test(m.drive.state==still && m.drive.state.disk.load("FAIL")==null,"persistence failure is atomic");
        m.drive.storage=null;
        m.drive.exported(still);test(!m.drive.state.changed,"export marked clean");
        boot(m);
        test(m.drive.state.disk.load("MOJE")!=null,"reset retains disk");
        type(m,"LOAD\"BRAK\",8");
        test(m.screen().contains("FILE NOT FOUND"),"missing file from BASIC");
        m.drive.mount(null);type(m,"LOAD\"*\",8,1");
        test(m.screen().contains("DEVICE NOT PRESENT"),"empty drive");
        m.drive.mount(disk);boot(m);m.enhanced=false;
        type(m,"LOAD\"*\",8,1");type(m,"RUN");frames(m,30);
        test(m.screen().contains("O R B I T A") && m.drive.message.contains("ORBITA"),"machine-code second-stage LOAD without BASIC extensions");
        m.enhanced=true;boot(m);type(m,"LOAD\"LICZBA\",8");type(m,"RUN");
        test(m.screen().contains("TWOJ TYP?"),"numeric INPUT");
        type(m,"XYZ");test(m.screen().contains("REDO FROM START"),"invalid INPUT retries");
        type(m,"0");type(m,"21");test(m.screen().contains("ZA MALO") && m.screen().contains("ZA DUZO"),"interactive number game");
        for(int i=1;i<=20&&!m.screen().contains("BRAWO");i++)type(m,String.valueOf(i));
        test(m.screen().contains("BRAWO")&&m.screen().contains("READY."),"number game ends");
        boot(m);type(m,"10 INPUT \"IMIE\";A$");type(m,"20 PRINT \"CZESC \";A$");type(m,"RUN");type(m,"MANIEK");
        test(m.screen().contains("\nCZESC MANIEK"),"string INPUT");
        type(m,"RUN");m.press(Keys.code("STOP"));frames(m,45);
        test(m.screen().contains("BREAK IN 10") && m.screen().trim().endsWith("READY."),"STOP interrupts INPUT");
        boot(m);type(m,"10 GET A$");type(m,"20 IF A$=\"\" THEN 10");type(m,"30 PRINT \"KLAWISZ \";A$");type(m,"RUN");
        m.press(Keys.code("Q"));frames(m,40);test(m.screen().contains("KLAWISZ Q"),"nonblocking GET");
        boot(m);m.drive.mount(blank.save("PLIK",data(17)));
        m.ram[0xba]=8;m.ram[0xb7]=1;m.put16(0xbb,0x500);m.ram[0x500]=42;
        m.cpu.a=0;m.cpu.x=0;m.cpu.y=0x40;m.cpu.call(0xffd5);m.drive.call(m);
        test(m.cpu.x==15 && m.cpu.y==64 && m.ram[0x4000]==data(17)[2] && (m.cpu.p&Cpu.C)==0,"relocation and KERNAL end pointer");
        m.ram[0x4000]=0;m.cpu.a=1;m.cpu.x=0;m.cpu.y=64;m.cpu.pc=0x9000;m.cpu.call(0xffd5);m.drive.call(m);
        test(m.ram[0x90]==16 && m.ram[0x4000]==0 && (m.cpu.p&Cpu.C)==0,"machine VERIFY and READST");
        System.out.println("Passed "+checks+" disk and input checks.");
    }
}
