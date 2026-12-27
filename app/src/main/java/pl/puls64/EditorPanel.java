// SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
// SPDX-License-Identifier: GPL-3.0-or-later

package pl.puls64;

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.text.*;
import android.text.style.ForegroundColorSpan;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/** One local working copy. Opening the editor never loads a program into the C64. */
final class EditorPanel extends Dialog {
    private static final int PAPER=0xffeae2d2,INK=0xff302d29,GREY=0xff685e51,RED=0xffb84120;
    private static final int NIGHT=0xff171b29, CREAM=0xfffff5e3, MINT=0xff95e6c6;
    private static final int MATCH=-1,WRAP=-2;
    private final MainActivity owner;
    private final SharedPreferences draft;
    private final Typeface bold,mono;
    private final float scale;
    final EditText code;
    final TextView message;
    private final TextView file,tag;
    private final Runnable update=this::refresh;
    private boolean previousPause,dirty,changing,edited;
    private int badRow;
    private String name;
    EditorPanel(MainActivity activity){
        super(activity);
        owner=activity;
        draft=owner.getSharedPreferences("basic-editor",Context.MODE_PRIVATE);
        scale=owner.getResources().getDisplayMetrics().density;
        bold=Typeface.createFromAsset(owner.getAssets(),"type/display.ttf");
        mono=Typeface.createFromAsset(owner.getAssets(),"type/mono.ttf");
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setCanceledOnTouchOutside(false);
        Window window=getWindow();
        window.setBackgroundDrawable(new ColorDrawable(PAPER));
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        LinearLayout header=row(INK,15),tools=row(PAPER,8),bar=row(0xff292e40,14);
        LinearLayout root=new LinearLayout(owner){
            @Override protected void onMeasure(int widthSpec,int heightSpec){
                // Keep the text area usable with a landscape keyboard or multi-window.
                int free=MeasureSpec.getSize(heightSpec)-getPaddingTop()-getPaddingBottom();
                header.setVisibility(free<dp(272)?GONE:VISIBLE);
                tools.setVisibility(free<dp(225)?GONE:VISIBLE);
                bar.setVisibility(free<dp(332)?GONE:VISIBLE);
                super.onMeasure(widthSpec,heightSpec);
            }
        };
        root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(PAPER);
        root.setFocusableInTouchMode(true);
        if(Build.VERSION.SDK_INT>=30){
            window.setDecorFitsSystemWindows(false);
            root.setOnApplyWindowInsetsListener((view,insets)->{
                android.graphics.Insets pad=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());
                view.setPadding(pad.left,pad.top,pad.right,pad.bottom);return insets;
            });
        }
        for(int col:new int[]{0xffea5334,0xfff58a30,0xffffd04d,0xff7cbca6,0xff7c91d4}){
            View stripe=new View(activity);stripe.setBackgroundColor(col);header.addView(stripe,dp(4),dp(22));
        }
        TextView title=label("Edytor BASIC",19,bold,CREAM);title.setPadding(dp(13),0,0,0);
        header.addView(title,weight(52));
        header.addView(button("Zamknij",INK,CREAM,this::dismiss),dp(76),dp(46));
        root.addView(header,MATCH,dp(52));

        tools.addView(button("Nowy",PAPER,INK,()->offer("Program.bas","")),weight(44));
        tools.addView(button("Otwórz",PAPER,INK,this::open),weight(44));
        tools.addView(button("Przykłady",PAPER,INK,this::examples),new LinearLayout.LayoutParams(0,dp(44),1.25f));
        tools.addView(button("Zapisz",0xffd9cebb,INK,this::saveAs),weight(36));
        root.addView(tools,MATCH,dp(50));

        LinearLayout pane=new LinearLayout(owner);pane.setOrientation(LinearLayout.VERTICAL);
        pane.setBackground(shape(NIGHT,10));pane.setClipToOutline(true);
        file=label("",13,mono,CREAM);file.setSingleLine(true);file.setEllipsize(TextUtils.TruncateAt.MIDDLE);
        bar.addView(file,weight(38));
        tag=label("SZKIC",11,mono,MINT);bar.addView(tag,WRAP,dp(38));
        pane.addView(bar,MATCH,dp(38));

        code=new EditText(owner);
        code.setContentDescription("Kod programu BASIC");
        code.setHint("10 PRINT \"HEJ!\"");code.setHintTextColor(0xff8891ab);
        code.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
                |InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS|InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        code.setImeOptions(android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        code.setSingleLine(false);
        code.setHorizontallyScrolling(false);code.setVerticalScrollBarEnabled(true);
        code.setBreakStrategy(android.graphics.text.LineBreaker.BREAK_STRATEGY_SIMPLE);code.setHyphenationFrequency(Layout.HYPHENATION_FREQUENCY_NONE);
        code.setBackgroundColor(NIGHT);code.setGravity(Gravity.TOP|Gravity.START);
        code.setPadding(dp(14),dp(14),dp(12),dp(12));code.setTextSize(15);
        code.setTextColor(0xfff5f2e7);code.setTypeface(mono);
        code.setHighlightColor(0x885380c5);code.setLineSpacing(dp(4),1);
        code.setFilters(new InputFilter[]{(s,start,end,d,lo,hi)->{
            if(d.length()-(hi-lo)+(end-start)<=BasicText.MAX)return null;
            messageTooLong();return d.subSequence(lo,hi);
        }});
        code.setSaveEnabled(false);
        if(Build.VERSION.SDK_INT>=29){
            GradientDrawable cursor=shape(0xffffb16e,0);cursor.setSize(dp(2),dp(22));code.setTextCursorDrawable(cursor);
        }
        pane.addView(code,new LinearLayout.LayoutParams(MATCH,0,1));
        message=label("",12,mono,0xffbdc8df);message.setMaxLines(2);message.setEllipsize(TextUtils.TruncateAt.END);
        message.setPadding(dp(14),dp(7),dp(9),dp(7));message.setMinHeight(dp(36));
        message.setBackgroundColor(0xff222738);message.setOnClickListener(v->focusProblem());
        pane.addView(message,MATCH,WRAP);
        LinearLayout.LayoutParams fill=new LinearLayout.LayoutParams(MATCH,0,1);
        fill.setMargins(dp(10),0,dp(10),0);root.addView(pane,fill);

        LinearLayout launch=row(PAPER,10);
        launch.addView(button("+ Wiersz",PAPER,GREY,this::appendLine),weight(46));
        launch.addView(button("Do RAM",INK,CREAM,()->send(false)),weight(46));
        launch.addView(new View(owner),dp(8),dp(1));
        launch.addView(button("Uruchom",RED,Color.WHITE,()->send(true)),new LinearLayout.LayoutParams(0,dp(46),1.32f));
        root.addView(launch,MATCH,dp(66));
        setContentView(root);

        code.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int i,int count,int after){}
            public void onTextChanged(CharSequence s,int i,int before,int count){}
            public void afterTextChanged(Editable e){
                if(changing)return;
                dirty=edited=true;tag.setText("EDYCJA");
                code.removeCallbacks(update);code.postDelayed(update,270);
            }
        });
        String text=draft.getString("source",null);
        if(text==null){
            try{text=BasicText.source(owner.asset("fala.bas"));}
            catch(Exception e){text="10 PRINT \"PULS 64\"\n";}
        }
        setDocument(draft.getString("name","Fala.bas"),text,draft.getBoolean("edited",false));
        int cursor=Math.max(0,Math.min(text.length(),draft.getInt("cursor",0)));
        code.setSelection(cursor);
        root.requestFocus();
    }
    private int dp(int d){return Math.round(d*scale);}
    private LinearLayout.LayoutParams weight(int height){return new LinearLayout.LayoutParams(0,dp(height),1);}
    private LinearLayout row(int bg,int pad){
        LinearLayout v=new LinearLayout(owner);v.setGravity(Gravity.CENTER_VERTICAL);
        v.setPadding(dp(pad),0,dp(pad),0);v.setBackgroundColor(bg);return v;
    }
    private GradientDrawable shape(int color,int r){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(r));return d;
    }
    private TextView label(String t,int size,Typeface type,int color){
        TextView v=new TextView(owner);v.setTypeface(type);v.setTextSize(size);v.setTextColor(color);
        v.setText(t);v.setGravity(Gravity.CENTER_VERTICAL);return v;
    }
    private TextView button(String s,int bg,int color,Runnable work){
        TextView b=label(s,14,bold,color);b.setGravity(Gravity.CENTER);
        b.setMaxLines(1);b.setEllipsize(TextUtils.TruncateAt.END);
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x447f6b51),shape(bg,8),shape(Color.WHITE,8)));
        b.setOnClickListener(v->work.run());return b;
    }
    @Override public void show(){
        previousPause=owner.engine.paused;owner.engine.paused=true;owner.panel.refresh();
        super.show();getWindow().setLayout(MATCH,MATCH);
    }
    @Override public void dismiss(){
        if(isShowing()){
            saveDraft();code.removeCallbacks(update);
            owner.engine.paused=previousPause||owner.engine.jam;owner.panel.refresh();
        }
        super.dismiss();
    }
    void saveDraft(){
        if(dirty){
            draft.edit().putString("name",name).putString("source",code.getText().toString())
                .putBoolean("edited",edited).putInt("cursor",code.getSelectionStart()).apply();dirty=false;
        }else if(draft.getInt("cursor",0)!=code.getSelectionStart()){
            draft.edit().putInt("cursor",code.getSelectionStart()).apply();
        }
        tag.setText("SZKIC LOKALNY");
    }
    private void setDocument(String filename,String text,boolean modified){
        name=filename.replaceAll("(?i)\\.(bas|prg)$","").replaceAll("[\\p{Cntrl}/\\\\]","_")+".bas";
        file.setText(name);code.removeCallbacks(update);changing=true;
        code.setText(text);code.setSelection(0);code.scrollTo(0,0);changing=false;
        edited=modified;dirty=true;refresh();
    }
    void offer(String filename,String text){
        if(!edited||code.length()==0){setDocument(filename,text,false);return;}
        new AlertDialog.Builder(owner).setTitle("Zastąpić bieżący szkic?")
            .setMessage("Masz zmiany w "+name+". Zapisz kopię, jeśli chcesz do nich wrócić.")
            .setNegativeButton("Anuluj",null).setNeutralButton("Zapisz kopię",(d,i)->saveAs())
            .setPositiveButton("Zastąp",(d,i)->setDocument(filename,text,false)).show();
    }
    private void open(){
        new AlertDialog.Builder(owner).setTitle("Otwórz kod BASIC")
            .setItems(new String[]{"Plik z telefonu   ·   BAS lub PRG","Program z pamięci C64"},(d,i)->{
                if(i==0)owner.pickListing();else owner.readRam(this);
            }).show();
    }
    private void examples(){
        new AlertDialog.Builder(owner).setTitle("Przykłady do edycji")
            .setItems(new String[]{"Fala   ·   tablice i grafika","Snake 64   ·   gra w BASIC-u"},(d,i)->{
                String sample=i==0?"fala.bas":"snake64.bas";
                try{offer(i==0?"Fala.bas":"Snake64.bas",BasicText.source(owner.asset(sample)));}
                catch(Exception e){owner.problem(e);}
            }).show();
    }
    private void saveAs(){
        new AlertDialog.Builder(owner).setTitle("Zapisz kopię na telefonie")
            .setItems(new String[]{"BAS   ·   tekst do edycji","PRG   ·   program do uruchomienia"},(d,i)->saveCopy(i==0)).show();
    }
    void saveCopy(boolean text){
        saveDraft();
        try{
            byte[] data=text?code.getText().toString().getBytes(StandardCharsets.UTF_8):BasicText.compile(code.getText().toString());
            owner.saveDocument(data,text?name:name.substring(0,name.length()-4)+".prg",text);
        }catch(BasicText.Issue e){showError(e);focusProblem();}
    }
    private void send(boolean run){
        saveDraft();
        try{
            byte[] prg=BasicText.compile(code.getText().toString());
            owner.sendEditor(this,new Media.Program(name,prg),run);
        }catch(BasicText.Issue e){showError(e);focusProblem();}
    }
    private void appendLine(){
        String s=code.getText().toString();int n=0;boolean first=true;
        for(int i=0;i<s.length();i++){
            char ch=s.charAt(i);
            if(ch=='\n'){first=true;continue;}
            if(first&&ch>='0'&&ch<='9'){
                first=false;n=ch-'0';
                while(i+1<s.length()&&s.charAt(i+1)>='0'&&s.charAt(i+1)<='9'){
                    n=n*10+s.charAt(++i)-'0';if(n>63989){message.setText("Brak miejsca na kolejny numer +10.");return;}
                }
            }else if(ch!=' ')first=false;
        }
        code.append((s.isEmpty()||s.endsWith("\n")?"":"\n")+(n+10)+" ");
        code.requestFocus();code.setSelection(code.length());
        ((InputMethodManager)owner.getSystemService(Context.INPUT_METHOD_SERVICE)).showSoftInput(code,InputMethodManager.SHOW_IMPLICIT);
    }
    private void messageTooLong(){
        code.post(()->{message.setTextColor(0xffffaf8c);message.setText("Tekst przekracza limit 131072 znaków.");});
    }
    private void focusProblem(){
        if(badRow==0)return;
        String s=code.getText().toString();int at=0;
        for(int i=1;i<badRow;i++){at=s.indexOf('\n',at)+1;if(at==0)return;}
        int end=s.indexOf('\n',at);code.requestFocus();code.setSelection(at,end<0?s.length():end);
    }
    private void showError(BasicText.Issue ex){
        badRow=ex.row;message.setTextColor(0xffffaf8c);message.setText(ex.getMessage());
    }
    private void refresh(){
        saveDraft();badRow=0;
        String s=code.getText().toString();message.setTextColor(0xffbdc8df);
        if(s.trim().isEmpty()){message.setText("Wpisz numer linii i polecenie.");return;}
        try{
            int bytes=BasicText.compile(s).length;
            int lines=0;for(String line:s.split("\n"))if(!line.trim().isEmpty())lines++;
            String unit=lines==1?"linia":(lines%10>=2&&lines%10<=4&&(lines%100<12||lines%100>14))?"linie":"linii";
            message.setText("BASIC V2   /   "+lines+" "+unit+"   /   "+bytes+" B PRG");
        }catch(BasicText.Issue ex){showError(ex);}
        colorize(code.getText(),s);
    }
    private static final class Ink extends ForegroundColorSpan implements NoCopySpan {
        Ink(int color){super(color);}
    }
    private void mark(Editable e,int a,int b,int color){
        if(b>a)e.setSpan(new Ink(color),a,b,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    }
    private void colorize(Editable e,String s){
        for(Ink old:e.getSpans(0,e.length(),Ink.class))e.removeSpan(old);
        if(s.length()>24000)return;
        String scan=s.toUpperCase(Locale.ROOT);
        if(scan.length()!=s.length())return;
        int marks=0;boolean start=true,data=false;
        for(int i=0;i<s.length()&&marks<3500;){
            char c=scan.charAt(i);
            if(c=='\n'){start=true;data=false;i++;continue;}
            if(c==' '||c=='\t'){i++;continue;}
            int a=i;
            if(c>='0'&&c<='9'){
                do{i++;}while(i<s.length()&&Character.isDigit(scan.charAt(i)));
                mark(e,a,i,start?0xff93a2c6:0xffffc57f);marks++;
            }else if(c=='"'){
                i++;while(i<s.length()&&scan.charAt(i)!='"'&&scan.charAt(i)!='\n')i++;
                if(i<s.length()&&scan.charAt(i)=='"')i++;
                mark(e,a,i,MINT);marks++;
            }else {
                if(c==':')data=false;
                int t=data?-1:BasicText.keyword(scan,i);
                if(t==143){
                    i=scan.indexOf('\n',a);if(i<0)i=s.length();mark(e,a,i,0xff93a2b9);marks++;
                }else if(t>=0){
                    i+=c=='?'||t==255?1:BasicText.word(t).length();
                    mark(e,a,i,t>=170&&t<=179?0xffd7b6fc:0xff77daee);marks++;
                    if(t==131)data=true;
                }else i++;
            }
            start=false;
        }
    }
}
