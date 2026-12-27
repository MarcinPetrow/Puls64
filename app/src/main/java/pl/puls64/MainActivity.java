// SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
// SPDX-License-Identifier: GPL-3.0-or-later

package pl.puls64;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.util.AtomicFile;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.Toast;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class MainActivity extends Activity {
    private static final int OPEN=1,SAVE=2,ROM=3,MOUNT=4,EXPORT=5,EDIT=6,CARTRIDGE=7,ROM1541=8;
    private static final String PENDING="pending.prg";
    private final ExecutorService io=Executors.newSingleThreadExecutor();
    private AtomicFile romFile,diskFile,unitFile;
    private volatile byte[] driveRom;
    private Drive.State exportSnapshot;
    private SharedPreferences prefs;
    private android.window.OnBackInvokedCallback backCallback;
    private Roms original;
    Engine engine;
    PanelView panel;
    EditorPanel editor;
    StatePanel states;
    GamesPanel games;
    boolean custom,extended,crt;

    byte[] asset(String name) throws IOException {
        try(InputStream s=getAssets().open(name)){return Media.limited(s,2000000);}
    }
    private void toast(String msg){Toast.makeText(this,msg,Toast.LENGTH_SHORT).show();}
    void problem(Exception error){
        runOnUiThread(()->{
            if(!isFinishing() && !isDestroyed())new AlertDialog.Builder(this).setTitle("Operation failed")
                .setMessage(error.getMessage()).setPositiveButton("OK",null).show();
        });
    }
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        if(Build.VERSION.SDK_INT>=30) getWindow().setDecorFitsSystemWindows(false);
        prefs=getSharedPreferences("settings",MODE_PRIVATE);
        romFile=new AtomicFile(new File(getFilesDir(),"custom.zip"));
        try{
            original=new Roms(asset("rom/basic_generic.rom"),asset("rom/kernal_generic.rom"),asset("rom/chargen_openroms.rom"),false);
        } catch(Exception e){problem(e);return;}
        Roms rom=original;
        if(prefs.getBoolean("custom",false)){
            try{rom=Media.romZip(romFile.openRead());}
            catch(Exception e){toast("Cannot load ROMs. Open ROMs have been started.");}
        }
        custom=rom.custom;
        extended=prefs.getBoolean("extended",true);crt=prefs.getBoolean("crt",true);
        engine=new Engine(rom,extended,()->panel.postInvalidateOnAnimation());
        engine.sound=prefs.getBoolean("audio",true);
        initDrive();
        engine.turbo=prefs.getBoolean("loadTurbo",true);
        unitFile=new AtomicFile(new File(getFilesDir(),"unit1541.rom"));
        try(InputStream f=unitFile.openRead()){
            byte[] data=Media.limited(f,16384);Unit1541.validate(data);
            driveRom=data;
            if(prefs.getBoolean("hardware8",false))engine.drive.hardware(data);
        }catch(java.io.FileNotFoundException missing){/* Optional firmware. */}
        catch(Exception e){toast("Cannot open the drive ROM. IEC mode is available.");}
        panel=new PanelView(this);
        panel.port=prefs.getInt("port",2);
        FrameLayout root=new FrameLayout(this);
        root.setBackgroundColor(Color.rgb(227,217,198));root.addView(panel);
        if(Build.VERSION.SDK_INT>=30){
            root.setOnApplyWindowInsetsListener((view,insets)->{
                android.graphics.Insets pad=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
                view.setPadding(pad.left,pad.top,pad.right,pad.bottom);
                return insets;
            });
        }
        setContentView(root);engine.start();
        if(Build.VERSION.SDK_INT>=33){
            backCallback=this::handleBack;
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,backCallback);
        }
        if(state!=null&&state.getBoolean("editor"))showEditor();
    }
    @Override protected void onSaveInstanceState(Bundle state){
        boolean editing=editor!=null&&editor.isShowing();
        if(editing)editor.saveDraft();
        state.putBoolean("editor",editing);
        super.onSaveInstanceState(state);
    }
    @Override protected void onResume(){super.onResume();if(engine!=null)engine.active=true;}
    @Override protected void onPause(){
        if(engine!=null){engine.active=false;panel.clearTouches();}
        if(editor!=null&&editor.isShowing())editor.saveDraft();
        super.onPause();
    }
    @Override protected void onDestroy(){
        if(Build.VERSION.SDK_INT>=33 && backCallback!=null){
            getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(backCallback);
            backCallback=null;
        }
        if(games!=null)games.dismiss();
        if(states!=null)states.dismiss();
        if(tray!=null)tray.dismiss();
        if(editor!=null)editor.dismiss();
        if(engine!=null)engine.close();
        io.shutdown(); super.onDestroy();
    }
    // Legacy fallback for API 26–32. API 33+ registers the native dispatcher above.
    // Lint does not recognize this native, version-guarded migration.
    @android.annotation.SuppressLint("GestureBackNavigation")
    @Override public void onBackPressed(){handleBack();}
    private void handleBack(){
        if(panel!=null && panel.zoom){panel.zoom=false;panel.refresh();return;}
        moveTaskToBack(true);
    }
    @Override public boolean dispatchKeyEvent(KeyEvent event) {
        if(panel!=null && panel.physical(event))return true;
        return super.dispatchKeyEvent(event);
    }
    void action(String key){
        switch(key){
            case "OPEN":openMenu();break;
            case "GAMES":starter();break;
            case "EDITOR":showEditor();break;
            case "DRIVE":diskPanel();break;
            case "STATES":showStates();break;
            case "CARTRIDGE":cartridgeMenu();break;
            case "SAVE":save();break;
            case "RUN":
                if(engine.jam){confirmReset();break;}
                if(!engine.paused)engine.dispatch(m->m.type("RUN\n"));
                resumeMachine();break;
            case "STOP":engine.dispatch(m->{m.cancelInput();m.press(Keys.code("STOP"));});break;
            case "PAUSE":if(engine.jam)confirmReset();else engine.paused=!engine.paused;break;
            case "SOUND":
                engine.sound=!engine.sound;prefs.edit().putBoolean("audio",engine.sound).apply();break;
            case "RESET":confirmReset();break;
            case "PORT":panel.port=3-panel.port;panel.clearTouches();prefs.edit().putInt("port",panel.port).apply();break;
            case "MENU":menu();break;
            case "KEYBOARD":panel.joystick=false;panel.clearTouches();break;
            case "JOYSTICK":panel.joystick=true;panel.clearTouches();break;
            case "SCREEN":
                if(engine.jam)confirmReset();
                else if(engine.paused)engine.paused=false;
                else{panel.zoom=!panel.zoom;panel.clearTouches();}
                break;
        }
        panel.refresh();
    }
    void showEditor(){
        if(isDestroyed()||isFinishing()||(editor!=null&&editor.isShowing()))return;
        panel.clearTouches();
        editor=new EditorPanel(this);
        editor.show();
    }
    void pickListing(){pick(EDIT);}
    void readRam(EditorPanel target){
        engine.dispatch(m->{
            try{
                String listing=BasicText.listing(Media.saveBasic(m));
                runOnUiThread(()->{
                    if(!isDestroyed()&&target.isShowing())target.offer("Memory.bas",listing);
                });
            }catch(Exception e){problem(e);}
        });
    }
    void sendEditor(EditorPanel source,Media.Program program,boolean run){
        String details="The computer will reset. The program in the editor will replace RAM contents. Your draft will remain in the editor.";
        if(engine.cartridge!=null)details+="\nThe cartridge will be ejected.";
        if(engine.drive.dos.pendingFiles>0)details+="\n\nReset will discard unfinished drive writes.";
        if(!custom&&!extended)details+="\n\nBuilt-in BASIC is running without extensions. Some statements may not work.";
        String label=run?"Run":"Load";
        new AlertDialog.Builder(this).setTitle(run?"Run program?":"Load program into RAM?")
            .setMessage(details).setNegativeButton("Cancel",null)
            .setPositiveButton(label,(d,i)->{
                source.dismiss();
                load(program,run,run&&program.name.equalsIgnoreCase("snake64.bas"),null);
            }).show();
    }
    private void resumeMachine(){engine.paused=false;engine.jam=false;panel.refresh();}
    private void confirmReset(){
        new AlertDialog.Builder(this).setTitle("Restart computer?")
            .setMessage("Reset will clear RAM and discard unfinished file writes.")
            .setPositiveButton("Reset",(d,i)->{panel.clearTouches();engine.dispatch(Machine::power);resumeMachine();})
            .setNegativeButton("Cancel",null).show();
    }
    private void initDrive() {
        diskFile=new AtomicFile(new File(getFilesDir(),"drive8.bin"));
        Drive drive=engine.drive;
        drive.serial=prefs.getBoolean("serial",false);
        drive.storage=state->{
            FileOutputStream out=null;
            try{
                out=diskFile.startWrite();
                out.write(state.disk==null?0:state.changed?2:1);
                if(state.disk!=null)out.write(state.disk.image());
                out.getFD().sync();
                diskFile.finishWrite(out);
            } catch(IOException e){diskFile.failWrite(out);throw e;}
        };
        try(InputStream input=diskFile.openRead()){
            int flag=input.read();
            if(flag==0)return;
            if(flag!=1&&flag!=2)throw new IOException("Invalid disk data.");
            drive.state=new Drive.State(Disk.open(Media.limited(input,220000)),flag==2);
        }catch(java.io.FileNotFoundException missing){
            try{drive.state=new Drive.State(Disk.open(asset("puls64.d64")),false);}
            catch(Exception e){problem(e);}
        }catch(Exception e){problem(e);}
    }
    DrivePanel tray;
    void diskPanel(){
        if(isDestroyed()||isFinishing())return;
        if(tray!=null && tray.isShowing())tray.dismiss();
        tray=new DrivePanel(this);tray.show();
    }
    void diskProgram(Media.Program program){
        boolean snake=program.name.equals("SNAKE64");
        boolean example=program.name.equals("START")||program.name.equals("ORBITA")||program.name.equals("SYGNAL 64")||program.name.equals("BAZA 02")||snake;
        prompt(program,example,snake||program.name.equals("FALA")||program.name.equals("KOLORY")||program.name.equals("LICZBA")||program.name.equals("REFLEKS"));
    }
    void serialMode(boolean serial){
        if(engine.drive.iec.unit!=null){useDriveMode(null,serial);return;}
        if(engine.drive.busy()){toast("Transfer in progress. Wait for it to finish.");return;}
        engine.drive.serial=serial;
        prefs.edit().putBoolean("serial",serial).putBoolean("hardware8",false).apply();
        panel.refresh();diskPanel();
    }
    void toggleTurbo(){
        engine.turbo=!engine.turbo;
        prefs.edit().putBoolean("loadTurbo",engine.turbo).apply();
        diskPanel();
    }
    void choose1541(){
        AlertDialog.Builder b=new AlertDialog.Builder(this).setTitle("Commodore 1541 drive")
            .setMessage("This mode runs the drive CPU and two VIA chips. It requires your own 1541 drive ROM (16 KiB). The D64 image will be write-protected. Use IEC or Fast mode to write files.\n\nChanging modes resets the drive. Finish any transfer first.")
            .setNegativeButton("Cancel",null);
        if(driveRom!=null){
            b.setPositiveButton("Enable 1541",(d,i)->useDriveMode(driveRom,true));
            b.setNeutralButton("Other ROM",(d,i)->pick(ROM1541));
        }else b.setPositiveButton("Choose ROM",(d,i)->pick(ROM1541));
        b.show();
    }
    private void replaceDriveRom(byte[] data){
        new AlertDialog.Builder(this).setTitle("Enable 1541 with the selected ROM?")
            .setMessage("The file will be stored locally as the drive ROM. Use a compatible image you have the right to use. Disks in this mode are read-only.")
            .setNegativeButton("Cancel",null).setPositiveButton("Enable",(d,i)->useDriveMode(data,true)).show();
    }
    private void useDriveMode(byte[] data,boolean serial){
        engine.dispatch(m->{
            if(m.drive.busy()||m.waitingForLoad()||m.loading()){
                runOnUiThread(()->toast("Transfer in progress. Wait for it to finish."));return;
            }
            if(data!=null&&data!=driveRom){
                FileOutputStream out=null;
                try{
                    out=unitFile.startWrite();out.write(data);out.getFD().sync();unitFile.finishWrite(out);
                }catch(IOException e){unitFile.failWrite(out);problem(e);return;}
            }
            m.drive.hardware(data);m.drive.serial=serial;
            prefs.edit().putBoolean("serial",serial).putBoolean("hardware8",data!=null).apply();
            runOnUiThread(()->{
                if(data!=null)driveRom=data;
                if(!isDestroyed()){panel.refresh();diskPanel();}
            });
        });
    }
    void pickSide(Drive.Pack pack,int index){
        engine.dispatch(m->{
            if(m.drive.pack!=pack||m.drive.busy()||m.waitingForLoad()||m.loading()){
                runOnUiThread(()->toast("Cannot change the disk now. Check the drive status."));return;
            }
            if(index<0)m.drive.leave();else m.drive.select(index);
            runOnUiThread(()->{
                if(isDestroyed())return;panel.refresh();
                toast(index<0?"Previous disk restored.":"Disk "+(index+1)+" of "+pack.sides.length);
            });
        });
    }
    void leavePack(Drive.Pack pack){
        if(!pack.dirty()){pickSide(pack,-1);return;}
        new AlertDialog.Builder(this).setTitle("Close disk set?")
            .setMessage("You will lose changes to the game copies. Save the computer state or export modified disks first.")
            .setPositiveButton("Discard changes",(d,i)->pickSide(pack,-1)).setNegativeButton("Cancel",null).show();
    }
    void inspectSequence(Disk.Entry entry){
        StringBuilder preview=new StringBuilder();
        for(int i=0;i<Math.min(1024,entry.data.length);i++){
            int b=entry.data[i]&255;
            if(b>=193 && b<=218)b-=128;
            preview.append(b==13?'\n':b>=32&&b<127?(char)b:'·');
        }
        if(entry.data.length>1024)preview.append("\n…");
        new AlertDialog.Builder(this).setTitle(entry.name+"   ·   SEQ")
            .setMessage(entry.data.length+" B    /    "+entry.blocks()+" BLK\n\n"+preview)
            .setPositiveButton("Back to drive",(d,i)->diskPanel())
            .setNegativeButton("Close",null).show();
    }
    void pickDisk(){pick(MOUNT);}
    void demoDisk(){
        try{exchange(Disk.open(asset("puls64.d64")));}catch(Exception e){problem(e);}
    }
    void blankDisk(){
        EditText text=new EditText(this);
        text.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
        text.setText("MY PROGRAMS");text.selectAll();text.setSingleLine(true);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Disk name")
            .setView(text).setNegativeButton("Cancel",null).setPositiveButton("Create",null).show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            try{Disk fresh=Disk.blank(text.getText().toString());dialog.dismiss();exchange(fresh);}
            catch(IllegalArgumentException ex){text.setError(ex.getMessage());}
        });
    }
    void exchange(Disk next){
        Drive.State previous=engine.drive.state;
        Runnable apply=()->engine.dispatch(m->{
            if(m.drive.state!=previous){
                runOnUiThread(()->{if(!isDestroyed())exchange(next);});return;
            }
            if(m.drive.busy()||m.waitingForLoad()||m.loading()){
                runOnUiThread(()->toast("Drive is busy. Wait for the transfer or close the file using CLOSE."));
                return;
            }
            try{
                m.drive.mount(next);
                runOnUiThread(()->{
                    if(isDestroyed()||isFinishing())return;
                    panel.refresh();if(next!=null)diskPanel();else toast("Disk ejected.");
                });
            }catch(IOException e){problem(e);}
        });
        if(!previous.changed){apply.run();return;}
        new AlertDialog.Builder(this).setTitle("Keep changes?")
            .setMessage("Disk "+previous.disk.title+" has changes stored only in the app. This copy will be lost when you change disks. Exporting keeps the current disk inserted.")
            .setPositiveButton("Export",(d,i)->exportDisk(previous))
            .setNegativeButton("Cancel",null)
            .setNeutralButton("Discard changes",(d,i)->apply.run()).show();
    }
    void exportDisk(Drive.State snapshot){
        if(snapshot.disk==null)return;
        exportSnapshot=snapshot;
        Intent intent=new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/octet-stream");
        intent.putExtra(Intent.EXTRA_TITLE,snapshot.disk.title.replaceAll("[^A-Za-z0-9_-]","_")+".d64");
        try{startActivityForResult(intent,EXPORT);}catch(Exception e){problem(e);}
    }
    void typeDirectory(){
        if(engine.cartridge!=null){toast("Eject the cartridge from the CRT cartridges menu first.");return;}
        new AlertDialog.Builder(this).setTitle("Load directory into RAM?")
            .setMessage("At the READY. prompt, the emulator will enter LOAD\"$\",8 and LIST. The directory will replace the BASIC program in memory. Disk files remain unchanged.")
            .setPositiveButton("Load",(d,i)->{
                panel.clearTouches();panel.joystick=false;resumeMachine();
                engine.dispatch(Machine::directory);
            }).setNegativeButton("Cancel",null).show();
    }
    private void menu(){
        String mode=custom?"user ROMs":extended?"Open ROMs + BASIC":"Open ROMs";
        String[] options={"Save states   ·   save or load","CRT cartridges   ·   "+(engine.cartridge==null?"open":"inserted"),"BASIC editor   ·   draft and BAS files","Drive 8   ·   disks and 1541 mode","Save BASIC program as PRG","Type or paste text","Reset computer",
            "RESTORE   ·   NMI interrupt","CRT scanlines   ·   "+(crt?"on":"off"),
            "Firmware   ·   "+mode,"Controls and compatibility","About and licenses","Privacy policy"};
        new AlertDialog.Builder(this).setTitle("Puls 64").setItems(options,(dialog,i)->{
            switch(i-4){
                case -4:showStates();break;
                case -3:cartridgeMenu();break;
                case -2:showEditor();break;
                case -1:diskPanel();break;
                case 0:save();break;
                case 1:paste();break;
                case 2:confirmReset();break;
                case 3:engine.dispatch(m->m.cpu.nmi=true);break;
                case 4:crt=!crt;prefs.edit().putBoolean("crt",crt).apply();panel.refresh();break;
                case 5:firmware();break;
                case 6:help();break;
                case 7:about();break;
                case 8:privacyPolicy();break;
            }
        }).show();
    }
    private void paste(){
        EditText text=new EditText(this);
        text.setHint("10 PRINT \"HELLO\"\n20 GOTO 10");text.setMinLines(3);text.setMaxLines(8);
        text.setTypeface(android.graphics.Typeface.MONOSPACE);
        text.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        AlertDialog box=new AlertDialog.Builder(this).setTitle("Enter text into C64").setView(text)
            .setPositiveButton("Enter",null).setNegativeButton("Cancel",null).show();
        box.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            String s=text.getText().toString().replace("\r\n","\n").replace('\r','\n');
            if(s.length()>4096){text.setError("Maximum 4096 characters.");return;}
            if(Keys.textLengthCheck(s)>=0){text.setError("Use characters available on the C64 keyboard.");return;}
            for(String line:s.split("\n"))if(line.length()>79){text.setError("A line can contain up to 79 characters.");return;}
            box.dismiss();resumeMachine();engine.dispatch(m->m.type(s+(s.endsWith("\n")?"":"\n")));
        });
    }
    private void firmware(){
        String[] choices={"Open ROMs with BASIC extensions","Open ROMs without extensions","Import your own ROMs from ZIP"};
        new AlertDialog.Builder(this).setTitle("Choose ROMs")
            .setSingleChoiceItems(choices,custom?2:extended?0:1,(d,index)->{
                d.dismiss();
                if(index==2){
                    new AlertDialog.Builder(this).setTitle("Custom ROM set")
                        .setMessage("Choose a ZIP containing three files.\n\nBASIC.ROM   8192 B\nKERNAL.ROM   8192 B\nCHARGEN.ROM   4096 B\n\nNames beginning with BASIC, KERNAL and CHARGEN also work. Use a matching set you have the right to use.")
                        .setPositiveButton("Choose ZIP",(b,i)->pick(ROM)).setNegativeButton("Cancel",null).show();
                } else change(original,index==0,null);
            }).setNegativeButton("Cancel",null).show();
    }
    private void change(Roms rom,boolean plus,byte[] archive) {
        new AlertDialog.Builder(this).setTitle("Start selected ROM set?")
            .setMessage("The computer will reset. Unsaved RAM data will be lost.")
            .setPositiveButton("Apply",(d,i)->{
                if(archive!=null){
                    FileOutputStream out=null;
                    try{out=romFile.startWrite();out.write(archive);romFile.finishWrite(out);}
                    catch(IOException e){romFile.failWrite(out);problem(e);return;}
                }
                custom=rom.custom;extended=plus;
                prefs.edit().putBoolean("custom",custom).putBoolean("extended",plus).apply();
                panel.clearTouches();engine.change(rom,plus);resumeMachine();
            }).setNegativeButton("Cancel",null).show();
    }
    private void help(){
        new AlertDialog.Builder(this).setTitle("Getting started").setMessage(
            "Games opens a collection of seven programs. In Sygnał 64, move the ship below each signal and press FIRE. After three hits, choose DISK 1/2, tap the second disk, and press FIRE. In landscape mode, use ☰ → Drive 8.\n\nChoose Impuls 64 and press FIRE. Catch crystals by moving left and right. FIRE speeds up the ship.\n\nOpen file or ZIP lets you choose a game from your phone. D64 loads the program with a working disk copy. Open a ZIP with multiple D64 images to swap disks without resetting. Save a state before exiting to keep changes. T64 supports loading individual programs.\n\nType 10 PRINT \"HELLO\" and press RETURN, then RUN. LIST displays the program. SHIFT applies to the next key. Tap the screen to zoom in or return.\n\nLoad → CRT cartridges lets you select an image from your phone or the Pryzmat 64 demo. FIRE changes colors. Reset keeps the cartridge inserted. Eject it from the same menu.\n\nSave states below the screen opens three save slots. In landscape, use ☰. Loading also restores the disk, cartridge and ROMs. Tap the screen to resume. The last successful load can be undone.\n\nIn the BASIC editor, change the Fala example or open a BAS file from your phone. Your draft stays in the app. Save a copy as BAS or PRG. To RAM loads without running.\n\nLoad → Snake 64 starts the game. FIRE starts a round and toggles pause. Use joystick port 2. Orbita also uses port 2. Hold a direction and FIRE. Landscape mode gives you a larger game screen.\n\nFind Drive 8 in the ☰ menu. To display the directory, type LOAD\"$\",8 and LIST. SAVE\"MYPROG\",8 saves your program to a local copy; LOAD\"MYPROG\",8 loads it. Changes survive restart. Export D64 before changing disks.\n\nPRG, P00 and individual programs from T64 are also supported. Drive 8 switches LOAD and SAVE modes. Fast copies the program into RAM. IEC transfers bits through the C64 port and loads large games more slowly. 1541 uses your own drive ROM and reads D64 without writing. Acceleration works during LOAD and mutes audio. Tape drive emulation is planned for a future release.\n\nChoose REFLEKS from the example disk. Press SPACE when the screen turns green. The drive saves your record in a SEQ file. In BASIC, use OPEN, PRINT#, INPUT#, GET# and CLOSE. File writing completes on CLOSE.\n\nOpen ROMs do not implement full BASIC V2. BASIC extensions add DIM arrays, DATA, READ, RESTORE, ON GOTO, ON GOSUB and multi-field INPUT, among others. You can use your own ROM set from the menu. PRG saving includes the BASIC program, not the game state.")
            .setPositiveButton("OK",null).show();
    }
    private void about(){
        new AlertDialog.Builder(this).setTitle("Puls 64   /   0.8.2")
            .setMessage("BoldMerge · Independent PAL C64 emulator. Original Java core. Copyright (C) 2026 Marcin Petrów (BoldMerge). GPL-3.0-or-later. No warranty to the extent permitted by law.\n\nCorresponding source: https://github.com/MarcinPetrow/Puls64 (source page: https://marcin.petrow.pl/Puls64/sources/)\nContact: info@boldmerge.io. Select Licenses to read the terms.\n\nOpen ROMs, generic build, ad178dbe. Paul Gardner-Stephen, Roman Standzikowski and contributors. LGPL-3.0-or-later and MIT. Corresponding ROM sources: 5192c683a098204e835b8c5529ecd24c808eba92. Repository: github.com/MEGA65/open-roms. Firmware sources and licensing information: https://marcin.petrow.pl/Puls64/sources/.\n\nSpace Grotesk and DM Mono are licensed under SIL OFL 1.1.\n\nThe application runs locally and requires no network access.")
            .setNeutralButton("Licenses",(d,i)->licenses()).setPositiveButton("OK",null).show();
    }
    private void privacyPolicy(){
        try{
            new AlertDialog.Builder(this).setTitle("Privacy policy")
                .setMessage(new String(asset("privacy-en.txt"),StandardCharsets.UTF_8))
                .setPositiveButton("OK",null).show();
        }catch(IOException e){problem(e);}
    }
    private void licenses(){
        String[] list={"legal/puls64.txt","legal/GPL-3.0.txt","rom/LICENSE","rom/COPYING.LESSER","rom/COPYING","rom/CONTRIBUTORS.md","rom/CREDITS.md","type/OFL-Space.txt","type/OFL-DM.txt"};
        new AlertDialog.Builder(this).setTitle("Licenses").setItems(list,(d,i)->{
            try{new AlertDialog.Builder(this).setTitle(list[i]).setMessage(new String(asset(list[i]),StandardCharsets.UTF_8)).setPositiveButton("OK",null).show();}
            catch(IOException e){problem(e);}
        }).show();
    }
    void showStates(){
        if(isDestroyed()||isFinishing()||states!=null&&states.isShowing())return;
        panel.clearTouches();
        states=new StatePanel(this);states.show();
    }
    void showRestored(Snapshot snapshot){
        custom=snapshot.machine.rom.custom;extended=snapshot.machine.enhanced;
        panel.joystick=snapshot.info.joystick;panel.port=snapshot.info.port;
        prefs.edit().putInt("port",panel.port).putBoolean("serial",engine.drive.serial).apply();
        panel.clearTouches();panel.refresh();
        toast("State restored. Tap the screen to resume.");
    }
    void cartridgeMenu(){
        Cartridge c=engine.cartridge;
        String[] options=c==null?new String[]{"Open CRT file","Pryzmat 64   ·   Magic Desk demo"}
                :new String[]{"Replace cartridge from CRT file","Pryzmat 64   ·   Magic Desk demo","Eject cartridge"};
        new AlertDialog.Builder(this).setTitle(c==null?"CRT cartridges":c.name+"\n"+c.model)
            .setItems(options,(dialog,i)->{
                if(i==0){pick(CARTRIDGE);return;}
                try{confirmCartridge(i==1?new Cartridge(asset("pryzmat64.crt"),"Pryzmat 64"):null,i==1);}
                catch(Exception e){problem(e);}
            }).setNegativeButton("Close",null).show();
    }
    void confirmCartridge(Cartridge next,boolean demo){
        String details=next==null?"BASIC will start when the cartridge is ejected.":next.model+"   ·   "+((next.image.length-64)/1024)+" KB";
        if(demo)details+="\n\nPress FIRE on port 2 to switch ROM banks and change colors.";
        if(next!=null&&next.type==Cartridge.SUPER&&"IMPULS 64".equals(next.name))
            details+="\n\nCatch crystals with your ship. Move left and right. FIRE starts the game and speeds up movement. You have three lives.";
        if(next!=null&&next.type==Cartridge.GMOD2)details+="\n\nGMod2 supports reading ROM banks. Flash and EEPROM writes are not supported.";
        if(next!=null&&next.type==Cartridge.EASY)details+="\n\nEasyFlash runs in read-only mode. Flash programming is not supported.";
        details+="\n\nThe computer will reset. RAM contents will be cleared.";
        if(engine.drive.dos.pendingFiles>0)details+=" Unfinished drive writes will be discarded.";
        new AlertDialog.Builder(this).setTitle(next==null?"Eject cartridge?":next.name)
            .setMessage(details).setNegativeButton("Cancel",null)
            .setPositiveButton(next==null?"Eject":"Run",(d,i)->{
                panel.clearTouches();panel.joystick=next!=null;if(next!=null)panel.port=2;
                engine.dispatch(m->{m.insert(next);engine.jam=false;engine.paused=false;});panel.refresh();
            }).show();
    }
    void pickGame(){pick(OPEN);}
    private void starter(){
        io.execute(()->{
            try{
                GameFiles pack=GameFiles.read("gry.zip",asset("gry.zip"));
                pack.items.add(0,GameFiles.read("sygnal64.zip",asset("sygnal64.zip")).items.get(0));
                showGames(pack,null);
            }
            catch(Exception e){problem(e);}
        });
    }
    private void showGames(GameFiles pack,String filename){
        runOnUiThread(()->{
            if(isDestroyed()||isFinishing()||games!=null&&games.isShowing())return;
            if(filename!=null&&pack.items.size()==1&&pack.problems.isEmpty()){
                offerGame(pack.items.get(0));return;
            }
            games=new GamesPanel(this,pack,filename);games.show();
        });
    }
    void offerGame(GameFiles.Item item){
        if(item.cart!=null){confirmCartridge(item.cart,item.cart.name.equals("PRYZMAT 64"));return;}
        if(item.isDisk()){
            String name=item.program.name;
            boolean joystick=name.equals("START")||name.equals("ORBITA")||name.equals("SNAKE64")||
                name.equals("SYGNAL 64")||name.equals("BAZA 02");
            prompt(item.program,joystick,name.equals("SNAKE64"),item);return;
        }
        String id=item.title.toLowerCase(java.util.Locale.ROOT).replaceFirst("\\.(prg|bas|p00)$","").replace(" ","");
        boolean snake=id.equals("snake64");
        boolean joy=snake||id.equals("orbita")||id.equals("pal64")||id.equals("testpal");
        prompt(item.program,joy,item.format.equals("BAS")||snake);
    }
    private void openMenu(){
        String[] opts={"File from phone   ·   ZIP, CRT, PRG, BAS…","Games and programs   ·   starter collection",
            "Snake 64   ·   BASIC game","BASIC editor   ·   open draft","Fala   ·   arrays and graphics",
            "Orbita   ·   joystick 2 and sound","Kolory   ·   BASIC program",
            "CRT cartridges   ·   file or demo","Save states   ·   resume a game",
            "PAL test   ·   raster and joystick"};
        new AlertDialog.Builder(this).setTitle("Load program").setItems(opts,(d,i)->{
            if(i==0){pick(OPEN);return;}
            if(i==1){starter();return;}
            if(i==3){showEditor();return;}
            if(i==7){cartridgeMenu();return;}
            if(i==8){showStates();return;}
            if(i==9){
                try{prompt(new Media.Program("Test PAL",asset("pal64.prg")),true,false);}
                catch(Exception e){problem(e);}
                return;
            }
            String name=i==2?"snake64.prg":i==4?"fala.prg":i==5?"orbita.prg":"kolory.prg";
            try {prompt(new Media.Program(i==2?"Snake 64":name,asset(name)),i==2||i==5,i!=5);}
            catch(Exception e){problem(e);}
        }).setNegativeButton("Cancel",null).show();
    }
    private void prompt(Media.Program p,boolean demoJoy,boolean demoBasic){
        prompt(p,demoJoy,demoBasic,null);
    }
    private void prompt(Media.Program p,boolean demoJoy,boolean demoBasic,GameFiles.Item item){
        String info="The computer will reset. The program will replace RAM contents.\n"+p.caption()+"\n\nStart with "+p.command()+".";
        if(item!=null){
            info+="\n\nDisk "+item.number()+"/"+item.sides()+"   ·   "+item.disk().title;
            info+="\nA working copy will be opened for the game. Your previous disk will remain in the app.";
            if(p.name.equals("SYGNAL 64"))
                info+="\n\nHit three signals. Position the ship under the target and press FIRE. When the game asks for disk 2, use DISK 1/2 or ☰ → Drive 8.";
            Drive.Pack old=engine.drive.pack;
            if(old!=null&&old.dirty())info+="\nWarning! Changes in the previous set will be lost. Cancel and save a state to keep them.";
        }
        if(engine.drive.serial && (item!=null||engine.drive.state.disk!=null && engine.drive.state.disk.programs.contains(p)))
            info+=engine.drive.iec.unit==null?"\nIEC mode. Loading may take longer.":"\n1541  ·  read-only. Loading may take longer.";
        if(p.name.equals("REFLEKS"))info+="\nWhen the screen turns green, press SPACE. Your record will be saved to REFLEKS.REK on disk.";
        if(engine.cartridge!=null)info+="\nThe cartridge will be ejected.";
        if(engine.drive.dos.pendingFiles>0)info+="\nWarning! Reset will discard unfinished writes. Choose Cancel and use CLOSE to finish them.";
        if(p.name.equals("Snake 64")||p.name.equals("SNAKE64")||p.name.equalsIgnoreCase("Snake 64.prg"))
            info+="\n\nCollect apples. Avoid walls and your own tail. FIRE starts the game and toggles pause.";
        if(p.name.equals("Test PAL")||p.name.equalsIgnoreCase("pal64.prg")||p.name.equalsIgnoreCase("Test PAL.prg"))
            info+="\n\nLook for colored bands and a moving dot below IRQ. Hold FIRE to stop the colors. Reset ends the test.";
        if(demoJoy)info+="\nJoystick controls on port 2.";
        if(demoBasic && !custom && !extended)info+="\nThis example requires BASIC extensions or your own BASIC V2.";
        new AlertDialog.Builder(this).setTitle(p.name).setMessage(info)
            .setPositiveButton("Run",(d,i)->load(p,true,demoJoy,item))
            .setNeutralButton("Load only",(d,i)->load(p,false,false,item)).setNegativeButton("Cancel",null).show();
    }
    private void load(Media.Program p,boolean run,boolean joystick,GameFiles.Item item){
        panel.clearTouches();
        panel.joystick=joystick || run && p.start!=2049;
        if(joystick)panel.port=2;
        engine.dispatch(m->{if(item!=null)item.launch(m,run);else m.openDisk(p,run);});resumeMachine();
    }
    private void pick(int request){
        Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);intent.setType("*/*");
        try {startActivityForResult(intent,request);}
        catch(Exception e){problem(e);}
    }
    private void save(){
        engine.dispatch(m->{
            try{saveDocument(Media.saveBasic(m),"program.prg",false);}
            catch(Exception e){problem(e);}
        });
    }
    void saveDocument(byte[] bytes,String name,boolean text){
        if(io.isShutdown())return;
        io.execute(()->{
            try(FileOutputStream s=openFileOutput(PENDING,MODE_PRIVATE)){s.write(bytes);}
            catch(IOException e){problem(e);return;}
            runOnUiThread(()->{
                if(isDestroyed()||isFinishing())return;
                Intent intent=new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType(text?"text/plain":"application/octet-stream");intent.putExtra(Intent.EXTRA_TITLE,name);
                try{startActivityForResult(intent,SAVE);}catch(Exception e){problem(e);}
            });
        });
    }
    private String fileName(Uri uri){
        try(Cursor c=getContentResolver().query(uri,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){
            if(c!=null&&c.moveToFirst()&&!c.isNull(0))return c.getString(0);
        }
        String name=uri.getLastPathSegment();
        if(name!=null&&name.contains("."))return name.substring(name.lastIndexOf('/')+1);
        return "program";
    }
    @Override public void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(result!=RESULT_OK||data==null||data.getData()==null){if(request==SAVE)deleteFile(PENDING);if(request==EXPORT)exportSnapshot=null;return;}
        Uri uri=data.getData();
        io.execute(()->{
            try{
                if(request==EXPORT){
                    Drive.State snapshot=exportSnapshot==null?engine.drive.state:exportSnapshot;
                    if(snapshot.disk==null)throw new IOException("No disk in the drive.");
                    try(OutputStream out=getContentResolver().openOutputStream(uri,"wt")){
                        if(out==null)throw new IOException("Cannot save the image.");
                        out.write(snapshot.disk.image());
                    }
                    engine.dispatch(m->{
                        try{
                            m.drive.exported(snapshot);
                            runOnUiThread(()->{exportSnapshot=null;panel.refresh();toast("D64 file exported.");});
                        }catch(IOException e){problem(e);}
                    });
                    return;
                }
                if(request==SAVE){
                    try(InputStream src=openFileInput(PENDING);OutputStream out=getContentResolver().openOutputStream(uri,"wt")){
                        if(out==null)throw new IOException("Cannot save the file.");
                        out.write(Media.limited(src,4*BasicText.MAX));
                    }
                    deleteFile(PENDING);runOnUiThread(()->toast("Program saved."));return;
                }
                final byte[] b;
                try(InputStream s=getContentResolver().openInputStream(uri)){b=Media.limited(s,request==OPEN?GameFiles.MAX_FILE:4*1024*1024);}
                if(request==ROM1541){
                    Unit1541.validate(b);
                    runOnUiThread(()->{if(!isDestroyed()&&!isFinishing())replaceDriveRom(b);});return;
                }
                if(request==ROM){
                    Roms rom=Media.romZip(new ByteArrayInputStream(b));
                    runOnUiThread(()->{if(!isDestroyed())change(rom,false,b);});return;
                }
                final String label=fileName(uri);
                String lower=label.toLowerCase(java.util.Locale.ROOT);
                if(request==EDIT){
                    boolean prg=lower.endsWith(".prg")||b.length>=2&&b[0]==1&&b[1]==8;
                    String listing=prg?BasicText.listing(b):BasicText.source(b);
                    if(listing.indexOf(0)>=0)throw new IOException("Choose a BAS text file or a BASIC program in PRG format.");
                    runOnUiThread(()->{
                        if(isDestroyed()||isFinishing())return;
                        showEditor();editor.offer(label,listing);
                    });
                    return;
                }
                if(request==CARTRIDGE){
                    Cartridge cart=new Cartridge(b,label);
                    runOnUiThread(()->{if(!isDestroyed()&&!isFinishing())confirmCartridge(cart,false);});
                    return;
                }
                if(request==MOUNT){
                    Disk incoming=Disk.open(b);
                    runOnUiThread(()->{if(!isDestroyed()&&!isFinishing())exchange(incoming);});
                    return;
                }
                String mediaName=!label.contains(".")&&!GameFiles.zip(label,b)&&b.length>=174848&&b.length<=206114?
                    label+".d64":label;
                showGames(GameFiles.read(mediaName,b),mediaName);
            }catch(Exception e){problem(e);}
        });
    }
}
