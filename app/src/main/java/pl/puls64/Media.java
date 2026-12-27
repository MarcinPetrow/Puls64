// SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
// SPDX-License-Identifier: GPL-3.0-or-later

package pl.puls64;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/** Host-side quick loader. D64 handling is shared with the mounted drive. */
final class Media {
    static final class Program {
        final String name;
        final byte[] prg;
        final int start;
        Program(String name,byte[] data){
            if(data.length<3 || data.length>65538) bad("Nieprawidłowy rozmiar PRG.");
            start=word(data,0);
            if(start<2 || start+data.length-2>65536) bad("Program wykracza poza pamięć C64.");
            this.name=name;this.prg=data;
        }
        String command(){return start==0x801?"RUN":"SYS "+start;}
        String caption(){return String.format(Locale.ROOT,"%s   ·   $%04X   ·   %d B",name,start,prg.length-2);}
        void install(Machine m,boolean run){
            System.arraycopy(prg,2,m.ram,start,prg.length-2);
            int end=start+prg.length-2;
            if(start==2049){
                m.put16(43,start);
                for(int addr:new int[]{45,47,49,174}) m.put16(addr,end);
                m.extensions.reset();
            }
            if(run) m.type(command()+"\n");
        }
    }
    static byte[] saveBasic(Machine m) {
        int start=m.get16(43),end=m.get16(45);
        if(start!=2049 || end<=start+2 || end>0xd000)
            throw new IllegalStateException("W pamięci nie ma programu BASIC do zapisu.");
        byte[] prg=new byte[end-start+2];
        prg[0]=1;prg[1]=8;System.arraycopy(m.ram,start,prg,2,end-start);
        return prg;
    }
    static byte[] limited(InputStream in,int max) throws IOException {
        if(in==null) throw new IOException("Nie można otworzyć pliku.");
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        byte[] buf=new byte[4096];
        for(int n;(n=in.read(buf))!=-1;) {
            if(out.size()+n>max) throw new IOException("Za duży plik.");
            out.write(buf,0,n);
        }
        return out.toByteArray();
    }
    static Roms romZip(InputStream in) throws IOException {
        byte[] basic=null,kernal=null,font=null;
        try(ZipInputStream zip=new ZipInputStream(in)) {
            int entries=0,bytes=0;
            for(ZipEntry e;(e=zip.getNextEntry())!=null;) {
                if(++entries>48) bad("Za dużo plików w ZIP.");
                String name=e.getName().toLowerCase(Locale.ROOT);
                name=name.substring(name.lastIndexOf('/')+1);
                byte[] data=limited(zip,256*1024);
                if((bytes+=data.length)>1024*1024) bad("Za duże archiwum ROM.");
                if(e.isDirectory()||name.startsWith("."))continue;
                if(name.startsWith("basic") && basic==null) basic=data;
                else if(name.startsWith("kernal") && kernal==null) kernal=data;
                else if((name.startsWith("chargen")||name.startsWith("characters")) && font==null)font=data;
            }
        }
        if(basic==null || kernal==null || font==null) bad("W ZIP brakuje BASIC, KERNAL lub CHARGEN.");
        return new Roms(basic,kernal,font,true);
    }
    private static void bad(String s){throw new IllegalArgumentException(s);}
    private static int u(byte[] b,int index){return b[index]&255;}
    private static int word(byte[] b,int i){return u(b,i)+(u(b,i+1)<<8);}
    private static String label(byte[] b,int off){
        StringBuilder s=new StringBuilder();
        for(int i=off;i<off+16;i++) {
            int c=u(b,i); if(c==0||c==160)break;
            if(c>=193 && c<=218)c-=128;
            s.append(c>=32&&c<=95?(char)c:'?');
        }
        return s.toString().trim();
    }
    private static boolean starts(byte[] b,String sig) {
        if(b.length<sig.length())return false;
        for(int i=0;i<sig.length();i++)if(u(b,i)!=sig.charAt(i))return false;
        return true;
    }
    static ArrayList<Program> parse(String name,byte[] b) {
        String lower=name.toLowerCase(Locale.ROOT);
        ArrayList<Program> files=new ArrayList<>();
        if(lower.endsWith(".bas"))files.add(new Program(name,BasicText.compile(BasicText.source(b))));
        else if(lower.endsWith(".d64")) files.addAll(Disk.open(b).programs);
        else if(lower.endsWith(".t64")) tape(b,files);
        else if(lower.endsWith(".p00") || starts(b,"C64File\0")) {
            if(!starts(b,"C64File\0")||b.length<29) bad("Uszkodzony nagłówek P00.");
            files.add(new Program(label(b,8),Arrays.copyOfRange(b,26,b.length)));
        } else if(lower.endsWith(".prg")||!lower.contains(".")) files.add(new Program(name,b));
        else bad("Wybierz plik BAS, PRG, P00, D64 lub T64.");
        if(files.isEmpty())bad("Brak dostępnych programów PRG w obrazie.");
        return files;
    }
    private static void tape(byte[] b,ArrayList<Program> files){
        if(b.length<96 || (!starts(b,"C64")&&!starts(b,"C64S")))bad("Nieprawidłowy obraz T64.");
        int n=Math.min(512,word(b,34));
        for(int i=0;i<n;i++) {
            int e=64+i*32; if(e+32>b.length)break;
            if(u(b,e)!=1) continue;
            int start=word(b,e+2),end=word(b,e+4),size=end-start;
            long off=word(b,e+8)+65536L*word(b,e+10);
            if(start<2||off<64 || size<=0 || off+size>b.length)continue;
            byte[] data=new byte[size+2];data[0]=b[e+2];data[1]=b[e+3];
            System.arraycopy(b,(int)off,data,2,size);
            files.add(new Program(label(b,e+16),data));
            if(files.size()>=144) return;
        }
    }
    private Media(){}
}
