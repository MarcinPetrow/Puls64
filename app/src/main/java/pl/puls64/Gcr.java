// SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
// SPDX-License-Identifier: GPL-3.0-or-later

package pl.puls64;

import java.util.Arrays;

/** Read-only, byte-aligned 1541 track synthesized from sectors. No disk ROM code. */
final class Gcr {
    private static final int[] CODE={10,11,18,19,14,15,22,23,9,25,26,27,13,29,30,21};
    static int zone(int t){return t<=17?3:t<=24?2:t<=30?1:0;}
    static int period(int t){return 32-2*zone(t);}
    private static int encode(byte[] target,int start,byte[] source){
        int shift=0,n=0;
        for(int b:source){
            shift=(shift<<10)|(CODE[(b>>4)&15]<<5)|CODE[b&15];
            n+=10;
            target[start++]=(byte)(shift>>(n-=8));
            if(n>=8)target[start++]=(byte)(shift>>(n-=8));
        }
        return start;
    }
    static byte[] track(Disk disk,int t){
        int count=t<=17?21:t<=24?19:t<=30?18:17;
        byte[] ring=new byte[200000/period(t)];
        Arrays.fill(ring,(byte)0x55);
        if(disk==null||t>disk.tracks)return ring;
        byte[] bam=disk.readSector(18,0);
        int a=bam[162]&255,b=bam[163]&255;
        for(int sector=0;sector<count;sector++){
            int p=sector*ring.length/count;
            int err=disk.errorCode(t,sector);
            if(err==3)continue;
            Arrays.fill(ring,p,p+5,(byte)255);
            int id=err==11?a^255:a;
            byte[] head={(byte)(err==2?0:8),(byte)(sector^t^id^b^(err==9?255:0)),(byte)sector,(byte)t,
                    (byte)b,(byte)id,15,15};
            p=encode(ring,p+5,head)+9;
            Arrays.fill(ring,p,p+5,(byte)255);
            byte[] block=new byte[260];
            block[0]=(byte)(err==4?0:7);
            System.arraycopy(disk.readSector(t,sector),0,block,1,256);
            for(int i=1;i<=256;i++)block[257]^=block[i];
            if(err==5)block[257]^=255;
            encode(ring,p+5,block);
        }
        return ring;
    }
}
