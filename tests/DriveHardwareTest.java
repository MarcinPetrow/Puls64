// SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
// SPDX-License-Identifier: GPL-3.0-or-later

package pl.puls64;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.GZIPInputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import static pl.puls64.CartridgeTest.*;

/** The optional integration part runs a local 16 KiB drive ROM. */
public final class DriveHardwareTest {
    private static int checks;
    private static void test(boolean outcome,String label){
        if(!outcome)throw new AssertionError(label);
        System.out.println("PASS "+label);checks++;
    }
    private static byte[] canonical(Machine m)throws IOException{
        byte[] file=Snapshot.encode(m,true,2);
        byte[] data=Media.limited(new GZIPInputStream(new ByteArrayInputStream(file,12,file.length-16)),12<<20);
        Arrays.fill(data,0,8,(byte)0);return data;
    }
    private static Machine restored(Machine m)throws IOException{
        return Snapshot.decode(Snapshot.encode(m,true,2)).machine;
    }
    private static void via(){
        Via v=new Via();v.reset();
        v.write(2,15);v.write(0,0x55);v.write(3,240);v.write(1,0x44);
        test(v.read(0,0,0xa1)==0xa5&&v.read(1,0x33,0)==0x43,"VIA DDR and input pins");
        v.write(12,1);v.write(14,130);v.ca1(true,0x55);
        test(v.irq()&&(v.read(13,0,0)&130)==130,"VIA CA1 raises interrupt");
        v.read(15,0,0);test(v.irq(),"VIA port A no handshake keeps edge");
        v.read(1,0,0);test(!v.irq(),"VIA port A acknowledges edge");
        v.write(14,0xc0);v.write(11,0xc0);v.write(4,2);v.write(5,0);
        v.tick();v.tick();test(!v.irq(),"T1 not early");
        v.tick();test(v.irq()&&(v.outputB()&128)!=0,"T1 timeout PB7 high");
        v.read(4,0,0);for(int i=0;i<4;i++)v.tick();
        test(v.irq()&&(v.outputB()&128)==0,"T1 free run and PB7 toggle");
        v.reset();v.write(14,160);v.write(8,1);v.write(9,0);v.tick();v.tick();
        test(v.irq()&&(v.read(13,0,0)&0xa0)==0xa0,"T2 timed interrupt");
        v.write(14,32);test(!v.irq()&&v.read(13,0,0)==32,"VIA clear mask leaves IFR");
        v.write(13,32);test(v.read(13,0,0)==0,"VIA acknowledge by writing IFR");
        v.write(11,32);v.write(8,1);v.write(9,0);v.tick();v.tick();v.pulsePB6();
        test(v.read(13,0,0)==0,"T2 pulse mode ignores system clocks");
        v.pulsePB6();test(v.read(13,0,0)==32,"T2 counts PB6");
    }
    private static void chip()throws Exception{
        byte[] fw=new byte[16384];
        for(byte[] invalid:new byte[][]{new byte[8192],fw,new byte[16385]}){
            try{Unit1541.validate(invalid);throw new AssertionError("invalid firmware");}
            catch(IllegalArgumentException ex){test(true,"reject invalid ROM "+invalid.length);}
        }
        // Our test ROM writes JMP $0200 into RAM, then runs the RAM code.
        fw[0x3ffd]=(byte)192;
        int n=0;for(int b:new int[]{0xa9,0x4c,0x8d,0,2,0xa9,0,0x8d,1,2,0xa9,2,0x8d,2,2,0x4c,0,2})fw[n++]=(byte)b;
        Machine m=init();m.drive.mount(Disk.open(read("puls64.d64")));m.drive.hardware(fw);
        Unit1541 u=m.drive.iec.unit;
        frames(m,3);test(u.cpu.pc==0x200&&!u.cpu.jam,"drive boot vector and CPU in RAM");
        test(Math.abs(u.cycles-3L*Machine.PAL_CYCLES*1000000/985248)<15,"PAL/1541 clock ratio including stalls");
        u.write(0xc000,0);test(u.read(0xc000)==169,"drive ROM immutable");
        u.write(0x1802,26);u.write(0x180c,1);u.write(0x180e,130);
        m.write(0xdd02,63);m.write(0xdd00,11);
        test(u.serial.irq()&&(m.read(0xdd00)&128)==0,"ATN edge acknowledged on DATA");
        u.write(0x1800,16);test((m.read(0xdd00)&128)!=0,"ATNA releases DATA");
        m.write(0xdd00,3);u.write(0x1800,8);test((m.read(0xdd00)&64)==0,"VIA pulls CLK low");
        u.write(0x1c02,0x6f);u.write(0x1c00,4);u.write(0x1c00,5);u.write(0x1c00,6);
        test(u.halfTrack==38&&u.motor,"spindle and head advance");
        u.write(0x1c00,5);u.write(0x1c00,4);
        test(u.halfTrack==36&&(u.read(0x1c00)&16)==0,"head reverse and write protect");
        u.write(0x1c0c,0xee);frames(m,1);
        test(u.bytes>500&&(u.cpu.p&Cpu.V)!=0,"SO byte ready from drive mechanism");
        Machine twin=restored(m);frames(m,18);frames(twin,18);
        test(Arrays.equals(canonical(m),canonical(twin)),"second CPU, VIA, head and bus roundtrip");
        Disk disk=m.drive.state.disk;
        int len=0;
        for(int t=1;t<=35;t++){
            byte[] track=Gcr.track(disk,t);
            if((track[0]&255)!=255||Math.abs(track.length*Gcr.period(t)-200000)>32)throw new AssertionError("track "+t);
            len+=track.length;
        }
        test(len>240000,"35 GCR tracks, zones and sync");
        byte[] bytes=disk.image(),table=Arrays.copyOf(bytes,bytes.length+683);table[bytes.length]=3;
        test(Gcr.track(Disk.open(table),1)[0]==0x55,"error table can remove sync");
    }
    private static void importer()throws Exception{
        Machine m=init();
        Disk wrong=Disk.blank("PRIVATE").save("ORBITA",read("liczba.prg"));
        m.drive.mount(wrong);
        m.drive.storage=next->{throw new IOException("unexpected persistent write");};
        GameFiles.Item start=GameFiles.read("puls64.d64",read("puls64.d64")).items.get(0);
        test(m.drive.state.disk==wrong&&m.drive.pack==null,"listing never mounts before confirmation");
        start.start(m);frames(m,190);
        test(m.screen().contains("O R B I T A")&&m.drive.persistent().disk==wrong,"D64 auto-mount ignores conflicting file");
        m.drive.commit(new Drive.State(m.drive.state.disk.save("HELLO",read("fala.prg")),true));
        Machine resumed=restored(m);
        test(resumed.drive.pack.dirty()&&resumed.drive.state.disk.load("HELLO")!=null,"working copy changes saved in slot");
        resumed.drive.leave();
        test(Arrays.equals(resumed.drive.state.disk.image(),wrong.image()),"parked private media intact");
        ByteArrayOutputStream buf=new ByteArrayOutputStream();
        try(ZipOutputStream zip=new ZipOutputStream(buf)){
            zip.putNextEntry(new ZipEntry("t/a.d64"));zip.write(read("puls64.d64"));zip.closeEntry();
            zip.putNextEntry(new ZipEntry("t/b.d64"));zip.write(Disk.blank("DATA 2").image());zip.closeEntry();
        }
        GameFiles.Item inZip=GameFiles.read("demo.zip",buf.toByteArray()).items.get(0);
        inZip.start(m);frames(m,190);
        test(m.screen().contains("O R B I T A")&&inZip.sides()==2,"ZIP auto-mount includes data-only disk");
        int pc=m.cpu.pc;m.drive.select(1);
        test(m.cpu.pc==pc&&m.drive.state.disk.title.equals("DATA 2"),"hot swap preserves 6510");
        m.drive.select(0);
        test(m.drive.state.disk.load("ORBITA")!=null,"switch back to first image");
        m.drive.leave();test(m.drive.state.disk==wrong,"manual return to own disk");
        Machine old=Snapshot.decode(Files.readAllBytes(Paths.get("tests/fixtures/start-v7.p64"))).machine;
        frames(old,1300);
        test(old.screen().contains("O R B I T A")&&old.drive.pack==null,"0.7.0 P64S v3 in-flight IEC transfer");
    }
    private static void mission(byte[] rom)throws Exception{
        Machine m=init();
        if(rom!=null)m.drive.hardware(rom);
        GameFiles.read("sygnal64.zip",read("sygnal64.zip")).items.get(0).start(m);
        boolean switched=false,miss=false;
        int wait=0;
        for(int frame=0;frame<4200;frame++){
            m.frame();
            if(m.cpu.jam||m.drive.iec.unit!=null&&m.drive.iec.unit.cpu.jam)throw new AssertionError("CPU stopped");
            int x=m.ram[0xc100],t=m.ram[0xc101],h=m.ram[0xc102];
            if(t<1||t>36||x<1||x>36)continue;
            if(h==3){
                if(m.screen().contains("MISJA WYKONANA"))break;
                if(!switched&&!miss&&rom==null&&wait==0){
                    m.cia1.joy2=0;frames(m,3);m.cia1.joy2=16;frames(m,3);m.cia1.joy2=0;frames(m,4);
                    test(m.screen().contains("BRAK DYSKU"),"wrong side allows retry");miss=true;
                }
                if(!switched){
                    test(m.drive.pack.index==0,"mission reaches disk prompt");
                    m.drive.select(1);m=restored(m);switched=true;
                    test(m.drive.pack.index==1&&m.ram[0xc102]==3,"side 2 and progress restored");
                }
                wait++;m.cia1.joy2=wait>=16&&wait<=19?16:0;
            }else m.cia1.joy2=x>t?4:x<t?8:m.ram[0xc104]==0?16:0;
        }
        test(switched&&m.screen().contains("MISJA WYKONANA")&&m.screen().contains("SEKTOR 02"),"all six goals across two disks "+(rom==null?"fast":"1541 ROM"));
    }
    private static void real(byte[] rom)throws Exception{
        Machine m=init();Disk disk=Disk.open(read("puls64.d64"));
        m.drive.mount(disk);m.drive.hardware(rom);frames(m,100);
        m.directory();frames(m,300);
        test(m.screen().contains("568 BLOCKS FREE.")&&m.screen().contains("ORBITA"),"ROM directory via both 6522s");
        m.type("LOAD\"NIE MA\",8\n");frames(m,420);
        test(m.screen().contains("FILE NOT FOUND"),"ROM missing file");
        m.openDisk(disk.load("KOLORY"),false);frames(m,490);
        test(Arrays.equals(Media.saveBasic(m),disk.load("KOLORY").prg),"ROM reads exact PRG bytes");
        m.openDisk(disk.load("START"),true);frames(m,815);
        test(m.loading()&&m.drive.iec.unit.motor,"capture inside second transfer");
        Machine turbo=restored(m);
        int batches=0,steps=0;
        while(steps<1400&&(turbo.loading()||!turbo.screen().contains("O R B I T A"))){
            int count=turbo.batch(true);frames(m,count);steps+=count;batches++;
        }
        test(steps<1400&&steps>batches*2&&m.screen().contains("O R B I T A"),"ROM two-stage load with accelerated replay");
        test(Arrays.equals(canonical(m),canonical(turbo)),"exact after mid-stream restore, normal vs turbo");
        test(m.drive.iec.sent==0&&m.drive.iec.unit.edges>15000,"hardware bus only, no IEC file shortcut");
        m.power();frames(m,100);
        new Media.Program("test",Files.readAllBytes(Paths.get("tests/fixtures/link1541.prg"))).install(m,true);
        for(int n=0;n<450&&m.ram[0x2ff]!=0x71;n++)m.frame();
        test(m.ram[0x2ff]==0x71&&m.drive.iec.unit.ram[0x6ff]==1,"M-W + M-E drive program completed sector job");
        test(Arrays.equals(Arrays.copyOfRange(m.ram,0x4000,0x4100),disk.readSector(18,0)),"custom CLK/DATA protocol delivers 256 exact bytes");
        mission(rom);
    }
    public static void main(String[] args)throws Exception{
        via();chip();importer();mission(null);
        int base=checks;System.out.println("Passed "+checks+" drive, media and timing checks.");
        if(args.length>0){
            real(Files.readAllBytes(Paths.get(args[0])));
            System.out.println("Passed "+(checks-base)+" optional drive firmware checks.");
        }
    }
}
