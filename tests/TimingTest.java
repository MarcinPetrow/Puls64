// SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
// SPDX-License-Identifier: GPL-3.0-or-later

package pl.puls64;

import java.nio.file.*;
import java.util.Arrays;
import static pl.puls64.CartridgeTest.*;

/** Temporal interactions are checked independently of the single-instruction vectors. */
public final class TimingTest {
    private static int checks;
    private static void test(boolean b,String label){
        if(!b)throw new AssertionError(label);
        System.out.println("PASS "+label);checks++;
    }
    private static void program(Machine m,int... code){
        m.cpu.pc=0x2000;
        for(int i=0;i<code.length;i++)m.ram[0x2000+i]=(byte)code[i];
    }
    private static void cpu()throws Exception{
        Machine m=init();Cpu c=m.cpu;
        program(m,0x58,0xe8,0xea);m.put16(0xfffe,0x3000);m.write(1,0x35);
        test(c.step(true)==2&&c.pc==0x2001,"CLI executes with IRQ masked");
        test(c.step(true)==2&&c.x==1,"CLI permits next instruction before IRQ");
        test(c.step(true)==7&&c.pc==0x3000&&m.get16(0x1fc)==0x2002,"IRQ vector and stacked PC");
        c.reset();program(m,0x78,0xea);c.p&=~Cpu.I;c.step(false);
        test(c.step(true)==7&&c.pc==0x3000,"SEI polls old I");
        c.reset();program(m,0x28,0xc8,0xea);m.ram[0x1fe]=Cpu.U;
        c.step(false);c.step(true);test(c.y==1&&c.step(true)==7,"PLP polls old I");
        c.reset();program(m,0xbd,0xff,0xdc);c.x=14;
        m.cia1.pending=1;m.cia2.pending=2;c.step(false);
        test(c.a==2&&m.cia1.pending==0&&m.cia2.pending==0,"LDA indexed page crossing acknowledges both CIA ICRs");
        c.reset();program(m,0x9d,0x0d,0xdc);m.cia1.pending=7;c.a=130;c.step(false);
        test(m.cia1.pending==0&&m.cia1.mask==2,"indexed STA performs dummy ICR read even without page crossing");
        c.reset();program(m,0xee,0x19,0xd0);m.vic.reg[25]=1;c.step(false);
        test((m.vic.reg[25]&1)==0,"INC acknowledges VIC via first write of read-modify-write");
        c.reset();c.pc=0x1fb;m.ram[0x1fb]=32;m.ram[0x1fc]=42;m.ram[0x1fd]=5;
        c.step(false);test(c.pc==0x012a,"JSR stack overlap reads high byte last");
    }
    private static void timer(){
        Cia cia=new Cia(true);
        cia.write(4,4);cia.write(5,0);cia.write(13,129);cia.write(14,25);
        cia.tick(5);test(cia.timerA==2&&!cia.irq,"force-load pipeline at cycle 5");
        cia.tick(2);test(cia.timerA==4&&!cia.irq&&cia.pending==1&&(cia.read(14)&1)==0,"one-shot underflow precedes IRQ");
        cia.tick(1);test(cia.read(13)==129&&!cia.irq,"IRQ on following clock and ICR acknowledgement");
        cia.reset();cia.write(4,2);cia.write(5,0);cia.write(6,2);cia.write(7,0);
        cia.write(13,130);cia.write(14,3);cia.write(15,0x47);
        int[] ta={1,2,2,1,2,2,1,2,2,1,2,2},tb={2,2,2,1,1,1,0,0,2,2,2,2};
        int[] pb={128,192,128,128,192,128,128,192,0,0,64,0};
        int[] icr={0,1,1,1,1,1,1,1,3,131,131,131};
        cia.tick(2);
        // Trace of CIA1TAB in Wolfgang Lorenz's CIA model.
        for(int i=0;i<ta.length;i++){
            cia.tick(1);
            test(cia.timerA==ta[i]&&cia.timerB==tb[i]&&(cia.pins(1)&192)==pb[i]&&
                (cia.pending|(cia.irq?128:0))==icr[i],"CIA1TAB pipeline step "+(i+1));
        }
        cia.reset();cia.write(4,2);cia.write(5,0);cia.write(14,1);cia.tick(4);
        cia.write(14,7);test((cia.pins(1)&64)==0,"PB6 remembers toggle while disconnected");
        cia.write(14,6);cia.write(14,7);test((cia.pins(1)&64)!=0,"PB6 rising start sets toggle");
        cia.reset();cia.write(4,2);cia.write(5,0);cia.write(14,65);cia.write(12,0x55);cia.write(13,136);
        cia.tick(48);test((cia.pending&8)==0,"serial data still shifting after 15 timer pulses");
        cia.tick(2);test(cia.read(13)==137,"SDR completion triggers bit 3");
        cia.reset();cia.write(4,1);cia.write(5,0);cia.write(14,1);cia.write(13,129);
        cia.tick(3);test(cia.read(13)==1,"read in underflow cycle cancels interrupt");
        cia.tick(1);test(!cia.irq,"no phantom IRQ after early acknowledge");
    }
    private static int scan(Vic v,int line){
        v.startLine(line);int n=0;
        for(int c=1;c<=63;c++)if(v.clock(c))n++;
        return n;
    }
    private static int px(Vic v,int line,int x){return v.frame[(line-27)*Vic.WIDTH+x];}
    private static void video()throws Exception{
        Machine m=init();Vic v=m.vic;
        v.write(26,1);v.startLine(0);v.clock(1);test(!v.irq,"PAL line zero waits for cycle 2");
        v.clock(2);test(v.irq,"line zero match at cycle 2");
        v.write(25,1);v.startLine(44);v.write(18,44);test(v.irq,"raster compare on write");
        v.write(25,1);v.write(18,45);v.write(18,44);test(!v.irq,"single raster IRQ per line");
        v.reset();v.write(32,2);v.startLine(35);
        for(int c=1;c<=63;c++){v.clock(c);if(c==30)v.write(32,5);}
        test(px(v,35,143)==Vic.RGB[2]&&px(v,35,144)==Vic.RGB[5],"two border colours inside one raster line");
        v.reset();v.write(17,27);v.write(22,8);v.write(24,16);
        m.ram[1024]=1;m.colors[0]=7;Arrays.fill(m.ram,8,16,(byte)255);
        test(scan(v,48)==0&&scan(v,51)==43,"bad line has 3 BA lead cycles and 40 matrix reads");
        m.ram[1024]=2;m.colors[0]=3;scan(v,52);
        test(px(v,51,24)==Vic.RGB[7]&&px(v,52,24)==Vic.RGB[7],"bad-line screen and colour latches");
        m.ram[10]=0;scan(v,53);test(px(v,53,24)==Vic.RGB[0],"glyph data fetched each raster line");
        v.reset();scan(v,48);v.write(17,27);test(scan(v,51)==0,"DEN latch required at line 48");
        v.reset();v.write(17,27);v.write(22,24);v.write(24,16);m.ram[1024]=1;m.colors[0]=14;
        m.ram[8]=(byte)0xff;scan(v,48);scan(v,51);
        test(px(v,51,24)==Vic.RGB[6],"multicolour text pair 11 uses colour RAM");
        v.reset();v.write(17,27);v.write(22,8);v.write(24,16);
        v.write(0,40);v.write(1,50);v.write(2,40);v.write(3,50);v.write(21,3);
        v.write(39,5);v.write(40,2);v.write(26,4);m.ram[2040]=m.ram[2041]=(byte)0xc0;
        Arrays.fill(m.ram,0x3000,0x303f,(byte)255);scan(v,48);
        test(scan(v,50)==7,"two adjacent sprite DMA windows share BA lead");
        scan(v,51);test(v.irq&&v.read(30)==3&&v.read(30)==0,"sprite collision, IRQ and clear on read");
        test(px(v,51,40)==Vic.RGB[5],"lower sprite number wins");
        v.write(1,170);scan(v,52);test(px(v,52,40)==Vic.RGB[5],"active sprite keeps shifting after Y rewrite");
        v.reset();v.write(17,27);v.write(5,120);v.write(21,4);
        test(scan(v,120)==5&&scan(v,121)==5,"sprite 2 DMA at end of PAL line");
        v.reset();v.write(7,121);v.write(21,8);
        test(scan(v,121)==3&&scan(v,122)==5,"sprite 3 DMA spans line boundary");
        v.reset();v.write(17,27);v.write(22,8);v.write(32,4);v.write(33,6);
        scan(v,48);scan(v,51);v.startLine(52);
        for(int c=1;c<=63;c++){v.clock(c);if(c==54)v.write(22,0);}
        test(px(v,52,354)!=Vic.RGB[4],"CSEL after narrow comparison opens the right border");
        v.reset();v.write(17,27);v.write(22,8);v.write(32,4);v.write(33,6);
        for(int n=48;n<=246;n++)scan(v,n);scan(v,247);v.write(17,19);
        for(int n=248;n<=253;n++)scan(v,n);
        test(px(v,253,40)==Vic.RGB[6],"RSEL between comparisons opens lower border");
        m.power();program(m,0xa9,2,0x8d,0x20,0xd0,0xa9,5,0x8d,0x20,0xd0,0x4c,0,0x20);
        m.frame();int count=0;
        for(int j=1;j<Vic.WIDTH;j++)if(px(v,32,j)!=px(v,32,j-1))count++;
        test(count>=5,"6510 writes reach VIC in the middle of a line");
        m.power();program(m,0x4c,0,0x20);m.vic.write(17,27);
        m.cia1.write(14,1);m.frame();
        test(m.stalls==1075,"25 bad lines delay 1075 read cycles");
        test(Math.abs(65535-m.cia1.timerA-Machine.PAL_CYCLES)<=3,"CIA continues during VIC DMA");
    }
    private static void basic()throws Exception{
        Machine m=init();
        String code="10 A=49152:POKE A,169:POKE A+1,42:POKE A+2,141\n"+
          "20 POKE A+3,0:POKE A+4,4:POKE A+5,96:SYS A+0\n30 PRINT \"TEST\";PEEK(1024)";
        m.open(new Media.Program("SYS",BasicText.compile(code)),true);frames(m,100);
        test(m.screen().contains("TEST 42"),"SYS variable and arithmetic, RTS to BASIC");
        code="10 A=53266:N=128:WAIT A,N:WAIT A,N,N:PRINT \"RASTER OK\"";
        m.open(new Media.Program("WAIT",BasicText.compile(code)),true);frames(m,100);
        test(m.screen().contains("RASTER OK"),"WAIT with variables and XOR, 6510 raster polling");
        code="10 N=N+1:FOR I=1 TO 5:IF N<100 THEN 10\n20 NEXT I:PRINT \"LOOP\";N";
        m.open(new Media.Program("FOR",BasicText.compile(code)),true);frames(m,120);
        test(m.screen().contains("LOOP 100"),"FOR re-entry replaces stale control variable");
        code="10 PRINT \"MASK\";NOT 1 AND 3";
        m.open(new Media.Program("NOT",BasicText.compile(code)),true);frames(m,90);
        test(m.screen().contains("MASK 2"),"NOT precedes AND");
    }
    private static void diagnostic()throws Exception{
        Machine m=init();
        m.open(new Media.Program("PAL",Files.readAllBytes(Paths.get("samples/pal64.prg"))),true);frames(m,100);
        int cell=1024+22*40+33;test(m.ram[cell]==48,"PAL diagnostic released FIRE");
        int max=0;
        for(int y=134;y<182;y++){
            java.util.Set<Integer> colors=new java.util.HashSet<>();
            for(int x=32;x<352;x++)colors.add(px(m.vic,y,x));
            max=Math.max(max,colors.size());
        }
        test(max>=6,"PAL diagnostic draws at least six colors in one raster line");
        int t=m.ram[3];frames(m,10);
        test((m.ram[3]-t&255)==10,"PAL diagnostic interrupts once per frame");
        m.cia1.joy2=16;frames(m,2);t=m.ram[2];int pulse=m.ram[3];
        frames(m,10);test(m.ram[cell]==49&&m.ram[2]==t&&(m.ram[3]-pulse&255)==10,"FIRE freezes color cycle while IRQ continues");
        m.cia1.joy2=0;frames(m,3);test(m.ram[cell]==48&&m.ram[2]!=t,"PAL diagnostic resumes");
    }
    private static void resume()throws Exception{
        byte[] file=Files.readAllBytes(Paths.get("tests/fixtures/state-v5.p64"));
        Machine m=Snapshot.decode(file).machine;
        test(m.cart!=null&&m.ram[3]==1&&m.drive.state.disk!=null,"0.5.0 save restores cartridge, nonzero bank and disk");
        int t=m.ram[2];frames(m,18);test(m.ram[2]!=t,"0.5.0 cartridge resumes");
        m=Snapshot.decode(Files.readAllBytes(Paths.get("app/src/test/resources/snake-v5.p64"))).machine;
        m.cia1.joy2=16;frames(m,7);m.cia1.joy2=0;frames(m,115);
        test(m.screen().contains("PKT 0010"),"0.5.0 Snake resumes and scores");
    }
    public static void main(String[] args)throws Exception{
        cpu();timer();video();basic();resume();diagnostic();
        System.out.println("Passed "+checks+" timing, interpreter and migration checks.");
    }
}
