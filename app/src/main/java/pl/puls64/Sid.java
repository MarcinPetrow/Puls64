// SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
// SPDX-License-Identifier: GPL-3.0-or-later

package pl.puls64;

import java.util.Arrays;

/** Three digital voices. Sample-level envelope and filter approximations, PAL clock. */
final class Sid {
    static final int RATE=48000;
    private static final double[] TIMES={.002,.008,.016,.024,.038,.056,.068,.080,.100,.250,.500,.800,1,3,5,8};
    final int[] reg=new int[32],phase=new int[3],noise=new int[3],stage=new int[3],out=new int[3];
    final double[] env=new double[3];
    final short[] audio=new short[1024];
    int count,frac,last;
    private double low,band,dc;
    void reset() {
        Arrays.fill(reg,0); Arrays.fill(phase,0); Arrays.fill(noise,0x7ffff8);
        Arrays.fill(env,0); Arrays.fill(stage,0); Arrays.fill(out,0);
        low=band=dc=0; count=frac=last=0;
    }
    void write(int i,int v) {
        last=v;
        if(i<21 && i%7==4 && ((v^reg[i])&1)!=0) stage[i/7]=v&1;
        reg[i]=v;
    }
    int read(int i) {
        if(i==25||i==26) return 255;
        if(i==27) return out[2]>>>4;
        if(i==28) return (int)(env[2]*255);
        return last;
    }
    void clock() {
        frac+=RATE;
        while(frac>=985248) {
            frac-=985248;
            audio[count++]=sample();
        }
    }
    private short sample() {
        double straight=0,wet=0;
        int edges=0;
        for(int i=0;i<3;i++) {
            int k=i*7,old=phase[i],freq=reg[k]+(reg[k+1]<<8);
            int next=(old+(int)(freq*(985248.0/RATE)+.5))&0xffffff;
            if((reg[k+4]&8)!=0) {next=0;noise[i]=0x7ffff8;}
            if((~old&next&0x800000)!=0) edges|=1<<i;
            if((~old&next&0x080000)!=0)
                noise[i]=((noise[i]<<1)&0x7fffff)|(((noise[i]>>22)^(noise[i]>>17))&1);
            phase[i]=next;
        }
        for(int i=0;i<3;i++) {
            int k=i*7,ctrl=reg[k+4],ad=reg[k+5],sr=reg[k+6],prev=(i+2)%3;
            if((ctrl&2)!=0 && (edges&(1<<prev))!=0) phase[i]=0;
            int phi=phase[i], wave=4095;
            if((ctrl&16)!=0) {
                int sign=(ctrl&4)==0?phi:phi^phase[prev];
                wave&=((sign&0x800000)!=0?~phi:phi)>>>11;
            }
            if((ctrl&32)!=0) wave&=phi>>12;
            if((ctrl&64)!=0 && (phi>>>12)<(reg[k+2]+((reg[k+3]&15)<<8)) && (ctrl&8)==0) wave=0;
            if((ctrl&128)!=0) wave&=(noise[i]>>>9);
            if((ctrl&240)==0) wave=0;
            out[i]=wave;
            if(stage[i]==1) {
                env[i]+=1/(RATE*TIMES[ad>>4]);
                if(env[i]>=1) { env[i]=1; stage[i]=2; }
            } else {
                double target=stage[i]==2?(sr>>4)/15.0:0;
                int rate=stage[i]==2?(ad&15):(sr&15);
                if(env[i]>target) env[i]=Math.max(target,env[i]-1/(3*RATE*TIMES[rate]));
            }
            double value=(ctrl&240)==0?0:(wave-2048)*env[i];
            if((reg[23]&(1<<i))!=0) wet+=value;
            else if(i!=2 || (reg[24]&128)==0) straight+=value;
        }
        double f=.004+((reg[21]&7)+(reg[22]<<3))*.00034;
        low+=f*band;
        double high=wet-low-(1.4-(reg[23]>>4)*.078)*band;
        band+=f*high;
        int mix=reg[24];
        if((mix&16)!=0) straight+=low;
        if((mix&32)!=0) straight+=band;
        if((mix&64)!=0) straight+=high;
        double v=(straight+55)*(mix&15)*.24;
        dc+=.003*(v-dc);
        return (short)Math.max(-32767,Math.min(32767,v-dc));
    }
    void state(StateIO s)throws java.io.IOException{
        s.ints(reg);s.ints(phase);s.ints(noise);s.ints(stage);s.ints(out);
        s.samples(audio);
        count=s.i(count);frac=s.i(frac);last=s.i(last);
        low=s.d(low);band=s.d(band);dc=s.d(dc);
        for(int j=0;j<env.length;j++)env[j]=s.d(env[j]);
        StateIO.require(count>=0&&count<=audio.length);
    }
}
