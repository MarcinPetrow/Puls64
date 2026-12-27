// SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
// SPDX-License-Identifier: GPL-3.0-or-later

package pl.puls64;

import java.io.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.*;

/** Batch runner for user-supplied media. A running CPU alone never yields a pass. */
public final class Compatibility {
    private static final Pattern FILES=Pattern.compile("(?i).*\\.(prg|p00|bas|d64|t64|crt|zip)$");
    private static final Pattern ERROR=Pattern.compile("\\?[A-Z /]{2,24} ERROR");
    private static final int LIMIT=GameFiles.MAX_FILE;
    private static Path captures;
    private static int sequence;
    private static String clean(String s){
        s=s.replaceAll("[\\p{Cntrl}]+"," ").trim();
        if(s.length()>0 && "=+-@".indexOf(s.charAt(0))>=0)s="'"+s;
        return s;
    }
    private static String hash(byte[] raw)throws Exception{
        StringBuilder s=new StringBuilder();
        for(byte b:MessageDigest.getInstance("SHA-256").digest(raw))s.append(String.format(Locale.ROOT,"%02x",b&255));
        return s.toString();
    }
    private static Map<Integer,List<String>> script(Path file,int frames)throws IOException{
        Path keys=file.resolveSibling(file.getFileName()+".keys");
        Map<Integer,List<String>> events=new TreeMap<>();
        if(!Files.exists(keys))return events;
        if(!Files.isRegularFile(keys,LinkOption.NOFOLLOW_LINKS)||Files.size(keys)>65536)
            throw new IOException("invalid scenario file");
        for(String line:Files.readAllLines(keys,StandardCharsets.UTF_8)){
            line=line.trim();if(line.isEmpty()||line.startsWith("#"))continue;
            String[] pair=line.split("\\s+",2);
            int f=Integer.parseInt(pair[0]);
            if(pair.length!=2||f<1||f>frames)throw new IOException("invalid action or frame outside run: "+line);
            events.computeIfAbsent(f,k->new ArrayList<>()).add(pair[1].trim());
        }
        return events;
    }
    private static boolean expectation(String cmd){
        return cmd.startsWith("EXPECT ")||cmd.startsWith("EXPECT_RAM ")||cmd.startsWith("EXPECT_VIC ")||cmd.startsWith("EXPECT_PIXEL ");
    }
    private static int number(String s,int max){
        int n=s.startsWith("$")?Integer.parseInt(s.substring(1),16):Integer.parseInt(s);
        if(n<0||n>max)throw new IllegalArgumentException("number out of range: "+s);
        return n;
    }
    private static boolean matches(Machine m,String cmd){
        if(cmd.startsWith("EXPECT "))return m.screen().contains(cmd.substring(7));
        String[] parts=cmd.split("\\s+");
        if(parts[0].equals("EXPECT_RAM")&&parts.length==3)
            return (m.ram[number(parts[1],65535)]&255)==number(parts[2],255);
        // Inspect the latched register without acknowledging a collision or IRQ.
        if(parts[0].equals("EXPECT_VIC")&&parts.length==3)
            return m.vic.reg[number(parts[1],46)]==number(parts[2],255);
        if(parts[0].equals("EXPECT_PIXEL")&&parts.length==4){
            int x=number(parts[1],Vic.WIDTH-1),y=number(parts[2],Vic.HEIGHT-1);
            return m.vic.frame[y*Vic.WIDTH+x]==Vic.RGB[number(parts[3],15)];
        }
        throw new IllegalArgumentException("invalid check "+cmd);
    }
    private static void input(Machine m,String action,Path media)throws IOException{
        if(expectation(action))return;
        if(action.startsWith("SIDE ")){
            int side=number(action.substring(5).trim(),Drive.MAX_SIDES);
            if(side==0||m.drive.pack==null||side>m.drive.pack.sides.length)
                throw new IOException("unknown disk number");
            m.drive.select(side-1);return;
        }
        if(action.startsWith("MOUNT ")){
            String name=action.substring(6);
            if(!name.matches("(?i)[a-z0-9][a-z0-9_ .-]*\\.d64"))throw new IOException("invalid D64 name");
            Path image=media.resolveSibling(name);
            if(!Files.isRegularFile(image,LinkOption.NOFOLLOW_LINKS)||m.drive.busy())throw new IOException("cannot mount "+name);
            try(InputStream in=Files.newInputStream(image)){m.drive.mount(Disk.open(Media.limited(in,LIMIT)));}
            return;
        }
        if(action.startsWith("JOY1 ")||action.startsWith("JOY2 ")){
            int mask=0;
            for(String token:action.substring(5).trim().split("\\+")){
                switch(token){
                    case "UP":mask|=1;break;
                    case "DOWN":mask|=2;break;
                    case "LEFT":mask|=4;break;
                    case "RIGHT":mask|=8;break;
                    case "FIRE":mask|=16;break;
                    case "RELEASE":break;
                    default:throw new IllegalArgumentException("unknown joystick action "+token);
                }
            }
            if(action.startsWith("JOY1 "))m.cia1.joy1=mask;else m.cia1.joy2=mask;
        }else{
            long key=Keys.code(action);
            if(key==0)throw new IllegalArgumentException("unknown key "+action);
            m.press(key);
        }
    }
    private static String picture(Machine m)throws IOException{
        if(m==null)return "";
        String name=String.format(Locale.ROOT,"%04d.png",++sequence);
        if(sequence==1)Files.createDirectory(captures);
        java.awt.image.BufferedImage image=new java.awt.image.BufferedImage(Vic.WIDTH,Vic.HEIGHT,java.awt.image.BufferedImage.TYPE_INT_RGB);
        image.setRGB(0,0,Vic.WIDTH,Vic.HEIGHT,m.vic.frame,0,Vic.WIDTH);
        try(OutputStream stream=Files.newOutputStream(captures.resolve(name),StandardOpenOption.CREATE_NEW)){
            javax.imageio.ImageIO.write(image,"png",stream);
        }
        return captures.getFileName()+"/"+name;
    }
    private static boolean report(PrintWriter out,String file,String status,int frames,int checks,
            String pc,String sha,int changed,String note,Machine m)throws IOException{
        boolean ok=status.equals("OBSERVE")||status.equals("PASS_SCENARIO");
        String capture=ok?"":picture(m);
        String row=String.join("\t",clean(file),status,""+frames,""+checks,pc,sha,""+changed,clean(note),clean(capture));
        System.out.println(row);out.println(row);out.flush();
        return ok;
    }
    private static boolean play(Path p,String name,String sha,GameFiles.Item item,int limit,PrintWriter output)throws IOException{
        String status="OBSERVE",note="",pc="";
        int checks=0,f=0,changed=0;
        Machine m=null;
        try{
            m=CartridgeTest.init();SnakeRun.seed(m);item.start(m);
            Map<Integer,List<String>> events=script(p,limit);
            int[] last=new int[Vic.WIDTH*Vic.HEIGHT];
            while(f<limit){
                List<String> actions=events.getOrDefault(++f,Collections.emptyList());
                for(String cmd:actions){
                    if(cmd.equals("RELOAD"))m=Snapshot.decode(Snapshot.encode(m,true,2)).machine;
                    else input(m,cmd,p);
                }
                m.frame();
                if(!Arrays.equals(last,m.vic.frame)){
                    System.arraycopy(m.vic.frame,0,last,0,last.length);if(f>1)changed++;
                }
                if(m.cpu.jam){status="JAM";note="CPU stopped";break;}
                for(String cmd:actions)if(expectation(cmd)){
                    if(!matches(m,cmd)){status="MISMATCH";note="frame "+f+" "+cmd;break;}
                    checks++;
                }
                if(status.equals("MISMATCH"))break;
            }
            if(status.equals("OBSERVE")){
                if(ERROR.matcher(m.screen()).find())status="CHECK_ERROR";
                else if(checks>0)status="PASS_SCENARIO";
            }
        }catch(Exception e){
            status="ERROR";note=e.getClass().getSimpleName()+" "+e.getMessage();
        }
        if(m!=null)pc=String.format(Locale.ROOT,"$%04X",m.cpu.pc);
        return report(output,name,status,f,checks,pc,sha,changed,note,m);
    }
    private static int run(Path folder,Path p,int limit,PrintWriter output)throws Exception{
        String filename=folder.relativize(p).toString(),sha="";
        GameFiles pack;boolean archive;
        try{
            byte[] raw;
            try(InputStream in=Files.newInputStream(p)){raw=Media.limited(in,LIMIT);}
            sha=hash(raw);
            archive=GameFiles.zip(filename,raw);
            pack=GameFiles.read(p.getFileName().toString(),raw);
        }catch(Exception ex){
            report(output,filename,"ERROR",0,0,"",sha,0,ex.getMessage()==null?"load failed":ex.getMessage(),null);
            return 1;
        }
        int issues=0,n=0;
        for(String problem:pack.problems){
            report(output,filename,"ERROR",0,0,"",sha,0,problem,null);issues++;
        }
        for(GameFiles.Item item:pack.items){
            n++;
            // Scripts are always local sidecars, never loaded out of the archive.
            Path script=archive?p.resolveSibling(p.getFileName()+"."+n):p;
            String name=archive?filename+"#"+n+"/"+item.path+(item.path.endsWith(item.title)?"":" ("+item.title+")"):filename;
            if(!play(script,name,archive?hash(item.isDisk()?item.disk().image():item.bytes()):sha,item,limit,output))issues++;
            if(!archive)break;
        }
        return issues;
    }
    public static void main(String[] args)throws Exception{
        if(args.length<2||args.length>3)throw new IllegalArgumentException("media-directory report.tsv [frames]");
        Path folder=Paths.get(args[0]),report=Paths.get(args[1]);
        int frames=args.length==3?Integer.parseInt(args[2]):240;
        if(!Files.isDirectory(folder)||!report.toString().endsWith(".tsv")||frames<1||frames>100000)
            throw new IllegalArgumentException("directory, .tsv and 1..100000 frames required");
        List<Path> files;
        try(Stream<Path> paths=Files.walk(folder)){
            files=paths.filter(p->Files.isRegularFile(p,LinkOption.NOFOLLOW_LINKS))
                .filter(p->FILES.matcher(p.getFileName().toString()).matches()).sorted().collect(Collectors.toList());
        }
        if(files.isEmpty())throw new IOException("no supported media");
        captures=report.resolveSibling(report.getFileName()+".frames");
        int issues=0;
        try(PrintWriter out=new PrintWriter(Files.newBufferedWriter(report,StandardCharsets.UTF_8,StandardOpenOption.CREATE_NEW))){
            out.println("file\tstatus\tframes\texpectations_passed\tpc\tsha256\tchanged_frames\tdetail\tcapture");
            for(Path p:files)issues+=run(folder,p,frames,out);
            if(out.checkError())throw new IOException("cannot write report");
        }
        System.out.println("Files: "+files.size()+", issues: "+issues+". OBSERVE needs manual inspection.");
        if(issues>0)System.exit(1);
    }
}
