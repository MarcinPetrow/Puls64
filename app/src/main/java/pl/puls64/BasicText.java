// SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
// SPDX-License-Identifier: GPL-3.0-or-later

package pl.puls64;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/** BASIC V2 listing codec. It never writes to the running machine. */
final class BasicText {
    private static final String[] WORDS=(
        "END FOR NEXT DATA INPUT# INPUT DIM READ LET GOTO RUN IF RESTORE GOSUB RETURN REM "+
        "STOP ON WAIT LOAD SAVE VERIFY DEF POKE PRINT# PRINT CONT LIST CLR CMD SYS OPEN CLOSE GET NEW "+
        "TAB( TO FN SPC( THEN NOT STEP + - * / ^ AND OR > = < SGN INT ABS USR FRE POS SQR RND LOG "+
        "EXP COS SIN TAN ATN PEEK LEN STR$ VAL ASC CHR$ LEFT$ RIGHT$ MID$ GO").split(" ");
    private static final String[] CONTROLS={
        "CLR","HOME","DOWN","UP","LEFT","RIGHT","RVS ON","RVS OFF","BLACK","WHITE","RED","CYAN",
        "PURPLE","GREEN","BLUE","YELLOW","ORANGE","BROWN","LIGHT RED","DARK GREY","GREY","LIGHT GREEN","LIGHT BLUE","LIGHT GREY"};
    private static final int[] CODES={147,19,17,145,157,29,18,146,144,5,28,159,156,30,31,158,129,149,150,151,152,153,154,155};
    static final int MAX=131072, BASE=2049;
    static String word(int token){return WORDS[token-128];}
    static final class Issue extends IllegalArgumentException {
        final int row;
        Issue(int row,String detail){super((row==0?"":"Wiersz "+row+" · ")+detail);this.row=row;}
    }
    static String source(byte[] data){
        if(data.length>MAX)throw new Issue(0,"Plik BAS przekracza 128 KiB.");
        try{
            String text=StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(data)).toString();
            if(text.startsWith("\ufeff"))text=text.substring(1);
            return text.replace("\r\n","\n").replace('\r','\n');
        }catch(CharacterCodingException e){throw new Issue(0,"Wybierz tekst BAS w UTF-8 lub ASCII.");}
    }
    private static int match(String s,int i){
        if(s.charAt(i)=='?')return 153;
        if(s.charAt(i)=='π'||s.charAt(i)=='Π')return 255;
        for(int w=0;w<WORDS.length;w++)
            if(s.charAt(i)==WORDS[w].charAt(0)&&s.startsWith(WORDS[w],i))return w+128;
        return -1;
    }
    static int keyword(String s,int offset){return match(s,offset);}
    private static int escape(String name,int row){
        for(int i=0;i<CODES.length;i++)if(CONTROLS[i].equals(name))return CODES[i];
        if(name.matches("[0-9]{1,3}")){
            int n=Integer.parseInt(name);
            if(n>0&&n<=255)return n;
        }
        throw new Issue(row,"Nieznany kod PETSCII {"+name+"}.");
    }
    private static String upper(String line){
        char[] chars=line.toCharArray();
        for(int i=0;i<chars.length;i++){
            char c=chars[i];
            if(c>='a'&&c<='z')chars[i]=(char)(c-32);
            if(c=='\t')chars[i]=' ';
            if(c=='↑')chars[i]='^';
            if(c=='←')chars[i]='_';
            if(c=='£')chars[i]='\\';
        }
        return new String(chars);
    }
    private static byte[] encode(String text,int at,int row,boolean compact){
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        boolean quote=false,data=false,rem=false;
        for(int i=at;i<text.length();){
            char c=text.charAt(i);
            if(!quote&&!data&&!rem){
                int t=match(text,i);
                if(t!=-1){
                    out.write(t);rem=t==143;data=t==131;
                    i+=(t==255||c=='?')?1:word(t).length();
                    continue;
                }
                if(compact&&c==' '){i++;continue;}
            }
            if(c=='{'&&(quote||data||rem)){
                int end=text.indexOf('}',i+1);
                if(end<0||end-i>16)throw new Issue(row,"Niepełny kod PETSCII.");
                out.write(escape(text.substring(i+1,end),row));i=end+1;continue;
            }
            if(c<32||c>95)throw new Issue(row,"Znak „"+c+"” jest poza alfabetem C64. Użyj znaków bez ogonków.");
            if(c=='"'&&!rem)quote=!quote;
            if(c==':'&&!quote)data=false;
            out.write(c);i++;
        }
        if(out.size()>250)throw new Issue(row,"Po zamianie poleceń na tokeny wiersz przekracza 250 bajtów.");
        return out.toByteArray();
    }
    private static void put(ByteArrayOutputStream out,int v){out.write(v);out.write(v>>8);}
    static byte[] compile(String text){return compile(text,false);}
    static byte[] compile(String text,boolean compact){
        if(text.length()>MAX)throw new Issue(0,"Za długi listing.");
        String[] lines=text.replace("\r\n","\n").replace('\r','\n').split("\n",-1);
        ByteArrayOutputStream out=new ByteArrayOutputStream();put(out,BASE);
        int prev=-1,row=0;
        for(String line:lines){
            row++;
            String s=upper(line);
            int i=0;while(i<s.length()&&s.charAt(i)==' ')i++;
            if(i==s.length())continue;
            int first=i,n=0;
            while(i<s.length()&&s.charAt(i)>='0'&&s.charAt(i)<='9'){
                n=n*10+s.charAt(i++)-'0';
                if(n>63999)throw new Issue(row,"Numer linii musi być w zakresie 0–63999.");
            }
            if(first==i)throw new Issue(row,"Zacznij od numeru linii, np. 10 PRINT \"HEJ\".");
            if(n<=prev)throw new Issue(row,"Numer "+n+" musi być większy od "+prev+".");
            if(i<s.length()&&s.charAt(i)==' ')i++;
            if(i==s.length()||s.substring(i).trim().isEmpty())throw new Issue(row,"Brak instrukcji po numerze "+n+".");
            byte[] body=encode(s,i,row,compact);
            int next=BASE+out.size()-2+5+body.length;
            if(next+2>40960)throw new Issue(row,"Za mało pamięci BASIC.");
            put(out,next);put(out,n);out.write(body,0,body.length);out.write(0);
            prev=n;
        }
        if(prev<0)throw new Issue(0,"Dodaj przynajmniej jedną linię BASIC.");
        put(out,0);return out.toByteArray();
    }
    private static int u16(byte[] b,int at){return (b[at]&255)+((b[at+1]&255)<<8);}
    private static Issue unsafe(){return new Issue(0,"Nie można odtworzyć pełnego programu jako tekstu BASIC. Zapisz go jako PRG.");}
    private static String literal(int value){
        if(value>=32&&value<=95)return Character.toString((char)value);
        for(int i=0;i<CODES.length;i++)if(value==CODES[i])return "{"+CONTROLS[i]+"}";
        return "{"+value+"}";
    }
    static String listing(byte[] prg){
        if(prg.length<9||prg.length>40960-BASE+2||u16(prg,0)!=BASE)throw unsafe();
        int at=2;StringBuilder answer=new StringBuilder();
        while(at+1<prg.length&&u16(prg,at)!=0){
            int end=u16(prg,at)-BASE+2;
            if(end<at+6||end>prg.length-2||prg[end-1]!=0)throw unsafe();
            answer.append(u16(prg,at+2)).append(' ');
            boolean quote=false,rem=false,data=false;
            for(int i=at+4;i<end-1;i++){
                int c=prg[i]&255;
                if(c==0)throw unsafe();
                if(!quote&&!rem&&!data&&c>=128){
                    if(c==255)answer.append('π');
                    else if(c<=203)answer.append(word(c));
                    else throw unsafe();
                    if(c==143)rem=true;
                    if(c==131)data=true;
                }else {
                    if(c==34&&!rem)quote=!quote;
                    if(c==':'&&!quote)data=false;
                    answer.append(literal(c));
                }
            }
            answer.append('\n');at=end;
        }
        // Never silently discard a SYS payload, overlapping lines or nonstandard tokens.
        if(at!=prg.length-2||!Arrays.equals(prg,compile(answer.toString())))throw unsafe();
        return answer.toString();
    }
    private BasicText(){}
}
