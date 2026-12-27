// SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
// SPDX-License-Identifier: GPL-3.0-or-later

package pl.puls64;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/** CRT container and expansion-port logic. ROM pages point into the embedded file. */
final class Cartridge {
    static final int GENERIC=0,OCEAN=5,FUN=7,SUPER=8,GS=15,WARP=16,
        DINAMIC=17,ZAXXON=18,MAGIC=19,EASY=32,RGCD=57,GMOD2=60;
    private final boolean reverse;
    private static String label(int t){
        switch(t){
            case OCEAN:return "Ocean";
            case FUN:return "Fun Play / Power Play";
            case SUPER:return "Super Games";
            case GS:return "C64GS / System 3";
            case WARP:return "Warp Speed";
            case DINAMIC:return "Dinamic";
            case ZAXXON:return "Zaxxon / Super Zaxxon";
            case MAGIC:return "Magic Desk";
            case EASY:return "EasyFlash";
            case RGCD:return "RGCD";
            case GMOD2:return "GMod2";
            default:throw new IllegalArgumentException("CRT • Nieobsługiwany typ sprzętu "+t+".");
        }
    }
    static final int OFF=0,LO=1,BOTH=2,ULTIMAX=3;
    static final int MAX=1152*1024;
    private static final String MAGIC_TEXT="C64 CARTRIDGE   ";
    private static final int PAGE=8192;
    final String name,model;
    final byte[] image;
    final int type;
    private final int initial,mask;
    private final int[] low=new int[128],high=new int[128];
    private final byte[] ioRam=new byte[256];
    private int bank,control;
    int mode;
    static boolean matches(byte[] b){return tag(b,0,MAGIC_TEXT);}
    private static boolean tag(byte[] b,int at,String s){
        if(b.length-at<s.length())return false;
        for(int i=0;i<s.length();i++)if(b[at+i]!=s.charAt(i))return false;
        return true;
    }
    private static int u16(byte[] b,int p){return (b[p]&255)*256+(b[p+1]&255);}
    private static int u32(byte[] b,int p){return (u16(b,p)<<16)|u16(b,p+2);}
    private static void require(boolean valid,String why){
        if(!valid)throw new IllegalArgumentException("CRT • "+why);
    }
    private static void map(int[] pages,int bank,int offset){
        require(pages[bank]==0,"Powtórzony blok ROM w banku "+bank+".");
        pages[bank]=offset;
    }
    Cartridge(byte[] bytes,String filename){
        require(bytes.length>=64 && bytes.length<=MAX && matches(bytes),"Wybierz obraz kartridża Commodore 64.");
        image=bytes.clone();
        int at=u32(image,16),version=u16(image,20);
        require(at>=64&&at<=image.length-16,"Błędna długość nagłówka.");
        require(version==0x100||version==0x101||version==0x200,"Nieobsługiwana wersja formatu.");
        type=u16(image,22);
        int ex=image[24],game=image[25];
        require((ex==0||ex==1)&&(game==0||game==1),"Niepoprawne linie GAME/EXROM.");
        reverse=type==RGCD && image[26]==1;
        require(version==0x100||image[26]==0||reverse,"Nieobsługiwany podtyp kartridża.");
        int end=32;
        while(end<64 && image[end]!=0)end++;
        String title=new String(image,32,end-32,StandardCharsets.ISO_8859_1).replaceAll("[\\p{Cntrl}]"," ").trim();
        name=title.isEmpty()?filename:title;
        String board=type==GENERIC?"":reverse?"Hucky":label(type);
        int limit=type==GENERIC||type==WARP?1:type==ZAXXON?2:type==SUPER?4:type==RGCD?8:
            type==DINAMIC?16:type==MAGIC?128:64;
        int config=ex==1?(game==1?OFF:ULTIMAX):(game==1?LO:BOTH);
        int last=0;
        while(at<image.length){
            require(image.length-at>=16 && tag(image,at,"CHIP"),"Brak nagłówka CHIP.");
            int kind=u16(image,at+8),n=u16(image,at+10),address=u16(image,at+12),size=u16(image,at+14);
            require(u32(image,at+4)==size+16 && size<=image.length-at-16,"Uszkodzony lub niepełny blok CHIP.");
            require(kind==0||kind==2,"Wymagana jest pamięć ROM lub Flash.");
            require(n<limit,"Bank ROM poza zakresem.");
            last=Math.max(last,n);
            int data=at+16;
            if(type==GENERIC){
                if(address==0x8000 && (size==PAGE||size==2*PAGE)){
                    map(low,n,data);
                    if(size==2*PAGE)map(high,n,data+PAGE);
                }else if(config==BOTH && address==0xa000 && size==PAGE)map(high,n,data);
                else if(config==ULTIMAX && ((address==0xe000 && size==PAGE)||(address==0xf000 && size==4096)))
                    map(high,n,size==4096?-data:data);
                else require(false,"Nieobsługiwany układ pamięci standardowego CRT.");
            }else if(type==SUPER||type==WARP){
                require((address==0x8000&&(size==PAGE||size==2*PAGE))||
                    (address==0xa000&&size==PAGE),"Wymagany jest bank 16 KB.");
                map(address==0x8000?low:high,n,data);
                if(size==2*PAGE)map(high,n,data+PAGE);
            }else if(type==ZAXXON){
                if(n==0&&address==0x8000&&size==4096)map(low,0,-data);
                else{
                    require(address==0xa000&&size==PAGE,"Błędny blok Zaxxon.");
                    map(high,n,data);
                }
            }else if(type==EASY){
                require((size==PAGE||size==2*PAGE && address==0x8000) &&
                        (address==0x8000||address==0xa000||address==0xe000),"Błędny blok EasyFlash.");
                map(address==0x8000?low:high,n,data);
                if(size==2*PAGE)map(high,n,data+PAGE);
            }else{
                require(size==PAGE && (address==0x8000||type==OCEAN && address==0xa000),"Błędna strona ROM.");
                map(low,n,data);
                if(type==OCEAN)map(high,n,data);
            }
            at=data+size;
        }
        if(type==GENERIC){
            require(config!=OFF && (config==ULTIMAX||low[0]!=0) && (config==LO?high[0]==0:high[0]!=0),
                    "Linie GAME/EXROM nie pasują do bloków ROM.");
            initial=config;model=config==ULTIMAX?"Ultimax":config==BOTH?"Standard 16 KB":"Standard 8 KB";
        }else{
            require(type==EASY?high[0]!=0:low[0]!=0,"Brak banku startowego.");
            if(type==SUPER||type==WARP)
                for(int n=0;n<limit;n++)require(low[n]!=0&&high[n]!=0,"Niepełny bank 16 KB nr "+n+".");
            if(type==ZAXXON)require(high[0]!=0&&high[1]!=0,"Brakuje górnego banku Zaxxon.");
            if(type==FUN && last>=16){
                // Old CRTs label CHIP packets with the actual $DE00 values.
                int[] raw=low.clone();Arrays.fill(low,0);
                for(int n=0;n<=last;n++)if(raw[n]!=0){
                    require((n&~0x39)==0,"Nieprawidłowy bank Fun Play.");
                    map(low,funBank(n),raw[n]);
                }
            }
            if(type==RGCD){
                require(last==0||last==1||last==3||last==7,"Nieprawidłowy rozmiar RGCD.");
                for(int n=0;n<=last;n++)require(low[n]!=0,"Niepełny obraz RGCD.");
            }
            initial=type==EASY?ULTIMAX:(type==OCEAN&&last<32||type==SUPER||type==WARP||type==ZAXXON)?BOTH:LO;
            model=board;
        }
        mask=type==EASY||type==GS||type==GMOD2?63:type==FUN||type==DINAMIC?15:last==0?0:(Integer.highestOneBit(last)<<1)-1;
        reset();
    }
    private static int funBank(int v){return ((v>>3)&7)|((v&1)<<3);}
    void reset(){control=0;bank=reverse?mask:0;mode=initial;Arrays.fill(ioRam,(byte)0);}
    int rom(boolean upper,int addr){
        if(type==ZAXXON&&!upper){
            bank=(addr>>12)&1;
            return image[-low[0]+(addr&4095)]&255;
        }
        int offset=(upper?high:low)[bank];
        if(offset==0)return 255;
        return image[offset<0?-offset+(addr&4095):offset+(addr&8191)]&255;
    }
    int readIo(int addr){
        if(type==GS && addr<0xdf00)bank=addr&mask;
        if(type==DINAMIC && addr<0xde10)bank=addr&15;
        if(type==WARP)return image[low[0]+(addr&8191)]&255;
        if(type==EASY && addr>=0xdf00)return ioRam[addr&255]&255;
        return 255;
    }
    void writeIo(int addr,int v){
        if(type==WARP){mode=addr<0xdf00?BOTH:OFF;return;}
        if(addr>=0xdf00){
            if(type==SUPER&&(control&8)==0){
                control=v&15;bank=v&3;mode=(v&4)==0?BOTH:OFF;
            }
            if(type==EASY)ioRam[addr&255]=(byte)v;
            return;
        }
        switch(type){
            case FUN:bank=funBank(v);mode=(v&0xc6)==0x86?OFF:LO;break;
            case RGCD:
                if(mode!=OFF){
                    bank=(reverse?~v:v)&mask;
                    if((v&8)!=0)mode=OFF;
                }
                break;
            case GMOD2:bank=v&63;mode=(v&64)==0?LO:OFF;break;
            case MAGIC:bank=v&mask;mode=(v&128)==0?LO:OFF;break;
            case GS:bank=addr&mask;break;
            case OCEAN:bank=v&mask;break;
            case EASY:
                if((addr&2)==0)bank=v&mask;
                else{
                    control=v;
                    boolean romH=(v&4)==0||(v&1)!=0; // Boot jumper enabled
                    mode=(v&2)==0?(romH?ULTIMAX:OFF):(romH?BOTH:LO);
                }
                break;
        }
    }
    void state(StateIO s)throws IOException{
        bank=s.range(bank,0,mask);control=s.range(control,0,255);mode=s.range(mode,OFF,ULTIMAX);
        if(type==EASY)s.bytes(ioRam);
    }
}
