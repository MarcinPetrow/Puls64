// SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
// SPDX-License-Identifier: GPL-3.0-or-later

package pl.puls64;
import java.util.*;
import java.nio.file.*;
import java.lang.reflect.Field;

/**
 * Deterministic gameplay replay. Reflection observes the BASIC variables and
 * fixes the random seed. All moves go through the keyboard or CIA joystick.
 * Game RAM, apple locations, score and device registers are never injected.
 */
public final class SnakeRun {
 private static Field variables;
 private static int n(Machine m,String key)throws Exception{
    if(variables==null){variables=Basic.class.getDeclaredField("vars");variables.setAccessible(true);}
    Object value=((Map<?,?>)variables.get(m.extensions)).get(key);
    return value==null?0:((Double)value).intValue();
 }
 private static void f(Machine m,int frames){
    for(int i=0;i<frames;i++){m.frame();check(!m.cpu.jam,"CPU halted");}
 }
 private static byte[] read(String file)throws Exception{return Files.readAllBytes(Paths.get(file));}
 private static Machine init()throws Exception{
    String base="app/src/main/assets/rom/";
    return new Machine(new Roms(read(base+"basic_generic.rom"),read(base+"kernal_generic.rom"),
        read(base+"chargen_openroms.rom"),false));
 }
 private static Media.Program game()throws Exception{
    return new Media.Program("Snake 64",read("app/src/main/assets/snake64.prg"));
 }
 private static void log(Machine m)throws Exception{
    System.out.println("frame="+m.frames+" line="+m.get16(57)+" position="+n(m,"H"));
 }
 static void check(boolean ok,String msg){if(!ok)throw new AssertionError(msg);}
 static void seed(Machine m)throws Exception{Field v=Basic.class.getDeclaredField("random");v.setAccessible(true);((Random)v.get(m.extensions)).setSeed(64);}
 static void key(Machine m,String k){m.press(Keys.code(k));}
 static Machine begin()throws Exception{
    Machine m=init();m.open(game(),true);seed(m);f(m,200);
    check(m.screen().contains("SPACJA / FIRE   START")&&m.vic.reg[21]==63,"title");
    check(Arrays.equals(game().prg, Media.saveBasic(m)),"PRG roundtrip");
    key(m,"SPACE");f(m,60);
    check(m.screen().contains("PKT 0000")&&n(m,"L")==4&&n(m,"H")==80,"new game");
    return m;
 }
 static void target(Machine m,int h)throws Exception{
    int now=n(m,"H");
    for(int t=0;t<45;t++){
      if(n(m,"H")==h){f(m,2);check(n(m,"H")==h,"skipped at "+h);return;}
      if(n(m,"H")!=now && n(m,"H")!=h)break;
      m.frame();
    }
    log(m);throw new AssertionError("waited for "+h);
 }
 static void step(Machine m,String k,int dest)throws Exception{key(m,k);target(m,dest);}
 static void stick(Machine m,int j,int dest)throws Exception{m.cia1.joy2=j;target(m,dest);m.cia1.joy2=0;f(m,1);}
 static void testSmall()throws Exception{
    Machine m=begin();
    key(m,"LEFT"); target(m,81);target(m,82);target(m,83);target(m,84);f(m,3);
    check(n(m,"L")==5 && n(m,"SC")==10 && n(m,"HI")==10 && m.screen().contains("PKT 0010"),"apple");
    check(m.sid.reg[1]==46,"eat sound");check(m.read(49408+n(m,"A"))==0,"food on body");
    step(m,"UP",66);step(m,"LEFT",65);key(m,"DOWN");f(m,55);
    check(m.screen().contains("KONIEC GRY")&&n(m,"H")==65&&n(m,"N")==83,"self-hit");
    System.out.println("PASS: Open ROMs+BASIC, title, PRG export, SPACE, forbidden reversal, eating, SID, cursors, self-hit");
    m.cia1.joy2=16;f(m,6);m.cia1.joy2=0;f(m,53);
    check(m.screen().contains("REK 0010")&&n(m,"SC")==0&&n(m,"HI")==10,"FIRE restart");
    step(m,"W",62);step(m,"A",61);step(m,"S",79);step(m,"D",80);
    key(m,"P");f(m,50);
    check(m.screen().contains("PAUZA   P")&&n(m,"H")==80,"P pause");
    key(m,"P");target(m,81);
    m.cia1.joy2=16;f(m,30);m.cia1.joy2=0;f(m,30);
    check(m.screen().contains("PAUZA   P")&&n(m,"H")==81,"FIRE pause");
    m.cia1.joy2=16;f(m,6);m.cia1.joy2=0;target(m,82);
    stick(m,1,64);stick(m,4,63);stick(m,2,81);stick(m,8,82);
    f(m,170);check(m.screen().contains("KONIEC GRY")&&n(m,"H")==89,"right wall");
    key(m,"SPACE");f(m,60);step(m,"UP",62);f(m,105);
    check(m.screen().contains("KONIEC GRY")&&n(m,"H")==8,"top wall");
    key(m,"Q");f(m,35);check(m.screen().contains("READY.")&&m.vic.reg[24]==21&&m.vic.reg[21]==0&&m.sid.reg[24]==0,"quit");
    System.out.println("PASS: FIRE restart, retained record, WASD, enter vacated tail, pause/resume P & FIRE, four joystick directions, wall hits, Q");
 }
 // The path covers all 162 cells before returning to the start.
 static int next(int h){
    int x=h%18,y=h/18;
    if(y==0)return x==17?18:1;
    if(x==0)return -18;
    if((x&1)!=0)return y==8?-1:18;
    return y==1?-1:-18;
 }
 static void longGame()throws Exception{
    Machine m=begin();
    for(int step=1;step<=15000;step++){
      int h=n(m,"H");
      int d=step<=4?1:next(h);
      if(d!=n(m,"D"))key(m,d==18?"DOWN":d==-18?"UP":d==1?"RIGHT":"LEFT");
      target(m,h+d);
      for(int lag=0;lag<32;lag++){
        int line=m.get16(57);
        if((line>=210&&line<=290)||line==4000||line==4010||n(m,"L")==162)break;
        
        m.frame();
      }
      check(n(m,"H")==h+d,"late update");
      int len=n(m,"L"),food=n(m,"A"),sc=n(m,"SC"),cells=0;
      for(int cell=0;cell<162;cell++)cells+=m.read(49408+cell);
      check(cells==len && (len-4)*10==sc && n(m,"W")==((4+step)&255),"queue at "+step);
      check(n(m,"FC")==162-len,"wrong free count");
      for(int k=0;k<162-len;k++){
        int free=m.read(49664+k);
        check(free<162 && m.read(49920+free)==k && m.read(49408+free)==0,"free-list index");
      }
      if(len==162){
        f(m,110);
        check(m.screen().contains("WYGRANA")&& n(m,"HI")==1580 && sc==1580 && n(m,"LV")==9,"win screen");
        key(m,"SPACE");f(m,62);check(n(m,"L")==4&&n(m,"HI")==1580&&n(m,"SC")==0,"restart after win");
        System.out.println("PASS: "+step+" moves, 158 apples, 162 cells, 1580 points, 9 speed levels, victory and restart");return;
      }
      if(m.read(49408+food)!=0)log(m);
      check(m.read(49408+food)==0,"free apple at "+step);

      check(n(m,"LV")==Math.min(9,sc/40+1),"speed");
      if(step%500==0)System.out.println("step="+step+" len="+len+" score="+sc+" level="+n(m,"LV"));
    }
    throw new AssertionError("Snake replay timed out");
 }
 public static void main(String[] args)throws Exception{
    testSmall();
    longGame();
 }
}
