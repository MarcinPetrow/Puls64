// SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
// SPDX-License-Identifier: GPL-3.0-or-later

package pl.puls64;

import java.nio.file.*;
import java.util.Arrays;
import static pl.puls64.CartridgeTest.*;

/** Regression tests for independent cartridge banks and VIC interactions. */
public final class GamesTest {
    private static int checks;
    private static void test(boolean b,String label){
        if(!b)throw new AssertionError(label);
        System.out.println("PASS "+label);checks++;
    }
    private static int[] page(int n,int value){return new int[]{n,0x8000,8192,value};}
    private static int[] pair(int n,int value){return new int[]{n,0x8000,16384,value};}
    private static Cartridge cart(byte[] raw){return new Cartridge(raw,"test");}
    private static void reject(byte[] data,String error){
        try{cart(data);throw new AssertionError(error);}catch(IllegalArgumentException ex){test(true,error);}
    }
    private static Machine restored(Machine m)throws Exception{return Snapshot.decode(Snapshot.encode(m,true,2)).machine;}
    private static void banking()throws Exception{
        Machine m=init();
        m.insert(cart(make(7,1,page(0,16),page(8,17),page(1,24),page(57,31))));
        m.write(0xde00,8);test(m.read(0x8000)==17,"Fun Play wired bank 1");
        m.write(0xde00,1);test(m.read(0x8000)==24,"Fun Play wired bank 8");
        m.write(0xde00,57);test(restored(m).read(0x9000)==31,"Fun Play wired bank 15 and restore");
        m.write(0xde00,0x86);test(m.read(0x8000)==0,"Fun Play disable");
        m.insert(cart(make(7,1,page(0,33),page(1,34))));m.write(0xde00,8);
        test(m.read(0x8000)==34,"Fun Play linear CHIP indexes");
        m.insert(cart(make(8,0,pair(0,10),pair(1,20),pair(2,30),pair(3,40))));
        m.write(0xde00,2);test(m.read(0x8000)==10,"Super Games ignores IO1");
        m.write(0xdf00,2);test(m.read(0x8000)==30&&m.read(0xbfff)==31,"Super Games switches both halves");
        m.write(0xdf00,4);test(m.read(0x8000)==0,"Super Games disables both windows");
        m.write(0xdf00,11);m=restored(m);m.write(0xdf00,2);
        test(m.read(0x8000)==40&&m.read(0xa000)==41,"Super Games bank lock survives snapshot");
        m.power();m.write(0xdf00,1);test(m.read(0x8000)==20,"Super Games power unlock");
        m.insert(cart(make(16,0,pair(0,64))));m.write(0xdfff,0);
        test(m.read(0x8000)==0&&m.read(0xde00)==64&&m.read(0xdfff)==64,"Warp Speed I/O mirror with cartridge off");
        m.write(0xde10,0);test(m.read(0xa000)==65,"Warp Speed IO1 enables 16K");
        m.insert(cart(make(17,1,page(0,3),page(13,17))));
        m.write(0xde0d,7);test(m.read(0x8000)==3,"Dinamic ignores write");
        m.read(0xde0d);test(m.read(0x8000)==17&&restored(m).read(0x8fff)==17,"Dinamic selects on read");
        m.write(1,0x33);m.read(0xde00);m.write(1,0x37);test(m.read(0x8000)==17,"hidden IO1 does not index Dinamic");
        int[] low={0,0x8000,4096,71},high={0,0xa000,8192,78},other={1,0xa000,8192,86};
        m.insert(cart(make(18,0,other,low,high)));
        test(m.read(0xa000)==78&&m.read(0x9211)==71&&m.read(0xa000)==86,"Zaxxon mirror selects high page");
        m=restored(m);m.write(0x8000,1);test(m.read(0xa000)==86,"Zaxxon state, RAM write leaves bank intact");
        test(m.read(0x8211)==71&&m.read(0xa000)==78,"Zaxxon lower read restores high bank zero");
        int[][] pages=new int[8][];for(int n=0;n<8;n++)pages[n]=page(n,n+100);
        byte[] rg=make(57,1,pages);m.insert(cart(rg));m.write(0xde00,5);
        test(m.read(0x8000)==105,"RGCD bank five");
        m.write(0xde00,8);m=restored(m);m.write(0xde00,1);
        test(m.read(0x8000)==0,"RGCD disabling latch survives save");
        m.power();test(m.read(0x8000)==100,"RGCD hardware reset");
        rg[21]=1;rg[26]=1;m.insert(cart(rg));test(m.read(0x8000)==107,"Hucky boots highest bank");
        m.write(0xde00,6);test(restored(m).read(0x9000)==101,"Hucky reverse selection");
        m.insert(cart(make(60,1,page(0,42),page(63,55))));m.write(0xde00,63);
        test(m.read(0x8800)==55,"GMod2 read bank 63");
        m.write(0xde00,64);test(m.read(0x8000)==0,"GMod2 chip select disables ROM");
        m.write(0xde00,0);test(m.read(0x8000)==42,"GMod2 return to ROM");
        reject(make(8,0,pair(0,0)),"incomplete Super Games");
        reject(make(17,1,page(0,0),page(16,2)),"Dinamic out of range");
        reject(make(18,0,low,other),"Zaxxon missing upper page");
        reject(make(57,1,page(0,0),page(2,2)),"RGCD missing bank");
        reject(make(7,1,page(0,0),page(62,2)),"invalid Fun Play wire bits");
    }
    private static void scan(Vic v,int n){v.startLine(n);for(int c=1;c<=63;c++)v.clock(c);}
    private static int pixel(Vic v,int n,int x){return v.frame[(n-27)*Vic.WIDTH+x];}
    private static Vic setup(Machine m,int x,int y,int count){
        Vic v=m.vic;v.reset();v.write(17,27);v.write(22,8);v.write(24,16);
        v.write(32,4);v.write(33,6);v.write(21,(1<<count)-1);
        Arrays.fill(m.ram,(byte)0);Arrays.fill(m.colors,(byte)0);
        for(int i=0;i<count;i++){
            v.write(2*i,x&255);v.write(2*i+1,y);v.write(39+i,5-i);
            m.ram[2040+i]=(byte)(192+i);
            Arrays.fill(m.ram,0x3000+i*64,0x303f+i*64,(byte)255);
        }
        if(x>255)v.write(16,255);
        scan(v,48);return v;
    }
    private static void graphics()throws Exception{
        Machine m=init();Vic v=setup(m,40,50,1);scan(v,50);
        v.startLine(51);for(int c=1;c<=63;c++){v.clock(c);if(c==18)v.write(0,90);}
        test(pixel(v,51,40)==Vic.RGB[5]&&pixel(v,51,62)==Vic.RGB[5]&&pixel(v,51,90)==Vic.RGB[6],"latched sprite X for active shift");
        scan(v,52);test(pixel(v,52,90)==Vic.RGB[5],"new X takes effect next row");
        v=setup(m,40,50,1);v.startLine(50);
        for(int c=1;c<=63;c++){v.clock(c);if(c==58){m.ram[2040]=0;m.ram[0x3000]=0;m.ram[0x3001]=0;}}
        scan(v,51);
        test(pixel(v,51,40)==Vic.RGB[5]&&pixel(v,51,48)==Vic.RGB[6]&&pixel(v,51,56)==Vic.RGB[5],"two sprite fetch cycles with latched pointer");
        v=setup(m,40,50,1);v.write(23,1);m.ram[0x3003]=0;scan(v,50);scan(v,51);scan(v,52);scan(v,53);
        test(pixel(v,51,40)==Vic.RGB[5]&&pixel(v,52,40)==Vic.RGB[5]&&pixel(v,53,40)==Vic.RGB[6],"Y expansion repeats one line");
        v=setup(m,40,50,1);v.write(23,1);m.ram[0x3001]=0;scan(v,50);
        v.startLine(51);for(int c=1;c<=63;c++){v.clock(c);if(c==15)v.write(23,0);}
        scan(v,52);test(pixel(v,52,40)==Vic.RGB[6]&&pixel(v,52,48)==Vic.RGB[5],"cycle 15 Y crunch selects byte one");
        v=setup(m,40,50,1);v.write(29,1);v.write(28,1);v.write(37,13);v.write(38,7);
        m.ram[0x3000]=0x6c;scan(v,50);scan(v,51);
        test(pixel(v,51,43)==Vic.RGB[13]&&pixel(v,51,47)==Vic.RGB[5]&&pixel(v,51,51)==Vic.RGB[7]&&pixel(v,51,55)==Vic.RGB[6],"expanded multicolour sprite pairs");
        v=setup(m,40,50,3);v.write(26,4);scan(v,50);scan(v,51);
        test(v.irq&&v.reg[30]==7,"three sprite overlap sets all bits");
        v.write(25,4);scan(v,52);test(!v.irq&&v.read(30)==7,"collision latch blocks repeat interrupt");
        scan(v,53);test(v.irq&&v.read(30)==7,"read re-arms collision interrupt");
        v=setup(m,381,50,2);scan(v,50);scan(v,51);test(v.read(30)==3,"horizontal offscreen collision");
        v=setup(m,60,8,2);scan(v,8);scan(v,9);test(v.read(30)==3,"vertical offscreen collision");
        v=setup(m,5,50,2);scan(v,50);scan(v,51);test(v.read(30)==3&&pixel(v,51,5)==Vic.RGB[4],"border hides overlapping sprite pixels");
        v=setup(m,24,50,1);v.write(22,24);v.write(27,1);m.colors[0]=3;m.ram[0]=0x40; // glyph zero
        m.ram[0x3000]=0x40;scan(v,50);scan(v,51);
        test(v.read(31)==0&&pixel(v,51,25)==Vic.RGB[5],"MCM 01 collision background on single-colour tile");
        m.ram[1]=(byte)128;m.ram[0x3003]=64;scan(v,52);
        test(v.read(31)==1&&pixel(v,52,25)==Vic.RGB[6],"MCM 10 collision foreground on single-colour tile");
        v=setup(m,24,50,1);v.write(17,29);v.write(26,2);m.ram[0x3fff]=(byte)128;
        scan(v,50);scan(v,51);test(v.irq&&v.read(31)==1,"idle-state graphics byte and collision");
        v=setup(m,24,50,1);v.write(17,29);v.write(26,2);m.ram[0x3fff]=(byte)128;
        v.write(17,93);scan(v,50);scan(v,51);test(!v.irq&&v.read(31)==0,"ECM idle byte uses $39ff");
        v=setup(m,24,50,2);v.write(27,1);m.colors[0]=3;m.ram[0]=(byte)128;
        scan(v,50);scan(v,51);
        test(v.read(30)==3&&v.read(31)==3&&pixel(v,51,24)==Vic.RGB[3],"foreground ahead of sprite zero masks lower-priority sprite");
        Machine old=Snapshot.decode(Files.readAllBytes(Paths.get("tests/fixtures/orbita-v6.p64"))).machine;
        test(old.frames==119&&old.vic.reg[0]==157&&old.read(2040)==193,"v2 save from 0.6.0 restores Orbita in flight");
        old.cia1.joy2=4;frames(old,8);test(old.vic.reg[0]==149&&old.read(2040)==192,"v2 save responds to input");
        m=init();m.insert(cart(read("pryzmat64.crt")));frames(m,10);
        v=m.vic;v.write(7,55);v.write(21,8);v.write(23,8);
        frames(m,3);Machine twin=restored(m);frames(m,10);frames(twin,10);
        test(m.cpu.pc==twin.cpu.pc&&Arrays.equals(m.vic.frame,twin.vic.frame),"v3 snapshot replay");
    }
    public static void main(String[] args)throws Exception{
        banking();graphics();System.out.println("Passed "+checks+" game hardware checks.");
    }
}
