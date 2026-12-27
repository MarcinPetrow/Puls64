// SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
// SPDX-License-Identifier: GPL-3.0-or-later

package pl.puls64;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Locale;

/**
 * File and block operations of device 8. Both the serial endpoint and Open ROMs
 * BASIC extensions use these same channels. No drive ROM or 1541 CPU required.
 * Only CLOSE commits a sequential file, in one copy-on-write transaction.
 */
final class Dos1541 {
    static final int EOI=256, EMPTY=-1;
    private static final int CAPACITY=664*254;
    private static final class Channel {
        byte[] source;
        int offset;
        boolean block,seq,overflow;
        String target;
        ByteArrayOutputStream pending;
        Channel(byte[] data){source=data;}
    }
    private final Channel[] channels=new Channel[16];
    private final Drive drive;
    private final ByteArrayOutputStream command=new ByteArrayOutputStream();
    private boolean commandTooLong;
    volatile String message;
    volatile int pendingFiles;
    private int code;
    Dos1541(Drive drive){this.drive=drive;reset();}
    void reset(){
        Arrays.fill(channels,null);pendingFiles=0;
        command.reset();commandTooLong=false;
        status(73,"CBM DOS V2.6 1541",0,0);
    }
    int code(){return code;}
    private void status(int number,String text,int track,int sector){
        code=number;
        message=String.format(Locale.ROOT,"%02d,%s,%02d,%02d",number,text,track,sector);
        channels[15]=new Channel((message+"\r").getBytes(StandardCharsets.US_ASCII));
    }
    void ok(){status(0,"OK",0,0);}
    void error(int number){
        String text;
        switch(number){
            case 25:text="WRITE ERROR";break;
            case 26:text="WRITE PROTECT ON";break;
            case 30:case 31:case 32:case 33:case 34:text="SYNTAX ERROR";break;
            case 60:text="WRITE FILE OPEN";break;
            case 61:text="FILE NOT OPEN";break;
            case 62:text="FILE NOT FOUND";break;
            case 63:text="FILE EXISTS";break;
            case 64:text="FILE TYPE MISMATCH";break;
            case 70:text="NO CHANNEL";break;
            case 72:text="DISK FULL";break;
            case 74:text="DRIVE NOT READY";break;
            default:text="ERROR";break;
        }
        status(number,text,0,0);
    }
    private boolean busy(String name){
        for(Channel ch:channels)if(ch!=null && ch.pending!=null && Disk.fileName(ch.target).equals(name))return true;
        return false;
    }
    private static String normalize(String s) {
        return s.replace("\r","").trim().toUpperCase(Locale.ROOT);
    }
    void open(int sa,String spec) {
        String file=normalize(spec);
        openChannel(sa,file);
        if(code>0 && (sa==1 || file.endsWith(",W") || file.endsWith(",A")))reportWriteError();
    }
    private void reportWriteError(){
        String reason;
        switch(code){
            case 26:reason="Plik lub dyskietka są chronione.";break;
            case 63:reason="Plik już istnieje. Wybierz inną nazwę.";break;
            case 72:reason="Dyskietka jest pełna.";break;
            case 74:reason="Brak dyskietki.";break;
            default:reason=message;
        }
        drive.status("Nie zapisano pliku. "+reason);
    }
    private void openChannel(int sa,String file){
        if(sa==15){
            if(!file.isEmpty())execute(file);
            return;
        }
        if(channels[sa]!=null && channels[sa].pending!=null){error(60);return;}
        channels[sa]=null;
        if(file.startsWith("#")){
            int number=0;
            if(file.length()>1){
                try{number=Integer.parseInt(file.substring(1));}catch(NumberFormatException ex){error(30);return;}
                if(number<0||number>=5){error(70);return;}
            }
            Channel buffer=new Channel(new byte[256]);buffer.block=true;
            buffer.source[0]=(byte)number;channels[sa]=buffer;ok();return;
        }
        Disk disk=drive.state.disk;
        if(disk==null){error(74);return;}
        if(file.startsWith("$")){
            channels[sa]=new Channel(disk.load(file).prg);ok();return;
        }
        String[] parts=file.split(",",-1);
        String name=parts[0].trim();
        boolean writing=sa==1,append=false,seq=sa>1,typed=sa<2;
        for(int i=1;i<parts.length;i++){
            switch(parts[i].trim()){
                case "P": case "PRG":seq=false;typed=true;break;
                case "S": case "SEQ":seq=true;typed=true;break;
                case "W":writing=true;break;
                case "A":writing=true;append=true;break;
                case "R":writing=false;break;
                case "":break;
                default:error(33);return;
            }
        }
        if(!writing){
            Disk.Entry f=disk.find(name);
            if(f==null){error(62);return;}
            if(busy(f.name)){error(60);return;}
            if(typed && f.seq!=seq){error(64);return;}
            channels[sa]=new Channel(f.data);ok();return;
        }
        if(!disk.writable){error(26);return;}
        String target;
        try{target=Disk.fileName(name);}catch(IllegalArgumentException ex){error(33);return;}
        if(busy(target)){error(60);return;}
        Disk.Entry existing=disk.find(target);
        if(append && existing==null){error(62);return;}
        if(existing!=null){
            if(!append && !name.startsWith("@")){error(63);return;}
            if(existing.locked){error(26);return;}
            if(existing.seq!=seq){error(64);return;}
        }
        Channel out=new Channel(null);out.target=append?"@0:"+target:name;
        out.seq=seq;out.pending=new ByteArrayOutputStream();
        if(append)out.pending.write(existing.data,0,existing.data.length);
        channels[sa]=out;pendingFiles++;ok();
    }
    void write(int sa,int value){
        if(sa==15){
            if(value==13)finishCommand();
            else if(command.size()<255)command.write(value);
            else commandTooLong=true;
            return;
        }
        Channel ch=channels[sa];
        if(ch==null){if(code==0)error(61);return;}
        if(ch.block){ch.source[ch.offset++&255]=(byte)value;ch.offset&=255;return;}
        if(ch.pending==null){error(61);return;}
        if(ch.pending.size()>=CAPACITY){if(!ch.overflow)error(72);ch.overflow=true;return;}
        ch.pending.write(value);
    }
    void finishCommand(){
        if(commandTooLong)error(32);
        else if(command.size()>0)execute(new String(command.toByteArray(),StandardCharsets.ISO_8859_1));
        command.reset();commandTooLong=false;
    }
    void close(int sa){
        if(sa==15){
            for(int i=0;i<15;i++)close(i);
            command.reset();commandTooLong=false;return;
        }
        Channel ch=channels[sa];channels[sa]=null;
        if(ch==null || ch.pending==null)return;
        pendingFiles--;
        if(ch.overflow){error(72);reportWriteError();return;}
        Disk d=drive.state.disk;
        if(d==null){error(74);return;}
        try{
            Disk next=d.store(ch.target,ch.pending.toByteArray(),ch.seq);
            drive.commit(new Drive.State(next,true));
            drive.status("Zapisano "+Disk.fileName(ch.target)+" na dyskietce.");
            ok();
        }catch(Disk.ExistingFile ex){error(63);reportWriteError();}
        catch(IllegalArgumentException ex){error(ch.seq?72:25);reportWriteError();}
        catch(IOException ex){error(25);drive.status("Błąd zapisu lokalnej kopii D64.");}
    }
    /** Low 8 bits are the byte, bit 8 marks the last byte. Peek until the receiver acknowledges. */
    int peek(int sa){
        Channel ch=channels[sa];
        if(ch==null || ch.source==null || ch.offset>=ch.source.length)return EMPTY;
        return (ch.source[ch.offset]&255)|(ch.offset==ch.source.length-1?EOI:0);
    }
    int read(int sa){
        int value=peek(sa);
        if(value==EMPTY)return EMPTY;
        Channel ch=channels[sa];ch.offset++;
        if(sa==15 && (value&EOI)!=0)ok();
        return value;
    }
    private void execute(String raw){
        String text=normalize(raw);
        if(text.equals("I")||text.equals("I0")||text.equals("UI")||text.equals("UJ")){
            reset();if(text.startsWith("I"))ok();return;
        }
        String[] v=text.split("[ :,]+");
        if(v.length==0){error(30);return;}
        boolean pointer=v[0].equals("B-P");
        boolean read=v[0].equals("U1")||v[0].equals("UA")||v[0].equals("B-R");
        if(v[0].equals("U2")||v[0].equals("UB")||v[0].equals("B-W")){error(26);return;}
        if((!pointer&&!read)||v.length!=(pointer?3:5)){error(30);return;}
        try{
            int sa=Integer.parseInt(v[1]);
            if(sa<0||sa>14||channels[sa]==null||!channels[sa].block){error(70);return;}
            Channel b=channels[sa];
            int pos=Integer.parseInt(v[2]);
            if(pointer){
                if(pos<0||pos>255){error(30);return;}
                b.offset=pos;ok();return;
            }
            Disk disk=drive.state.disk;
            if(disk==null || pos!=0){error(74);return;}
            int track=Integer.parseInt(v[3]),sector=Integer.parseInt(v[4]);
            try{b.source=disk.readSector(track,sector);}
            catch(IllegalArgumentException invalid){
                status(66,"ILLEGAL TRACK OR SECTOR",track&255,sector&255);return;
            }
            b.offset=v[0].equals("B-R")?1:0;
            ok();
        }catch(NumberFormatException invalid){error(30);}
    }
    void state(StateIO s)throws IOException{
        s.stream(command,255);commandTooLong=s.b(commandTooLong);
        message=s.str(message);pendingFiles=s.range(pendingFiles,0,15);code=s.i(code);
        for(int n=0;n<channels.length;n++){
            Channel c=channels[n];
            if(!s.b(c!=null)){if(s.reading)channels[n]=null;continue;}
            if(s.reading)c=channels[n]=new Channel(null);
            c.source=s.blob(c.source,220000);c.offset=s.i(c.offset);
            c.block=s.b(c.block);c.seq=s.b(c.seq);c.overflow=s.b(c.overflow);
            c.target=s.str(c.target);
            if(s.b(c.pending!=null)){
                if(s.reading)c.pending=new ByteArrayOutputStream();
                s.stream(c.pending,220000);
            }
        }
    }
}
