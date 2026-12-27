// SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
// SPDX-License-Identifier: GPL-3.0-or-later

package pl.puls64;

import java.io.*;
import java.nio.file.*;
import java.util.Arrays;

public final class CartridgeTest {
    private static int checks;
    static void ok(boolean b,String label){
        if(!b)throw new AssertionError(label);
        System.out.println("PASS "+label);checks++;
    }
    static byte[] read(String file)throws IOException{return Files.readAllBytes(Paths.get("app/src/main/assets",file));}
    static Machine init()throws IOException{
        return new Machine(new Roms(read("rom/basic_generic.rom"),read("rom/kernal_generic.rom"),read("rom/chargen_openroms.rom"),false));
    }
    static void frames(Machine m,int n){
        while(n-->0){m.frame();if(m.cpu.jam)throw new AssertionError("JAM at "+Integer.toHexString(m.cpu.pc));}
    }
    static byte[] make(int type,int lines,int[]... blocks)throws IOException{
        ByteArrayOutputStream body=new ByteArrayOutputStream();
        DataOutputStream d=new DataOutputStream(body);
        d.writeBytes("C64 CARTRIDGE   ");d.writeInt(64);d.writeShort(0x100);d.writeShort(type);
        d.writeByte(lines>>1);d.writeByte(lines&1);d.write(new byte[38]);
        for(int[] part:blocks){
            int size=part[2];byte[] bytes=new byte[size];
            Arrays.fill(bytes,(byte)part[3]);
            if(size==16384)Arrays.fill(bytes,8192,size,(byte)(part[3]+1));
            d.writeBytes("CHIP");d.writeInt(size+16);d.writeShort(type==32?2:0);
            d.writeShort(part[0]);d.writeShort(part[1]);d.writeShort(size);d.write(bytes);
        }
        return body.toByteArray();
    }
    private static void reject(byte[] bytes,String what){
        try{new Cartridge(bytes,"bad");throw new AssertionError(what);}
        catch(IllegalArgumentException ex){ok(true,"reject "+what);}
    }
    private static Cartridge cart(byte[] data){return new Cartridge(data,"Test");}
    public static void main(String[] args)throws Exception{
        Machine m=init();
        int[] lo={0,0x8000,8192,17},hi={0,0xa000,8192,22},b1={1,0x8000,8192,33};
        m.insert(cart(make(0,1,lo)));m.write(0x8000,68);
        ok(m.read(0x8000)==17&&m.read(0xa000)==(m.rom.basic[0]&255),"8K ROML + BASIC");
        m.write(1,0x36);ok(m.read(0x8000)==68,"RAM write-through and LORAM");
        m.insert(cart(make(0,0,new int[]{0,0x8000,16384,41})));
        ok(m.read(0x8000)==41&&m.read(0xbfff)==42,"16K single CHIP");
        m.insert(cart(make(0,0,hi,lo)));m.write(0xa000,99);
        m.write(1,0x36);ok(m.read(0xa000)==22 &&m.read(0x8000)==0,"16K split, HIRAM only");
        m.write(1,0x35);ok(m.read(0xa000)==99,"RAM below ROMH");
        m.write(1,0x31);m.write(0xd010,52);ok(m.read(0xd010)==52,"16K hides character ROM when HIRAM low");
        byte[] ult=make(0,2,new int[]{0,0xf000,4096,234});
        int vec=ult.length-4;ult[vec]=0;ult[vec+1]=(byte)0xf0;
        ult[80]=(byte)0x4c;ult[81]=0;ult[82]=(byte)0xf0;
        m.insert(cart(ult));frames(m,2);
        ok(m.cpu.pc==0xf000&&m.read(0xe000)==0x4c,"Ultimax 4K mirrored boot and RESET");
        m.write(1,0x30);m.write(0xd020,8);m.write(0x1111,24);
        ok(m.vic.reg[32]==8&&m.read(0x1111)==255&&m.ram[0x1111]==0,"Ultimax I/O and open bus");
        m.insert(cart(make(0,2,lo,new int[]{0,0xe000,8192,66})));
        ok(m.read(0x8000)==17&&m.read(0xe000)==66,"Ultimax 16K");
        m.insert(cart(make(5,0,lo,new int[]{16,0xa000,8192,77})));m.write(0xde00,144);
        ok(m.read(0x8000)==77&&m.read(0xa000)==77,"Ocean 256K layout, bank 16");
        m.insert(cart(make(5,1,lo,new int[]{63,0x8000,8192,78})));m.write(0xde00,191);
        ok(m.read(0x8000)==78&&m.read(0xa000)==(m.rom.basic[0]&255),"Ocean 512K layout");
        m.insert(cart(make(15,1,lo,b1)));m.write(0xde01,0);
        ok(m.read(0x8000)==33,"C64GS address-selected bank");
        m.read(0xde00);ok(m.read(0x8000)==17,"C64GS bank read");
        m.insert(cart(make(19,1,lo,b1)));m.write(1,0x33);m.write(0xde00,1);
        ok(m.read(0x8000)==17,"hidden I/O suppresses bank switch");
        m.write(1,0x37);m.write(0xde00,1);ok(m.read(0x8000)==33,"Magic Desk bank");
        m.write(0xde00,128);ok(m.read(0x8000)==0,"Magic Desk disable");
        m.power();ok(m.read(0x8000)==17,"reset restores cartridge bank 0");
        byte[] ef=make(32,2,lo,hi,b1,new int[]{1,0xa000,8192,65});
        m.insert(cart(ef));ok(m.read(0xffff)==22&&m.ultimax(),"EasyFlash power-on");
        m.write(0xde00,1);m.write(0xde02,7);m.write(0xdf44,127);
        ok(m.read(0x8000)==33&&m.read(0xa000)==65&&m.read(0xdf44)==127,"EasyFlash bank, 16K, IO2 RAM");
        m.write(0xde02,4);ok(m.read(0x8000)==0&&m.read(0xdf44)==127,"EasyFlash off retains I/O");
        m.write(0xde02,6);ok(m.read(0x8000)==33&&m.read(0xa000)==(m.rom.basic[0]&255),"EasyFlash 8K");
        m.write(0xde02,5);ok(m.read(0xffff)==65,"EasyFlash Ultimax");
        Machine copy=Snapshot.decode(Snapshot.encode(m,true,2)).machine;
        ok(copy.read(0xffff)==65 && copy.read(0xdf44)==127,"EasyFlash state");
        byte[] demo=read("pryzmat64.crt");
        m.insert(cart(demo));frames(m,10);
        ok(m.cart.name.equals("PRYZMAT 64")&&m.cpu.pc>=0x8009&&m.cpu.pc<0x8300&&m.vic.reg[17]==59&&m.ram[2]!=0,"Open ROMs boots CBM80 from real demo CRT");
        int palette=m.read(0x8700);m.cia1.joy2=16;frames(m,4);m.cia1.joy2=0;frames(m,2);
        ok(m.ram[3]==1 && palette!=m.read(0x8700),"demo FIRE switches live ROM");
        m.insert(null);frames(m,115);ok(m.cart==null&&m.screen().contains("READY."),"eject to BASIC");
        reject(new byte[64],"bad signature");reject(Arrays.copyOf(demo,demo.length-1),"truncated CHIP");
        reject(make(0,0,lo),"missing ROMH");reject(make(0,1,lo,lo),"duplicate bank");
        reject(make(19,1,new int[]{128,0x8000,8192,1}),"bank index overflow");
        reject(make(1,0,lo,hi),"unsupported mapper");reject(make(32,2,lo),"EasyFlash missing start");
        demo[16]=(byte)255;reject(demo,"overflowing header length");demo[16]=0;
        demo[71]=17;reject(demo,"inconsistent packet length");
        System.out.println("Passed "+checks+" cartridge checks.");
    }
}
