// SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
// SPDX-License-Identifier: GPL-3.0-or-later

package pl.puls64;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.os.Process;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.locks.LockSupport;

/** No Android SDK calls in the core. One worker owns all 6510 state. */
final class Engine implements Runnable {
    interface Action { void apply(Machine m); }
    private final ConcurrentLinkedQueue<Action> inbox=new ConcurrentLinkedQueue<>();
    private final int[] pixels=new int[Vic.WIDTH*Vic.HEIGHT];
    private final Thread worker=new Thread(this,"Puls64-PAL");
    private final Runnable redraw;
    private Machine m;
    volatile Drive drive;
    volatile Cartridge cartridge;
    volatile boolean active,paused,sound=true,jam,turbo;
    private volatile boolean closed;
    private AudioTrack audio;
    Engine(Roms rom,boolean enhanced,Runnable draw){
        m=new Machine(rom);drive=m.drive;m.enhanced=enhanced;redraw=draw;
    }
    void start(){worker.start();}
    void dispatch(Action a){inbox.add(a);LockSupport.unpark(worker);}
    void change(Roms rom,boolean enhanced){
        dispatch(old->{
            m=new Machine(rom,drive);m.enhanced=enhanced;
            if(old.cart!=null)m.insert(old.cart);
            jam=false;
        });
    }
    // Called only on the emulation thread. The persisted disk must be installed
    // before publishing any part of the decoded computer to the UI.
    void restore(Machine next)throws java.io.IOException{
        next.drive.storage=drive.storage;
        if(next.drive.pack==null)next.drive.commit(next.drive.state);
        else next.drive.keepPersistent(drive.persistent());
        next.held=0;next.cia1.joy1=next.cia1.joy2=0;
        paused=true;releaseSound();
        m=next;drive=next.drive;cartridge=next.cart;jam=next.cpu.jam;
        publishFrame();
    }
    private void publishFrame(){
        synchronized(pixels){System.arraycopy(m.vic.frame,0,pixels,0,pixels.length);}
        redraw.run();
    }
    void close(){closed=true;LockSupport.unpark(worker);}
    void copy(android.graphics.Bitmap bitmap) {
        synchronized(pixels) {bitmap.setPixels(pixels,0,Vic.WIDTH,0,0,Vic.WIDTH,Vic.HEIGHT);}
    }
    private void startSound(){
        int size=AudioTrack.getMinBufferSize(Sid.RATE,AudioFormat.CHANNEL_OUT_MONO,AudioFormat.ENCODING_PCM_16BIT);
        audio=new AudioTrack.Builder().setAudioAttributes(new AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            .setAudioFormat(new AudioFormat.Builder().setSampleRate(Sid.RATE)
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
            .setBufferSizeInBytes(Math.max(7680,size)).setTransferMode(AudioTrack.MODE_STREAM).build();
        audio.play();
    }
    private void releaseSound(){
        if(audio!=null){audio.release();audio=null;}
    }
    public void run(){
        Process.setThreadPriority(Process.THREAD_PRIORITY_DISPLAY);
        long deadline=System.nanoTime();
        try {
            while(!closed){
                Action a;
                while((a=inbox.poll())!=null){a.apply(m);cartridge=m.cart;}
                if(!active||paused||!sound) releaseSound();
                if(!active||paused){
                    LockSupport.parkNanos(30000000L); deadline=System.nanoTime();continue;
                }
                long t=System.nanoTime();
                if(t<deadline){LockSupport.parkNanos(deadline-t);continue;}
                if(t-deadline>65000000L)deadline=t;
                deadline+=19950379L;
                int batch=m.batch(turbo);
                jam=m.cpu.jam;
                publishFrame();
                if(batch>1){releaseSound();continue;}
                if(sound && active){
                    try{
                        if(audio==null)startSound();
                        if(audio.write(m.sid.audio,0,m.sid.count,AudioTrack.WRITE_NON_BLOCKING)<0)releaseSound();
                    }catch(RuntimeException e){sound=false;releaseSound();}
                }
                if(jam) {paused=true;redraw.run();}
            }
        }finally{releaseSound();}
    }
}
