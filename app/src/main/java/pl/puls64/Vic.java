// SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
// SPDX-License-Identifier: GPL-3.0-or-later

package pl.puls64;

import java.util.Arrays;

/** PAL VIC-II with an eight-dot video pipeline and bus arbitration. Frame pixels are in ARGB format. */
final class Vic {
    static final int WIDTH=368, HEIGHT=248;
    static final int[] RGB={
        0xff080811,0xfffcf9ef,0xff943e4e,0xff82d7cf,
        0xff9d4fa5,0xff65b751,0xff352a98,0xffefe580,
        0xffa46434,0xff684720,0xffd0737d,0xff47474c,
        0xff77767d,0xffacf48d,0xff8d85e9,0xffadaeb3
    };
    final int[] frame=new int[WIDTH*HEIGHT],reg=new int[64];
    private final int[] solid=new int[WIDTH],owner=new int[WIDTH];
    private final Machine m;
    int line,bank;
    boolean irq;
    Vic(Machine host){ m=host; }
    void reset() {
        Arrays.fill(frame,RGB[0]); Arrays.fill(reg,0);
        line=bank=0; irq=false;resetClock();
    }
    private int fetch(int offset) {
        int addr=bank|(offset&16383);
        if(m.ultimax()){
            if((addr&0x3fff)>=0x3000)return m.cart.rom(true,0xf000|(addr&4095));
            return m.ram[addr]&255;
        }
        if((addr&0x7000)==0x1000) return m.rom.font[addr&4095]&255;
        return m.ram[addr]&255;
    }
    int read(int i) {
        if(i>=47) return 255;
        if(i>=32) return reg[i]|240;
        switch(i) {
            case 17:return (reg[17]&127)|((line&256)>>>1);
            case 18:return line&255;
            case 22:return reg[i]|192;
            case 24:return reg[i]|1;
            case 25:return reg[i]|112|(irq?128:0);
            case 26:return reg[i]|240;
            case 30:case 31: int v=reg[i]; reg[i]=0; return v;
            default:return reg[i];
        }
    }
    void write(int i,int v) {
        if(i==30 || i==31 || i>=47) return;
        if(i==23){
            // Clearing Y expansion in cycle 15 modifies the next data address.
            if(cycle==15)crunch|=expanded&~v;
            expanded&=v;
        }
        if(i==25) reg[25]&=~v;
        else reg[i]=(i>=32 || i==26)?v&15:v;
        if((i==17||i==18)&&line>=0)compareRaster();
        updateIrq();
    }
    private void updateIrq(){ irq=(reg[25]&reg[26]&15)!=0; }
    private void raise(int bit){ reg[25]|=bit; updateIrq(); }
    private final int[] cells=new int[40],inks=new int[40];
    private final int[] gfx=new int[WIDTH],spriteRow=new int[8],spriteBits=new int[8];
    // spriteRow holds the six-bit MCBASE byte index. Each pair of
    // fetch cycles shares one pointer. No other sprite can overlap it.
    private final int[] cursor=new int[8],outside=new int[8];
    private int screenBase,row,dma,visible,expanded,stallBits,offset;
    private int cycle,crunch,pointer,nextVisible;
    private int counter,index;
    private boolean den,bad,display,vertical,closed,compared;
    private void resetClock(){
        den=bad=display=compared=false;vertical=closed=true;
        screenBase=row=dma=visible=expanded=stallBits=0;offset=-1;
        cycle=crunch=pointer=nextVisible=counter=index=0;Arrays.fill(cursor,-1);
        Arrays.fill(spriteRow,0);Arrays.fill(spriteBits,0);
        Arrays.fill(cells,0);Arrays.fill(inks,0);
    }
    private void compareRaster(){
        if(!compared && line==(reg[18]|((reg[17]&128)<<1))){
            compared=true;raise(1);
        }
    }
    void startLine(int n){
        line=n;compared=false;bad=false;
        if(n==0){den=false;screenBase=row=0;display=false;}
        else compareRaster();
        visible=nextVisible;cycle=0;crunch=0;
        if(visible!=0)Arrays.fill(cursor,-1);
        offset=n>=27&&n<27+HEIGHT?(n-27)*WIDTH:-1;
        if(offset>=0){
            Arrays.fill(solid,0);Arrays.fill(gfx,reg[33]);
            if(visible!=0)Arrays.fill(owner,0);
        }
    }
    private void verticalBorder(){
        boolean large=(reg[17]&8)!=0;
        if(line==(large?251:247))vertical=true;
        if(line==(large?51:55)&&(reg[17]&16)!=0)vertical=false;
    }
    private void bankPins(){bank=((~m.cia2.pins(0))&3)<<14;}
    // Numbering follows the 6569 PAL timing chart (1..63). Return true if
    // BA is low. The CPU may still finish writes in the three lead cycles.
    boolean clock(int c){
        cycle=c;
        if(line==0 && c==2)compareRaster();
        if(line==48 && (reg[17]&16)!=0)den=true;
        if(c==14){counter=screenBase;index=0;}
        bad=den&&line>=48&&line<=247&&(line&7)==(reg[17]&7);
        if(bad){
            display=true;
            if(c==14)row=0;
        }
        if(c==16){
            verticalBorder();
            if(!vertical)closed=false;
            advanceSprites();
        }
        if(c==55||c==56)selectSprites();
        if(c==56)expanded^=reg[23]&dma;
        if(c==58){
            nextVisible=visible&dma;
            for(int active=dma;active!=0;active&=active-1){
                int i=Integer.numberOfTrailingZeros(active);
                if(reg[2*i+1]==(line&255))nextVisible|=1<<i;
            }
            if(row==7){
                screenBase=counter;
                if(!bad)display=false;
            }
            if(display)row=(row+1)&7;
        }
        if(c==63)verticalBorder();
        if(c<=10 || c>=58){
            int k=c<=10?c+5:c-58;
            if((dma&(1<<(k>>1)))!=0)fetchSprite(k>>1,(k&1)==0);
        }
        // Graphics reads precede the next matrix read on the same cycle.
        if(c>=16&&c<=55){
            if(offset>=0&&!vertical)glyph(c-16);
            if(display){counter=(counter+1)&1023;index++;}
        }
        if(bad&&c>=15&&c<=54 && index<40){
            bankPins();
            cells[index]=fetch(((reg[24]&240)<<6)+counter);
            inks[index]=m.colors[counter]&15;
        }
        if(offset>=0 && c>=13 && c<=58)renderGroup(c);
        else if((visible&(visible-1))!=0){
            // Border and blanking hide the pixels, not the sprite comparator.
            Arrays.fill(outside,0);
            int x=c<=12?400+c*8:(c-13)*8;
            drawSprites(x,x+8,false);
        }
        if(c>=12&&c<=54)return bad;
        if(c<=10||c>=55)return (stallBits&(1<<(c>=55?c-55:c+8)))!=0;
        return false;
    }
    private void selectSprites(){
        // Start on a Y match for the *next* line. A change of Y during DMA
        // does not rewind or cancel a sprite already being displayed.
        for(int bits=reg[21]&~dma;bits!=0;bits&=bits-1){
            int i=Integer.numberOfTrailingZeros(bits);
            if(reg[2*i+1]==(line&255)){
                dma|=1<<i;spriteRow[i]=0;expanded&=~(1<<i);
            }
        }
        // Sprite 0 fetches on 58/59. The other seven follow in pairs,
        // wrapping around to the first ten cycles of the next line.
        stallBits=0;
        for(int bits=dma;bits!=0;bits&=bits-1)
            stallBits|=31<<(2*Integer.numberOfTrailingZeros(bits));
    }
    private void advanceSprites(){
        for(int bits=dma;bits!=0;bits&=bits-1){
            int i=Integer.numberOfTrailingZeros(bits),mask=1<<i;
            int base=spriteRow[i],mc=(base+3)&63;
            if((crunch&mask)!=0)spriteRow[i]=((base&mc)&42)|((base|mc)&21);
            else if((expanded&mask)==0)spriteRow[i]=mc;
            if(spriteRow[i]==63)dma&=~mask;
        }
        crunch=0;
    }
    private void fetchSprite(int i,boolean first){
        bankPins();
        int n=spriteRow[i];
        if(first){
            pointer=fetch(((reg[24]&240)<<6)+1016+i)<<6;
            spriteBits[i]=fetch(pointer|n)<<16;
        }else{
            spriteBits[i]|=fetch(pointer|((n+1)&63))<<8|fetch(pointer|((n+2)&63));
        }
    }
    // Buffer colour and foreground information together. The eight shifted
    // pixels can spill into the following group if XSCROLL is nonzero.
    private void glyph(int col){
        int code=display?cells[index]:0,color=display?inks[index]:0;
        boolean bitmap=(reg[17]&32)!=0,extra=(reg[17]&64)!=0,multi=(reg[22]&16)!=0;
        int chars=(reg[24]&14)<<10;
        int x=24+col*8+(reg[22]&7);
        int slot=counter;
        bankPins();
        int address=bitmap?(chars&8192)+(slot<<3)+row:chars+((extra?code&63:code)<<3)+row;
        if(!display)address=0x3fff;
        if(extra)address&=~0x600;
        int bits=fetch(address);
        boolean invalid=extra&&(multi||bitmap);
        if(multi&&(bitmap||color>=8)){
            int c1=bitmap?code>>4:reg[34],c2=bitmap?code&15:reg[35],c3=bitmap?color:color&7;
            for(int bit=6;bit>=0;bit-=2,x+=2){
                int pair=(bits>>>bit)&3;
                gfx[x]=gfx[x+1]=invalid?0:pair==0?reg[33]:pair==1?c1:pair==2?c2:c3;
                solid[x]=solid[x+1]=pair>>1;
            }
        }else{
            int paper=bitmap?code&15:extra?reg[33+(code>>6)]:reg[33];
            int ink=bitmap?code>>4:color;
            for(int bit=7;bit>=0;bit--,x++){
                int fg=(bits>>>bit)&1;
                // MCM selects collision pairs even for a single-colour character.
                solid[x]=multi?(bits>>>(bit|1))&1:fg;
                gfx[x]=invalid?0:fg==0?paper:ink;
            }
        }
    }
    private void renderGroup(int c){
        int x=(c-13)*8,end=x+8;
        boolean wide=(reg[22]&8)!=0;
        if(c==56&&wide)closed=true;
        int backdrop=RGB[reg[33]];
        if(vertical||c<16||c>=57)Arrays.fill(frame,offset+x,offset+end,backdrop);
        else for(int px=x;px<end;px++)frame[offset+px]=RGB[gfx[px]];
        if(visible!=0)drawSprites(x,end,true);
        // The border covers sprites after the collision logic. CSEL can
        // change between the two right-edge comparisons to open the border.
        int edge=RGB[reg[32]];
        if(closed)Arrays.fill(frame,offset+x,offset+end,edge);
        else if(c==16&&!wide)Arrays.fill(frame,offset+x,offset+x+7,edge);
        if(c==54&&!wide){closed=true;frame[offset+end-1]=edge;}
    }
    private void drawSprites(int start,int end,boolean onScreen){
        for(int enabled=visible;enabled!=0;enabled&=enabled-1){
            int i=Integer.numberOfTrailingZeros(enabled),mask=1<<i;
            int pos=start,half=cursor[i];
            if(half>=48)continue;
            if(half<0){
                int x=reg[2*i]+((reg[16]&mask)!=0?256:0);
                if(x<start||x>=end)continue;
                pos=x;half=0;
            }
            // Once X matches, later writes to X cannot move an active shifter.
            boolean mc=(reg[28]&mask)!=0,behind=(reg[27]&mask)!=0;
            int step=(reg[29]&mask)!=0?1:2;
            for(;pos<end&&half<48;pos++,half+=step){
                int bit=half>>>1;
                int pattern=mc?(spriteBits[i]>>>(22-(bit&~1)))&3:(spriteBits[i]>>>(23-bit))&1;
                if(pattern==0)continue;
                int prior=onScreen?owner[pos]:outside[pos-start];
                if(prior!=0){
                    if(reg[30]==0)raise(4);
                    reg[30]|=prior|mask;
                }
                if(!onScreen){outside[pos-start]|=mask;continue;}
                if(solid[pos]!=0){
                    if(reg[31]==0)raise(2);
                    reg[31]|=mask;
                }
                if(prior==0&&!(behind&&solid[pos]!=0))
                    frame[offset+pos]=RGB[reg[mc&&pattern!=2?(pattern==1?37:38):39+i]];
                owner[pos]|=mask;
            }
            cursor[i]=half;
        }
    }
    void sequencer(StateIO s)throws java.io.IOException{
        pointer=s.range(pointer,0,16320);nextVisible=s.range(nextVisible,0,255);
        cycle=s.range(cycle,0,63);crunch=s.range(crunch,0,255);
        counter=s.range(counter,0,1023);index=s.range(index,0,40);
        for(int i=0;i<8;i++){
            cursor[i]=s.range(cursor[i],-1,49);
            StateIO.require(spriteRow[i]>=0&&spriteRow[i]<=63);
        }
    }
    void migrateV2(){
        nextVisible=dma;
        for(int i=0;i<8;i++)spriteRow[i]=(spriteRow[i]*3)&63;
        expanded=dma&reg[23]&~expanded;
    }
    // Snapshots are taken at the PAL frame boundary. Only the first few
    // cycles of line 0 can have elapsed, so there is no partial visible row.
    void timing(StateIO s)throws java.io.IOException{
        s.ints(cells);s.ints(inks);s.ints(spriteRow);s.ints(spriteBits);
        screenBase=s.range(screenBase,0,1023);row=s.range(row,0,7);
        dma=s.range(dma,0,255);visible=s.range(visible,0,255);expanded=s.i(expanded);stallBits=s.i(stallBits);
        den=s.b(den);bad=s.b(bad);display=s.b(display);vertical=s.b(vertical);
        closed=s.b(closed);compared=s.b(compared);
        if(s.reading)offset=-1;
    }
    void state(StateIO s)throws java.io.IOException{
        s.ints(reg);
        line=s.i(line);bank=s.i(bank);
        irq=s.b(irq);
    }
}
