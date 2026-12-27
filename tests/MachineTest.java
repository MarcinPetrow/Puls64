// SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
// SPDX-License-Identifier: GPL-3.0-or-later

package pl.puls64;

import java.io.*;
import java.nio.file.*;
import java.util.Arrays;
import java.util.zip.*;

public final class MachineTest {
    private static int checks;
    private static void test(boolean ok,String name){
        if(!ok) throw new AssertionError(name);
        System.out.println("PASS "+name);checks++;
    }
    private static void reject(Runnable r,String name){
        try{r.run();}catch(IllegalArgumentException ex){test(true,name);return;}
        throw new AssertionError(name);
    }
    private static byte[] read(String file)throws IOException{return Files.readAllBytes(Paths.get(file));}
    private static void frames(Machine m,int count){
        for(int i=0;i<count;i++){m.frame();if(m.cpu.jam)throw new AssertionError("CPU JAM at "+m.cpu.pc);}
    }
    private static void type(Machine m,String text){m.type(text+"\n");frames(m,Math.max(45,text.length()*4+25));}
    private static void word(byte[] b,int at,int v){b[at]=(byte)v;b[at+1]=(byte)(v>>8);}
    private static int block(int t,int s){return (((t-1)*21)+s)*256;}
    public static void main(String[] args)throws Exception{
        String base="app/src/main/assets/rom/";
        Roms rom=new Roms(read(base+"basic_generic.rom"),read(base+"kernal_generic.rom"),read(base+"chargen_openroms.rom"),false);
        Machine m=new Machine(rom);
        m.write(0xa000,44);test(m.read(0xa000)==(rom.basic[0]&255),"BASIC ROM");
        m.write(1,0x33);test(m.read(0xd200)==(rom.font[512]&255),"CHARGEN overlay");
        m.write(1,0x30);test(m.read(0xa000)==44,"RAM under ROM");
        m.write(1,0x37);m.write(0xd955,0xfe);test((m.read(0xd955)&15)==14,"colour RAM");
        m.write(0xdc02,255);m.write(0xdc00,253);m.cia1.keys=Keys.code("A");
        test((m.read(0xdc01)&4)==0,"keyboard matrix");
        m.cia1.keys=0;m.write(0xdc00,255);
        m.cia1.joy1=16;m.cia1.joy2=9;
        test(m.read(0xdc01)==239 && m.read(0xdc00)==246,"independent joystick ports");
        m.cia1.write(13,129);m.cia1.write(4,4);m.cia1.write(5,0);m.cia1.write(14,25);
        // Force load, count pipeline, four decrements, then the IRQ delay.
        m.cia1.tick(8);test(m.cia1.irq && m.read(0xdc0d)==129 && !m.cia1.irq,"CIA interrupt and acknowledge");
        m.vic.write(26,1);m.vic.write(18,42);m.vic.startLine(42);
        test(m.vic.irq && (m.read(0xd019)&129)==129,"raster interrupt");
        m.write(0xd019,1);test(!m.vic.irq,"VIC IRQ acknowledge");
        m.power();m.enhanced=false;frames(m,40);
        test(m.screen().contains("READY."),"Open ROMs boot");
        type(m,"10 PRINT \"HEJ\"");type(m,"RUN");
        test(m.screen().contains("\nHEJ "),"unextended ROM program through keys");
        byte[] prg=Media.saveBasic(m);
        m.open(Media.parse("test.prg",prg).get(0),true);frames(m,90);
        test(m.screen().contains("\nHEJ ") && Arrays.equals(prg,Media.saveBasic(m)),"PRG export and re-import");
        m.enhanced=true;type(m,"PRINT 2+2");test(m.screen().contains("\n 4 "),"numeric PRINT");
        type(m,"POKE 53280,3");test(m.vic.reg[32]==3,"POKE");
        type(m,"PRINT PEEK(53280) AND 15");test(m.screen().contains("\n 3 "),"PEEK AND");
        type(m,"NEW");type(m,"10 FOR I=1 TO 5");type(m,"20 PRINT I*I");type(m,"30 NEXT I");type(m,"RUN");
        test(m.screen().contains("\n 25 "),"multiline FOR and NEXT");
        type(m,"NEW");type(m,"10 A=6:IF A>2 THEN GOSUB 30");type(m,"20 END");type(m,"30 PRINT A*7:RETURN");type(m,"RUN");
        test(m.screen().contains("\n 42 "),"IF GOSUB RETURN");
        type(m,"PRINT 5/0");test(m.screen().contains("DIVISION BY ZERO"),"runtime errors return to editor");
        byte[] colors=read("samples/kolory.prg");
        m.open(new Media.Program("colors",colors),true);frames(m,140);
        test(m.screen().contains("169 ") && m.screen().contains("READY."),"Kolory BASIC example");
        byte[] orbit=read("samples/orbita.prg");
        m.open(Media.parse("orbita.PRG",orbit).get(0),true);frames(m,85);
        test(m.screen().contains("O R B I T A")&&m.vic.reg[21]==1,"6510 SYS sprite demo");
        int x=m.vic.reg[0],y=m.vic.reg[1];m.cia1.joy2=25;frames(m,12);
        test(m.vic.reg[0]==x+12 && m.vic.reg[1]==y-12 && m.vic.reg[39]==7,"diagonal plus FIRE");
        int peak=0;for(int i=0;i<m.sid.count;i++)peak=Math.max(peak,Math.abs((int)m.sid.audio[i]));
        test(peak>300 && m.sid.count>=957 && m.sid.count<=959,"SID PCM output");
        boolean sprite=false;
        for(int py=148;py<175;py++)for(int px=155;px<190;px++)if(m.vic.frame[(py-27)*Vic.WIDTH+px]==Vic.RGB[7])sprite=true;
        test(sprite,"sprite visible in framebuffer");
        byte[] disk=new byte[174848];int dir=block(18,1);
        disk[dir+1]=(byte)255;disk[dir+2]=(byte)130;disk[dir+3]=1;disk[dir+5]=65;
        disk[1]=(byte)(prg.length+1);System.arraycopy(prg,0,disk,2,prg.length);
        test(Arrays.equals(prg,Media.parse("demo.d64",disk).get(0).prg),"D64 directory and last sector");
        disk[0]=1;disk[1]=0;reject(()->Media.parse("loop.d64",disk),"D64 sector loop rejection");
        byte[] tape=new byte[96+prg.length-2];System.arraycopy("C64".getBytes("US-ASCII"),0,tape,0,3);
        tape[34]=1;tape[64]=1;word(tape,66,2049);word(tape,68,2047+prg.length);tape[72]=96;
        System.arraycopy(prg,2,tape,96,prg.length-2);
        test(Arrays.equals(prg,Media.parse("demo.t64",tape).get(0).prg),"T64 extraction");
        byte[] p00=new byte[26+prg.length];System.arraycopy("C64File".getBytes("US-ASCII"),0,p00,0,7);System.arraycopy(prg,0,p00,26,prg.length);
        test(Arrays.equals(prg,Media.parse("demo.p00",p00).get(0).prg),"P00 extraction");
        reject(()->Media.parse("broken.prg",new byte[]{-1,-1,0,1}),"PRG overflow rejection");
        reject(()->Media.parse("short.t64",new byte[]{1,2}),"T64 invalid header");
        ByteArrayOutputStream zip=new ByteArrayOutputStream();
        try(ZipOutputStream z=new ZipOutputStream(zip)){
            for(String file:new String[]{"basic_generic","kernal_generic","chargen_openroms"}){
                z.putNextEntry(new ZipEntry(file+".rom"));z.write(read(base+file+".rom"));z.closeEntry();
            }
        }
        m=new Machine(Media.romZip(new ByteArrayInputStream(zip.toByteArray())));frames(m,30);
        test(m.rom.custom&&m.screen().contains("READY."),"offline ROM set import and boot");
        type(m,"PRINT 2+2");test(m.screen().contains("NOT IMPLEMENTED"),"user ROMs bypass BASIC extensions");
        System.out.println("Passed "+checks+" checks.");
    }
}
