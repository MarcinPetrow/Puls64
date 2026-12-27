// SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
// SPDX-License-Identifier: GPL-3.0-or-later

package pl.puls64;
import java.nio.file.*;
public class CpuTest {
    public static void main(String[] args) throws Exception {
        byte[] image=Files.readAllBytes(Paths.get(args[0]));
        if (image.length!=65536) throw new AssertionError("Wrong binary size");
        Cpu cpu=new Cpu(new Cpu.Bus(){
            public int read(int addr){ return image[addr]&255; }
            public void write(int addr,int value){ image[addr]=(byte)value; }
        });
        cpu.reset(); cpu.pc=1024;
        for(int i=1;i<=100000000;i++) {
            int start=cpu.pc;
            cpu.step(false);
            if(start==cpu.pc || cpu.jam){
                System.out.printf("PC $%04X after %,d instructions, A=%02x X=%02x Y=%02x P=%02x%n",cpu.pc,i,cpu.a,cpu.x,cpu.y,cpu.p);
                if(cpu.pc!=0x3469) throw new AssertionError("Trap");
                System.out.println("PASS: NMOS functional test");
                return;
            }
        }
        throw new AssertionError("Timeout");
    }
}
