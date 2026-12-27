// SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
// SPDX-License-Identifier: GPL-3.0-or-later

package pl.puls64;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.Arrays;

public final class BasicTest {
    private static Machine m;
    private static int checks;
    private static byte[] read(String file)throws Exception{return Files.readAllBytes(Paths.get(file));}
    private static void test(boolean cond,String what){
        if(!cond)throw new AssertionError(what+"\n"+m.screen()+"\nline "+m.get16(57));
        System.out.println("PASS "+what);checks++;
    }
    private static void rejected(Runnable op,String what){
        try{op.run();}catch(IllegalArgumentException ex){test(true,what);return;}
        throw new AssertionError(what);
    }
    private static void frames(int n){while(n-->0){m.frame();if(m.cpu.jam)throw new AssertionError("JAM");}}
    private static void type(String s){m.type(s+"\n");frames(48+4*s.length());}
    private static void run(String code){
        Media.Program p=Media.parse("test.BAS",code.getBytes(StandardCharsets.UTF_8)).get(0);
        m.open(p,true);frames(100);
    }
    private static void expect(String code,String result,String name){
        run(code);test(m.screen().contains(result),name);
    }
    public static void main(String[] args)throws Exception{
        String base="app/src/main/assets/rom/";
        m=new Machine(new Roms(read(base+"basic_generic.rom"),read(base+"kernal_generic.rom"),read(base+"chargen_openroms.rom"),false));
        byte[] snake=read("samples/snake64.prg"),bas=read("samples/snake64.bas");
        String text=BasicText.source(bas);
        test(Arrays.equals(snake,BasicText.compile(text,true)),"Snake 64 compact PRG matches source");
        test(Arrays.equals(snake,BasicText.compile(BasicText.listing(snake))),"Snake 64 memory to listing and back");
        test(Arrays.equals(read("app/src/main/assets/snake64.prg"),snake),"bundled Snake 64");
        test(BasicText.listing(read("samples/fala.prg")).equals(BasicText.source(read("samples/fala.bas"))),"FALA source spaces preserved");
        String pet="10 REM FOR A:B\n20 DATA \"IF:READ,PRINT\",GOTO\n30 PRINT \"{CLR}{WHITE}GOTO{159}\"\n";
        byte[] encoded=BasicText.compile(pet);
        test(Arrays.equals(BasicText.compile(BasicText.listing(encoded)),encoded),"quotes, REM, DATA, control bytes");
        byte[] payload=read("samples/orbita.prg");
        rejected(()->BasicText.listing(payload),"refuse binary tail after BASIC stub");
        rejected(()->BasicText.listing(new byte[]{1,8,1,8,10,0,1,0,0,0}),"refuse circular BASIC link");
        rejected(()->BasicText.listing(Arrays.copyOf(snake,11234)),"refuse truncated BASIC");
        rejected(()->BasicText.compile("10 END\n10 END"),"duplicate line number");
        rejected(()->BasicText.compile("PRINT 1"),"missing line number");
        rejected(()->BasicText.compile("64000 END"),"illegal line number");
        rejected(()->BasicText.compile("10 PRINT \"ŻÓŁĆ\""),"unsupported alphabet");
        rejected(()->BasicText.compile("10 PRINT \"{0}\""),"embedded zero rejected");
        rejected(()->BasicText.source(new byte[]{(byte)0xfe}),"invalid UTF-8 rejected");
        rejected(()->BasicText.compile("10 REM "+new String(new char[300]).replace((char)0,'X')),"oversized line");
        expect("\ufeff10 ?\"hello\"\r\n20 ?2^3\r\n","HELLO","BOM CRLF lowercase and PRINT shorthand");
        test(m.screen().contains("\n 8 "),"power operator");
        expect("10 A=7:DIM A(2,1),N$(3),B%(4):A(2,1)=19:B%(1)=4.8\n20 N$(0)=\"OK\":PRINT N$(0);A+A(2,1)+B%(1)","OK 30","arrays use inclusive dimensions, type and separate namespaces");
        expect("10 A(10)=5:A(2)=10:PRINT A(A(2))+A(0)","\n 5 ","implicit array and nested index");
        expect("10 DIM M(1):M(2)=5","BAD SUBSCRIPT","array bounds");
        expect("10 A(2)=4:DIM A(7)","REDIM'D ARRAY","duplicate DIM");
        expect("10 DIM M(32000,32000)","OUT OF MEMORY","bound memory request");
        expect("10 DIM M(1,2):PRINT M(0)","BAD SUBSCRIPT","array rank");
        expect("10 DATA 4,-2,1E+2,\"A:B,C\":DATA 3\n20 READ A,B,C,D$,E:PRINT D$;A+B+C+E\n30 RESTORE:READ F:PRINT F","A:B,C 105","DATA and READ across two statements");
        test(m.screen().contains("\n 4 "),"RESTORE");
        expect("10 REM DATA 4\n20 DATA 8,9\n30 FOR I=1 TO 2:READ A(I):NEXT I\n40 PRINT A(1)*A(2)","\n 72 ","READ into array skips REM");
        type("RUN");test(m.screen().lastIndexOf("\n 72 ")!=m.screen().indexOf("\n 72 "),"RUN resets data and variables");
        expect("10 READ A,B\n20 DATA 7","OUT OF DATA","missing DATA");
        expect("10 READ A\n20 DATA HOLA","SYNTAX ERROR IN 20","invalid numeric DATA points to source");
        expect("10 ON 2.5 GOSUB 100,200:PRINT \"BACK\":END\n100 END\n200 PRINT \"SECOND\":RETURN","SECOND","ON GOSUB selects the second target");
        test(m.screen().contains("BACK"),"ON GOSUB returns to the following statement");
        expect("10 ON 0 GOTO 80:ON 4 GOTO 80:ON 1 GOTO 70,80\n70 PRINT \"CHOSEN\":END\n80 END","CHOSEN","ON GOTO ignores index zero and out-of-list targets");
        expect("10 TI$=\"235900\":PRINT LEFT$(TI$,4)","2359","TI$ clock read and write");
        expect("10 PRINT TAB(6);\"TEXT\"","\n      TEXT","TAB");
        run("10 INPUT \"A,B,C\";A,B$(1),C:PRINT B$(1);A+C");
        type("7,\"M,N\",8");test(m.screen().contains("M,N 15"),"multiple INPUT values with quoted comma and array element");
        run("10 INPUT A,B:PRINT A*B");type("3");
        test(m.screen().contains("?? "),"partial input asks for additional values");
        type("7");test(m.screen().contains("\n 21 "),"complete partial input");
        run("10 INPUT A,B:PRINT A+B");type("3,X");type("5,4,8");
        test(m.screen().contains("REDO FROM START")&&m.screen().contains("EXTRA IGNORED")&&m.screen().contains("\n 9 "),"invalid and excessive keyboard values");
        run("10 GET A$,B$(0):IF A$=\"\" THEN 10\n20 PRINT \"GOT \";A$;B$(0)");
        m.ram[631]=65;m.ram[632]=66;m.ram[198]=2;frames(30);
        test(m.screen().contains("GOT A"),"GET list from keyboard");
        m.power();frames(50);type("10 DATA -3,7");type("20 READ X,Y:PRINT X+Y");type("RUN");
        test(m.screen().contains("\n 4 "),"negative DATA entered via ROM keyboard tokenizer");
        expect("10 X=7:B=5:DEF FN F(X)=X*X+B\n20 PRINT FN F(3)+X","\n 21 ","DEF FN evaluates with a local argument");
        type("PRINT FN F(5)");test(m.screen().contains("\n 30 "),"FN in direct mode");
        expect("10 PRINT FN R(2)","UNDEF'D FUNCTION","undeclared function");
        expect("10 DEF FN X(T)=FN X(T)\n20 PRINT FN X(3)","FORMULA TOO COMPLEX","recursive function bounded");
        m.open(Media.parse("list.bas","10 REM BEGIN\n20 REM MIDDLE\n30 REM LAST".getBytes(StandardCharsets.UTF_8)).get(0),false);
        frames(45);type("LIST 20-30");
        test(m.screen().contains("MIDDLE")&&m.screen().contains("LAST")&&!m.screen().contains("BEGIN"),"closed LIST range");
        type("PRINT CHR$(147)");type("LIST 10");
        test(m.screen().contains("BEGIN")&&!m.screen().contains("MIDDLE"),"single-line LIST");
        type("PRINT CHR$(147)");type("LIST 30-");
        test(m.screen().contains("LAST")&&!m.screen().contains("MIDDLE"),"open-ended LIST");
        run(BasicText.source(read("samples/fala.bas")));frames(100);
        int blocks=0;for(int i=1024;i<2024;i++)if((m.ram[i]&255)==160)blocks++;
        test(blocks==240 && m.screen().contains("F A L A")&&!m.screen().contains("ERROR"),"FALA draws 240 blocks");
        m.open(Media.parse("snake64.bas",bas).get(0),true);frames(190);
        test(m.screen().contains("SPACJA / FIRE   START")&&m.vic.reg[21]==63,"full Snake source launches");
        m.cia1.joy2=16;frames(7);m.cia1.joy2=0;frames(115);
        test(m.screen().contains("PKT 0010"),"Snake scores from BAS file");
        Disk disk=Disk.open(read("samples/puls64.d64"));m.drive.mount(disk);m.drive.serial=true;
        m.openDisk(disk.load("SNAKE64"),true);frames(1240);
        test(m.drive.iec.sent==snake.length && m.screen().contains("SPACJA / FIRE")&&Arrays.equals(Media.saveBasic(m),snake),"Snake from D64 through serial IEC");
        System.out.println("Passed "+checks+" BASIC and listing checks.");
    }
}
