// SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
// SPDX-License-Identifier: GPL-3.0-or-later

package pl.puls64;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.shadows.*;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk={28,35},qualifiers="w400dp-h800dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class EditorTest {
    private final UiTest ui=new UiTest();
    private ActivityController<MainActivity> controller;
    private MainActivity main;
    private ShadowContentResolver docs;

    @Before public void start()throws Exception{
        controller=Robolectric.buildActivity(MainActivity.class).setup();
        main=controller.get();main.engine.sound=false;
        docs=org.robolectric.shadow.api.Shadow.extract(main.getContentResolver());
        waitFor("READY.");
        ui.draw(main.panel,"home",800,1600);
    }
    @After public void stop(){controller.pause().stop().destroy();}
    private Machine waitFor(String word)throws Exception{
        for(int i=0;i<560;i++){
            Machine m=UiTest.get(main.engine);
            if(m.screen().contains(word))return m;
            Thread.sleep(22);
        }
        throw new AssertionError(word+" missing\n"+UiTest.get(main.engine).screen());
    }
    private void capture(String name,int w,int h)throws Exception{
        LinearLayout root=(LinearLayout)((ViewGroup)main.editor.findViewById(android.R.id.content)).getChildAt(0);
        root.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),
                     View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.EXACTLY));
        root.layout(0,0,w,h);
        assertTrue(main.editor.code.getHeight()>50);
        Bitmap b=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(b));
        for(String nameOfButton:new String[]{"Nowy","Otwórz","Przykłady","Zapisz","Zamknij","Do RAM","Uruchom","+ Wiersz"}){
            TextView control=(TextView)find(root,nameOfButton);
            assertNotNull(nameOfButton,control);
            if(h<500&&!(nameOfButton.equals("Do RAM")||nameOfButton.equals("Uruchom")||nameOfButton.equals("+ Wiersz")))continue;
            Rect r=new Rect(0,0,control.getWidth(),control.getHeight());
            root.offsetDescendantRectToMyCoords(control,r);
            int ink=control.getCurrentTextColor(),pixels=0;
            for(int y=r.top+4;y<r.bottom-4;y++)for(int x=r.left+4;x<r.right-4;x++)
                if(b.getPixel(x,y)==ink)pixels++;
            assertTrue(nameOfButton+" label absent in rendered panel",pixels>8);
        }
        File folder=new File(System.getProperty("puls64.capture","build/outputs/puls64"),"api"+android.os.Build.VERSION.SDK_INT);
        try(FileOutputStream file=new FileOutputStream(new File(folder,name+".png"))){
            b.compress(Bitmap.CompressFormat.PNG,100,file);
        }
    }
    private static View find(View v,String name){
        if(v instanceof TextView && name.contentEquals(((TextView)v).getText()))return v;
        if(v instanceof ViewGroup){
            ViewGroup group=(ViewGroup)v;
            for(int i=0;i<group.getChildCount();i++){
                View found=find(group.getChildAt(i),name);if(found!=null)return found;
            }
        }
        return null;
    }
    private void tap(String name){
        View v=find(main.editor.findViewById(android.R.id.content),name);assertNotNull(name,v);
        assertTrue(v.performClick());ShadowLooper.idleMainLooper();
    }
    private static void option(int i){
        AlertDialog d=ShadowAlertDialog.getLatestAlertDialog();
        assertTrue(d.isShowing());ListView list=d.getListView();
        assertTrue(list.performItemClick(null,i,list.getAdapter().getItemId(i)));
        ShadowLooper.idleMainLooper();
    }
    private void confirm(){
        AlertDialog d=ShadowAlertDialog.getLatestAlertDialog();
        assertTrue(d.isShowing());assertTrue(d.getButton(DialogInterface.BUTTON_POSITIVE).performClick());
        ShadowLooper.idleMainLooper();
    }
    private void openEditor(){
        UiTest.tap(main.panel,116,667);
        assertNotNull(main.editor);assertTrue(main.editor.isShowing());assertTrue(main.engine.paused);
    }
    private void result(int request,Uri uri){main.onActivityResult(request,Activity.RESULT_OK,new Intent().setData(uri));}
    private void importCode(String path,String code)throws Exception{
        Uri uri=Uri.parse("content://pl.puls64.test/documents/"+path);
        docs.registerInputStream(uri,new ByteArrayInputStream(code.getBytes(StandardCharsets.UTF_8)));
        result(6,uri);
        for(int i=0;i<100&&!main.editor.code.getText().toString().contains(code);i++){Thread.sleep(24);ShadowLooper.idleMainLooper();}
        assertEquals(code,main.editor.code.getText().toString());
    }
    private byte[] exportCode(boolean bas)throws Exception{
        tap("Zapisz");option(bas?0:1);
        Intent create=null;
        for(int i=0;i<100&&create==null;i++){
            Thread.sleep(24);ShadowLooper.idleMainLooper();
            ShadowActivity a=org.robolectric.shadow.api.Shadow.extract(main);create=a.getNextStartedActivity();
        }
        assertNotNull(create);assertEquals(Intent.ACTION_CREATE_DOCUMENT,create.getAction());
        String name=create.getStringExtra(Intent.EXTRA_TITLE);
        assertTrue(name.endsWith(bas?".bas":".prg"));
        Uri uri=Uri.parse("content://pl.puls64.test/documents/"+name);
        ByteArrayOutputStream out=new ByteArrayOutputStream();docs.registerOutputStream(uri,out);
        result(2,uri);
        for(int i=0;i<100&&out.size()==0;i++){Thread.sleep(24);ShadowLooper.idleMainLooper();}
        return out.toByteArray();
    }
    @Test public void editAndReopen()throws Exception{
        openEditor();capture("editor",800,1600);
        assertTrue(main.editor.code.getText().toString().contains("DIM K("));
        capture("editorWide",1600,732);
        capture("editorKeyboard",1600,374);capture("editorPortrait",720,1280);
        tap("Uruchom");confirm();assertFalse(main.editor.isShowing());assertFalse(main.engine.paused);
        waitFor("F A L A");Thread.sleep(1600);
        ui.draw(main.panel,"fala",800,1600);
        openEditor();tap("Nowy");tap("+ Wiersz");assertEquals("10 ",main.editor.code.getText().toString());
        main.editor.code.setText("10 PRINT 123\n10 END");
        tap("Uruchom");assertTrue(main.editor.message.getText().toString().contains("Wiersz 2"));
        assertTrue(main.editor.isShowing());assertTrue(UiTest.get(main.engine).screen().contains("F A L A"));
        assertEquals(13,main.editor.code.getSelectionStart());
        String code="10 DIM A(2):DATA 33,44\n20 READ A(1),A(2)\n30 PRINT \"SUMA\";A(1)+A(2)";
        main.editor.code.setText(code);tap("Do RAM");confirm();
        Thread.sleep(850);waitFor("READY.");
        assertArrayEquals(BasicText.compile(code),Media.saveBasic(UiTest.get(main.engine)));
        main.action("RUN");waitFor("SUMA 77");
        openEditor();tap("Przykłady");option(1);
        AlertDialog warning=ShadowAlertDialog.getLatestAlertDialog();
        assertTrue(warning.isShowing());warning.getButton(DialogInterface.BUTTON_NEGATIVE).performClick();
        ShadowLooper.idleMainLooper();
        assertEquals(code,main.editor.code.getText().toString());
        controller.pause().stop().destroy();start();openEditor();
        assertEquals(code,main.editor.code.getText().toString());
        main.editor.dismiss();assertFalse(main.engine.paused);
        System.out.println("PASS: FALA, error location, RAM, RUN, draft and protection, API "+android.os.Build.VERSION.SDK_INT);
    }
    @Test public void documents()throws Exception{
        openEditor();
        String code="10 DATA 8,9\n20 READ X,Y\n30 PRINT \"WYNIK\";X+Y\n";
        tap("Przykłady");option(1);
        assertTrue(main.editor.code.getText().toString().contains("9970 POKE"));
        capture("editorSnake",800,1600);
        importCode("licz.bas",code);
        assertArrayEquals(code.getBytes(StandardCharsets.UTF_8),exportCode(true));
        assertArrayEquals(BasicText.compile(code),exportCode(false));
        tap("Uruchom");confirm();waitFor("WYNIK 17");openEditor();
        tap("Nowy");tap("Otwórz");option(1);
        for(int i=0;i<100&&main.editor.code.length()==0;i++){Thread.sleep(24);ShadowLooper.idleMainLooper();}
        assertEquals(code,main.editor.code.getText().toString());
        tap("Zamknij");
        Uri uri=Uri.parse("content://pl.puls64.test/documents/direct.bas");
        docs.registerInputStream(uri,new ByteArrayInputStream("10 PRINT \"BAS DIRECT\"".getBytes(StandardCharsets.UTF_8)));
        result(1,uri);
        for(int i=0;i<100&&!ShadowAlertDialog.getLatestAlertDialog().isShowing();i++){Thread.sleep(24);ShadowLooper.idleMainLooper();}
        confirm();waitFor("BAS DIRECT");
        System.out.println("PASS: BAS import, PRG and BAS export, edit RAM, direct BAS open, API "+android.os.Build.VERSION.SDK_INT);
    }
    private void hold(int event,int x,int y){
        MotionEvent e=MotionEvent.obtain(0,0,event,x,y,0);
        main.panel.onTouchEvent(e);e.recycle();
    }
    @Test public void snake()throws Exception{
        Drive.State before=main.engine.drive.state;
        UiTest.tap(main.panel,120,750);option(2);confirm();
        assertTrue(main.panel.joystick);assertEquals(2,main.panel.port);
        waitFor("Q  WYJSCIE");Thread.sleep(170);
        ui.draw(main.panel,"snake",1600,732);
        hold(MotionEvent.ACTION_DOWN,1458,376);
        assertEquals(16,UiTest.get(main.engine).cia1.joy2);Thread.sleep(100);
        hold(MotionEvent.ACTION_UP,1458,376);
        waitFor("PKT 0010");hold(MotionEvent.ACTION_DOWN,1458,376);Thread.sleep(125);hold(MotionEvent.ACTION_UP,1458,376);
        waitFor("PAUZA   P");Thread.sleep(140);ui.draw(main.panel,"snakePause",1600,732);
        hold(MotionEvent.ACTION_DOWN,1458,376);Thread.sleep(140);hold(MotionEvent.ACTION_UP,1458,376);
        waitFor("KONIEC GRY");
        assertSame(before,main.engine.drive.state);
        System.out.println("PASS: bundled Snake, FIRE, score, pause and retained disk, API "+android.os.Build.VERSION.SDK_INT);
    }
}
