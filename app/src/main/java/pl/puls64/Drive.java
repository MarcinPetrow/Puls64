// SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
// SPDX-License-Identifier: GPL-3.0-or-later

package pl.puls64;

import java.io.IOException;
import java.util.List;

/**
 * Device 8 with a serial endpoint and optional KERNAL LOAD/VERIFY/SAVE shortcut.
 * The engine thread owns writes. The UI can read an immutable current state.
 */
final class Drive {
    interface Storage {void commit(State state) throws IOException;}
    static final class State {
        final Disk disk;
        final boolean changed;
        State(Disk disk,boolean changed){this.disk=disk;this.changed=changed;}
    }
    volatile State state=new State(null,false);
    volatile String message="";
    volatile int sequence;
    final Dos1541 dos=new Dos1541(this);
    final Iec iec=new Iec(dos);
    volatile boolean serial;
    void hardware(byte[] rom){
        Unit1541 next=rom==null?null:new Unit1541(rom,state.disk);
        iec.reset();iec.unit=next;serial=next!=null;
    }
    int mediaGeneration;
    Storage storage;
    static final int MAX_SIDES=16;
    // A library disk is private to the game. Persistent BASIC media stay parked.
    static final class Pack {
        final State[] sides;
        final String[] names;
        final int index;
        final State parked;
        Pack(State[] sides,String[] names,int index,State parked){
            this.sides=sides;this.names=names;this.index=index;this.parked=parked;
        }
        boolean dirty(){
            for(State s:sides)if(s.changed)return true;
            return false;
        }
    }
    volatile Pack pack;
    State persistent(){Pack p=pack;return p==null?state:p.parked;}
    void begin(List<Disk> disks,List<String> names,int index){
        State[] sides=new State[disks.size()];
        for(int i=0;i<sides.length;i++)sides[i]=new State(disks.get(i),false);
        Pack p=new Pack(sides,names.toArray(new String[0]),index,persistent());
        state=sides[index];pack=p;changedMedium();
    }
    void select(int index){
        Pack p=pack;
        if(p==null||index<0||index>=p.sides.length||index==p.index)return;
        state=p.sides[index];pack=new Pack(p.sides,p.names,index,p.parked);changedMedium();
    }
    void leaveCleanGame(){if(pack!=null&&!pack.dirty())leave();}
    void leave(){
        Pack p=pack;
        if(p!=null){state=p.parked;pack=null;changedMedium();}
    }
    void keepPersistent(State disk){
        Pack p=pack;
        if(p!=null)pack=new Pack(p.sides,p.names,p.index,disk);
    }
    private void changedMedium(){
        mediaGeneration++;
        if(iec.unit!=null)iec.unit.exchange(state.disk);else iec.reset();
        message="";sequence++;
    }
    void commit(State next) throws IOException {
        Pack p=pack;
        if(p!=null){
            State[] sides=p.sides.clone();sides[p.index]=next;
            String[] names=p.names.clone();
            if(state.disk!=next.disk&&!next.changed)names[p.index]=next.disk==null?"Pusta":next.disk.title;
            pack=new Pack(sides,names,p.index,p.parked);
        }else if(storage!=null)storage.commit(next);
        state=next;
    }
    void mount(Disk disk) throws IOException {
        commit(new State(disk,false));changedMedium();
    }
    void exported(State snapshot) throws IOException{
        if(state==snapshot && state.changed)commit(new State(state.disk,false));
    }
    boolean busy(){return iec.busy || dos.pendingFiles>0;}
    void status(String msg){message=msg;sequence++;}
    private String name(Machine m){
        int len=m.ram[0xb7]&255,pos=m.get16(0xbb);
        byte[] raw=new byte[len];
        for(int i=0;i<len;i++)raw[i]=(byte)m.read((pos+i)&0xffff);
        return Disk.decode(raw,0,len);
    }
    private void fail(Machine m,int error,int st,String msg){
        m.ram[0x90]=(byte)st;m.cpu.a=m.cpu.nz(error);m.cpu.flag(Cpu.C,true);
        status(msg);m.cpu.ret();
    }
    void call(Machine m){
        Cpu c=m.cpu;
        boolean saving=c.pc==0xffd8,verify=!saving && c.a!=0;
        Disk disk=state.disk;
        if(disk==null){dos.error(74);fail(m,5,128,"Stacja 8 jest pusta.");return;}
        String file=name(m);
        if(file.isEmpty()){dos.error(34);fail(m,8,0,"Brak nazwy pliku.");return;}
        int address=c.x+(c.y<<8);
        if(saving){
            int start=m.get16(c.a),end=address==0?65536:address;
            if(start<2 || end<=start){fail(m,7,1,"Błędny zakres pamięci.");return;}
            byte[] data=new byte[end-start+2];
            data[0]=(byte)start;data[1]=(byte)(start>>8);
            System.arraycopy(m.ram,start,data,2,end-start);
            try{
                Disk next=disk.save(file,data);
                commit(new State(next,true));status("Zapisano "+file+" na dyskietce.");
            }catch(IllegalArgumentException ex){
                dos.error(ex instanceof Disk.ExistingFile?63:disk.writable?25:26);
                fail(m,ex instanceof Disk.ExistingFile?2:7,1,ex.getMessage());return;
            }catch(IOException ex){
                dos.error(25);fail(m,7,1,"Nie udało się zapisać obrazu w telefonie.");return;
            }
        } else {
            Media.Program f=disk.load(file);
            if(f==null){dos.error(62);fail(m,4,0,"Nie znaleziono pliku "+file+".");return;}
            int start=m.ram[0xb9]==0?address:f.start;
            int end=start+f.prg.length-2;
            if(start<2 || end>65536){fail(m,4,2,"Program nie mieści się w pamięci.");return;}
            c.x=end&255;c.y=(end>>8)&255;
            if(verify){
                for(int i=start;i<end;i++) if(m.ram[i]!=f.prg[i-start+2]){
                    status("VERIFY • dane w pamięci są inne niż w pliku.");
                    m.ram[0x90]=16;
                    // Open ROMs' command handler only checks carry, not READST.
                    int caller=(m.ram[256+((c.sp+2)&255)]&255);
                    if(!m.rom.custom && caller>=160 && caller<192){
                        c.a=c.nz(28);c.flag(Cpu.C,true);
                    } else {c.a=c.nz(0);c.flag(Cpu.C,false);}
                    c.ret();return;
                }
                status("VERIFY • "+file+" zgodny z pamięcią.");
            }else{
                System.arraycopy(f.prg,2,m.ram,start,end-start);
                if(start==2049)m.extensions.reset();
                status(f.name.equals("$")?"Wpisz LIST, aby zobaczyć katalog.":"Wczytano "+f.name+".");
            }
            m.put16(0xae,end);
        }
        dos.ok();m.ram[0x90]=0;c.a=c.nz(0);c.flag(Cpu.C,false);c.ret();
    }
    private State medium(StateIO s,State from)throws IOException{
        byte[] raw=s.blob(s.reading||from.disk==null?null:from.disk.image(),220000);
        boolean changed=s.b(!s.reading&&from.changed);
        StateIO.require(!changed||raw!=null);
        return s.reading?new State(raw==null?null:Disk.open(raw),changed):from;
    }
    void peripherals(StateIO s)throws IOException{
        Pack p=pack;
        int n=s.range(p==null?0:p.sides.length,0,MAX_SIDES);
        if(n>0){
            int index=s.range(s.reading?0:p.index,0,n-1);
            State parked=medium(s,s.reading?null:p.parked);
            State[] sides=new State[n];String[] names=new String[n];
            for(int i=0;i<n;i++){
                names[i]=s.str(s.reading?null:p.names[i]);StateIO.require(names[i]!=null);
                sides[i]=i==index?state:medium(s,s.reading?null:p.sides[i]);
            }
            if(s.reading)pack=new Pack(sides,names,index,parked);
        }
        Unit1541 unit=iec.unit;
        byte[] firmware=s.blob(unit==null?null:unit.rom,16384);
        if(firmware!=null){
            StateIO.require(serial);
            if(s.reading)iec.unit=unit=new Unit1541(firmware,state.disk);
            unit.state(s);
        }
    }
    void state(StateIO s)throws IOException{
        byte[] image=s.blob(s.reading||state.disk==null?null:state.disk.image(),220000);
        boolean changed=s.b(state.changed);
        if(s.reading)state=new State(image==null?null:Disk.open(image),changed);
        message=s.str(message);sequence=s.i(sequence);serial=s.b(serial);mediaGeneration=s.i(mediaGeneration);
        dos.state(s);iec.state(s);
    }
}
