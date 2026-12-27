// SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
// SPDX-License-Identifier: GPL-3.0-or-later

package pl.puls64;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/** One explicit, ordered layout for both directions. No Java object deserialization. */
final class StateIO {
    private final DataInputStream in;
    private final DataOutputStream out;
    final boolean reading;
    StateIO(DataInputStream input){in=input;out=null;reading=true;}
    StateIO(DataOutputStream output){in=null;out=output;reading=false;}
    static void require(boolean ok)throws IOException{
        if(!ok)throw new IOException("Nieprawidłowe dane zapisu stanu.");
    }
    int i(int value)throws IOException{if(reading)return in.readInt();out.writeInt(value);return value;}
    int range(int value,int min,int max)throws IOException{
        int result=i(value);require(result>=min&&result<=max);return result;
    }
    long l(long value)throws IOException{if(reading)return in.readLong();out.writeLong(value);return value;}
    boolean b(boolean value)throws IOException{if(reading)return in.readBoolean();out.writeBoolean(value);return value;}
    double d(double value)throws IOException{if(reading)return in.readDouble();out.writeDouble(value);return value;}
    void bytes(byte[] buf)throws IOException{if(reading)in.readFully(buf);else out.write(buf);}
    void ints(int[] buf)throws IOException{for(int j=0;j<buf.length;j++)buf[j]=i(buf[j]);}
    void samples(short[] buf)throws IOException{
        for(int j=0;j<buf.length;j++){if(reading)buf[j]=in.readShort();else out.writeShort(buf[j]);}
    }
    byte[] blob(byte[] buf,int max)throws IOException{
        int n=range(buf==null?-1:buf.length,-1,max);
        if(n<0)return null;
        if(reading)buf=new byte[n];
        bytes(buf);return buf;
    }
    String str(String value)throws IOException{
        byte[] raw=blob(reading||value==null?null:value.getBytes(StandardCharsets.UTF_8),1024*1024);
        return reading&&raw!=null?new String(raw,StandardCharsets.UTF_8):raw==null?null:value;
    }
    String[] strings(String[] buf)throws IOException{
        int n=range(buf==null?-1:buf.length,-1,65536);
        if(n<0)return null;
        if(reading)buf=new String[n];
        for(int j=0;j<n;j++)buf[j]=str(buf[j]);
        return buf;
    }
    void buffer(StringBuilder buf)throws IOException{
        if(reading){buf.setLength(0);buf.append(str(null));}else str(buf.toString());
    }
    void stream(ByteArrayOutputStream buf,int max)throws IOException{
        byte[] raw=blob(reading?null:buf.toByteArray(),max);
        if(reading){require(raw!=null);buf.reset();buf.write(raw);}
    }
}
