// SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
// SPDX-License-Identifier: GPL-3.0-or-later

package pl.puls64;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import android.graphics.*;
import android.view.*;

import java.io.*;
import java.util.concurrent.*;
import org.robolectric.android.controller.ActivityController;
import static org.junit.Assert.*;
@RunWith(RobolectricTestRunner.class)
@Config(sdk={28,35})
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class UiTest {
  void draw(PanelView v,String s,int w,int h)throws Exception{
    v.measure(View.MeasureSpec.makeMeasureSpec(w,1073741824),View.MeasureSpec.makeMeasureSpec(h,1073741824));
    v.layout(0,0,w,h);
    Bitmap b=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
    v.draw(new Canvas(b));
    File folder=new File(System.getProperty("puls64.capture","build/outputs/puls64"),"api"+android.os.Build.VERSION.SDK_INT);
    if(!folder.isDirectory()&&!folder.mkdirs())throw new IOException("Unable to create "+folder);
    try(FileOutputStream out=new FileOutputStream(new File(folder,s+".png"))){b.compress(Bitmap.CompressFormat.PNG,100,out);}
  }
  static void tap(PanelView v,float x,float y) {
    for(int k=0;k<2;k++){
      MotionEvent e=MotionEvent.obtain(10,10+k*70,k,x,y,0);
      v.onTouchEvent(e);e.recycle();
    }
  }
  static Machine get(Engine engine) throws Exception{
     ArrayBlockingQueue<Machine> reply=new ArrayBlockingQueue<>(1);
     engine.dispatch(m->reply.offer(m));return reply.poll(10,TimeUnit.SECONDS);
  }
  @Test public void demo()throws Exception{
    ActivityController<MainActivity> controller=Robolectric.buildActivity(MainActivity.class).setup();
    MainActivity main=controller.get();
    try{
      main.engine.sound=false;
      PanelView v=main.panel;
      Machine m=get(main.engine);
      assertNotNull(m);
      for(int i=0;i<100 && get(main.engine).frames<45;i++)Thread.sleep(45);
      System.out.println("Boot frames="+m.frames+"\n"+m.screen().trim());
      assertTrue(m.screen().contains("READY."));
      draw(v,"ui",800,1600);
      tap(v,72,1344);tap(v,287,1431);tap(v,137,1081);tap(v,64,1430);tap(v,137,1081);tap(v,704,1432);
      long at=get(main.engine).frames;
      for(int i=0;i<180 && get(main.engine).frames<at+55;i++)Thread.sleep(45);
      System.out.println("Touch input > "+m.screen().trim());
      assertTrue(m.screen().contains("\n 4 "));
      draw(v,"typed",800,1600);
      tap(v,634,747);assertTrue(main.engine.paused);tap(v,634,747);assertFalse(main.engine.paused);
      tap(v,588,850);assertTrue(v.joystick);
      try(InputStream input=main.getAssets().open("orbita.prg")){
        Media.Program demo=new Media.Program("demo",Media.limited(input,65538));
        main.engine.dispatch(machine->machine.open(demo,true));
      }
      for(int i=0;i<120 && get(main.engine).frames<80;i++)Thread.sleep(50);
      assertTrue(m.screen().contains("O R B I T A"));
      draw(v,"joy",800,1600);
      draw(v,"wide",1600,732);
      v.onTouchEvent(MotionEvent.obtain(0,0,MotionEvent.ACTION_DOWN,222,371,0));
      get(main.engine);
      assertEquals(8,m.cia1.joy2);
      v.onTouchEvent(MotionEvent.obtain(0,10,MotionEvent.ACTION_UP,222,371,0));
      v.onTouchEvent(MotionEvent.obtain(0,15,MotionEvent.ACTION_DOWN,1458,376,0));
      get(main.engine);
      assertEquals(16,m.cia1.joy2);
      long atFire=m.frames;
      for(int i=0;i<60 && get(main.engine).frames<atFire+5;i++)Thread.sleep(45);
      assertEquals(7,m.vic.reg[39]);
      draw(v,"fire",1600,732);
      v.onTouchEvent(MotionEvent.obtain(0,25,MotionEvent.ACTION_UP,1458,376,0));
      assertEquals(0,get(main.engine).cia1.joy2);
      draw(v,"compact",720,1140);
      main.action("KEYBOARD");draw(v,"widekeys",1600,732);
      tap(v,122,684);assertNotNull(org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog());
    } finally {controller.pause().stop().destroy();}
  }
  private void waitFrames(Engine engine,long n)throws Exception{
    long target=get(engine).frames+n;
    for(int i=0;i<600;i++){
      if(get(engine).frames>=target)return;
      Thread.sleep(25);
    }
    fail("Not enough frames");
  }
  static View findRow(View root,String text){
    if(root instanceof android.widget.TextView && text.contentEquals(((android.widget.TextView)root).getText())){
      View row=root;
      while(!row.isClickable() && row.getParent() instanceof View) row=(View)row.getParent();
      return row.isClickable()?row:null;
    }
    if(root instanceof ViewGroup){
      ViewGroup group=(ViewGroup)root;
      for(int i=0;i<group.getChildCount();i++){
        View match=findRow(group.getChildAt(i),text);
        if(match!=null)return match;
      }
    }
    return null;
  }
  private void openDrive(MainActivity main){
    main.action("MENU");
    android.app.AlertDialog menu=org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();
    assertTrue(menu.isShowing());
    assertTrue(menu.getListView().performItemClick(null,3,3));
    org.robolectric.shadows.ShadowLooper.idleMainLooper();
  }
  void showDrive(MainActivity main,String name)throws Exception{
    ViewGroup window=main.tray.findViewById(android.R.id.content);
    View modal=window.getChildAt(0);
    int w=800,h=1600, mw=744;
    modal.measure(View.MeasureSpec.makeMeasureSpec(mw,View.MeasureSpec.EXACTLY),
                  View.MeasureSpec.makeMeasureSpec(h-90,View.MeasureSpec.AT_MOST));
    int mh=modal.getMeasuredHeight();
    assertTrue(mh>250&&mh<h);
    modal.layout(0,0,mw,mh);
    Bitmap bitmap=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
    Canvas canvas=new Canvas(bitmap);
    main.panel.draw(canvas);
    canvas.drawColor(0x94000000);
    canvas.translate((w-mw)/2f,(h-mh)/2f);
    modal.draw(canvas);
    File folder=new File(System.getProperty("puls64.capture","build/outputs/puls64"),"api"+android.os.Build.VERSION.SDK_INT);
    try(FileOutputStream file=new FileOutputStream(new File(folder,name+".png"))){
       bitmap.compress(Bitmap.CompressFormat.PNG,100,file);
    }
  }
  @Test @Config(qualifiers="w400dp-h800dp-xhdpi")
  public void diskPanelAndPersistence()throws Exception{
    ActivityController<MainActivity> controller=Robolectric.buildActivity(MainActivity.class).setup();
    MainActivity main=controller.get();
    try{
      main.engine.sound=false;
      waitFrames(main.engine,28);
      Disk disk=main.engine.drive.state.disk;
      assertEquals(7,disk.programs.size());
      draw(main.panel,"power",800,1600);
      openDrive(main);
      assertNotNull(main.tray);assertTrue(main.tray.isShowing());
      showDrive(main,"drive");
      main.tray.dismiss();
      main.engine.dispatch(machine->machine.type("LOAD\"$\",8\nLIST\n"));
      waitFrames(main.engine,96);
      assertTrue(get(main.engine).screen().contains("BLOCKS FREE."));
      draw(main.panel,"catalog",800,1600);
      main.engine.dispatch(machine->machine.type("NEW\n10 PRINT \"HEJ\"\nSAVE\"HEJ\",8\n"));
      waitFrames(main.engine,165);
      assertTrue(main.engine.drive.state.changed);
      assertNotNull(main.engine.drive.state.disk.load("HEJ"));
      openDrive(main);assertTrue(main.tray.isShowing());showDrive(main,"dirty");
      main.tray.dismiss();
      main.exchange(null);
      assertTrue(org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog().isShowing());
      assertNotNull(main.engine.drive.state.disk);
      org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog().dismiss();
    } finally {controller.pause().stop().destroy();}
    controller=Robolectric.buildActivity(MainActivity.class).setup();
    MainActivity second=controller.get();
    try {
      second.engine.sound=false;
      assertTrue(second.engine.drive.state.changed);
      assertNotNull(second.engine.drive.state.disk.load("HEJ"));
      waitFrames(second.engine,30);
      second.engine.dispatch(m->m.type("LOAD\"HEJ\",8\nRUN\n"));
      waitFrames(second.engine,105);
      assertTrue(get(second.engine).screen().contains("\nHEJ "));
      // The system picker returns a content Uri. Provide streams as a document provider would.
      org.robolectric.shadows.ShadowContentResolver documents=
              org.robolectric.shadow.api.Shadow.extract(second.getContentResolver());
      android.net.Uri uri=android.net.Uri.parse("content://pl.puls64.test/documents/export.d64");
      ByteArrayOutputStream exported=new ByteArrayOutputStream();
      documents.registerOutputStream(uri,exported);
      second.exportDisk(second.engine.drive.state);
      second.onActivityResult(5,android.app.Activity.RESULT_OK,new android.content.Intent().setData(uri));
      for(int i=0;i<150 && second.engine.drive.state.changed;i++){
        org.robolectric.shadows.ShadowLooper.idleMainLooper();
        Thread.sleep(35);
      }
      assertFalse(second.engine.drive.state.changed);
      assertArrayEquals(second.engine.drive.state.disk.image(),exported.toByteArray());
      assertNotNull(Disk.open(exported.toByteArray()).load("HEJ"));
      second.exchange(null);assertNull(get(second.engine).drive.state.disk);
      documents.registerInputStream(uri,new ByteArrayInputStream(exported.toByteArray()));
      second.pickDisk();
      second.onActivityResult(4,android.app.Activity.RESULT_OK,new android.content.Intent().setData(uri));
      for(int i=0;i<100 && second.engine.drive.state.disk==null;i++){
        org.robolectric.shadows.ShadowLooper.idleMainLooper();
        Thread.sleep(35);
      }
      assertNotNull(get(second.engine).drive.state.disk);
      assertNotNull(second.engine.drive.state.disk.load("HEJ"));
      System.out.println("PASS: disk, save, reopen, export, re-import, Android API "+android.os.Build.VERSION.SDK_INT);
      org.robolectric.shadows.ShadowLooper.idleMainLooper();
      second.diskPanel();
      View row=findRow(second.tray.findViewById(android.R.id.content),"LICZBA");
      assertNotNull(row);assertTrue(row.performClick());
      android.app.AlertDialog start=org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();
      assertTrue(start.isShowing());
      assertTrue(start.getButton(android.content.DialogInterface.BUTTON_POSITIVE).performClick());
      org.robolectric.shadows.ShadowLooper.idleMainLooper();
      waitFrames(second.engine,78);
      assertTrue(get(second.engine).screen().contains("TWOJ TYP?"));
      draw(second.panel,"input",800,1600);
      tap(second.panel,736,1081);tap(second.panel,704,1432);
      waitFrames(second.engine,35);
      assertTrue(get(second.engine).screen().contains("ZA MALO"));
      tap(second.panel,137,1081);tap(second.panel,64,1081);tap(second.panel,704,1432);
      waitFrames(second.engine,35);
      assertTrue(get(second.engine).screen().contains("ZA DUZO"));
      draw(second.panel,"liczba",800,1600);
      System.out.println("PASS: LICZBA from drive and touch keyboard, Android API "+android.os.Build.VERSION.SDK_INT);
    } finally {controller.pause().stop().destroy();}
  }

  @Test @Config(qualifiers="w400dp-h800dp-xhdpi")
  public void serialLaunchAndScore()throws Exception{
    ActivityController<MainActivity> controller=Robolectric.buildActivity(MainActivity.class).setup();
    MainActivity main=controller.get();
    byte[] result;
    try{
      main.engine.sound=false;
      waitFrames(main.engine,35);
      draw(main.panel,"serialBoot",800,1600);
      openDrive(main);
      assertTrue(main.tray.isShowing());
      View option=findRow(main.tray.findViewById(android.R.id.content),"IEC");
      assertNotNull(option);assertTrue(option.performClick());
      assertTrue(main.engine.drive.serial);assertTrue(main.tray.isShowing());
      showDrive(main,"serial");
      View program=findRow(main.tray.findViewById(android.R.id.content),"REFLEKS");
      assertNotNull(program);assertTrue(program.performClick());
      android.app.AlertDialog start=org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();
      assertTrue(start.isShowing());
      assertTrue(start.getButton(android.content.DialogInterface.BUTTON_POSITIVE).performClick());
      org.robolectric.shadows.ShadowLooper.idleMainLooper();
      Machine m=get(main.engine);
      for(int n=0;n<800 && !get(main.engine).screen().contains("TERAZ!");n++)Thread.sleep(24);
      assertTrue(m.screen(),m.screen().contains("TERAZ!"));
      assertTrue(main.engine.drive.iec.sent>=main.engine.drive.state.disk.load("REFLEKS").prg.length);
      waitFrames(main.engine,4);assertEquals(5,m.vic.reg[32]&15);
      draw(main.panel,"refleks",800,1600);
      tap(main.panel,325,1518);waitFrames(main.engine,100);
      assertTrue(m.screen(),m.screen().contains("NOWY REKORD"));
      Disk.Entry score=main.engine.drive.state.disk.find("REFLEKS.REK");
      assertNotNull(score);assertTrue(score.seq);
      result=score.data;
      draw(main.panel,"score",800,1600);
      openDrive(main);assertTrue(main.tray.isShowing());
      showDrive(main,"sequence");
      View seq=findRow(main.tray.findViewById(android.R.id.content),"REFLEKS.REK");
      assertNotNull(seq);assertTrue(seq.performClick());
      android.app.AlertDialog viewer=org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();
      assertTrue(viewer.isShowing());viewer.dismiss();
    } finally {controller.pause().stop().destroy();}
    controller=Robolectric.buildActivity(MainActivity.class).setup();
    MainActivity next=controller.get();
    try{
      next.engine.sound=false;
      assertTrue(next.engine.drive.serial);
      assertArrayEquals(result,next.engine.drive.state.disk.find("REFLEKS.REK").data);
      next.diskPanel();
      assertTrue(findRow(next.tray.findViewById(android.R.id.content),"Szybki").performClick());
      assertFalse(next.engine.drive.serial);
      System.out.println("PASS: serial load, REFLEKS, saved score, SEQ preview, settings, API "+android.os.Build.VERSION.SDK_INT);
    } finally {controller.pause().stop().destroy();}
  }

  @Test public void existingDiskFromVersion2()throws Exception{
    android.content.Context app=RuntimeEnvironment.getApplication();
    byte[] legacy;
    try(InputStream saved=UiTest.class.getResourceAsStream("/stacja8-v2.bin")){
      legacy=Media.limited(saved,220000);
    }
    File local=new File(app.getFilesDir(),"drive8.bin");
    try(FileOutputStream file=new FileOutputStream(local)){file.write(legacy);}
    ActivityController<MainActivity> controller=Robolectric.buildActivity(MainActivity.class).setup();
    MainActivity main=controller.get();
    try{
      main.engine.sound=false;
      Drive.State previous=main.engine.drive.state;
      assertTrue(previous.changed);
      assertNotNull(previous.disk.load("MOJE"));
      assertNull(previous.disk.load("REFLEKS"));
      assertEquals(619,previous.disk.freeBlocks);
      waitFrames(main.engine,32);
      main.engine.dispatch(machine->machine.type("LOAD\"MOJE\",8\nRUN\n"));
      waitFrames(main.engine,106);
      assertTrue(get(main.engine).screen().contains("ZAPIS Z WERSJI 0.2.0"));
      assertArrayEquals(legacy,java.nio.file.Files.readAllBytes(local.toPath()));
      main.demoDisk();
      assertTrue(org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog().isShowing());
      assertSame(previous,main.engine.drive.state);
      org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog().dismiss();
      System.out.println("PASS: preserved and ran 0.2.0 program, Android API "+android.os.Build.VERSION.SDK_INT);
    } finally {controller.pause().stop().destroy();}
  }

  @Test public void existingDiskFromVersion3()throws Exception{
    android.content.Context app=RuntimeEnvironment.getApplication();
    byte[] legacy;
    try(InputStream saved=UiTest.class.getResourceAsStream("/stacja8-v3.bin")){
        legacy=Media.limited(saved,220000);
    }
    File local=new File(app.getFilesDir(),"drive8.bin");
    try(FileOutputStream file=new FileOutputStream(local)){file.write(legacy);}
    ActivityController<MainActivity> controller=Robolectric.buildActivity(MainActivity.class).setup();
    MainActivity main=controller.get();
    try{
      main.engine.sound=false;
      Drive.State previous=main.engine.drive.state;
      assertTrue(previous.changed);
      assertNull(previous.disk.load("SNAKE64"));
      assertArrayEquals(new byte[]{49,53,13},previous.disk.find("REFLEKS.REK").data);
      main.engine.dispatch(machine->machine.openDisk(previous.disk.load("MOJ PRG"),true));
      waitFrames(main.engine,97);
      assertTrue(get(main.engine).screen().contains("HEJ 0.3.0"));
      main.action("EDITOR");assertTrue(main.editor.isShowing());main.editor.dismiss();
      main.action("OPEN");
      android.widget.ListView programs=org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog().getListView();
      assertTrue(programs.performItemClick(null,2,2));
      org.robolectric.shadows.ShadowLooper.idleMainLooper();
      android.app.AlertDialog game=org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();
      assertTrue(game.getButton(android.content.DialogInterface.BUTTON_POSITIVE).performClick());
      org.robolectric.shadows.ShadowLooper.idleMainLooper();
      waitFrames(main.engine,178);
      assertTrue(get(main.engine).screen().contains("SPACJA / FIRE"));
      assertSame(previous,main.engine.drive.state);
      assertArrayEquals(legacy,java.nio.file.Files.readAllBytes(local.toPath()));
      System.out.println("PASS: 0.3.0 PRG + SEQ unchanged when launching bundled Snake, API "+android.os.Build.VERSION.SDK_INT);
    }finally{controller.pause().stop().destroy();}
  }
}
