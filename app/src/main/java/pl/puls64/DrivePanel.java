// SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
// SPDX-License-Identifier: GPL-3.0-or-later

package pl.puls64;

import android.app.Dialog;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.Locale;

/** Disk tray. Reads a snapshot. All writes are delegated back to the worker. */
final class DrivePanel extends Dialog {
    private static final int PAPER=0xffeae2d2, INK=0xff312e2a, GREY=0xff716455, RED=0xffbe4623;
    private static final int MATCH=-1, WRAP=-2;
    private final MainActivity owner;
    private final Typeface bold,mono;
    private final float scale;
    private final Drive.State snapshot;
    private final Disk disk;

    DrivePanel(MainActivity activity) {
        super(activity);
        owner=activity;
        scale=activity.getResources().getDisplayMetrics().density;
        bold=Typeface.createFromAsset(activity.getAssets(),"type/display.ttf");
        mono=Typeface.createFromAsset(activity.getAssets(),"type/mono.ttf");
        snapshot=activity.engine.drive.state;
        disk=snapshot.disk;
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setCanceledOnTouchOutside(true);
        Window window=getWindow();
        window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        window.setDimAmount(.58f);
        LinearLayout root=column();
        root.setBackground(shape(PAPER,15));
        root.setClipToOutline(true);
        LinearLayout title=row();
        title.setBackgroundColor(INK);
        for(int col:new int[]{0xffea5334,0xfff58a30,0xffffd04d,0xff7cbca6,0xff7c91d4}){
            View stripe=new View(activity);stripe.setBackgroundColor(col);title.addView(stripe,dp(4),dp(23));
        }
        TextView heading=text("Stacja 8",20,bold,0xfffff3dd);heading.setPadding(dp(13),0,0,0);
        title.addView(heading,weight(54));
        TextView close=action("Zamknij",INK,0xffefe3cf,this::dismiss);
        title.addView(close,dp(80),dp(48));
        title.setPadding(dp(18),0,dp(5),0);
        root.addView(title,MATCH,dp(56));
        ScrollView scroll=new ScrollView(activity);
        LinearLayout body=column();body.setPadding(dp(14),dp(13),dp(14),dp(12));scroll.addView(body);
        Drive drive=owner.engine.drive;
        Unit1541 unit=drive.iec.unit;
        boolean serial=drive.serial;
        Drive.Pack pack=drive.pack;
        if(pack!=null){
            TextView subtitle=text("DYSKI GRY   /   "+(pack.index+1)+" Z "+pack.sides.length,13,bold,GREY);
            subtitle.setPadding(dp(3),0,0,dp(6));body.addView(subtitle,MATCH,WRAP);
            for(int i=0;i<pack.sides.length;i++){
                final int id=i;
                boolean selected=pack.index==i;
                LinearLayout item=row();
                item.setBackground(ripple(selected?0xff205652:0xfffff8e9,9));
                item.setPadding(dp(10),0,dp(10),0);
                int fg=selected?Color.WHITE:INK;
                TextView badge=text(String.format(Locale.ROOT,"%02d",i+1),17,bold,selected?0xff204641:0xfffef9eb);
                badge.setBackground(shape(selected?0xffacf0c9:0xff454389,6));badge.setGravity(Gravity.CENTER);
                item.addView(badge,dp(38),dp(36));
                LinearLayout labels=column();labels.setGravity(Gravity.CENTER_VERTICAL);
                labels.setPadding(dp(10),0,dp(4),0);
                Drive.State part=pack.sides[i];
                TextView name=text((part.disk==null?"Pusta":part.disk.title)+(part.changed?" *":""),16,bold,fg);
                name.setSingleLine(true);name.setEllipsize(android.text.TextUtils.TruncateAt.END);
                labels.addView(name,MATCH,WRAP);
                TextView filename=text(pack.names[i],12,bold,selected?0xffb3dfcf:GREY);
                filename.setSingleLine(true);filename.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
                labels.addView(filename,MATCH,WRAP);item.addView(labels,weight(55));
                item.addView(text(selected?"Aktywny":"Włóż ›",13,bold,selected?0xffb3eacf:RED),WRAP,dp(50));
                item.setContentDescription("Dysk "+(i+1));
                if(!selected)bind(item,()->owner.pickSide(pack,id));
                body.addView(item,MATCH,dp(58));gap(body,6);
            }
            body.addView(text("Zmiana dysku nie resetuje gry. Zapisz stan, aby zachować cały zestaw i postęp.",13,bold,GREY),MATCH,WRAP);
            gap(body,7);
            body.addView(action("Wróć do poprzedniej dyskietki",0xffd7cbb7,INK,()->owner.leavePack(pack)),MATCH,dp(43));
            gap(body,14);
        }
        LinearLayout modes=row();
        modes.setPadding(dp(9),dp(3),dp(3),dp(3));
        modes.setBackground(shape(0xffd9cebb,10));
        modes.addView(text("TRYB",12,bold,GREY),weight(41));
        modes.addView(action("Szybki",serial?Color.TRANSPARENT:INK,serial?INK:Color.WHITE,
                ()->owner.serialMode(false)),weight(41));
        modes.addView(action("IEC",serial&&unit==null?INK:Color.TRANSPARENT,serial&&unit==null?Color.WHITE:INK,
                ()->owner.serialMode(true)),weight(41));
        modes.addView(action("1541",unit!=null?INK:Color.TRANSPARENT,unit!=null?Color.WHITE:INK,owner::choose1541),weight(41));
        body.addView(modes,MATCH,dp(47));
        gap(body,7);
        String traffic=String.format(Locale.ROOT,"IEC   Do C64 %d B   Do stacji %d B",drive.iec.sent,drive.iec.received);
        if(unit!=null)traffic=unit.cpu.jam?"1541 zatrzymana. Sprawdź ROM.":String.format(Locale.ROOT,"6502   •   Ścieżka %d   •   %s",unit.halfTrack/2,unit.motor?"Odczyt":"Gotowa");
        TextView stats=text(traffic,12,bold,GREY);
        stats.setGravity(Gravity.CENTER_HORIZONTAL|Gravity.CENTER_VERTICAL);
        body.addView(stats,MATCH,WRAP);
        if(serial){
            gap(body,6);
            body.addView(action(owner.engine.turbo?"Przyspieszenie LOAD   ·   do 4×":"Przyspieszenie LOAD   ·   wył.",0xffd7cbb7,INK,owner::toggleTurbo),MATCH,dp(43));
        }
        if(drive.dos.code()!=0 && drive.dos.code()!=73){
            TextView fault=text(drive.dos.message,12,mono,RED);
            fault.setGravity(Gravity.CENTER);
            body.addView(fault,MATCH,WRAP);
        }
        if(drive.dos.pendingFiles>0)
            body.addView(text("Zapis w toku. Zamknij plik przez CLOSE.",13,bold,RED),MATCH,WRAP);
        gap(body,7);
        if(disk!=null){
            LinearLayout label=row();
            label.addView(text(disk.title,19,bold,INK),weight(34));
            label.addView(text("D64",13,mono,GREY),WRAP,dp(34));
            body.addView(label,MATCH,dp(34));
            String status=disk.writable&&unit==null?disk.freeBlocks+" bloków wolnych":"Tylko do odczytu";
            body.addView(text(status+"  ·  "+disk.tracks+" ścieżek",12,mono,GREY),MATCH,dp(24));
            if(snapshot.changed){
                body.addView(text(pack!=null?"Zmiany w kopii gry. Zapisz stan lub wyeksportuj D64.":"Zmiany zapisane w aplikacji. Wyeksportuj kopię przed wymianą dyskietki.",13,bold,RED),MATCH,WRAP);
            }
            gap(body,10);
            if(!disk.files.isEmpty()){
                LinearLayout list=column();list.setBackground(shape(0xfffaf4e9,9));
                int number=0,programIndex=0;
                for(Disk.Entry f:disk.files) {
                    if(number>0){View line=new View(activity);line.setBackgroundColor(0xffe0d6c6);list.addView(line,MATCH,dp(1));}
                    LinearLayout file=row();file.setPadding(dp(11),0,dp(11),0);
                    TextView n=text(String.format(Locale.ROOT,"%02d",++number),12,mono,RED);
                    file.addView(n,dp(30),dp(48));
                    TextView name=text(f.name,15,bold,INK);name.setSingleLine(true);name.setEllipsize(android.text.TextUtils.TruncateAt.END);
                    file.addView(name,weight(48));
                    file.addView(text(String.format(Locale.ROOT,"%d BLK  ",f.blocks()),11,mono,GREY),WRAP,dp(48));
                    TextView kind=text(f.seq?"SEQ":"PRG",11,mono,f.seq?0xff18564d:GREY);
                    kind.setGravity(Gravity.CENTER);
                    kind.setBackground(shape(f.seq?0xffc6e5d7:0xffeae2d4,4));
                    file.addView(kind,dp(33),dp(21));
                    TextView arrow=text("›",24,bold,RED);arrow.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);
                    file.addView(arrow,dp(20),dp(48));
                    file.setBackground(ripple(Color.TRANSPARENT,8));
                    if(f.seq)bind(file,()->owner.inspectSequence(f));
                    else {
                        Media.Program program=disk.programs.get(programIndex++);
                        bind(file,()->owner.diskProgram(program));
                    }
                    list.addView(file,MATCH,dp(48));
                }
                body.addView(list,MATCH,WRAP);
            } else body.addView(text("Brak programów PRG. Zapisz swój program z BASIC-a.",14,bold,INK),MATCH,WRAP);
            gap(body,10);
            body.addView(action("Pokaż katalog w BASIC-u",INK,0xfffaf2e2,owner::typeDirectory),MATCH,dp(46));
            gap(body,8);
            LinearLayout files=row();
            files.addView(action("Eksportuj D64",RED,Color.WHITE,()->owner.exportDisk(snapshot)),weight(46));
            space(files,8);files.addView(action("Wysuń",0xffd7cbb7,INK,()->owner.exchange(null)),weight(46));
            body.addView(files,MATCH,dp(46));
        } else {
            body.addView(text("Stacja jest pusta",18,bold,INK),MATCH,dp(34));
            body.addView(text("Wybierz obraz z telefonu lub utwórz nową dyskietkę dla swoich programów.",14,bold,GREY),MATCH,WRAP);
        }
        gap(body,8);
        LinearLayout tools=row();
        tools.addView(action("Otwórz D64",0xffd7cbb7,INK,owner::pickDisk),weight(46));
        space(tools,8);tools.addView(action("Nowa",0xffd7cbb7,INK,owner::blankDisk),weight(46));
        body.addView(tools,MATCH,dp(46));
        gap(body,5);
        body.addView(action("Dyskietka z przykładami",PAPER,RED,owner::demoDisk),MATCH,dp(43));
        root.addView(scroll,new LinearLayout.LayoutParams(MATCH,WRAP,1));
        setContentView(root);
    }
    private int dp(int px){return Math.round(px*scale);}
    private LinearLayout.LayoutParams weight(int height){return new LinearLayout.LayoutParams(0,dp(height),1);}
    private LinearLayout column(){LinearLayout v=new LinearLayout(owner);v.setOrientation(LinearLayout.VERTICAL);return v;}
    private LinearLayout row(){LinearLayout v=new LinearLayout(owner);v.setGravity(Gravity.CENTER_VERTICAL);return v;}
    private void gap(LinearLayout v,int h){v.addView(new View(owner),1,dp(h));}
    private void space(LinearLayout v,int w){v.addView(new View(owner),dp(w),1);}
    private GradientDrawable shape(int color,int radius){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;
    }
    private RippleDrawable ripple(int bg,int r){
        return new RippleDrawable(ColorStateList.valueOf(0x337f6b51),shape(bg,r),shape(Color.WHITE,r));
    }
    private TextView text(String title,int size,Typeface type,int color){
        TextView v=new TextView(owner);v.setText(title);v.setTextSize(size);v.setTypeface(type);
        v.setTextColor(color);v.setGravity(Gravity.CENTER_VERTICAL);return v;
    }
    private TextView action(String title,int bg,int color,Runnable r){
        TextView v=text(title,14,bold,color);v.setGravity(Gravity.CENTER);
        v.setBackground(ripple(bg,7));bind(v,r);return v;
    }
    private void bind(View v,Runnable r){v.setOnClickListener(t->{dismiss();r.run();});}
    @Override public void show(){
        super.show();
        int width=owner.getWindow().getDecorView().getWidth();
        if(width==0)width=owner.getResources().getDisplayMetrics().widthPixels;
        getWindow().setLayout(Math.min(dp(420),Math.max(dp(240),width-dp(28))),WindowManager.LayoutParams.WRAP_CONTENT);
    }
}
