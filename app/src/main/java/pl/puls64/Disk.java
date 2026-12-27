// SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
// SPDX-License-Identifier: GPL-3.0-or-later

package pl.puls64;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.nio.charset.StandardCharsets;

/**
 * An immutable D64 image. Only standard, consistent 35-track images with
 * ordinary PRG and SEQ chains are writable. Changes are made on a new copy.
 */
final class Disk {
    static final class ExistingFile extends IllegalArgumentException {
        private static final long serialVersionUID=1L;
        ExistingFile(){super("Plik już istnieje. Użyj innej nazwy lub prefiksu @0:.");}
    }
    private static final int BLOCKS=683, BAM=17*21*256;
    private static final int[] FIRST=new int[44];
    static {
        for(int t=1;t<=42;t++) FIRST[t+1]=FIRST[t]+count(t);
    }
    private static int count(int t){return t<=17?21:t<=24?19:t<=30?18:17;}
    private static int u(byte[] b,int at){return b[at]&255;}
    private static int word(byte[] b,int at){return u(b,at)+256*u(b,at+1);}
    private static void put(byte[] b,int at,int v){b[at]=(byte)v;b[at+1]=(byte)(v>>8);}
    private static void require(boolean value,String msg){if(!value)throw new IllegalArgumentException(msg);}
    private static int sector(int track,int sec,int blocks) {
        require(track>=1 && track<=42 && sec>=0 && sec<count(track) && FIRST[track]+sec<blocks,
                "Nieprawidłowy sektor dyskietki.");
        return 256*(FIRST[track]+sec);
    }
    private static int bitPos(int track,int sec){return BAM+4*track+1+sec/8;}
    private static boolean free(byte[] b,int track,int sec){return (b[bitPos(track,sec)]&(1<<(sec&7)))!=0;}
    private static void mark(byte[] b,int track,int sec,boolean value){
        if(free(b,track,sec)==value)return;
        b[bitPos(track,sec)]^=1<<(sec&7);
        b[BAM+track*4]+=value?1:-1;
    }
    static String decode(byte[] b,int at,int len) {
        StringBuilder s=new StringBuilder(len);
        for(int i=at;i<at+len;i++){
            int c=u(b,i);if(c==0 || c==160)break;
            if(c>=193 && c<=218)c-=128;
            if(c>=97 && c<=122)c-=32;
            s.append(c>=32 && c<127?(char)c:'?');
        }
        return s.toString().trim();
    }
    private static String validate(String name){
        name=name.trim().toUpperCase(Locale.ROOT);
        require(name.length()>=1 && name.length()<=16,"Nazwa musi mieć od 1 do 16 znaków.");
        for(int i=0;i<name.length();i++){
            int c=name.charAt(i);
            require(c>=32 && c<=95 && "$@*?:,\"".indexOf(c)<0,"Niedozwolony znak w nazwie.");
        }
        return name;
    }
    private static void label(byte[] b,int off,String name) {
        Arrays.fill(b,off,off+16,(byte)160);
        byte[] s=name.getBytes(StandardCharsets.US_ASCII);System.arraycopy(s,0,b,off,s.length);
    }
    static Disk blank(String name){
        byte[] b=new byte[BLOCKS*256];
        b[BAM]=18;b[BAM+1]=1;b[BAM+2]=65;
        for(int t=1;t<=35;t++)for(int s=0;s<count(t);s++)mark(b,t,s,true);
        mark(b,18,0,false);mark(b,18,1,false);
        b[BAM+257]=(byte)255;
        Arrays.fill(b,BAM+144,BAM+171,(byte)160);
        label(b,BAM+144,validate(name));
        b[BAM+162]='6';b[BAM+163]='4';b[BAM+165]='2';b[BAM+166]='A';
        return new Disk(b);
    }

    private final byte[] bytes;
    final int freeBlocks,tracks;
    final boolean writable;
    final List<Media.Program> programs;
    static final class Entry {
        final String name;
        final boolean seq,locked;
        final byte[] data;
        private final int slot;
        private final int[] chain;
        Entry(String name,boolean seq,boolean locked,byte[] data,int slot,int[] chain) {
            this.name=name;this.seq=seq;this.locked=locked;
            this.data=data;this.slot=slot;this.chain=chain;
        }
        int blocks(){return chain.length;}
    }
    final List<Entry> files;
    final String title,id;
    private final List<Integer> directory=new ArrayList<>();
    private int vacant=-1;
    static Disk open(byte[] data){return new Disk(data.clone());}
    byte[] image(){return bytes.clone();}
    int errorCode(int t,int sec){
        int base=FIRST[tracks+1]*256;
        return bytes.length==base?1:bytes[base+FIRST[t]+sec]&255;
    }
    byte[] readSector(int track,int sec){
        int offset=sector(track,sec,FIRST[tracks+1]);
        return Arrays.copyOfRange(bytes,offset,offset+256);
    }
    private Disk(byte[] b){
        int n=0;
        for(int t=35;t<=42;t++)if(b.length==FIRST[t+1]*256 || b.length==FIRST[t+1]*257)n=t;
        require(n!=0,"Nieznany rozmiar D64. Wybierz obraz 35–42 ścieżek.");
        tracks=n;bytes=b;
        String diskName=decode(b,BAM+144,16);
        title=diskName.isEmpty()?"BEZ NAZWY":diskName;
        String diskId=decode(b,BAM+162,2);id=diskId.isEmpty()?"00":diskId;
        boolean safe=n==35 && b.length==BLOCKS*256 && u(b,BAM+2)==65 && b[BAM]==18 && b[BAM+1]==1;
        int available=0;
        for(int t=1;t<=35;t++){
            int bits=0;for(int s=0;s<count(t);s++) if(free(b,t,s))bits++;
            if(bits!=u(b,BAM+4*t))safe=false;
            if(t!=18)available+=bits;
        }
        freeBlocks=available;
        int max=FIRST[n+1];
        boolean[] seen=new boolean[max],dirSeen=new boolean[max];
        seen[BAM/256]=true;dirSeen[BAM/256]=true;
        ArrayList<Media.Program> list=new ArrayList<>();
        ArrayList<Entry> contents=new ArrayList<>();
        int track=18,sec=1;
        while(track!=0) {
            int d=sector(track,sec,max);
            require(!dirSeen[d/256] && directory.size()<18,"Błędny łańcuch katalogu D64.");
            if(track!=18 || seen[d/256])safe=false;
            dirSeen[d/256]=true;seen[d/256]=true;directory.add(d);
            for(int i=0;i<8;i++){
                int entry=d+32*i,kind=u(b,entry+2);
                if(kind==0){if(vacant<0)vacant=entry;continue;}
                boolean seq=(kind&15)==1;
                if((!seq && (kind&15)!=2) || (kind&128)==0){safe=false;continue;}
                if((kind&0x30)!=0)safe=false;
                int t=u(b,entry+3),s=u(b,entry+4);
                String name=decode(b,entry+5,16);
                try {
                    int[] blocks=new int[seq?max:259];int length=0;
                    require(t!=0,"Brak sektora początkowego.");
                    ByteArrayOutputStream data=new ByteArrayOutputStream();
                    boolean[] local=new boolean[max];
                    while(t!=0) {
                        int offset=sector(t,s,max);
                        require(!local[offset/256] && length<blocks.length,"Pętla bloku PRG.");
                        if(seen[offset/256] || t==18)safe=false;
                        local[offset/256]=true;seen[offset/256]=true;
                        blocks[length++]=t*256+s;
                        t=u(b,offset);s=u(b,offset+1);
                        int size=t==0?s-1:254;
                        require(size>=0 && (seq || data.size()+size<=65538),"Nieprawidłowa długość PRG.");
                        data.write(b,offset+2,size);
                    }
                    if(length!=word(b,entry+30)||name.isEmpty())safe=false;
                    byte[] content=data.toByteArray();
                    if(!seq)list.add(new Media.Program(name,content));
                    contents.add(new Entry(name,seq,(kind&64)!=0,content,entry,Arrays.copyOf(blocks,length)));
                }catch(IllegalArgumentException ex){safe=false;}
            }
            track=u(b,d);sec=u(b,d+1);
        }
        for(int t=1;t<=35;t++)for(int s=0;s<count(t);s++)
            if(seen[FIRST[t]+s] && free(b,t,s))safe=false;
        programs=Collections.unmodifiableList(list);
        files=Collections.unmodifiableList(contents);
        writable=safe;
    }
    private static boolean matches(String pattern,String name){
        for(int i=0;i<pattern.length();i++){
            char c=pattern.charAt(i);
            if(c=='*')return true;
            if(i>=name.length() || (c!='?' && c!=name.charAt(i)))return false;
        }
        return pattern.length()==name.length();
    }
    private static String stripDrive(String name){
        if(name.startsWith("0:"))return name.substring(2);
        if(name.startsWith(":"))return name.substring(1);
        return name;
    }
    private static String stripType(String s){
        if(s.endsWith(",P"))return s.substring(0,s.length()-2);
        if(s.endsWith(",PRG"))return s.substring(0,s.length()-4);
        return s;
    }
    Entry find(String name){
        String pattern=stripDrive(name.trim().toUpperCase(Locale.ROOT));
        for(Entry entry:files)if(matches(pattern,entry.name))return entry;
        return null;
    }
    Media.Program load(String name){
        String pattern=stripDrive(stripType(name.toUpperCase(Locale.ROOT).trim()));
        if(pattern.startsWith("$")){
            String filter=stripDrive(pattern.substring(1));
            if(filter.equals("0")||filter.isEmpty())filter="*";
            return listing(filter);
        }
        for(Media.Program f:programs)if(matches(pattern,f.name))return f;
        return null;
    }
    private static void line(ByteArrayOutputStream out,int no,String text){
        byte[] data=text.getBytes(StandardCharsets.US_ASCII);
        int next=2049+out.size()-2+5+data.length;
        out.write(next);out.write(next>>8);out.write(no);out.write(no>>8);
        out.write(data,0,data.length);out.write(0);
    }
    private Media.Program listing(String filter){
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        out.write(1);out.write(8);
        line(out,0,String.format(Locale.ROOT,"\"%-16s\" %s 2A",title,id));
        for(Entry entry:files){
            String name=entry.name;if(!matches(filter,name))continue;
            int blocks=entry.blocks();
            String indent=blocks<10?"   ":blocks<100?"  ":" ";
            line(out,blocks,indent+String.format(Locale.ROOT,"%-19s %s%s","\""+name+"\"",entry.seq?"SEQ":"PRG",entry.locked?"<":""));
        }
        line(out,freeBlocks,"BLOCKS FREE.");
        out.write(0);out.write(0);
        return new Media.Program("$",out.toByteArray());
    }
    static String fileName(String spec){
        return validate(stripDrive(stripType(spec.startsWith("@")?spec.substring(1):spec)));
    }
    Disk save(String spec,byte[] prg) {return store(spec,prg,false);}
    Disk store(String spec,byte[] prg,boolean seq) {
        require(writable,"Obraz tylko do odczytu. Utwórz nową dyskietkę.");
        boolean replace=spec.startsWith("@");
        String name=fileName(spec);
        if(!seq)new Media.Program(name,prg);
        require(prg.length<=664*254,"Dyskietka jest pełna.");
        byte[] b=bytes.clone();
        int slot=vacant;
        for(Entry file:files) if(file.name.equals(name)){
            if(!replace)throw new ExistingFile();
            slot=file.slot;require(!file.locked,"Plik jest zabezpieczony.");
            require(file.seq==seq,"Plik ma inny typ.");
            for(int code:file.chain)mark(b,code>>8,code&255,true);
            break;
        }
        if(slot<0) {
            int s=2;while(s<19 && !free(b,18,s))s++;
            require(s<19,"Katalog jest pełny.");
            int tail=directory.get(directory.size()-1);
            b[tail]=18;b[tail+1]=(byte)s;mark(b,18,s,false);
            slot=sector(18,s,BLOCKS);
            Arrays.fill(b,slot,slot+256,(byte)0);b[slot+1]=(byte)255;
        }
        Arrays.fill(b,slot+2,slot+32,(byte)0);
        b[slot+2]=(byte)(seq?129:130);label(b,slot+5,name);
        int written=0,last=slot+3,blocks=0;
        for(int t=1;t<=35 && (blocks==0||written<prg.length);t++){
            if(t==18)continue;
            for(int s=0;s<count(t) && (blocks==0||written<prg.length);s++){
                if(!free(b,t,s))continue;
                mark(b,t,s,false);blocks++;
                b[last]=(byte)t;b[last+1]=(byte)s;
                last=sector(t,s,BLOCKS);
                Arrays.fill(b,last,last+256,(byte)0);
                int chunk=Math.min(254,prg.length-written);
                System.arraycopy(prg,written,b,last+2,chunk);
                written+=chunk;b[last+1]=(byte)(chunk+1);
            }
        }
        require(blocks>0 && written==prg.length,"Dyskietka jest pełna.");
        put(b,slot+30,blocks);
        return new Disk(b);
    }
}
