// SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
// SPDX-License-Identifier: GPL-3.0-or-later

package pl.puls64;

import java.io.*;
import java.util.*;
import java.util.zip.*;

/** Read-only import. Member names are display data and are never filesystem paths. */
final class GameFiles {
    static final int MAX_FILE=8<<20, MAX_TOTAL=16<<20, MAX_ENTRIES=256;
    final List<Item> items=new ArrayList<>();
    final List<String> problems=new ArrayList<>();
    private int used;
    private final List<Disk> disks=new ArrayList<>();
    private final List<String> diskNames=new ArrayList<>();
    static final class Item {
        final String path,format,title,detail;
        final Cartridge cart;
        private List<Disk> disks;
        private List<String> paths;
        int side=-1;
        boolean isDisk(){return side>=0;}
        int sides(){return isDisk()?Math.min(Drive.MAX_SIDES,disks.size()-group()):0;}
        int group(){return side/Drive.MAX_SIDES*Drive.MAX_SIDES;}
        int number(){return side-group()+1;}
        Disk disk(){return disks.get(side);}
        void launch(Machine m,boolean run){
            if(isDisk()){
                int first=group(),last=first+sides();
                m.drive.begin(disks.subList(first,last),paths.subList(first,last),side-first);
                m.openDisk(program,run);
            }else if(cart!=null)m.insert(cart);else m.open(program,run);
        }
        final Media.Program program;
        Item(String path,String type,Media.Program program,Cartridge cart){
            this.path=path;this.format=type;this.program=program;this.cart=cart;
            title=cart!=null?cart.name:program.name;
            detail=cart!=null?cart.model:String.format(Locale.ROOT,"$%04X  ·  %s",program.start,program.command());
        }
        byte[] bytes(){return cart!=null?cart.image:program.prg;}
        void start(Machine m){launch(m,true);}
        boolean matches(String query){
            return (title+" "+path+" "+format+" "+detail).toUpperCase(Locale.ROOT).replace('Ł','L')
                .contains(query.trim().toUpperCase(Locale.ROOT).replace('Ł','L'));
        }
    }
    static boolean zip(String name,byte[] b){
        return name.toLowerCase(Locale.ROOT).endsWith(".zip")||
            b.length>=4&&b[0]==80&&b[1]==75&&b[2]==3&&b[3]==4;
    }
    private static String extension(String name){
        return name.substring(name.lastIndexOf('.')+1).toUpperCase(Locale.ROOT);
    }
    private static boolean playable(String name){
        if(name.lastIndexOf('.')<1||name.startsWith("._"))return false;
        switch(extension(name)){
            case "CRT":case "PRG":case "P00":case "BAS":case "D64":case "T64":return true;
            default:return false;
        }
    }
    private void add(Item item)throws IOException{
        used+=item.bytes().length;
        if(items.size()>=MAX_ENTRIES||used>MAX_TOTAL)
            throw new IOException("Za dużo danych. Wybierz mniejszy zestaw gier.");
        items.add(item);
    }
    private void decode(String path,String name,byte[] data)throws IOException{
        String type=extension(name);
        if("CRT".equals(type)||Cartridge.matches(data)){
            add(new Item(path,"CRT",null,new Cartridge(data,name)));
        }else if("D64".equals(type)){
            Disk disk=Disk.open(data);
            int side=disks.size();
            disks.add(disk);diskNames.add(path);
            for(Media.Program program:disk.programs){
                Item item=new Item(path,"D64",program,null);
                item.disks=disks;item.paths=diskNames;item.side=side;
                add(item);
            }
        }else{
            for(Media.Program program:Media.parse(name,data))
                add(new Item(path,type,program,null));
        }
    }
    static GameFiles read(String name,byte[] data)throws IOException{
        GameFiles game=new GameFiles();
        if(data.length>MAX_FILE)throw new IOException("Maksymalny rozmiar pliku to 8 MiB.");
        if(zip(name,data))game.archive(data);
        else game.decode(name,name,data);
        if(game.items.isEmpty()&&!game.disks.isEmpty())
            throw new IOException("Nie ma tu programu startowego. Dodatkową dyskietkę otwórz przez Stację 8.");
        if(game.items.isEmpty())throw new IOException(game.problems.isEmpty()?
            "Brak programów w ZIP. Wybierz archiwum z plikami PRG, CRT, BAS, P00, D64 lub T64.":
            "Nie można otworzyć programów. "+game.problems.get(0));
        return game;
    }
    private static int u16(byte[] b,int at){return (b[at]&255)|((b[at+1]&255)<<8);}
    // ZipInputStream can otherwise accept a truncated archive without a directory.
    private static int directory(byte[] b)throws IOException{
        for(int p=b.length-22;p>=Math.max(0,b.length-65557);p--){
            if(u16(b,p)!=0x4b50||u16(b,p+2)!=0x0605||p+22+u16(b,p+20)!=b.length)continue;
            int n=u16(b,p+10);
            if(u16(b,p+4)!=0||u16(b,p+6)!=0||u16(b,p+8)!=n)
                throw new IOException("Wybierz jednoczęściowy ZIP.");
            if(n>MAX_ENTRIES)throw new IOException("ZIP może zawierać do 256 wpisów.");
            long start=u16(b,p+16)+65536L*u16(b,p+18);
            long length=u16(b,p+12)+65536L*u16(b,p+14);
            if(start+length!=p||length<n*46L)break;
            int q=(int)start;
            for(int i=0;i<n;i++){
                if(q+46>p||u16(b,q)!=0x4b50||u16(b,q+2)!=0x0201)throw new IOException("Uszkodzony katalog ZIP.");
                if((u16(b,q+8)&1)!=0)throw new IOException("Wybierz ZIP bez hasła.");
                q+=46+u16(b,q+28)+u16(b,q+30)+u16(b,q+32);
            }
            if(q==p)return n;
            break;
        }
        throw new IOException("Niepełne lub uszkodzone archiwum ZIP.");
    }
    private void archive(byte[] data)throws IOException{
        int expected=directory(data),count=0,total=0;
        byte[] buffer=new byte[8192];
        try(ZipInputStream zip=new ZipInputStream(new ByteArrayInputStream(data))){
            ZipEntry entry;
            while((entry=zip.getNextEntry())!=null){
                if(++count>expected)throw new IOException("Błędna liczba wpisów ZIP.");
                String path=entry.getName().replace('\\','/');
                if(path.length()>512||path.startsWith("/")||("/"+path+"/").contains("/../")||
                    path.matches(".*[\\p{Cntrl}\\u202A-\\u202E\\u2066-\\u2069].*"))
                    throw new IOException("Niedozwolona nazwa wpisu ZIP.");
                String name=path.substring(path.lastIndexOf('/')+1);
                boolean use=!entry.isDirectory()&&!path.startsWith("__MACOSX/")&&playable(name);
                ByteArrayOutputStream body=use?new ByteArrayOutputStream():null;
                int size=0;
                for(int n;(n=zip.read(buffer))!=-1;){
                    if((total+=n)>MAX_TOTAL)throw new IOException("Po rozpakowaniu ZIP przekracza 16 MiB.");
                    size+=n;
                    if(use&&size<=Cartridge.MAX)body.write(buffer,0,n);
                }
                zip.closeEntry();
                if(!use)continue;
                if(size>Cartridge.MAX){problems.add(path+" • Za duży plik gry.");continue;}
                try{decode(path,name,body.toByteArray());}
                catch(IllegalArgumentException ex){problems.add(path+" • "+ex.getMessage());}
            }
        }catch(ZipException|EOFException|IllegalArgumentException ex){
            throw new IOException("Nie można odczytać ZIP. Sprawdź jego zawartość i kompresję.",ex);
        }
        if(count!=expected)throw new IOException("Niepełne archiwum ZIP.");
    }
}
