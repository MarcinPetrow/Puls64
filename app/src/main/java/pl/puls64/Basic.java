// SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
// SPDX-License-Identifier: GPL-3.0-or-later

package pl.puls64;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Random;

/**
 * Optional host extensions for the specific Open ROMs generic build shipped with
 * Puls 64. No ROM bytes are modified. The ROM keeps its editor, tokenizer,
 * program storage, RUN, unfiltered LIST, GOTO, SYS, STOP handling and actual KERNAL output.
 * User ROMs never pass through these hooks.
 */
final class Basic {
    static final int BEGIN=0xa493, DISPATCH=0xa4a5, READY=0xac03;
    // Entry points after argument decoding in the bundled generic build.
    // These run the real WAIT loop and SYS transfer code on the emulated 6510.
    private static final int SYS_SETUP=0xb5e7,WAIT_LOOP=0xa683,STATEMENT_END=0xa1f6;
    private static final int LINE=0x39, LINK=0x3d, PTR=0x7a;
    private final Machine m;
    private final HashMap<String,Object> vars=new HashMap<>();
    private final ArrayDeque<Loop> loops=new ArrayDeque<>();
    private final ArrayDeque<int[]> calls=new ArrayDeque<>();
    // Match java.util.Random's nextDouble sequence while owning the 48-bit state.
    private static final class Generator extends Random {
        private static final long serialVersionUID=1L,MASK=(1L<<48)-1,MULT=0x5deece66dL;
        long seed;
        @Override public void setSeed(long value){seed=(value^MULT)&MASK;}
        @Override protected int next(int bits){seed=(seed*MULT+11)&MASK;return (int)(seed>>>(48-bits));}
    }
    private final Generator random=new Generator();
    private double lastRandom;
    private int pos,depth,limit;
    private final StringBuilder output=new StringBuilder();
    private int outputPos;
    private boolean error;
    private String[] inputNames;
    private int inputIndex;
    private final HashMap<String,int[]> arrays=new HashMap<>();
    private static final class Function {
        String arg; int start, end;
    }
    private final HashMap<String,Function> functions=new HashMap<>();
    private int arrayBytes;
    private int dataLink, dataPos;
    private boolean dataField;
    private long clockOffset;
    private boolean singleKey,awaiting,interruptInput;
    private final StringBuilder buffer=new StringBuilder();
    private static final class Loop {
        String name; double step,end; int[] location;
    }
    final BasicIo io;
    Basic(Machine m){ this.m=m;io=new BasicIo(m); }
    void reset(){
        inputNames=null; awaiting=interruptInput=false; buffer.setLength(0);
        vars.clear(); arrays.clear(); functions.clear(); arrayBytes=0; restoreData();
        loops.clear(); calls.clear(); error=false; output.setLength(0); outputPos=0;
    }
    void power(){clockOffset=0; reset(); io.clear();}
    private int ticks(){return (int)Math.floorMod(m.frames*6/5+clockOffset,5184000L);}
    private int raw(){ if(pos>limit || pos>65535) fail("SYNTAX"); return m.ram[pos]&255; }
    private int peek(){ while(raw()==32) pos++; return raw(); }
    private boolean take(int token){ if(peek()!=token) return false; pos++; return true; }
    private void need(int token){ if(!take(token)) fail("SYNTAX"); }
    private boolean end(){ return peek()==0 || peek()==58; }
    private static void fail(String msg){ throw new IllegalArgumentException(msg); }
    private static boolean digit(int n){return n>='0'&&n<='9';}
    private static boolean alpha(int n){return n>='A'&&n<='Z';}
    private static double number(Object val){
        if(!(val instanceof Double)) fail("TYPE MISMATCH");
        return (Double)val;
    }
    private static String string(Object val){
        if(!(val instanceof String)) fail("TYPE MISMATCH");
        return (String)val;
    }
    private static String fmt(double v){
        if(!Double.isFinite(v)) fail("OVERFLOW");
        return (v>=0?" ":"")+(v==(long)v?Long.toString((long)v):Double.toString(v));
    }
    private static int check(int value,int max){
        if(value<0||value>max) fail("ILLEGAL QUANTITY");
        return value;
    }
    private String name(){
        if(!alpha(peek())) fail("SYNTAX");
        StringBuilder s=new StringBuilder();
        while(alpha(raw())||digit(raw())) {
            if(s.length()<2) s.append((char)raw());
            pos++;
        }
        if(raw()=='$'||raw()=='%') s.append((char)(m.ram[pos++]&255));
        return s.toString();
    }
    // Array elements have their own namespace. Keep the type suffix last
    // so GET, INPUT, READ and the assignment operator share conversions.
    private String reference(boolean declare){
        String key=name();
        if(!take('(')){
            if(declare)fail("SYNTAX");
            return key;
        }
        int[] index=new int[16];int n=0;
        do{
            if(n==index.length)fail("BAD SUBSCRIPT");
            int sub=integer();
            if(sub<0||sub>32767)fail("BAD SUBSCRIPT");
            index[n++]=sub;
        }while(take(','));
        need(')');
        int[] shape=arrays.get(key);
        if(shape==null){
            shape=new int[n];
            long bytes=key.endsWith("%")?2:key.endsWith("$")?3:5;
            for(int i=0;i<n;i++){
                shape[i]=declare?index[i]+1:11;
                bytes*=shape[i];
                if(bytes>40960)fail("OUT OF MEMORY");
            }
            bytes+=5+2*n;
            if(bytes>40960-m.get16(45)-arrayBytes)fail("OUT OF MEMORY");
            arrays.put(key,shape);arrayBytes+=(int)bytes;
        }else if(declare)fail("REDIM'D ARRAY");
        if(declare)return key;
        if(shape.length!=n)fail("BAD SUBSCRIPT");
        int flat=0;
        for(int i=n-1;i>=0;i--){
            if(index[i]>=shape[i])fail("BAD SUBSCRIPT");
            flat=flat*shape[i]+index[i];
        }
        return "["+flat+"]"+key;
    }
    private Object variable(String key){
        if(key.equals("ST"))return (double)io.status;
        if(key.equals("TI"))return (double)ticks();
        if(key.equals("TI$")){
            int sec=ticks()/60;
            return Integer.toString(1000000+sec/3600*10000+(sec/60%60)*100+sec%60).substring(1);
        }
        Object value=vars.get(key);
        if(value!=null) return value;
        if(key.endsWith("$")) return "";
        return 0d;
    }
    private void assign(String key,Object value){
        if(key.endsWith("$")) {
            if(string(value).length()>255) fail("STRING TOO LONG");
            if(key.equals("TI$")){
                String text=string(value);
                if(!text.matches("[0-9]{6}"))fail("ILLEGAL QUANTITY");
                int h=check(Integer.parseInt(text.substring(0,2)),23);
                int mi=check(Integer.parseInt(text.substring(2,4)),59);
                int se=check(Integer.parseInt(text.substring(4)),59);
                clockOffset=((h*60+mi)*60+se)*60-m.frames*6/5;
                return;
            }
        } else {
            double v=number(value);
            if(!Double.isFinite(v)) fail("OVERFLOW");
            if(key.endsWith("%")) value=(double)(short)(int)v;
        }
        vars.put(key,value);
    }
    private int priority(int op) {
        switch(op) {
            case 176:return 1; case 175:return 2;
            case 177: case 178: case 179:return 3;
            case 170: case 171:return 4;
            case 172: case 173:return 5;
            case 174:return 7;
            default:return 0;
        }
    }
    private Object expr(int min) {
        if(++depth>24) fail("FORMULA TOO COMPLEX");
        Object v=atom();
        while(priority(peek())>=min) {
            int op=raw(),prec=priority(op); pos++;
            int rel=0;
            if(prec==3){
                rel=1<<(op-177);
                if(priority(peek())==3){rel|=1<<(raw()-177);pos++;}
            }
            Object rhs=expr(op==174?prec:prec+1);
            if(prec==3) {
                int cmp=v instanceof String?string(v).compareTo(string(rhs)):Double.compare(number(v),number(rhs));
                v=(rel&(cmp>0?1:cmp==0?2:4))!=0?-1d:0d;
            } else if(op==170 && v instanceof String) {
                if(string(v).length()+string(rhs).length()>255) fail("STRING TOO LONG");
                v=string(v)+string(rhs);
            } else {
                double l=number(v),r=number(rhs);
                switch(op) {
                    case 170:v=l+r;break;
                    case 171:v=l-r;break;
                    case 172:v=l*r;break;
                    case 173:if(r==0) fail("DIVISION BY ZERO"); v=l/r;break;
                    case 174:v=Math.pow(l,r);break;
                    case 175:v=(double)((int)l&(int)r);break;
                    case 176:v=(double)((int)l|(int)r);break;
                }
            }
        }
        depth--; return v;
    }
    private int integer(){return (int)number(expr(1));}
    private String realName(){
        String s=name();
        if(s.endsWith("$")||s.endsWith("%")||s.equals("TI")||s.equals("ST"))fail("TYPE MISMATCH");
        return s;
    }
    private void define(){
        if((m.ram[LINE+1]&255)==255)fail("ILLEGAL DIRECT");
        need(165);String key=realName();need('(');
        Function f=new Function();f.arg=realName();
        need(')');need(178);f.start=pos;
        boolean quote=false;
        while(raw()!=0&&(raw()!=':'||quote)){if(raw()==34)quote=!quote;pos++;}
        f.end=pos;functions.put(key,f);
    }
    private double invoke(){
        Function f=functions.get(realName());
        need('(');double arg=number(expr(1));need(')');
        if(f==null)fail("UNDEF'D FUNCTION");
        int call=pos,oldLimit=limit;
        Object old=vars.put(f.arg,arg);
        try{
            pos=f.start;limit=f.end;
            double result=number(expr(1));
            if(pos!=f.end)fail("SYNTAX");
            return result;
        }finally{
            pos=call;limit=oldLimit;
            if(old==null)vars.remove(f.arg);else vars.put(f.arg,old);
        }
    }
    private Object atom() {
        int n=peek();
        if(take(34)){
            StringBuilder s=new StringBuilder();
            while(raw()!=0 && raw()!=34) {s.append((char)raw());pos++;}
            if(raw()==34) pos++; return s.toString();
        }
        if(take('(')){Object val=expr(1);need(')');return val;}
        if(take(171)) return -number(expr(6));
        if(take(170)) return number(expr(6));
        if(take(168)) return (double)~(int)number(expr(3));
        if(take(255)) return Math.PI;
        if(take(165)) return invoke();
        if(digit(n)||n=='.'){
            StringBuilder s=new StringBuilder();
            while(digit(raw())||raw()=='.'){s.append((char)raw());pos++;}
            if(raw()=='E') {
                pos++;s.append('E');
                if(take(171)) s.append('-'); else take(170);
                while(digit(raw())){s.append((char)raw());pos++;}
            }
            try {return Double.parseDouble(s.toString());} catch(NumberFormatException e){fail("SYNTAX");}
        }
        if(alpha(n)) return variable(reference(false));
        if(n<180||n>202) fail("SYNTAX");
        pos++;need('(');Object val=expr(1);
        int start=0,len=255;
        if(n>=200){need(',');start=check(integer(),255);if(n==202&&take(','))len=check(integer(),255);}
        need(')');
        switch(n) {
            case 180:return Math.signum(number(val));
            case 181:return Math.floor(number(val));
            case 182:return Math.abs(number(val));
            case 184:return (double)(short)(40960-m.get16(45)-arrayBytes);
            case 185:return (double)(m.ram[211]&255);
            case 186:return Math.sqrt(number(val));
            case 187:
                if(number(val)<0) random.setSeed(Double.doubleToLongBits(number(val)));
                if(number(val)!=0) lastRandom=random.nextDouble();
                return lastRandom;
            case 188:return Math.log(number(val)); case 189:return Math.exp(number(val));
            case 190:return Math.cos(number(val)); case 191:return Math.sin(number(val));
            case 192:return Math.tan(number(val)); case 193:return Math.atan(number(val));
            case 194:return (double)m.read(check((int)number(val),65535));
            case 195:return (double)string(val).length();
            case 196:return fmt(number(val));
            case 197:try{return Double.parseDouble(string(val).trim());}catch(NumberFormatException e){return 0d;}
            case 198:if(string(val).isEmpty())fail("ILLEGAL QUANTITY");return (double)string(val).charAt(0);
            case 199:return String.valueOf((char)check((int)number(val),255));
            case 200:return string(val).substring(0,Math.min(start,string(val).length()));
            case 201:return string(val).substring(Math.max(0,string(val).length()-start));
            case 202:
                if(start==0) fail("ILLEGAL QUANTITY");
                int a=Math.min(start-1,string(val).length());
                return string(val).substring(a,Math.min(a+len,string(val).length()));
            default:fail("NOT IMPLEMENTED"); return 0d;
        }
    }
    private void print() {
        boolean newline=true;
        while(!end()){
            if(take(';')){newline=false;continue;}
            if(take(',')){int n=10-((m.ram[211]&255)+output.length())%10;while(n-->0)output.append(' ');newline=false;continue;}
            if(take(163)){
                int col=check(integer(),255);need(')');
                int now=((m.ram[211]&255)+output.length())%40;
                while(now++<col)output.append(' ');
                newline=false;continue;
            }
            if(take(166)){int count=check(integer(),255);need(')');while(count-->0)output.append(' ');newline=false;continue;}
            Object v=expr(1);
            if(v instanceof String) output.append((String)v); else output.append(fmt(number(v))).append(' ');
            newline=true;
            if(output.length()>4096) fail("OUT OF MEMORY");
        }
        if(newline) output.append('\r');
    }
    private int[] here(){return new int[]{pos,m.get16(LINE),m.get16(LINK)};}
    private void jump(int[] loc){pos=loc[0];m.put16(LINE,loc[1]);m.put16(LINK,loc[2]);}
    private void go(int target) {
        int a=m.get16(43);
        for(int count=0;a>0 && a<65531 && count<11000;count++){
            int next=m.get16(a); if(next<=a) break;
            if(m.get16(a+2)==target) {jump(new int[]{a+4,target,a});return;}
            a=next;
        }
        fail("UNDEF'D STATEMENT");
    }
    void fields(String[] names,String record,boolean get){
        int at=0;
        for(String key:names){
            String field="";
            if(get){
                if(at<record.length()){
                    char ch=record.charAt(at++);
                    if(ch!=0)field=String.valueOf(ch);
                }
            }else if(at<record.length()){
                while(at<record.length()&&record.charAt(at)==' ')at++;
                if(at<record.length()&&record.charAt(at)=='"'){
                    int finish=record.indexOf('"',++at);
                    if(finish<0)finish=record.length();
                    field=record.substring(at,finish);at=finish+1;
                    while(at<record.length()&&record.charAt(at)!=',')at++;
                }else {
                    int finish=record.indexOf(',',at);
                    if(finish<0)finish=record.length();
                    field=record.substring(at,finish).trim();at=finish;
                }
                at++;
            }
            if(key.endsWith("$"))assign(key,field);
            else try{assign(key,field.isEmpty()?0d:Double.parseDouble(field));}
                 catch(NumberFormatException ex){fail("BAD DATA");}
        }
    }
    private void readFile(boolean get){
        int file=check(integer(),255);
        ArrayList<String> names=new ArrayList<>();
        do{need(',');names.add(reference(false));}while(peek()==',');
        if(!end())fail("SYNTAX");
        io.read(file,names.toArray(new String[0]),get);
    }
    private void restoreData(){dataPos=dataLink=0;dataField=false;}
    // Traverse linked BASIC lines lazily. Quoted tokens and REM payloads are
    // inert. Direct INPUT/READ parsing must not disturb the program counter.
    private int dataByte(){
        if(dataLink<=0||dataLink>65530||dataPos>=65536||dataPos>=m.get16(dataLink))fail("OUT OF DATA");
        return m.ram[dataPos]&255;
    }
    private String nextData(){
        if(dataLink==0){dataLink=m.get16(43);dataPos=dataLink+4;}
        while(!dataField){
            int b=dataByte();
            if(b==0||b==143){
                int link=m.get16(dataLink);
                if(link<=dataLink+4||link>65530||m.get16(link)==0)fail("OUT OF DATA");
                dataLink=link;dataPos=link+4;continue;
            }
            dataPos++;
            if(b==34){
                while(dataByte()!=0&&dataByte()!=34)dataPos++;
                if(dataByte()==34)dataPos++;
            }else if(b==131)dataField=true;
        }
        while(dataByte()==' ')dataPos++;
        StringBuilder field=new StringBuilder();boolean quoted=dataByte()==34;
        if(quoted){
            dataPos++;
            while(dataByte()!=0&&dataByte()!=34){field.append((char)dataByte());dataPos++;}
            if(dataByte()==34)dataPos++;
            while(dataByte()==' ')dataPos++;
        }else{
            while(dataByte()!=0&&dataByte()!=','&&dataByte()!=':'){
                int val=dataByte();dataPos++;
                // The built-in ROM tokenizer may encode operators even in DATA.
                if(val>=128&&val<=203)field.append(BasicText.word(val));else field.append((char)val);
            }
        }
        dataField=dataByte()==',';
        if(dataField)dataPos++;else if(dataByte()!=0&&dataByte()!=':')fail("SYNTAX");
        return quoted?field.toString():field.toString().trim();
    }
    private void readData(){
        String key=reference(false);
        String field=nextData();
        if(key.endsWith("$")){assign(key,field);return;}
        try{assign(key,field.isEmpty()?0d:Double.parseDouble(field));}
        catch(NumberFormatException e){m.put16(LINE,m.get16(dataLink+2));fail("SYNTAX");}
    }
    private void pushCall(){
        if(calls.size()>=64)fail("OUT OF MEMORY");
        calls.push(new int[]{pos,m.get16(LINE),m.get16(LINK),loops.size()});
    }
    private int lineNumber(){
        int n=0;if(!digit(peek()))fail("SYNTAX");
        do{n=check(10*n+raw()-48,63999);pos++;}while(digit(raw()));
        return n;
    }
    // Plain LIST, including disk directories, is still handled by the ROM.
    private void range(){
        int first=digit(peek())?lineNumber():0,last=first;
        if(take(171)||take('-'))last=digit(peek())?lineNumber():63999;
        if(!end())fail("SYNTAX");
        int a=m.get16(43);
        while(a>0&&a<65531){
            int next=m.get16(a);if(next==0)break;
            if(next<=a+4||next>65534)fail("SYNTAX");
            int n=m.get16(a+2);if(n>last)break;
            if(n>=first){
                output.append(n).append(' ');
                boolean quote=false,data=false,rem=false;
                for(int i=a+4;i<next&&m.ram[i]!=0;i++){
                    int b=m.ram[i]&255;
                    if(!quote&&!data&&!rem&&b>=128&&b<=203){
                        output.append(BasicText.word(b));
                        data=b==131;rem=b==143;
                    }else{
                        output.append((char)b);
                        if(b==34)quote=!quote;
                        if(!quote&&b==58)data=false;
                    }
                }
                output.append('\r');
            }
            a=next;
        }
    }
    private void nativeCommand(int op){
        int address=check(integer(),65535);
        if(op==146){
            need(',');int mask=check(integer(),255),xor=take(',')?check(integer(),255):0;
            if(!end())fail("SYNTAX");
            m.put16(0x22,address);m.ram[0x24]=(byte)mask;m.ram[0x25]=(byte)xor;
        }else{
            // A comma can introduce a machine-specific SYS parameter list.
            if(!end()&&peek()!=',')fail("SYNTAX");
            m.put16(0x14,address);
        }
        m.put16(PTR,pos);
        m.cpu.pc=STATEMENT_END;m.cpu.call(op==146?WAIT_LOOP:SYS_SETUP);
    }
    private void discardReusedLoop(String key){
        int floor=calls.isEmpty()?0:calls.peek()[3];
        int remaining=loops.size()-floor;
        for(Loop old:loops){
            if(remaining--<=0)return;
            if(old.name.equals(key)){
                while(loops.pop()!=old){}
                return;
            }
        }
    }
    private void statement(int op){
        switch(op){
            case 150:define();break;
            case 155:range();break;
            case 131:{
                boolean quoted=false;
                while(raw()!=0&&(quoted||raw()!=':')){if(raw()==34)quoted=!quoted;pos++;}
                break;
            }
            case 134:do{reference(true);}while(take(','));break;
            case 135:do{readData();}while(take(','));break;
            case 140:restoreData();break;
            case 145:{
                int index=check(integer(),255);
                boolean sub=take(141);
                if(!sub&&!take(137)){need(203);need(164);}
                int count=0,target=-1;
                do{
                    if(!digit(peek()))fail("SYNTAX");
                    int address=check(integer(),63999);
                    if(++count==index)target=address;
                }while(take(','));
                if(!end())fail("SYNTAX");
                if(target>=0){if(sub)pushCall();go(target);return;}
                break;
            }
            case 159:{
                int file=check(integer(),255);need(',');
                int device=check(integer(),255);
                int channel=take(',')?check(integer(),15):0;
                String filename=take(',')?string(expr(1)):"";
                if(!end())fail("SYNTAX");
                io.open(file,device,channel,filename);break;
            }
            case 160:{
                int file=check(integer(),255);if(!end())fail("SYNTAX");io.close(file);break;
            }
            case 152:{
                int file=check(integer(),255);
                if(!end())need(',');
                print();String line=output.toString();output.setLength(0);
                io.print(file,line);break;
            }
            case 132:readFile(false);break;
            case 133: case 161:
                if(op==161 && take('#')){readFile(true);break;}
                if((m.ram[LINE+1]&255)==255)fail("ILLEGAL DIRECT");
                singleKey=op==161;
                if(!singleKey && peek()==34){output.append(string(atom()));need(';');}
                ArrayList<String> targets=new ArrayList<>();
                do{targets.add(reference(false));}while(take(','));
                if(!end())fail("SYNTAX");
                if(!singleKey)output.append("? ");
                inputNames=targets.toArray(new String[0]);inputIndex=0;awaiting=interruptInput=false;buffer.setLength(0);
                break;
            case 153:print();break;
            case 151:
                int dest=check(integer(),65535);need(',');int val=check(integer(),255);
                if(!end())fail("SYNTAX");
                m.write(dest,val);break;
            case 129:
                Loop loop=new Loop();loop.name=name();need(178);assign(loop.name,expr(1));
                need(164);loop.end=number(expr(1));loop.step=take(169)?number(expr(1)):1;
                if(!end())fail("SYNTAX");
                discardReusedLoop(loop.name);
                loop.location=here(); if(loops.size()>64) fail("OUT OF MEMORY");
                loops.push(loop);break;
            case 130:
                do {
                    String key=alpha(peek())?name():null;
                    if(key!=null) while(!loops.isEmpty()&&!loops.peek().name.equals(key))loops.pop();
                    if(loops.isEmpty()) fail("NEXT WITHOUT FOR");
                    Loop last=loops.peek();double value=number(variable(last.name))+last.step;assign(last.name,value);
                    if(last.step>=0?value<=last.end:value>=last.end){jump(last.location);return;}
                    loops.pop();
                } while(take(','));
                break;
            case 139:
                boolean ok=number(expr(1))!=0;
                if(!ok){while(raw()!=0) pos++;return;}
                if(!take(167) && peek()!=137)fail("SYNTAX");
                if(digit(peek()))go(integer());
                return;
            case 141:
                int to=integer(); if(!end())fail("SYNTAX");
                pushCall();go(to);return;
            case 142:
                if(calls.isEmpty()) fail("RETURN WITHOUT GOSUB");
                int[] location=calls.pop();
                while(loops.size()>location[3])loops.pop();
                jump(location);return;
            default:
                if(op!=136)pos--;
                String key=reference(false);need(178);assign(key,expr(1));break;
        }
        if(!end()) fail("SYNTAX");
    }
    // Keep the real KERNAL editor and key buffer active while INPUT waits.
    void stopInput(){
        if(inputNames!=null && !singleKey){
            interruptInput=true;
            m.ram[0xc6]=1;m.ram[0x277]=13;
        }
    }
    private boolean input(Cpu c){
        if(!awaiting){
            awaiting=true;c.call(singleKey?0xffe4:0xffcf);return true;
        }
        awaiting=false;
        int ch=(c.p&Cpu.C)!=0?0:c.a;
        if(!singleKey && ch!=13){
            if(ch!=0 && buffer.length()<80)buffer.append((char)ch);
            return true;
        }
        if(!singleKey)output.append((char)13);
        if(interruptInput){
            output.append("BREAK IN ").append(m.get16(LINE)).append((char)13);
            error=true;inputNames=null;return true;
        }
        String text=buffer.toString();buffer.setLength(0);
        if(singleKey){
            fields(new String[]{inputNames[inputIndex++]},ch==0?"":String.valueOf((char)ch),true);
        }else{
            int from=0;
            while(true){
                int j=from;boolean quoted=false;
                while(j<text.length()){
                    char c1=text.charAt(j);
                    if(c1=='"')quoted=!quoted;
                    if(c1==','&&!quoted)break;
                    j++;
                }
                String field=text.substring(from,j).trim(),key=inputNames[inputIndex++];
                if(!field.isEmpty()){
                    if(key.endsWith("$")){
                        if(field.startsWith("\""))field=field.substring(1,field.length()>1&&field.endsWith("\"")?field.length()-1:field.length());
                        assign(key,field);
                    }else{
                        try{
                            double d=Double.parseDouble(field);
                            if(!Double.isFinite(d))throw new NumberFormatException();
                            assign(key,d);
                        }catch(NumberFormatException ex){
                            inputIndex=0;output.append("?REDO FROM START\r? ");return true;
                        }
                    }
                }
                if(j>=text.length())break;
                if(inputIndex==inputNames.length){output.append("?EXTRA IGNORED\r");break;}
                from=j+1;
            }
        }
        if(inputIndex==inputNames.length)inputNames=null;
        else if(!singleKey)output.append("?? ");
        return true;
    }
    private void report(String message){
        output.setLength(0);outputPos=0;
        output.append('\r').append('?').append(message).append(" ERROR");
        if((m.ram[LINE+1]&255)!=255)output.append(" IN ").append(m.get16(LINE));
        output.append('\r');error=true;
    }
    boolean handle() {
        Cpu c=m.cpu;
        if(c.pc==BEGIN){
            if(io.active()){
                try{io.step(this);}catch(IllegalArgumentException ex){report(ex.getMessage());}
                return true;
            }
            if(outputPos<output.length()){
                c.a=output.charAt(outputPos++)&255; c.call(0xffd2);return true;
            }
            output.setLength(0);outputPos=0;
            if(error){error=false;c.pc=READY;return true;}
            if(inputNames!=null){
                try{return input(c);}
                catch(IllegalArgumentException ex){inputNames=null;report(singleKey?"SYNTAX":ex.getMessage());return true;}
            }
            return false;
        }
        int op=c.a;
        if(op==138||op==156||op==162) {reset();return false;}
        if(op==155){
            if((m.ram[LINE+1]&255)!=255)return false;
            int p=m.get16(PTR);
            while(p<65536&&m.ram[p]==32)p++;
            if(p>=65536||m.ram[p]==0||m.ram[p]==58)return false;
        }
        if(!alpha(op) && op!=158 && op!=146 && op!=150 && op!=155 && op!=131 && op!=134 && op!=135 && op!=140 && op!=145 && op!=136 && op!=129 && op!=130 && op!=139 && op!=141 &&
            op!=142 && op!=151 && op!=153 && op!=133 && op!=161 && op!=159 && op!=160 && op!=152 && op!=132) return false;
        pos=m.get16(PTR); depth=0; limit=pos+512;
        try {
            if(op==158||op==146){nativeCommand(op);return true;}
            statement(op);m.put16(PTR,pos);
        } catch(IllegalArgumentException ex){
            report(ex.getMessage());
        }
        c.pc=BEGIN;return true;
    }
    void state(StateIO s)throws java.io.IOException{
        random.seed=s.l(random.seed);lastRandom=s.d(lastRandom);
        pos=s.i(pos);depth=s.i(depth);limit=s.i(limit);
        s.buffer(output);outputPos=s.i(outputPos);error=s.b(error);
        inputNames=s.strings(inputNames);inputIndex=s.i(inputIndex);
        arrayBytes=s.i(arrayBytes);dataLink=s.i(dataLink);dataPos=s.i(dataPos);
        dataField=s.b(dataField);clockOffset=s.l(clockOffset);
        singleKey=s.b(singleKey);awaiting=s.b(awaiting);interruptInput=s.b(interruptInput);
        s.buffer(buffer);io.state(s);
        int n=s.range(vars.size(),0,65536);
        if(s.reading){
            vars.clear();
            while(n-->0){
                String name=s.str(null);
                Object value=s.b(false)?s.str(null):Double.valueOf(s.d(0));
                vars.put(name,value);
            }
        }else for(String name:new java.util.TreeSet<>(vars.keySet())){
            s.str(name);Object value=vars.get(name);
            if(s.b(value instanceof String))s.str((String)value);else s.d((Double)value);
        }
        n=s.range(arrays.size(),0,65536);
        if(s.reading){
            arrays.clear();
            while(n-->0){
                String name=s.str(null);int[] shape=new int[s.range(0,1,16)];
                s.ints(shape);arrays.put(name,shape);
            }
        }else for(String name:new java.util.TreeSet<>(arrays.keySet())){
            s.str(name);int[] shape=arrays.get(name);s.range(shape.length,1,16);s.ints(shape);
        }
        n=s.range(functions.size(),0,65536);
        if(s.reading){
            functions.clear();
            while(n-->0){
                String name=s.str(null);Function f=new Function();
                f.arg=s.str(null);f.start=s.i(0);f.end=s.i(0);functions.put(name,f);
            }
        }else for(String name:new java.util.TreeSet<>(functions.keySet())){
            s.str(name);Function f=functions.get(name);s.str(f.arg);s.i(f.start);s.i(f.end);
        }
        n=s.range(loops.size(),0,65);
        if(s.reading){
            loops.clear();
            while(n-->0){
                Loop loop=new Loop();loop.name=s.str(null);loop.step=s.d(0);loop.end=s.d(0);
                loop.location=new int[3];s.ints(loop.location);loops.addLast(loop);
            }
        }else for(Loop loop:loops){
            s.str(loop.name);s.d(loop.step);s.d(loop.end);s.ints(loop.location);
        }
        n=s.range(calls.size(),0,64);
        if(s.reading){
            calls.clear();
            while(n-->0){int[] call=new int[4];s.ints(call);calls.addLast(call);}
        }else for(int[] call:calls)s.ints(call);
    }
}
