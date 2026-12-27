// SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
// SPDX-License-Identifier: GPL-3.0-or-later

package pl.puls64;

import android.graphics.*;
import android.view.*;
import android.util.SparseArray;
import java.util.ArrayList;

/** Static case and keyboard are cached. Only the VIC bitmap changes each frame. */
final class PanelView extends View {
    private final MainActivity host;
    private final Engine engine;
    private final Bitmap screen=Bitmap.createBitmap(Vic.WIDTH,Vic.HEIGHT,Bitmap.Config.ARGB_8888);
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.SUBPIXEL_TEXT_FLAG);
    private final Paint video=new Paint();
    private final Typeface bold,mono;
    private Bitmap layer;
    private Canvas g;
    private final RectF display=new RectF();
    private final ArrayList<Hit> hits=new ArrayList<>();
    private final SparseArray<Hit> fingers=new SparseArray<>();
    private final SparseArray<Long> hardware=new SparseArray<>();
    private static final int PAPER=0xffe6dece, DARK=0xff292722, TEXT=0xff332d27, MILK=0xfffaf1de;
    private static final int RED=0xffd8542c, MUTE=0xff756b5e;
    private static final String[] ROWS={
        "F1 F3 F5 F7 HOME ← £ ↑ DEL","1 2 3 4 5 6 7 8 9 0","Q W E R T Y U I O P",
        "A S D F G H J K L @","SHIFT Z X C V B N M , .","+ - * / = : ; \" RETURN",
        "CTRL CBM SPACE LEFT UP DOWN RIGHT"
    };
    private float scale,W,H;
    private boolean dirty=true,lastPaused,lastJam,lastSound;
    boolean joystick,zoom;
    int port=2;
    private int pad,button,driveSequence;
    private Drive.State drawnDisk;
    private boolean lastSerial,lastBusy;
    private long sticky,repeat;
    private String down="";
    private static final class Hit {
        final String id; final RectF rect;
        Hit(String action,float x,float y,float w,float h){id=action;rect=new RectF(x,y,x+w,y+h);}
    }
    PanelView(MainActivity owner){
        super(owner);host=owner;engine=host.engine;
        bold=Typeface.createFromAsset(getContext().getAssets(),"type/display.ttf");
        mono=Typeface.createFromAsset(getContext().getAssets(),"type/mono.ttf");
        setFocusable(true);setFocusableInTouchMode(true);setClickable(true);
        setContentDescription("Puls 64. Ekran, klawiatura i joystick emulatora.");
    }
    void refresh(){dirty=true;invalidate();}
    @Override protected void onSizeChanged(int w,int h,int oldW,int oldH){
        clearTouches();layer=null;dirty=true;
    }
    private void hit(String action,float x,float y,float w,float h){hits.add(new Hit(action,x,y,w,h));}
    private void fill(int c){p.setShader(null);p.setColor(c);p.setStyle(Paint.Style.FILL);}
    private void box(float x,float y,float w,float h,float r,int color) {
        fill(color);g.drawRoundRect(x,y,x+w,y+h,r,r,p);
    }
    private void grad(float x,float y,float w,float h,float r,int a,int b){
        fill(a);p.setShader(new LinearGradient(x,y,x,y+h,a,b,Shader.TileMode.CLAMP));
        g.drawRoundRect(x,y,x+w,y+h,r,r,p);p.setShader(null);
    }
    private void circle(float x,float y,float r,int c){fill(c);g.drawCircle(x,y,r,p);}
    private void line(float x,float y,float u,float v,float width,int c){
        fill(c);p.setStrokeWidth(width);p.setStrokeCap(Paint.Cap.ROUND);g.drawLine(x,y,u,v,p);
    }
    private void label(String s,float x,float y,float size,int ink,Typeface face){
        fill(ink);p.setTypeface(face);p.setTextAlign(Paint.Align.CENTER);p.setTextSize(size);
        g.drawText(s,x,y-(p.descent()+p.ascent())*.5f,p);
    }
    private void icon(String id,float x,float y,int ink) {
        g.save();g.translate(x,y);
        switch(id){
            case "MENU":for(int i=-1;i<=1;i++)line(-8,5*i,8,5*i,2,ink);break;
            case "OPEN":
                line(-8,6,-8,-6,1.8f,ink);line(-8,-6,-2,-6,1.8f,ink);line(-2,-6,0,-4,1.8f,ink);
                line(0,-4,7,-4,1.8f,ink);line(7,-4,7,-1,1.8f,ink);line(-8,6,7,6,1.8f,ink);
                line(-8,6,-5,-1,1.8f,ink);line(-5,-1,10,-1,1.8f,ink);line(10,-1,7,6,1.8f,ink);break;
            case "RUN":
                Path play=new Path();play.moveTo(-4,-6);play.lineTo(6,0);play.lineTo(-4,6);play.close();
                fill(ink);g.drawPath(play,p);break;
            case "STOP":box(-5,-5,10,10,1.2f,ink);break;
            case "PAUSE":box(-6,-7,4,14,.8f,ink);box(2,-7,4,14,.8f,ink);break;
            case "SOUND":
                Path horn=new Path();horn.moveTo(-9,-3);horn.lineTo(-5,-3);horn.lineTo(0,-8);horn.lineTo(0,8);
                horn.lineTo(-5,3);horn.lineTo(-9,3);horn.close();fill(ink);g.drawPath(horn,p);
                if(engine.sound){
                    p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.7f);
                    g.drawArc(-6,-6,6,6,-47,94,false,p);g.drawArc(-10,-10,10,10,-47,94,false,p);
                } else {line(4,-3,10,3,1.7f,ink);line(4,3,10,-3,1.7f,ink);}break;
            case "KEYBOARD":
                box(-10,-6,20,12,2,ink);int holes=ink==MILK?DARK:PAPER;
                for(int row=0;row<2;row++)for(int col=0;col<5;col++)box(-8+3.5f*col,-4+row*3,2,1.7f,.25f,holes);
                box(-5,2.4f,10,1.4f,.4f,holes);break;
            case "JOYSTICK":
                box(-9,4,18,4,1,ink);line(-1,4,2,-5,2.5f,ink);circle(2,-5,4,ink);box(-7,1,4,2,.75f,ink);break;
        }
        g.restore();
    }
    private void header(){
        box(14,11,139,32,5,0xfffcf4e3);box(14,9,139,33,5,0xffb3a995);
        grad(15,10,137,31,4,0xff393732,0xff27241f);
        int[] stripes={0xffea5334,0xfff58a30,0xffffd04d,0xff7cbca6,0xff7c91d4};
        for(int i=0;i<5;i++){
            Path path=new Path();float left=21+i*6;
            path.moveTo(left,35);path.lineTo(left+7,16);path.lineTo(left+12,16);path.lineTo(left+5,35);
            path.close();fill(stripes[i]);g.drawPath(path,p);
        }
        label("PULS",86,25,20,MILK,bold);label("64",130,25,20,0xffffb552,bold);
        for(float x=169;x<W-119;x+=7) {
            box(x,17,3.8f,19,1.9f,0xfffaf0df);box(x,15,3.8f,19,1.9f,0xff968c7e);box(x+.4f,15.2f,3,16,1.5f,0xff665f55);
        }
        circle(W-104,25,6.6f,0xff9f9380);circle(W-104,25,5.4f,0xff592b20);
        circle(W-104,25,4,engine.paused?0xff99442b:0xffff4a23);circle(W-105,23.5f,1.6f,0xffffb285);
        label("POWER",W-75,25,10,TEXT,mono);icon("MENU",W-28,25,TEXT);hit("MENU",W-52,0,52,49);
    }
    private void monitor(float x,float y,float width,float height){
        float w=Math.min(width-20,(height-20)*Vic.WIDTH/Vic.HEIGHT),h=w*Vic.HEIGHT/Vic.WIDTH;
        float lx=x+(width-w)*.5f,top=y+(height-h)*.5f;
        box(lx-11,top-9,w+22,h+22,16,0xfffef3df);
        box(lx-11,top-11,w+22,h+22,16,0xff918473);
        grad(lx-10,top-10,w+20,h+20,15,0xff4a453e,0xff2e2a26);
        box(lx-4,top-4,w+8,h+8,8,0xff171619);
        display.set(lx,top,lx+w,top+h);hit("SCREEN",lx,top,w,h);
    }
    private void toolbar(float x,float y,float w){
        float[] weights={.32f,.212f,.212f,.128f,.128f};
        int i=0;
        for(String id:new String[]{"OPEN","RUN","STOP","PAUSE","SOUND"}){
            float width=w*weights[i++];
            boolean primary=id.equals("OPEN"),dark=i==2||i==3;
            int ink=primary||dark?MILK:TEXT;
            box(x+3,y+3,width-6,40,7,primary?0xff92381f:dark?0xff191817:0xff9e917f);
            grad(x+3,y+1,width-6,39,7,primary?0xffec6b3b:dark?0xff4e4943:0xfff6efdf,
                primary?0xffd75129:dark?0xff393530:0xffded4c2);
            float mid=x+width/2;
            if(primary){
                icon(id,mid-33,y+20,ink);label("Wczytaj",mid+11,y+20,14.4f,ink,bold);
            } else if(dark){
                icon(id,mid-(id.equals("RUN")?20:22),y+20,id.equals("RUN")?0xffa3e6ba:0xffff8c68);
                label(id.equals("RUN")&&engine.paused?"Wznów":id,mid+9,y+20,13.4f,ink,bold);
            } else icon(id.equals("PAUSE")&&engine.paused?"RUN":id,mid,y+20,ink);
            hit(id,x,y,width,45);x+=width;
        }
    }
    private void tabs(float x,float y,float w){
        box(x,y+1,w,41,9,0xfffbf1de);box(x,y,w,41,9,0xffbfb5a4);
        box(x+1,y+1,w-2,39,8,0xffd1c7b6);
        for(int i=0;i<2;i++){
            float l=x+i*w/2, mid=l+w/4;
            boolean selected=joystick==(i==1);
            if(selected)box(l+3,y+3,w*.5f-6,35,6,DARK);
            String key=i==0?"KEYBOARD":"JOYSTICK";
            int ink=selected?MILK:TEXT;
            icon(key,mid-(i==0?44:36),y+20,ink);
            label(i==0?"Klawiatura":"Joystick",mid+14,y+20,14,ink,bold);
            hit(key,l,y,w*.5f,41);
        }
    }
    private float keyWidth(String name){
        switch(name){
            case "SPACE":return 3.65f;
            case "RETURN":return 2;
            case "SHIFT":return 1.6f;
            case "DEL":case "CTRL":case "CBM":case "HOME":return 1.32f;
            default:return 1;
        }
    }
    private boolean modifier(String id){return id.equals("SHIFT")||id.equals("CTRL")||id.equals("CBM");}
    private String caption(String id,boolean shifted){
        switch(id){
            case "UP":return "↑";case "DOWN":return "↓";case "LEFT":return "←";case "RIGHT":return "→";
            case "SPACE":return "SPACJA";case "CBM":return "C=";
            case "DEL":return shifted?"INS":"DEL";case "HOME":return shifted?"CLR":"HOME";
            case "SHIFT":return "SHIFT";
        }
        if(shifted) {
            if(id.length()==2 && id.charAt(0)=='F')return "F"+(id.charAt(1)-'0'+1);
            int i="123456789:;,./".indexOf(id);
            if(i!=-1)return "!\"#$%&'()[]<>?".substring(i,i+1);
        }
        return id;
    }
    private void keyboard(float x,float y,float w,float h){
        box(x,y+2,w,h,13,0xfff3e8d4);box(x,y,w,h,13,0xff8a7b6a);
        box(x+1,y+1,w-2,h-2,12,0xff26221f);
        float pitch=(h-14)/ROWS.length;
        boolean shift=(sticky&Keys.SHIFT)!=0;
        for(int i=0;i<ROWS.length;i++){
            String[] names=ROWS[i].split(" ");
            float total=0;for(String id:names) total+=keyWidth(id);
            float unit=(w-14)/total,left=x+7,top=y+7+i*pitch;
            for(String id:names){
                float width=unit*keyWidth(id),cap=width-3.2f;
                boolean pressed=id.equals(down)||(modifier(id)&&(sticky&Keys.code(id))!=0);
                boolean accent=id.equals("RETURN")||pressed;
                boolean function=i==0||modifier(id)||i==6;
                int a=accent?0xfff17b47:function?0xff968778:0xff524b45;
                int b=accent?0xffd7522a:function?0xff77695d:0xff3f3935;
                float px=left+1.6f,py=top+1.7f+(pressed?2:0),ch=pitch-7.5f;
                box(px-.7f,top+1.5f,cap+1.4f,pitch-2.8f,5.5f,0xff151310);
                box(px,py+1,cap,ch+(pressed?0:2.6f),5,accent?0xff923817:function?0xff544940:0xff2d2926);
                grad(px,py,cap,ch,5,a,b);
                box(px+3,py+.5f,cap-6,.8f,.4f,0x33fffaeb);
                String label=caption(id,shift);
                float sz=label.length()==1?17:label.length()==2?13:label.length()==3?11.8f:10.4f;
                sz=Math.min(sz,Math.min(ch*.67f,(cap-3)/(label.length()*.69f)));
                float cy=py+ch*.5f;
                if(i==1 && !id.equals("0") && !shift && ch>30){
                    label(caption(id,true),left+width/2,py+ch*.23f,10.3f,0xffdfb688,mono);
                    cy+=ch*.13f;
                }
                boolean arrow=id.equals("UP")||id.equals("DOWN")||id.equals("LEFT")||id.equals("RIGHT")||id.equals("↑")||id.equals("←");
                label(label,left+width/2,cy,sz,MILK,arrow?Typeface.DEFAULT_BOLD:bold);
                hit("K"+id,left,top,width,pitch);left+=width;
            }
        }
    }
    private void pad(float x,float y,float r){
        circle(x,y+2,r+7,0xfff7eddc);circle(x,y,r+7,0xffaca18f);circle(x,y,r+5,0xffc7bcaa);
        circle(x,y,r-2,0xffb7ac99);
        for(int i=0;i<4;i++){
            g.save();g.rotate(i*90,x,y);float a=r*.34f;
            box(x-a-1,y-r*.94f,2*a+2,r,7,0xff1a1715);
            grad(x-a,y-r*.94f,2*a,r,7,0xff514942,0xff312e2b);
            int bit=new int[]{1,8,2,4}[i];int color=(pad&bit)!=0?0xffff754d:MILK;
            line(x-7,y-r*.60f,x,y-r*.70f,3,color);line(x+7,y-r*.60f,x,y-r*.70f,3,color);
            g.restore();
        }
        circle(x,y,r*.44f,0xff332f2b);circle(x,y,r*.27f,0xff292623);circle(x,y,r*.24f,0xff3e3935);
        hit("PAD",x-r-9,y-r-9,r*2+18,r*2+18);
    }
    private void fire(float x,float y,float r){
        circle(x,y+2,r+8,0xfff5ecda);circle(x,y,r+8,0xffa09480);circle(x,y,r+6,0xff292521);
        circle(x,y+1,r,0xff8a2c15);float v=button==0?y-4:y;
        grad(x-r,v-r,r*2,r*2,r,0xfff27845,0xffc94122);circle(x,v,r*.84f,button==0?0xffdf532c:0xffbf4220);
        label("FIRE",x,v,Math.min(18,r*.44f),MILK,bold);hit("FIRE",x-r-12,y-r-12,r*2+24,r*2+24);
    }
    private void port(float x,float y){
        box(x-51,y-16,102,32,6,0xffc1b6a3);box(x-50,y-15,100,30,5,0xfff0e7d6);
        label("PORT  "+port+"  ⇄",x,y,13,TEXT,bold);hit("PORT",x-55,y-21,110,42);
    }
    private void portrait(){
        header();
        float mh=Math.min(265,Math.max(145,H*.335f));
        monitor(12,53,W-24,mh);
        float y=53+mh;
        box(13,y+5,95,23,5,0xffbcad97);
        box(14,y+5.5f,93,21,4.5f,0xfff8efde);
        label("EDYTOR  ›",60,y+16,11.5f,0xff85351c,bold);
        hit("EDITOR",8,y,105,33);
        float center=W*.47f;
        box(center-56,y+5,112,23,5,0xffbcb09d);
        box(center-55,y+5.5f,110,21,4.5f,0xff393430);
        for(int i=0;i<3;i++)box(center-36+i*4,y+11,3,10,1,i==0?0xffef5931:i==1?0xffffba53:0xff7fceb7);
        Drive.Pack set=engine.drive.pack;
        label(set==null?"GRY  ›":"DYSK "+(set.index+1)+"/"+set.sides.length,center+8,y+16,set==null?12:11,MILK,bold);
        hit(set==null?"GAMES":"DRIVE",center-58,y,116,33);
        float saveX=W-67;
        box(saveX-54,y+5,108,23,5,0xffbcad97);
        box(saveX-53,y+5.5f,106,21,4.5f,0xfff8efde);
        label("STANY  ›",saveX,y+16,11.5f,0xff85351c,bold);
        hit("STATES",saveX-58,y,116,33);
        y+=33;toolbar(10,y,W-20);
        y+=55;line(0,y,W,y,1,0xffb6ac99);line(0,y+1,W,y+1,1,0xfff9f0e2);
        y+=12;tabs(13,y,W-26);
        y+=53;
        float h=H-y-12;
        if(!joystick)keyboard(7,y,W-14,h);
        else {
            float r=Math.min(86,(h-70)*.45f);
            port(W-72,y+24);label("STEROWANIE",66,y+24,12,MUTE,mono);
            pad(W*.273f,y+h*.54f,r);fire(W*.76f,y+h*.54f,r*.67f);
            if(h>=275){label("KIERUNEK",W*.273f,y+h-25,11,MUTE,mono);label("AKCJA",W*.76f,y+h-25,11,MUTE,mono);}
        }
    }
    private void landscape(){
        if(!joystick){
            float split=W*.485f;
            monitor(9,4,split-18,H-63);
            toolbar(5,H-51,split-10);
            float rx=split+2,rw=W-rx-8;
            tabs(rx,7,rw-45);icon("MENU",W-25,27,TEXT);hit("MENU",W-48,0,48,52);
            keyboard(rx,55,rw,H-63);
        } else {
            float side=Math.max(130,(W-(H-16)*Vic.WIDTH/Vic.HEIGHT)/2);
            monitor(side,6,W-2*side,H-12);
            float l=side/2,r=W-side/2;
            icon("MENU",l-28,30,TEXT);hit("MENU",l-53,5,50,48);
            icon("KEYBOARD",l+28,30,TEXT);hit("KEYBOARD",l+3,5,50,48);
            icon("SOUND",r-28,30,TEXT);hit("SOUND",r-53,5,50,48);
            icon(engine.paused?"RUN":"PAUSE",r+28,30,TEXT);hit("PAUSE",r+3,5,50,48);
            pad(l,H*.51f,Math.min(85,l-10));fire(r,H*.51f,Math.min(60,l-20));
            port(l,H-34);
            box(r-51,H-51,102,34,6,DARK);label("SPACJA",r,H-34,12,MILK,bold);hit("KSPACE",r-52,H-55,104,42);
        }
    }
    private void renderPanelCache(){
        int width=getWidth(),height=getHeight();
        if(layer==null)layer=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);
        g=new Canvas(layer);hits.clear();
        boolean land=width>height*1.22f;
        scale=land?Math.min(height/366f,width/720f):Math.min(width/400f,height/675f);
        W=width/scale;H=height/scale;
        g.scale(scale,scale);
        grad(0,0,W,H,0,0xffeae2d2,0xffd7ccb8);
        if(zoom){
            g.drawColor(0xff171717);float w=Math.min(W,H*Vic.WIDTH/Vic.HEIGHT),h=w*Vic.HEIGHT/Vic.WIDTH;
            display.set((W-w)/2,(H-h)/2,(W+w)/2,(H+h)/2);hit("SCREEN",0,0,W,H);
        } else if(land)landscape();else portrait();
        lastBusy=engine.drive.iec.busy;lastSerial=engine.drive.serial;
        drawnDisk=engine.drive.state;dirty=false;lastPaused=engine.paused;lastJam=engine.jam;lastSound=engine.sound;
    }
    @Override protected void onDraw(Canvas canvas){
        if(getWidth()==0||getHeight()==0)return;
        if(driveSequence!=engine.drive.sequence){
            driveSequence=engine.drive.sequence;
            String message=engine.drive.message;
            if(!message.isEmpty()&&!message.startsWith("Wczytano "))
                android.widget.Toast.makeText(host,message,android.widget.Toast.LENGTH_SHORT).show();
        }
        if(lastBusy!=engine.drive.iec.busy||lastSerial!=engine.drive.serial||drawnDisk!=engine.drive.state||dirty||layer==null||lastPaused!=engine.paused||lastJam!=engine.jam||lastSound!=engine.sound)renderPanelCache();
        canvas.drawBitmap(layer,0,0,null);
        engine.copy(screen);canvas.save();canvas.scale(scale,scale);
        video.setFilterBitmap(false);canvas.drawBitmap(screen,null,display,video);
        if(host.crt && scale*display.height()>Vic.HEIGHT*1.45f) {
            fill(0x16070712);p.setStrokeWidth(.55f/scale);
            for(int i=1;i<Vic.HEIGHT;i++){
                float y=display.top+i*display.height()/Vic.HEIGHT;canvas.drawLine(display.left,y,display.right,y,p);
            }
        }
        if(engine.paused||engine.jam){
            g=canvas;
            box(display.left,display.top,display.width(),display.height(),0,0x880b0c1a);
            label(engine.jam?"CPU JAM  ·  RESET":"PAUZA",display.centerX(),display.centerY()-10,19,MILK,bold);
            label(engine.jam?"Dotknij, aby zresetować":"Dotknij, aby wznowić",display.centerX(),display.centerY()+14,13,MILK,bold);
        }
        canvas.restore();
    }
    private final Runnable repeatTask=new Runnable(){
        public void run(){if(repeat!=0){long r=repeat;engine.dispatch(m->m.press(r));postDelayed(this,96);}}
    };
    private void pressKey(String id){
        down=id;
        if(modifier(id)){sticky^=Keys.code(id);refresh();return;}
        long code=sticky|Keys.code(id);sticky=0;
        if(engine.paused&&!engine.jam)engine.paused=false;
        engine.dispatch(m->m.press(code));
        if(id.equals("DEL")||id.equals("SPACE")||id.equals("LEFT")||id.equals("RIGHT")||id.equals("UP")||id.equals("DOWN")){
            repeat=code;removeCallbacks(repeatTask);postDelayed(repeatTask,440);
        }
        refresh();
    }
    private void updateJoy(MotionEvent e,int skip){
        int next=0,fire=0;
        for(int i=0;i<e.getPointerCount();i++){
            if(i==skip)continue;
            Hit h=fingers.get(e.getPointerId(i)); if(h==null)continue;
            if(h.id.equals("FIRE"))fire=16;
            if(h.id.equals("PAD")){
                float dx=(e.getX(i)/scale-h.rect.centerX())/h.rect.width();
                float dy=(e.getY(i)/scale-h.rect.centerY())/h.rect.height();
                if(Math.abs(dx)>.09f && Math.abs(dx)>.42f*Math.abs(dy))next|=dx<0?4:8;
                if(Math.abs(dy)>.09f && Math.abs(dy)>.42f*Math.abs(dx))next|=dy<0?1:2;
            }
        }
        if(pad!=next||button!=fire){pad=next;button=fire;sendJoy();}
    }
    private int physicalPad;
    private void sendJoy(){
        int bits=pad|button|physicalPad,selected=port;
        engine.dispatch(m->{m.cia1.joy1=selected==1?bits:0;m.cia1.joy2=selected==2?bits:0;});refresh();
    }
    void clearTouches(){
        fingers.clear();hardware.clear();repeat=sticky=0;removeCallbacks(repeatTask);
        down="";pad=button=physicalPad=0;
        engine.dispatch(m->{m.held=0;m.cia1.joy1=m.cia1.joy2=0;});refresh();
    }
    @Override public boolean onTouchEvent(MotionEvent e){
        int act=e.getActionMasked(),i=e.getActionIndex();
        if(act==MotionEvent.ACTION_CANCEL){clearTouches();return true;}
        if(act==MotionEvent.ACTION_DOWN || act==MotionEvent.ACTION_POINTER_DOWN){
            float x=e.getX(i)/scale,y=e.getY(i)/scale;
            for(Hit h:hits) if(h.rect.contains(x,y)){
                fingers.put(e.getPointerId(i),h);
                if(h.id.startsWith("K")&&!h.id.equals("KEYBOARD"))pressKey(h.id.substring(1));
                if(!h.id.equals("SCREEN"))performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                break;
            }
            updateJoy(e,-1);
        }else if(act==MotionEvent.ACTION_MOVE)updateJoy(e,-1);
        else if(act==MotionEvent.ACTION_UP||act==MotionEvent.ACTION_POINTER_UP){
            Hit h=fingers.get(e.getPointerId(i));fingers.remove(e.getPointerId(i));updateJoy(e,i);
            if(h!=null){
                if(h.id.startsWith("K")&&!h.id.equals("KEYBOARD")){
                    down="";repeat=0;removeCallbacks(repeatTask);refresh();
                } else if(!h.id.equals("PAD")&&!h.id.equals("FIRE")&&h.rect.contains(e.getX(i)/scale,e.getY(i)/scale)){
                    performClick();host.action(h.id);
                }
            }
        }
        return true;
    }
    @Override public boolean performClick(){super.performClick();return true;}
    boolean physical(KeyEvent event){
        int code=event.getKeyCode();boolean held=event.getAction()==KeyEvent.ACTION_DOWN;
        int direction=code==19?1:code==20?2:code==21?4:code==22?8:code==96||code==23?16:0;
        if(joystick&&direction!=0){
            if(held)physicalPad|=direction;else physicalPad&=~direction;
            sendJoy();return true;
        }
        if(!held && hardware.indexOfKey(code)>=0){
            hardware.remove(code);sendHardware();return true;
        }
        long mask=0;
        if(direction!=0&&direction!=16)mask=Keys.code(code==19?"UP":code==20?"DOWN":code==21?"LEFT":"RIGHT");
        else if(code==KeyEvent.KEYCODE_DEL)mask=Keys.code("DEL");
        else if(code==KeyEvent.KEYCODE_ENTER)mask=Keys.code("RETURN");
        else if(code==KeyEvent.KEYCODE_ESCAPE)mask=Keys.code("STOP");
        else if(code>=KeyEvent.KEYCODE_F1&&code<=KeyEvent.KEYCODE_F8)mask=Keys.code("F"+(code-KeyEvent.KEYCODE_F1+1));
        else if(event.getUnicodeChar()>0)mask=Keys.ascii((char)event.getUnicodeChar());
        if(mask==0)return false;
        if(held){hardware.put(code,mask);sendHardware();}
        return true;
    }
    private void sendHardware(){
        long value=0;for(int i=0;i<hardware.size();i++)value|=hardware.valueAt(i);
        final long bits=value;engine.dispatch(m->m.held=bits);
    }
}
