// SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
// SPDX-License-Identifier: GPL-3.0-or-later

package pl.puls64;

import android.app.*;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.text.*;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import java.util.*;

/** In-memory browser shared by the bundled collection and imported archives. */
final class GamesPanel extends Dialog {
    private static final int PAPER=0xffeae2d2,INK=0xff312e2a,FAINT=0xff695e50,RED=0xffa43e1d;
    private static final int MATCH=-1,WRAP=-2;
    private final MainActivity host;
    private final float scale;
    private final Typeface bold;
    private final boolean before;
    private final GameFiles media;
    private final ArrayList<GameFiles.Item> shown=new ArrayList<>();
    final ListView list;
    final EditText search;
    private final TextView counter;
    private final BaseAdapter adapter=new BaseAdapter(){
        public int getCount(){return shown.size();}
        public Object getItem(int i){return shown.get(i);}
        public long getItemId(int i){return i;}
        public View getView(int i,View old,ViewGroup parent){
            GameFiles.Item row=shown.get(i);
            GameRow views=old==null?new GameRow():(GameRow)old.getTag();
            return views.bind(row);
        }
    };
    private final class GameRow {
        final LinearLayout holder=layout(false);
        final TextView badge=text("",13,bold,Color.WHITE);
        final TextView title=text("",17,bold,INK);
        final TextView detail=text("",12,bold,FAINT);
        GameRow(){
            holder.setTag(this);holder.setPadding(dp(13),dp(3),dp(13),dp(3));
            LinearLayout card=layout(false);card.setBackground(shape(0xfffff8e9,9));
            card.setPadding(dp(10),dp(7),dp(7),dp(7));
            holder.addView(card,MATCH,WRAP);
            badge.setGravity(Gravity.CENTER);
            card.addView(badge,dp(46),dp(39));
            LinearLayout info=layout(true);info.setPadding(dp(11),0,0,0);
            title.setEllipsize(TextUtils.TruncateAt.MIDDLE);
            detail.setEllipsize(TextUtils.TruncateAt.MIDDLE);
            info.addView(title,MATCH,WRAP);info.addView(detail,MATCH,WRAP);
            card.addView(info,new LinearLayout.LayoutParams(0,WRAP,1));
            TextView go=text("›",24,bold,RED);go.setGravity(Gravity.CENTER);card.addView(go,dp(23),dp(39));
        }
        View bind(GameFiles.Item row){
            boolean crt=row.cart!=null;
            int color=row.isDisk()?0xff454389:crt?0xff983a23:"PRG".equals(row.format)?0xff245554:0xff494776;
            badge.setText(row.format);badge.setBackground(shape(color,6));
            String name=row.title.replaceFirst("(?i)\\.(prg|p00|bas|crt)$","");
            String caption=row.detail;
            if(row.path.contains("/")||!row.path.toLowerCase(Locale.ROOT).startsWith(name.toLowerCase(Locale.ROOT)))
                caption=row.path+"  ·  "+row.detail;
            if(row.isDisk())caption="Dysk "+row.number()+"/"+row.sides()+"  ·  "+row.path;
            if(bundled){
                if(row.isDisk()){name="Sygnał 64";caption="Dwie dyskietki  ·  joystick 2";}
                else if(crt&&row.cart.type==Cartridge.SUPER){name="Impuls 64";caption="Łap kryształy  ·  joystick 2";}
                else if(crt){name="Pryzmat 64";caption="Zmiana palety  ·  FIRE";}
                else if(name.equals("Snake 64"))caption="Wąż w BASIC-u  ·  joystick 2";
                else if(name.equals("Orbita"))caption="Lot rakietą  ·  joystick 2";
                else if(name.equals("Liczba"))caption="Zgadnij liczbę  ·  klawiatura";
                else if(name.equals("Test PAL"))caption="Obraz i przerwania  ·  FIRE";
            }
            title.setText(name);detail.setText(caption);
            holder.setContentDescription(name+" • "+row.format+" • "+caption);
            return holder;
        }
    }
    private final boolean bundled;
    private int dp(int size){return Math.round(size*scale);}
    private LinearLayout layout(boolean vertical){
        LinearLayout l=new LinearLayout(host);
        if(vertical)l.setOrientation(LinearLayout.VERTICAL);else l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }
    private GradientDrawable shape(int color,int r){
        GradientDrawable bg=new GradientDrawable();bg.setColor(color);bg.setCornerRadius(dp(r));return bg;
    }
    private TextView text(String value,int size,Typeface face,int color){
        TextView t=new TextView(host);t.setText(value);t.setSingleLine(true);t.setTypeface(face);
        t.setTextSize(size);t.setTextColor(color);t.setGravity(Gravity.CENTER_VERTICAL);
        t.setEllipsize(TextUtils.TruncateAt.END);return t;
    }
    private TextView action(String label,int bg,int color,Runnable onClick){
        TextView t=text(label,15,bold,color);t.setGravity(Gravity.CENTER);
        t.setBackground(new RippleDrawable(ColorStateList.valueOf(0x44b8a589),shape(bg,8),shape(Color.WHITE,8)));
        t.setOnClickListener(v->onClick.run());return t;
    }
    GamesPanel(MainActivity h,GameFiles contents,String filename){
        super(h);host=h;media=contents;bundled=filename==null;before=h.engine.paused;
        scale=h.getResources().getDisplayMetrics().density;
        bold=Typeface.createFromAsset(h.getAssets(),"type/display.ttf");
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        Window window=getWindow();window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));window.setDimAmount(.60f);
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN|WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        LinearLayout root=layout(true);root.setBackground(shape(PAPER,15));root.setClipToOutline(true);
        root.setFocusableInTouchMode(true);root.requestFocus();
        LinearLayout top=layout(false);top.setBackgroundColor(INK);top.setPadding(dp(16),0,dp(4),0);
        for(int color:new int[]{0xffea5334,0xfff58a30,0xffffd04d,0xff7cbca6,0xff7c91d4}){
            View strip=new View(h);strip.setBackgroundColor(color);top.addView(strip,dp(4),dp(23));
        }
        TextView title=text(bundled?"Gry i programy":filename,18,bold,0xfffff3dd);
        title.setPadding(dp(12),0,0,0);title.setEllipsize(TextUtils.TruncateAt.MIDDLE);
        top.addView(title,new LinearLayout.LayoutParams(0,dp(51),1));
        top.addView(action("Zamknij",INK,0xfff6e8d4,this::dismiss),dp(79),dp(48));root.addView(top,MATCH,dp(54));
        LinearLayout filter=layout(false);filter.setPadding(dp(13),dp(10),dp(14),dp(7));
        search=new EditText(h);search.setTypeface(bold);search.setTextSize(15);search.setTextColor(INK);
        search.setHint("Szukaj nazwy lub formatu");search.setHintTextColor(FAINT);
        search.setSingleLine(true);search.setImeOptions(EditorInfo.IME_ACTION_DONE);
        search.setBackground(shape(0xffdcd1bf,7));search.setPadding(dp(12),0,dp(6),0);
        filter.addView(search,new LinearLayout.LayoutParams(0,dp(42),1));
        counter=text("",13,bold,FAINT);counter.setPadding(dp(10),0,0,0);filter.addView(counter,WRAP,dp(42));
        root.addView(filter,MATCH,WRAP);
        FrameLayout middle=new FrameLayout(h);list=new ListView(h);list.setDivider(null);
        list.setSelector(new ColorDrawable(0x33d8512c));list.setDrawSelectorOnTop(true);
        list.setAdapter(adapter);middle.addView(list,MATCH,MATCH);
        TextView empty=text("Brak wyników",16,bold,FAINT);empty.setGravity(Gravity.CENTER);middle.addView(empty,MATCH,MATCH);
        list.setEmptyView(empty);
        root.addView(middle,new LinearLayout.LayoutParams(MATCH,dp(Math.max(1,Math.min(7,media.items.size()))*63),1));
        list.setOnItemClickListener((parent,view,index,id)->{
            GameFiles.Item game=shown.get(index);dismiss();host.offerGame(game);
        });
        search.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){}
            public void afterTextChanged(Editable s){filter(s.toString());}
        });
        LinearLayout bottom=layout(false);bottom.setPadding(dp(13),dp(9),dp(13),dp(13));
        if(!media.problems.isEmpty()){
            TextView errors=action("Pominięto "+media.problems.size(),PAPER,RED,()->
                new AlertDialog.Builder(host).setTitle("Pominięte pliki").setItems(media.problems.toArray(new String[0]),null)
                    .setPositiveButton("OK",null).show());
            bottom.addView(errors,dp(118),dp(45));
        }
        bottom.addView(action("Otwórz plik lub ZIP",0xffad3919,Color.WHITE,()->{dismiss();host.pickGame();}),
            new LinearLayout.LayoutParams(0,dp(45),1));
        root.addView(bottom,MATCH,WRAP);setContentView(root);filter("");
    }
    private void filter(String query){
        shown.clear();
        for(GameFiles.Item item:media.items)if(item.matches(query))shown.add(item);
        counter.setText(shown.size()+" / "+media.items.size());
        adapter.notifyDataSetChanged();list.setSelection(0);
    }
    @Override public void show(){
        host.panel.clearTouches();host.engine.paused=true;host.panel.refresh();super.show();
        int w=host.getWindow().getDecorView().getWidth();
        if(w==0)w=host.getResources().getDisplayMetrics().widthPixels;
        getWindow().setLayout(Math.min(dp(438),Math.max(dp(248),w-dp(24))),WRAP);
    }
    @Override public void dismiss(){
        if(isShowing()){host.engine.paused=before||host.engine.jam;host.panel.refresh();}
        super.dismiss();if(host.games==this)host.games=null;
    }
}
