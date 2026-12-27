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
import java.util.Arrays;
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
public class StatePanelTest {
    private ActivityController<MainActivity> controller;
    private MainActivity host;
    private final UiTest ui=new UiTest();
    private Machine machine()throws Exception{return UiTest.get(host.engine);}
    private static void tick()throws Exception{Thread.sleep(23);ShadowLooper.idleMainLooper();}
    private Machine frames(int target)throws Exception{
        for(int i=0;i<500;i++){
            Machine m=machine();
            if(m.frames>=target)return m;
            tick();
        }
        throw new AssertionError("emulation stopped");
    }
    @Before public void setup()throws Exception{
        controller=Robolectric.buildActivity(MainActivity.class).setup();
        host=controller.get();host.engine.sound=false;
        assertTrue(frames(55).screen().contains("READY."));
        ui.draw(host.panel,"desktop",800,1600);
    }
    @After public void stop(){controller.pause().stop().destroy();}
    private void waitPanel()throws Exception{
        for(int i=0;i<200 && host.states.isShowing() && host.states.busy;i++)tick();
        assertTrue(!host.states.isShowing()||!host.states.busy);
    }
    private void open()throws Exception{
        ui.draw(host.panel,"before-slots",800,1600);
        UiTest.tap(host.panel,674,665);assertNotNull(host.states);
        waitPanel();assertTrue(host.states.isShowing());assertTrue(host.engine.paused);
    }
    private static View find(View view,String tag){
        if(tag.contentEquals(view.getContentDescription()==null?"":view.getContentDescription()))return view;
        if(view instanceof ViewGroup){
            ViewGroup group=(ViewGroup)view;
            for(int i=0;i<group.getChildCount();i++){
                View found=find(group.getChildAt(i),tag);if(found!=null)return found;
            }
        }
        return null;
    }
    private View button(String tag){return find(host.states.findViewById(android.R.id.content),tag);}
    private void press(String tag)throws Exception{
        View target=button(tag);assertNotNull(tag,target);
        assertTrue(target.performClick());ShadowLooper.idleMainLooper();waitPanel();
    }
    private void choice(int i){
        AlertDialog d=ShadowAlertDialog.getLatestAlertDialog();
        assertTrue(d.isShowing());ListView list=d.getListView();
        assertTrue(list.performItemClick(null,i,list.getAdapter().getItemId(i)));
        ShadowLooper.idleMainLooper();
    }
    private void confirm(boolean ok)throws Exception{
        AlertDialog d=ShadowAlertDialog.getLatestAlertDialog();
        assertTrue(d.isShowing());assertTrue(d.getButton(ok?-1:-2).performClick());
        ShadowLooper.idleMainLooper();
        if(host.states!=null)waitPanel();
    }
    private void capture(String name,int w,int h)throws IOException{
        Dialog dialog=host.games!=null?host.games:host.states;
        ViewGroup contents=dialog.findViewById(android.R.id.content);
        View modal=contents.getChildAt(0);int width=Math.min(w-48,876);
        modal.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h-80,View.MeasureSpec.AT_MOST));
        int height=modal.getMeasuredHeight();assertTrue(height>=300&&height<=h-80);
        modal.layout(0,0,width,height);
        Bitmap b=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(b);host.panel.draw(canvas);canvas.drawColor(0x9a000000);
        canvas.translate((w-width)/2f,(h-height)/2f);modal.draw(canvas);
        File folder=new File(System.getProperty("puls64.capture","build/outputs/puls64"),"api"+android.os.Build.VERSION.SDK_INT);
        try(FileOutputStream file=new FileOutputStream(new File(folder,name+".png"))){
            b.compress(Bitmap.CompressFormat.PNG,100,file);
        }
    }
    private void importBytes(String id,byte[] media){importBytes(id,media,1);}
    private void importBytes(String id,byte[] media,int request){
        ShadowContentResolver docs=org.robolectric.shadow.api.Shadow.extract(host.getContentResolver());
        Uri uri=Uri.parse("content://pl.puls64.test/documents/"+id);
        docs.registerInputStream(uri,new ByteArrayInputStream(media));
        host.onActivityResult(request,Activity.RESULT_OK,new Intent().setData(uri));
    }
    private GamesPanel games()throws Exception{
        for(int i=0;i<200&&(host.games==null||!host.games.isShowing());i++)tick();
        assertNotNull(host.games);assertTrue(host.games.isShowing());assertTrue(host.engine.paused);return host.games;
    }
    private void chooseGame(GamesPanel panel,int index){
        ListView list=panel.list;assertTrue(list.performItemClick(null,index,list.getAdapter().getItemId(index)));
        ShadowLooper.idleMainLooper();assertNull(host.games);
    }
    @Test public void gamesButtonAndFilter()throws Exception{
        UiTest.tap(host.panel,375,669);GamesPanel panel=games();
        assertEquals(7,panel.list.getCount());capture("games",800,1600);
        panel.search.setText("crt");assertEquals(2,panel.list.getCount());
        panel.search.setText("no match");assertEquals(0,panel.list.getCount());
        panel.search.setText("snake");assertEquals(1,panel.list.getCount());
        chooseGame(panel,0);confirm(true);assertTrue(frames(192).screen().contains("SPACJA / FIRE"));
        assertTrue(host.panel.joystick);assertEquals(2,host.panel.port);
        host.action("PAUSE");host.action("OPEN");choice(1);panel=games();
        ui.draw(host.panel,"games-wide-base",1600,732);capture("games-wide",1600,732);
        panel.dismiss();assertTrue(host.engine.paused);
    }
    @Test public void diskSetAndResume()throws Exception{
        Drive.State prior=host.engine.drive.state;
        host.action("GAMES");GamesPanel chooser=games();
        chooser.search.setText("Sygnał");assertEquals(1,chooser.list.getCount());
        chooser.search.setText("D64");
        assertEquals(1,chooser.list.getCount());chooseGame(chooser,0);confirm(true);
        Machine m=frames(94);assertTrue(m.screen().contains("SEKTOR 01"));
        assertTrue(host.panel.joystick);assertSame(prior,m.drive.persistent());
        ui.draw(host.panel,"sygnal",800,1600);
        // Control only the emulated joystick. The game itself operates the KERNAL loader.
        for(int i=0;i<350&&machine().ram[0xc102]!=3;i++){
            host.engine.dispatch(t->{
                int x=t.ram[0xc100],goal=t.ram[0xc101];
                t.cia1.joy2=x<goal?8:x>goal?4:t.ram[0xc104]==0?16:0;
            });
            tick();
        }
        host.engine.dispatch(t->t.cia1.joy2=0);
        frames((int)m.frames+4);
        assertTrue(m.screen().contains("WLOZ DYSK 2"));ui.draw(host.panel,"sygnal-ready",800,1600);
        UiTest.tap(host.panel,375,669);assertTrue(host.tray.isShowing());
        ui.showDrive(host,"disks");
        View second=find(host.tray.findViewById(android.R.id.content),"Dysk 2");
        assertNotNull(second);assertTrue(second.performClick());tick();
        assertSame(m,machine());assertEquals(1,m.drive.pack.index);assertEquals(3,m.ram[0xc102]);
        open();press("Zapisz tutaj • 3");host.states.dismiss();stop();setup();
        assertNull(host.engine.drive.pack);Drive.State local=host.engine.drive.state;
        open();press("Wczytaj • 3");confirm(true);
        Machine next=machine();assertSame(local,next.drive.persistent());assertEquals(1,next.drive.pack.index);
        host.action("PAUSE");host.engine.dispatch(t->t.cia1.joy2=16);frames((int)next.frames+7);
        host.engine.dispatch(t->t.cia1.joy2=0);assertTrue(next.screen().contains("SEKTOR 02"));
        ui.draw(host.panel,"sygnal-second",800,1600);
        host.diskPanel();assertTrue(UiTest.findRow(host.tray.findViewById(android.R.id.content),"Wróć do poprzedniej dyskietki").performClick());
        tick();assertSame(local,machine().drive.state);assertNull(next.drive.pack);
    }
    @Test public void driveRomImport()throws Exception{
        byte[] fw=new byte[16384];fw[0]=0x4c;fw[2]=(byte)192;fw[0x3ffd]=(byte)192;
        importBytes("Test.rom",fw,8);
        for(int i=0;i<150&&(ShadowAlertDialog.getLatestAlertDialog()==null||!ShadowAlertDialog.getLatestAlertDialog().isShowing());i++)tick();
        confirm(true);
        for(int i=0;i<150&&(host.tray==null||!host.tray.isShowing());i++)tick();
        assertNotNull(machine().drive.iec.unit);assertTrue(host.tray.isShowing());
        stop();setup();assertArrayEquals(fw,machine().drive.iec.unit.rom);
        assertTrue(machine().drive.iec.unit.cycles>0);host.diskPanel();
        assertTrue(UiTest.findRow(host.tray.findViewById(android.R.id.content),"Szybki").performClick());tick();
        assertNull(machine().drive.iec.unit);assertFalse(host.engine.drive.serial);
    }
    @Test public void externalD64AutoLoad()throws Exception{
        Drive.State before=host.engine.drive.state;
        importBytes("Tests.d64",host.asset("puls64.d64"));GamesPanel panel=games();
        panel.search.setText("START");assertEquals(1,panel.list.getCount());
        chooseGame(panel,0);confirm(true);Machine m=frames(200);
        assertSame(before,m.drive.persistent());assertNotSame(before,m.drive.state);
        assertTrue(m.screen().contains("O R B I T A"));assertTrue(host.panel.joystick);
    }
    @Test public void zipCrtRestart()throws Exception{
        Drive.State state=host.engine.drive.state;
        importBytes("Kolekcja.zip",host.asset("gry.zip"));
        GamesPanel panel=games();assertEquals(6,panel.list.getCount());
        capture("zip",800,1600);panel.search.setText("impuls");chooseGame(panel,0);confirm(true);
        Machine m=frames(40);assertTrue(m.screen().contains("FIRE  /  START"));assertNotNull(m.cart);
        assertEquals(Cartridge.SUPER,m.cart.type);assertTrue(host.panel.joystick);
        assertSame(state,m.drive.state);ui.draw(host.panel,"impuls",800,1600);
        host.engine.dispatch(t->t.cia1.joy2=16);frames((int)m.frames+5);
        host.engine.dispatch(t->t.cia1.joy2=0);
        for(int n=0;n<200&&machine().ram[6]!=1;n++)tick();
        assertEquals(1,machine().ram[6]);open();press("Zapisz tutaj • 2");
        long saved=machine().frames;host.states.dismiss();stop();setup();
        open();press("Wczytaj • 2");confirm(true);
        assertTrue(host.engine.paused);m=machine();assertEquals(saved,m.frames);
        assertEquals(1,m.ram[6]);assertEquals(13,m.read(0xa000));assertEquals(Cartridge.SUPER,m.cart.type);
        host.action("PAUSE");frames((int)saved+5);assertTrue(machine().screen().contains("PKT  001"));
    }
    @Test public void cancelledAndDamagedMedia()throws Exception{
        Drive.State state=host.engine.drive.state;host.action("PAUSE");long before=machine().frames;
        importBytes("Programs.d64",host.asset("puls64.d64"));GamesPanel panel=games();
        assertEquals(7,panel.list.getCount());chooseGame(panel,1);confirm(false);
        assertSame(state,host.engine.drive.state);assertTrue(host.engine.paused);
        importBytes("Error.zip",new byte[]{80,75,3,4,0});
        for(int i=0;i<200&&(ShadowAlertDialog.getLatestAlertDialog()==null||!ShadowAlertDialog.getLatestAlertDialog().isShowing());i++)tick();
        AlertDialog error=ShadowAlertDialog.getLatestAlertDialog();assertNotNull(error);assertTrue(error.isShowing());error.dismiss();
        assertNull(host.games);assertSame(state,host.engine.drive.state);assertEquals(before,machine().frames);
    }
    private void demo()throws Exception{
        host.action("OPEN");choice(7);choice(1);confirm(true);
        Machine m=frames(13);assertTrue(host.panel.joystick);assertNotNull(m.cart);assertTrue(m.ram[2]!=0);
        ui.draw(host.panel,"pryzmat",800,1600);
        host.engine.dispatch(t->t.cia1.joy2=16);frames((int)m.frames+5);
        host.engine.dispatch(t->t.cia1.joy2=0);
        assertEquals(1,machine().ram[3]);
    }
    @Test public void testPalRasterAndFire()throws Exception{
        host.action("OPEN");choice(9);confirm(true);
        Machine m=frames(104);assertTrue(host.panel.joystick);assertEquals(2,host.panel.port);
        assertEquals(48,m.ram[1024+22*40+33]);ui.draw(host.panel,"pal64",800,1600);
        host.engine.dispatch(t->t.cia1.joy2=16);frames((int)m.frames+5);
        assertEquals(49,m.ram[1024+22*40+33]);
        host.engine.dispatch(t->t.cia1.joy2=0);frames((int)m.frames+5);
        assertEquals(48,m.ram[1024+22*40+33]);
    }
    @Test public void upgradeSavedGame()throws Exception{
        try(InputStream f=getClass().getResourceAsStream("/snake-v5.p64");
            FileOutputStream out=host.openFileOutput("state2.p64",Context.MODE_PRIVATE)){
            byte[] b=new byte[4096];int n;while((n=f.read(b))>0)out.write(b,0,n);
        }
        open();press("Wczytaj • 2");confirm(true);
        assertTrue(host.engine.paused);assertTrue(machine().screen().contains("SPACJA / FIRE"));
        host.action("PAUSE");frames((int)machine().frames+6);
        host.engine.dispatch(m->m.cia1.joy2=16);frames((int)machine().frames+9);
        host.engine.dispatch(m->m.cia1.joy2=0);frames((int)machine().frames+114);
        assertTrue(machine().screen().contains("PKT 0010"));
    }
    @Test public void resumeAfterRestartAndUndo()throws Exception{
        demo();open();long frame=machine().frames;
        press("Zapisz tutaj • 1");
        assertNotNull(button("Wczytaj • 1"));assertEquals(frame,machine().frames);
        host.states.dismiss();assertFalse(host.engine.paused);
        host.action("OPEN");choice(2);confirm(true);assertNull(frames(190).cart);
        open();press("Zapisz tutaj • 2");capture("stany",800,1600);
        press("Nadpisz • 1");confirm(false);host.states.dismiss();
        stop();setup();assertNull(machine().cart);
        host.engine.dispatch(m->{try{m.drive.mount(Disk.blank("NOWY"));}catch(IOException e){throw new AssertionError(e);}});
        open();assertEquals("NOWY",machine().drive.state.disk.title);
        press("Wczytaj • 1");confirm(true);
        assertFalse(host.states.isShowing());assertTrue(host.engine.paused);
        Machine restored=machine();assertNotNull(restored.cart);assertEquals(frame,restored.frames);
        assertEquals(1,restored.ram[3]);assertTrue(host.panel.joystick);assertEquals(2,host.panel.port);
        assertNotEquals("NOWY",host.engine.drive.state.disk.title);
        assertSame(host.engine.drive,restored.drive);
        ui.draw(host.panel,"restored",800,1600);UiTest.tap(host.panel,400,320);
        assertFalse(host.engine.paused);frames((int)frame+6);open();
        assertNotNull(button("Wczytaj • 0"));press("Wczytaj • 0");confirm(true);
        assertNull(machine().cart);assertEquals("NOWY",machine().drive.state.disk.title);
        open();press("Wczytaj • 2");confirm(true);
        assertTrue(machine().screen().contains("SPACJA / FIRE"));assertTrue(host.engine.paused);
        host.action("PAUSE");frames(195);
        host.engine.dispatch(m->m.cia1.joy2=16);frames((int)machine().frames+9);
        host.engine.dispatch(m->m.cia1.joy2=0);frames((int)machine().frames+114);
        assertTrue(machine().screen().contains("PKT 0010"));
        stop();setup();assertNotEquals("NOWY",machine().drive.state.disk.title);
    }
    @Test public void crtPickerCorruptionAndEject()throws Exception{
        ShadowContentResolver docs=org.robolectric.shadow.api.Shadow.extract(host.getContentResolver());
        Uri uri=Uri.parse("content://pl.puls64.test/documents/demo.crt");
        docs.registerInputStream(uri,new ByteArrayInputStream(host.asset("pryzmat64.crt")));
        host.onActivityResult(1,Activity.RESULT_OK,new Intent().setData(uri));
        for(int i=0;i<100&&(ShadowAlertDialog.getLatestAlertDialog()==null||!ShadowAlertDialog.getLatestAlertDialog().isShowing());i++)tick();
        confirm(true);assertNotNull(frames(10).cart);
        host.action("PAUSE");open();press("Zapisz tutaj • 3");host.states.dismiss();assertTrue(host.engine.paused);
        host.action("CARTRIDGE");choice(2);confirm(true);assertTrue(frames(70).screen().contains("READY."));
        open();assertNotNull(button("Wczytaj • 3"));
        byte[] before=machine().ram.clone();byte[] prior=machine().drive.state.disk.image();
        try(FileOutputStream f=host.openFileOutput("state3.p64",Context.MODE_PRIVATE)){f.write(new byte[64]);}
        press("Wczytaj • 3");confirm(true);
        assertTrue(ShadowAlertDialog.getLatestAlertDialog().isShowing());ShadowAlertDialog.getLatestAlertDialog().dismiss();
        assertTrue(host.states.isShowing());assertNull(machine().cart);
        assertTrue(Arrays.equals(before,machine().ram));assertArrayEquals(prior,machine().drive.state.disk.image());
        host.states.dismiss();open();assertNull(button("Wczytaj • 3"));
        press("Nadpisz • 3");confirm(true);assertNotNull(button("Wczytaj • 3"));
        press("Usuń • ZAPIS  03");confirm(true);assertNull(button("Wczytaj • 3"));
        assertTrue(!new File(host.getFilesDir(),"state3.p64").exists());
    }
    @Test public void failedDiskCommitAndLandscape()throws Exception{
        demo();open();press("Zapisz tutaj • 1");host.states.dismiss();
        host.action("CARTRIDGE");choice(2);confirm(true);frames(70);
        ui.draw(host.panel,"wide-state",1600,732);host.action("MENU");choice(0);
        waitPanel();capture("wide-slots",1600,732);
        Machine old=machine();Drive.Storage original=old.drive.storage;
        old.drive.storage=state->{throw new IOException("test storage failure");};
        press("Wczytaj • 1");confirm(true);
        assertTrue(host.states.isShowing());assertSame(old,machine());assertNull(old.cart);
        ShadowAlertDialog.getLatestAlertDialog().dismiss();old.drive.storage=original;
        press("Wczytaj • 1");confirm(true);
        assertNotNull(machine().cart);assertTrue(host.engine.paused);
    }
}
