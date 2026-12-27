// SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
// SPDX-License-Identifier: GPL-3.0-or-later

package pl.puls64;

import java.util.ArrayDeque;
import java.util.Arrays;

/** The main board. All mutations take place on a single emulation thread. */
final class Machine implements Cpu.Bus {
    final byte[] ram=new byte[65536],colors=new byte[1024];
    final Cpu cpu=new Cpu(this);
    final Cia cia1=new Cia(true),cia2=new Cia(false);
    final Vic vic=new Vic(this);
    final Sid sid=new Sid();
    final Roms rom;
    final Drive drive;
    final Basic extensions=new Basic(this);
    Cartridge cart;
    String programName;
    void insert(Cartridge next){
        if(next!=null)drive.leaveCleanGame();
        cart=next;power();
    }
    boolean ultimax(){return cart!=null&&cart.mode==Cartridge.ULTIMAX;}
    private boolean basicMapped(){
        return (port&3)==3 && (cart==null||cart.mode==Cartridge.OFF||cart.mode==Cartridge.LO);
    }
    boolean enhanced=true;
    private final ArrayDeque<Long> queue=new ArrayDeque<>();
    private int ddr,output,port,debt,hold;
    static final int PAL_CYCLES=312*63;
    private int column;
    private boolean running,sampledIrq,priorIrq;
    int stalls;
    private Media.Program pending;
    private boolean autoRun,serialLaunch;
    private String afterLoad;
    private int loadReturn=-1,loadSp;
    // This observes KERNAL calls for optional frame pacing only. Timing inside
    // either computer and audio sample generation always keep the same ratios.
    private int transferPC=-1,transferSP;
    private long loadLimit;
    boolean loading(){return transferPC>=0 && frames<loadLimit;}
    private void observeLoader(){
        if(transferPC>=0){
            if((cpu.pc==transferPC&&cpu.sp==transferSP)||frames>=loadLimit)transferPC=-1;
        }else if(cpu.pc==0xffd5&&(port&2)!=0&&ram[0xba]==8&&drive.serial&&!ultimax()){
            transferSP=(cpu.sp+2)&255;
            transferPC=(1+(ram[256+((cpu.sp+1)&255)]&255)+((ram[256+transferSP]&255)<<8))&65535;
            loadLimit=frames+9000;
        }
    }
    void peripheralState(StateIO s)throws java.io.IOException{
        drive.peripherals(s);
        transferPC=s.range(transferPC,-1,65535);transferSP=s.range(transferSP,0,255);loadLimit=s.l(loadLimit);
    }
    private long resumeAt;
    boolean waitingForLoad(){return afterLoad!=null||serialLaunch;}
    void openDisk(Media.Program program,boolean run){
        Disk d=drive.state.disk;
        if(d==null||!d.programs.contains(program)){open(program,run);return;}
        prepare(program,run);
        if(!drive.serial)return;
        if(d.load(program.name)!=program||Keys.textLengthCheck(program.name)>=0)return;
        // A filename goes through the ROM's keyboard editor. Never embed quotes or control codes.
        if(!program.name.matches("[A-Z0-9 ._+@()-]+"))return;
        serialLaunch=true;
    }
    void directory(){
        if(drive.serial){type("LOAD\"$\",8\n");afterLoad="LIST";resumeAt=0;loadReturn=-1;}
        else type("LOAD\"$\",8\nLIST\n");
    }
    void open(Media.Program prg,boolean run){
        drive.leaveCleanGame();
        prepare(prg,run);
    }
    private void prepare(Media.Program prg,boolean run){
        insert(null);programName=prg.name;pending=prg;autoRun=run;
    }
    long frames,held;
    private long simulated;
    private boolean nmiLine;

    Machine(Roms rom){this(rom,new Drive());}
    Machine(Roms rom,Drive drive) {
        this.rom=rom;this.drive=drive;cia2.iec=drive.iec;power();
    }
    void power() {
        Arrays.fill(ram,(byte)0); Arrays.fill(colors,(byte)0);
        if(cart!=null)cart.reset();
        ddr=47; output=55; updatePort();
        transferPC=-1;transferSP=0;loadLimit=0;
        pending=null;programName=null; extensions.power(); nmiLine=sampledIrq=priorIrq=running=false; column=stalls=debt=0; frames=0; cancelInput();
        cia1.reset(); cia2.reset(); drive.iec.reset(); if(drive.iec.unit!=null)drive.iec.unit.reset(); vic.reset(); sid.reset(); cpu.reset();
    }
    void cancelInput(){
        serialLaunch=false;afterLoad=null;loadReturn=-1;resumeAt=0;
        queue.clear(); simulated=held=0; hold=0; cia1.keys=0; cia1.joy1=cia1.joy2=0;
    }
    void type(String s) {
        for(int i=0;i<s.length() && queue.size()<8192;i++) {
            long key=Keys.ascii(s.charAt(i));
            if(key!=0) press(key);
        }
    }
    void press(long key) { if(queue.size()<8192 && key!=0) queue.addLast(key); }
    private void updatePort() { port=((output&ddr)|(0x17&~ddr))&63; }
    public int read(int addr) {
        if(running)cycle(false);
        if(addr<2) return addr==0?ddr:port;
        if(cart!=null && cart.mode!=Cartridge.OFF && addr>=0x1000){
            if(cart.mode==Cartridge.ULTIMAX){
                if(addr>=0xe000)return cart.rom(true,addr);
                if(addr>=0x8000&&addr<0xa000)return cart.rom(false,addr);
                if(addr<0xd000)return 255;
            }else{
                if(addr>=0x8000 && addr<0xa000 && (port&3)==3)return cart.rom(false,addr);
                if(addr>=0xa000 && addr<0xc000 && cart.mode==Cartridge.BOTH && (port&2)!=0)
                    return cart.rom(true,addr);
            }
        }
        if(addr>=0xa000) {
            if(addr<0xc000 && (port&3)==3) return rom.basic[addr&8191]&255;
            if(addr>=0xe000 && (port&2)!=0) return rom.kernal[addr&8191]&255;
            if((addr&0xf000)==0xd000 && ((port&3)!=0||ultimax())) {
                if((port&4)==0&&!ultimax()){
                    if(cart!=null&&cart.mode==Cartridge.BOTH&&(port&2)==0)return ram[addr]&255;
                    return rom.font[addr&4095]&255;
                }
                if(addr<0xd400) return vic.read(addr&63);
                if(addr<0xd800) return sid.read(addr&31);
                if(addr<0xdc00) return (colors[addr&1023]&15)|240;
                if(addr<0xdd00) return cia1.read(addr&15);
                if(addr<0xde00) return cia2.read(addr&15);
                return cart==null?255:cart.readIo(addr);
            }
        }
        return ram[addr]&255;
    }
    public void write(int addr,int v) {
        if(running)cycle(true);
        if(addr<2) {
            if(addr==0) ddr=v; else output=v;
            updatePort(); return;
        }
        if((addr&0xf000)==0xd000 && (((port&3)!=0 && (port&4)!=0)||ultimax())) {
            if(addr<0xd400) vic.write(addr&63,v);
            else if(addr<0xd800) sid.write(addr&31,v);
            else if(addr<0xdc00) colors[addr&1023]=(byte)(v&15);
            else if(addr<0xdd00) cia1.write(addr&15,v);
            else if(addr<0xde00) cia2.write(addr&15,v);
            else if(cart!=null)cart.writeIo(addr,v);
            return;
        }
        if(addr>=0x1000 && ultimax())return;
        ram[addr]=(byte)v;
    }
    // One PHI2 bus request. BA can delay CPU reads, but the CIA timers,
    // serial endpoint, SID and raster keep advancing throughout a stall.
    private void cycle(boolean write){
        priorIrq=sampledIrq;
        for(;;){
            sampledIrq=cia1.irq||vic.irq;
            if(column==0)vic.startLine(debt>=PAL_CYCLES?0:debt/63);
            boolean ba=vic.clock(++column);
            cia1.tick(1);cia2.tick(1);
            if(drive.iec.unit!=null)drive.iec.unit.tick();
            else if(drive.iec.delay>0)drive.iec.tick(1);
            if(cia2.irq&&!nmiLine)cpu.nmi=true;
            nmiLine=cia2.irq;
            sid.clock();
            if(column==63)column=0;
            if(++debt==PAL_CYCLES){cia1.mainsPulse();cia2.mainsPulse();}
            if(!ba||write)break;
            stalls++;
        }
    }
    private void advance(int cycles){while(cycles-->0)cycle(false);}
    private void instruction(){
        running=true;
        cpu.step(sampledIrq);
        running=false;
        if(cpu.shortBranch)sampledIrq=priorIrq;
    }
    // Wait for the ROM LOAD subroutine to return before typing RUN or LIST.
    // Watching the return address also handles missing files and STOP.
    private void followLoad(){
        if(loadReturn<0){
            if(cpu.pc!=0xffd5 || (port&2)==0 || ultimax() || ram[0xba]!=8)return;
            loadSp=(cpu.sp+2)&255;
            int lo=ram[256+((cpu.sp+1)&255)]&255;
            loadReturn=(1+lo+((ram[256+loadSp]&255)<<8))&65535;
        }else if(cpu.pc==loadReturn && cpu.sp==loadSp){
            if((cpu.p&Cpu.C)!=0)afterLoad=null;
            else resumeAt=frames+4;
            loadReturn=-1;
        }
    }
    void frame() {
        if(hold==0){
            if(simulated!=0){ simulated=0; hold=2; }
            else if(!queue.isEmpty()){ simulated=queue.removeFirst(); hold=2; }
        }
        if(hold>0) hold--;
        cia1.keys=held|simulated;
        if((cia1.keys&Long.MIN_VALUE)!=0 && enhanced && !rom.custom)extensions.stopInput();
        sid.count=0;stalls=0;
        while(debt<PAL_CYCLES) {
            if(transferPC>=0||cpu.pc==0xffd5)observeLoader();
            if(afterLoad!=null && resumeAt==0)followLoad();
            if((cpu.pc==0xffd5 || cpu.pc==0xffd8) && (port&2)!=0 && !ultimax() && ram[0xba]==8 && !drive.serial && drive.iec.unit==null && !cpu.jam){
                drive.call(this);advance(12);
            } else if((cpu.pc==Basic.BEGIN || cpu.pc==Basic.DISPATCH) && !rom.custom && enhanced &&
                    basicMapped() && !cpu.jam && extensions.handle())advance(16);
            else instruction();
        }
        debt-=PAL_CYCLES;frames++;
        if(pending!=null && frames>=(serialLaunch && drive.iec.unit!=null?95:20) && (frames>=180 || (frames%5==0 && screen().contains("READY.")))) {
            boolean serial=serialLaunch;
            cancelInput();
            if(serial){
                type("LOAD\""+pending.name+"\",8,1\n");
                if(autoRun)afterLoad=pending.command();
            }else pending.install(this,autoRun);
            pending=null;
        }
        if(afterLoad!=null && resumeAt>0 && frames>=resumeAt){
            type(afterLoad+"\n");afterLoad=null;resumeAt=0;
        }
    }
    int batch(boolean turbo){
        int count=1;frame();
        while(turbo&&count<4&&loading()&&!cpu.jam){frame();count++;}
        return count;
    }
    void put16(int i,int v) {ram[i]=(byte)v;ram[i+1]=(byte)(v>>8);}
    int get16(int i) {return (ram[i]&255)|((ram[i+1]&255)<<8);}
    String screen(){
        StringBuilder text=new StringBuilder();
        for(int i=0;i<1000;i++){
            int c=ram[1024+i]&127;
            text.append((char)(c<32?c+64:c>95?' ':c));
            if(i%40==39) text.append('\n');
        }
        return text.toString();
    }
    void timing(StateIO s)throws java.io.IOException{
        cpu.delayedI=s.range(cpu.delayedI,-1,4);
        sampledIrq=s.b(sampledIrq);
        stalls=s.i(stalls);
        vic.timing(s);cia1.timing(s);cia2.timing(s);
        if(s.reading){StateIO.require(debt>=0&&debt<63);column=debt;}
    }
    void oldTiming(){
        // P64S v1 had no sub-line pipeline. Start at the boundary, leaving
        // all CPU registers, peripherals, complete pixels and media intact.
        cia1.resumeLegacy();cia2.resumeLegacy();
        debt=column=0;sampledIrq=cia1.irq||vic.irq;
    }
    // Frames and the VIC pixel buffer are shared with the gallery preview.
    void state(StateIO s)throws java.io.IOException{
        s.bytes(ram);s.bytes(colors);enhanced=s.b(enhanced);
        ddr=s.i(ddr);output=s.i(output);if(s.reading)updatePort();
        debt=s.i(debt);hold=s.i(hold);simulated=s.l(simulated);held=s.l(held);nmiLine=s.b(nmiLine);
        int n=s.range(queue.size(),0,8192);
        if(s.reading){queue.clear();while(n-->0)queue.addLast(s.l(0));}
        else for(long key:queue)s.l(key);
        programName=s.str(programName);
        if(s.b(pending!=null)){
            String title=s.str(s.reading?null:pending.name);
            byte[] data=s.blob(s.reading?null:pending.prg,65538);
            if(s.reading){StateIO.require(data!=null);pending=new Media.Program(title,data);}
        }else if(s.reading)pending=null;
        autoRun=s.b(autoRun);serialLaunch=s.b(serialLaunch);afterLoad=s.str(afterLoad);
        loadReturn=s.i(loadReturn);loadSp=s.i(loadSp);resumeAt=s.l(resumeAt);
        if(s.b(cart!=null)){
            String title=s.str(s.reading?null:cart.name);
            byte[] bytes=s.blob(s.reading?null:cart.image,Cartridge.MAX);
            if(s.reading){StateIO.require(bytes!=null);cart=new Cartridge(bytes,title);}
            cart.state(s);
        }else if(s.reading)cart=null;
        cpu.state(s);cia1.state(s);cia2.state(s);vic.state(s);sid.state(s);
        drive.state(s);extensions.state(s);
    }
}
