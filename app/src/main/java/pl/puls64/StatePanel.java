// SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
// SPDX-License-Identifier: GPL-3.0-or-later

package pl.puls64;

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.text.TextUtils;
import android.util.AtomicFile;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.Locale;

/** The emulation thread owns all slot I/O. Dismissing an unused panel restores
 * the previous pause flag. A freshly loaded computer always starts paused. */
final class StatePanel extends Dialog {
    private static final int PAPER=0xffeae2d2,INK=0xff312e2a,FAINT=0xff695e50,RED=0xffae3e20;
    private static final int MATCH=-1,WRAP=-2;
    private final MainActivity host;
    private final Engine engine;
    private final boolean wasPaused;
    private final Typeface bold,mono;
    private final float scale;
    private final LinearLayout body;
    private final TextView message,close;
    private final Snapshot.Preview[] slots=new Snapshot.Preview[4];
    private final boolean[] broken=new boolean[4];
    private boolean restored;
    volatile boolean busy;
    StatePanel(MainActivity activity){
        super(activity);
        host=activity;engine=host.engine;wasPaused=engine.paused;
        scale=host.getResources().getDisplayMetrics().density;
        bold=Typeface.createFromAsset(host.getAssets(),"type/display.ttf");
        mono=Typeface.createFromAsset(host.getAssets(),"type/mono.ttf");
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        Window window=getWindow();
        window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));window.setDimAmount(.62f);
        LinearLayout root=layout(true);root.setBackground(shape(PAPER,15));root.setClipToOutline(true);
        LinearLayout header=layout(false);header.setBackgroundColor(INK);
        header.setPadding(dp(16),0,dp(5),0);
        for(int color:new int[]{0xffea5334,0xfff58a30,0xffffd04d,0xff7cbca6,0xff7c91d4}){
            View stripe=new View(host);stripe.setBackgroundColor(color);header.addView(stripe,dp(4),dp(23));
        }
        TextView title=text("Stany komputera",19,bold,0xfffff3dd);
        title.setPadding(dp(12),0,0,0);header.addView(title,weight(54));
        close=action("Zamknij",INK,0xfff6e8d4,this::dismiss);
        header.addView(close,dp(77),dp(48));root.addView(header,MATCH,dp(56));
        message=text("Odczytuję zapisy…",13,bold,FAINT);message.setPadding(dp(16),dp(10),dp(12),dp(10));
        root.addView(message,MATCH,WRAP);
        ScrollView scroll=new ScrollView(host);
        body=layout(true);body.setPadding(dp(12),0,dp(12),dp(12));scroll.addView(body);
        root.addView(scroll,new LinearLayout.LayoutParams(MATCH,WRAP,1));
        setContentView(root);
    }
    private int dp(int px){return Math.round(px*scale);}
    private LinearLayout.LayoutParams weight(int height){return new LinearLayout.LayoutParams(0,height<0?height:dp(height),1);}
    private LinearLayout layout(boolean column){
        LinearLayout v=new LinearLayout(host);
        if(column)v.setOrientation(LinearLayout.VERTICAL);else v.setGravity(Gravity.CENTER_VERTICAL);
        return v;
    }
    private GradientDrawable shape(int color,int radius){
        GradientDrawable bg=new GradientDrawable();bg.setColor(color);bg.setCornerRadius(dp(radius));return bg;
    }
    private TextView text(String s,int size,Typeface face,int color){
        TextView v=new TextView(host);v.setText(s);v.setTextSize(size);v.setTypeface(face);
        v.setTextColor(color);v.setGravity(Gravity.CENTER_VERTICAL);return v;
    }
    private TextView action(String label,int bg,int color,Runnable cmd){
        TextView v=text(label,14,bold,color);v.setGravity(Gravity.CENTER);
        v.setBackground(new RippleDrawable(ColorStateList.valueOf(0x33b6a48a),shape(bg,7),shape(Color.WHITE,7)));
        v.setOnClickListener(t->{if(!busy)cmd.run();});return v;
    }
    private void waitForWorker(String label){
        busy=true;close.setEnabled(false);setCancelable(false);message.setText(label);
    }
    private void ready(){
        String hint="Emulacja wstrzymana. Zapisy zostają na tym urządzeniu.";
        message.setText(hint);close.setEnabled(true);setCancelable(true);busy=false;
    }
    private void render(){
        body.removeAllViews();
        for(int i=1;i<=3;i++)card(i);
        if(slots[0]!=null||broken[0])card(0);
        TextView note=text("Wczytanie stanu przywraca również kartridż i dyskietkę. Po wczytaniu dotknij obrazu, żeby wznowić.",13,bold,FAINT);
        note.setPadding(dp(5),dp(4),dp(5),dp(2));body.addView(note,MATCH,WRAP);
        ready();
    }
    private void card(int slot){
        Snapshot.Preview p=slots[slot];
        boolean used=p!=null;
        String id=slot==0?"COFNIJ WCZYTANIE":"ZAPIS  0"+slot;
        LinearLayout card=layout(true);card.setBackground(shape(slot==0?0xffd5e0d7:0xfffbf4e8,11));
        card.setPadding(dp(10),dp(10),dp(10),dp(9));
        LinearLayout top=layout(false);
        if(used){
            ImageView image=new ImageView(host);image.setScaleType(ImageView.ScaleType.FIT_CENTER);
            image.setBackground(shape(0xff211f20,6));image.setPadding(dp(3),dp(3),dp(3),dp(3));
            image.setImageBitmap(Bitmap.createBitmap(p.pixels,Vic.WIDTH,Vic.HEIGHT,Bitmap.Config.ARGB_8888));
            image.setContentDescription("Ekran • "+p.title);
            image.setOnClickListener(v->{if(!busy)confirmLoad(slot);});
            top.addView(image,dp(104),dp(72));
        }else{
            TextView mark=text(broken[slot]?"!":"＋",27,bold,broken[slot]?RED:0xff938370);
            mark.setGravity(Gravity.CENTER);mark.setBackground(shape(0xffeae0cf,7));
            mark.setOnClickListener(v->{if(!busy)save(slot);});top.addView(mark,dp(54),dp(54));
        }
        LinearLayout detail=layout(true);detail.setPadding(dp(12),0,0,0);
        detail.addView(text(id,11,mono,slot==0?0xff265944:RED),MATCH,WRAP);
        TextView name=text(used?p.title:broken[slot]?"Uszkodzony zapis":"Wolne miejsce",17,bold,INK);
        name.setSingleLine(true);name.setEllipsize(TextUtils.TruncateAt.END);detail.addView(name,MATCH,WRAP);
        if(used){
            String date=new SimpleDateFormat("dd.MM.yyyy   HH:mm:ss",Locale.ROOT).format(new Date(p.time));
            detail.addView(text(date,12,mono,FAINT),MATCH,WRAP);
        }
        top.addView(detail,weight(WRAP));card.addView(top,MATCH,WRAP);
        LinearLayout controls=layout(false);
        if(used||broken[slot]){
            TextView del=action("Usuń",Color.TRANSPARENT,FAINT,()->confirmDelete(slot));
            del.setContentDescription("Usuń • "+id);controls.addView(del,dp(58),dp(43));
        }
        if(slot!=0){
            String label=used||broken[slot]?"Nadpisz":"Zapisz tutaj";
            TextView save=action(label,used?0xffe8ddcb:INK,used?INK:Color.WHITE,()->save(slot));
            save.setContentDescription(label+" • "+slot);controls.addView(save,weight(43));
        }
        if(used){
            controls.addView(new View(host),dp(7),1);
            TextView load=action(slot==0?"Cofnij":"Wczytaj",slot==0?0xff265944:RED,Color.WHITE,()->confirmLoad(slot));
            load.setContentDescription("Wczytaj • "+slot);controls.addView(load,weight(43));
        }
        card.addView(new View(host),1,dp(8));card.addView(controls,MATCH,WRAP);
        body.addView(card,MATCH,WRAP);body.addView(new View(host),1,dp(9));
    }
    private void confirm(String title,String details,String button,Runnable doIt){
        new AlertDialog.Builder(host).setTitle(title).setMessage(details)
            .setPositiveButton(button,(d,i)->{if(isShowing()&&!busy)doIt.run();}).setNegativeButton("Anuluj",null).show();
    }
    private void confirmLoad(int slot){
        String details="Wrócisz do zapisanego obrazu RAM, ROM-ów, kartridża i dyskietki. Obecny stan trafi do opcji „Cofnij wczytanie” i zastąpi poprzednią kopię.";
        if(engine.drive.state.changed||engine.drive.dos.pendingFiles>0||engine.drive.pack!=null&&engine.drive.pack.dirty())
            details+="\n\nW stacji są zmiany. Zapisz je też w osobnym miejscu, jeśli chcesz zachować je na dłużej.";
        confirm(slot==0?"Cofnąć wczytanie?":"Wczytać zapis 0"+slot+"?",details,slot==0?"Cofnij":"Wczytaj",()->load(slot));
    }
    private void confirmDelete(int slot){
        confirm("Usunąć zapis?","Tego zapisu nie będzie można odzyskać. Bieżąca sesja pozostanie bez zmian.","Usuń",()->{
            waitForWorker("Usuwam zapis…");
            engine.dispatch(m->{
                AtomicFile target=file(slot);target.delete();
                if(target.getBaseFile().exists()){failed(new IOException("Nie udało się usunąć zapisu."));return;}
                host.runOnUiThread(()->{if(isShowing()){slots[slot]=null;broken[slot]=false;render();}});
            });
        });
    }
    private AtomicFile file(int slot){return new AtomicFile(new File(host.getFilesDir(),"state"+slot+".p64"));}
    private byte[] read(int slot)throws IOException{
        try(InputStream input=file(slot).openRead()){return Media.limited(input,Snapshot.MAX_FILE);}
    }
    private void write(int slot,byte[] content)throws IOException{
        AtomicFile target=file(slot);FileOutputStream stream=null;
        try{
            stream=target.startWrite();stream.write(content);stream.getFD().sync();target.finishWrite(stream);
        }catch(IOException e){target.failWrite(stream);throw e;}
        if(!Arrays.equals(read(slot),content))throw new IOException("Nie udało się zweryfikować zapisu.");
    }
    private void failed(Exception e){
        host.runOnUiThread(()->{if(isShowing()){ready();host.problem(e);}});
    }
    private void save(int slot){
        if(slots[slot]==null&&!broken[slot])writeState(slot);
        else confirm("Nadpisać zapis 0"+slot+"?","Poprzednia zawartość tego miejsca zostanie zastąpiona.","Nadpisz",()->writeState(slot));
    }
    private void writeState(int slot){
        waitForWorker("Zapisuję stan komputera…");
        boolean joy=host.panel.joystick;int port=host.panel.port;
        engine.dispatch(m->{
            try{
                byte[] data=Snapshot.encode(m,joy,port);
                Snapshot.Preview preview=Snapshot.preview(data);write(slot,data);
                host.runOnUiThread(()->{
                    if(!isShowing())return;
                    slots[slot]=preview;broken[slot]=false;render();
                    Toast.makeText(host,"Zapisano stan 0"+slot+".",Toast.LENGTH_SHORT).show();
                });
            }catch(Exception e){failed(e);}
        });
    }
    private void load(int slot){
        waitForWorker("Przywracam stan komputera…");
        boolean joy=host.panel.joystick;int port=host.panel.port;
        engine.dispatch(m->{
            try{
                byte[] source=read(slot);
                Snapshot decoded=Snapshot.decode(source);
                byte[] backup=Snapshot.encode(m,joy,port);
                byte[] previous=null;
                if(slots[0]!=null)previous=slot==0?source:read(0);
                write(0,backup);
                try{engine.restore(decoded.machine);}
                catch(IOException e){
                    if(previous!=null)write(0,previous);else file(0).delete();
                    throw e;
                }
                host.runOnUiThread(()->{
                    if(!isShowing()||host.isDestroyed())return;
                    restored=true;dismiss();host.showRestored(decoded);
                });
            }catch(Exception e){failed(e);}
        });
    }
    @Override public void show(){
        engine.paused=true;host.panel.refresh();super.show();
        int width=host.getWindow().getDecorView().getWidth();
        if(width==0)width=host.getResources().getDisplayMetrics().widthPixels;
        getWindow().setLayout(Math.min(dp(438),Math.max(dp(248),width-dp(24))),WRAP);
        waitForWorker("Odczytuję zapisy…");
        engine.dispatch(m->{
            for(int i=0;i<slots.length;i++){
                try{slots[i]=Snapshot.preview(read(i));}
                catch(FileNotFoundException empty){broken[i]=file(i).getBaseFile().exists();}
                catch(Exception invalid){broken[i]=true;}
            }
            host.runOnUiThread(()->{if(isShowing())render();});
        });
    }
    @Override public void dismiss(){
        if(isShowing()&&!restored){engine.paused=wasPaused||engine.jam;host.panel.refresh();}
        super.dismiss();
    }
}
