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
            if(!isFinishing() && !isDestroyed())new AlertDialog.Builder(this).setTitle("Nie udało się wykonać operacji")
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
            catch(Exception e){toast("Nie można wczytać ROM-ów. Uruchomiono Open ROMs.");}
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
        catch(Exception e){toast("Nie udało się otworzyć ROM-u stacji. Dostępny jest tryb IEC.");}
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
                    if(!isDestroyed()&&target.isShowing())target.offer("Pamiec.bas",listing);
                });
            }catch(Exception e){problem(e);}
        });
    }
    void sendEditor(EditorPanel source,Media.Program program,boolean run){
        String details="Komputer zresetuje się. Program w edytorze zastąpi zawartość RAM. Szkic pozostanie w edytorze.";
        if(engine.cartridge!=null)details+="\nKartridż zostanie wysunięty.";
        if(engine.drive.dos.pendingFiles>0)details+="\n\nReset porzuci otwarty zapis do stacji.";
        if(!custom&&!extended)details+="\n\nWbudowany BASIC działa bez rozszerzenia. Niektóre instrukcje mogą nie działać.";
        String label=run?"Uruchom":"Wczytaj";
        new AlertDialog.Builder(this).setTitle(run?"Uruchomić program?":"Wczytać program do RAM?")
            .setMessage(details).setNegativeButton("Anuluj",null)
            .setPositiveButton(label,(d,i)->{
                source.dismiss();
                load(program,run,run&&program.name.equalsIgnoreCase("snake64.bas"),null);
            }).show();
    }
    private void resumeMachine(){engine.paused=false;engine.jam=false;panel.refresh();}
    private void confirmReset(){
        new AlertDialog.Builder(this).setTitle("Zrestartować komputer?")
            .setMessage("Reset wyczyści RAM i porzuci niezakończone zapisy do plików.")
            .setPositiveButton("Reset",(d,i)->{panel.clearTouches();engine.dispatch(Machine::power);resumeMachine();})
            .setNegativeButton("Anuluj",null).show();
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
            if(flag!=1&&flag!=2)throw new IOException("Nieprawidłowy zapis dyskietki.");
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
        if(engine.drive.busy()){toast("Trwa transmisja. Zaczekaj na jej zakończenie.");return;}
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
        AlertDialog.Builder b=new AlertDialog.Builder(this).setTitle("Stacja Commodore 1541")
            .setMessage("Ten tryb uruchamia procesor stacji i dwa układy VIA. Wymaga własnego ROM-u stacji 1541 (16 KiB). Obraz D64 będzie chroniony przed zapisem. Do zapisu plików użyj trybu IEC lub Szybki.\n\nZmiana trybu resetuje stację. Przed zmianą zakończ transmisję.")
            .setNegativeButton("Anuluj",null);
        if(driveRom!=null){
            b.setPositiveButton("Włącz 1541",(d,i)->useDriveMode(driveRom,true));
            b.setNeutralButton("Inny ROM",(d,i)->pick(ROM1541));
        }else b.setPositiveButton("Wybierz ROM",(d,i)->pick(ROM1541));
        b.show();
    }
    private void replaceDriveRom(byte[] data){
        new AlertDialog.Builder(this).setTitle("Włączyć 1541 z wybranym ROM-em?")
            .setMessage("Plik zostanie zapisany lokalnie jako ROM stacji. Użyj kompatybilnego obrazu, do którego masz prawa. Dyskietki w tym trybie są tylko do odczytu.")
            .setNegativeButton("Anuluj",null).setPositiveButton("Włącz",(d,i)->useDriveMode(data,true)).show();
    }
    private void useDriveMode(byte[] data,boolean serial){
        engine.dispatch(m->{
            if(m.drive.busy()||m.waitingForLoad()||m.loading()){
                runOnUiThread(()->toast("Trwa transmisja. Zaczekaj na jej zakończenie."));return;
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
                runOnUiThread(()->toast("Nie można teraz zmienić dyskietki. Sprawdź stan stacji."));return;
            }
            if(index<0)m.drive.leave();else m.drive.select(index);
            runOnUiThread(()->{
                if(isDestroyed())return;panel.refresh();
                toast(index<0?"Przywrócono poprzednią dyskietkę.":"Dysk "+(index+1)+" z "+pack.sides.length);
            });
        });
    }
    void leavePack(Drive.Pack pack){
        if(!pack.dirty()){pickSide(pack,-1);return;}
        new AlertDialog.Builder(this).setTitle("Zamknąć zestaw dyskietek?")
            .setMessage("Stracisz zmiany w kopiach gry. Możesz wcześniej zapisać stan komputera lub wyeksportować zmienione dyskietki.")
            .setPositiveButton("Odrzuć zmiany",(d,i)->pickSide(pack,-1)).setNegativeButton("Anuluj",null).show();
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
            .setPositiveButton("Wróć do stacji",(d,i)->diskPanel())
            .setNegativeButton("Zamknij",null).show();
    }
    void pickDisk(){pick(MOUNT);}
    void demoDisk(){
        try{exchange(Disk.open(asset("puls64.d64")));}catch(Exception e){problem(e);}
    }
    void blankDisk(){
        EditText text=new EditText(this);
        text.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
        text.setText("MOJE PROGRAMY");text.selectAll();text.setSingleLine(true);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Nazwa dyskietki")
            .setView(text).setNegativeButton("Anuluj",null).setPositiveButton("Utwórz",null).show();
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
                runOnUiThread(()->toast("Stacja jest zajęta. Zaczekaj na koniec transmisji lub zamknij plik poleceniem CLOSE."));
                return;
            }
            try{
                m.drive.mount(next);
                runOnUiThread(()->{
                    if(isDestroyed()||isFinishing())return;
                    panel.refresh();if(next!=null)diskPanel();else toast("Wysunięto dyskietkę.");
                });
            }catch(IOException e){problem(e);}
        });
        if(!previous.changed){apply.run();return;}
        new AlertDialog.Builder(this).setTitle("Zachować zmiany?")
            .setMessage("Na dyskietce "+previous.disk.title+" są zmiany zapisane tylko w aplikacji. Po wymianie dyskietki ta kopia zniknie. Eksport pozostawi obecną dyskietkę w stacji.")
            .setPositiveButton("Eksportuj",(d,i)->exportDisk(previous))
            .setNegativeButton("Anuluj",null)
            .setNeutralButton("Odrzuć zmiany",(d,i)->apply.run()).show();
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
        if(engine.cartridge!=null){toast("Najpierw wysuń kartridż w menu Kartridże CRT.");return;}
        new AlertDialog.Builder(this).setTitle("Wczytać katalog do RAM?")
            .setMessage("Przy napisie READY. emulator wpisze LOAD\"$\",8 i LIST. Katalog zastąpi program BASIC w pamięci. Pliki na dyskietce pozostaną bez zmian.")
            .setPositiveButton("Wczytaj",(d,i)->{
                panel.clearTouches();panel.joystick=false;resumeMachine();
                engine.dispatch(Machine::directory);
            }).setNegativeButton("Anuluj",null).show();
    }
    private void menu(){
        String mode=custom?"własne ROM-y":extended?"Open ROMs + BASIC":"Open ROMs";
        String[] options={"Stany komputera   ·   zapisz lub wczytaj","Kartridże CRT   ·   "+(engine.cartridge==null?"otwórz":"podłączony"),"Edytor BASIC   ·   szkic i pliki BAS","Stacja 8   ·   dyskietki i tryb 1541","Zapisz program BASIC jako PRG","Wpisz lub wklej tekst","Reset komputera",
            "RESTORE   ·   przerwanie NMI","Linie ekranu CRT   ·   "+(crt?"włączone":"wyłączone"),
            "Oprogramowanie   ·   "+mode,"Sterowanie i zgodność","O aplikacji i licencje","Polityka prywatności"};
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
        text.setHint("10 PRINT \"HEJ\"\n20 GOTO 10");text.setMinLines(3);text.setMaxLines(8);
        text.setTypeface(android.graphics.Typeface.MONOSPACE);
        text.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        AlertDialog box=new AlertDialog.Builder(this).setTitle("Wpisz tekst do C64").setView(text)
            .setPositiveButton("Wpisz",null).setNegativeButton("Anuluj",null).show();
        box.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            String s=text.getText().toString().replace("\r\n","\n").replace('\r','\n');
            if(s.length()>4096){text.setError("Maksymalnie 4096 znaków.");return;}
            if(Keys.textLengthCheck(s)>=0){text.setError("Użyj znaków z klawiatury C64, bez polskich liter.");return;}
            for(String line:s.split("\n"))if(line.length()>79){text.setError("Wiersz może mieć do 79 znaków.");return;}
            box.dismiss();resumeMachine();engine.dispatch(m->m.type(s+(s.endsWith("\n")?"":"\n")));
        });
    }
    private void firmware(){
        String[] choices={"Open ROMs z rozszerzeniem BASIC","Open ROMs bez rozszerzenia","Importuj własne ROM-y z ZIP"};
        new AlertDialog.Builder(this).setTitle("Wybierz ROM-y")
            .setSingleChoiceItems(choices,custom?2:extended?0:1,(d,index)->{
                d.dismiss();
                if(index==2){
                    new AlertDialog.Builder(this).setTitle("Własny zestaw ROM")
                        .setMessage("Wybierz ZIP z trzema plikami.\n\nBASIC.ROM   8192 B\nKERNAL.ROM   8192 B\nCHARGEN.ROM   4096 B\n\nMożesz użyć też nazw zaczynających się od BASIC, KERNAL i CHARGEN. Użyj spójnego zestawu, do którego masz prawa.")
                        .setPositiveButton("Wybierz ZIP",(b,i)->pick(ROM)).setNegativeButton("Anuluj",null).show();
                } else change(original,index==0,null);
            }).setNegativeButton("Anuluj",null).show();
    }
    private void change(Roms rom,boolean plus,byte[] archive) {
        new AlertDialog.Builder(this).setTitle("Uruchomić wybrany zestaw?")
            .setMessage("Komputer zostanie zresetowany. Niezapisane dane w RAM znikną.")
            .setPositiveButton("Zastosuj",(d,i)->{
                if(archive!=null){
                    FileOutputStream out=null;
                    try{out=romFile.startWrite();out.write(archive);romFile.finishWrite(out);}
                    catch(IOException e){romFile.failWrite(out);problem(e);return;}
                }
                custom=rom.custom;extended=plus;
                prefs.edit().putBoolean("custom",custom).putBoolean("extended",plus).apply();
                panel.clearTouches();engine.change(rom,plus);resumeMachine();
            }).setNegativeButton("Anuluj",null).show();
    }
    private void help(){
        new AlertDialog.Builder(this).setTitle("Pierwsze kroki").setMessage(
            "Gry otwierają zestaw siedmiu programów. W grze Sygnał 64 ustaw statek pod sygnałem i naciśnij FIRE. Po trzech trafieniach wybierz DYSK 1/2, dotknij drugiej dyskietki i naciśnij FIRE. W poziomie użyj menu ☰ → Stacja 8.\n\n Wybierz Impuls 64 i wciśnij FIRE. Łap kryształy, poruszając się w lewo i w prawo. FIRE przyspiesza statek.\n\nOtwórz plik lub ZIP pozwala wybrać grę z telefonu. Z D64 wczytasz program razem z roboczą kopią dyskietki. Otwórz ZIP z kilkoma D64, aby zmieniać dysk bez resetu. Zapisz stan przed wyjściem, żeby zachować zmiany. Z T64 można uruchomić pojedynczy program.\n\nWpisz 10 PRINT \"CZESC\" i naciśnij RETURN, potem RUN. LIST wyświetla program. SHIFT działa na następny klawisz. Dotknij ekranu, by go powiększyć lub wrócić.\n\nWczytaj → Kartridże CRT pozwala wybrać obraz z telefonu lub demo Pryzmat 64. FIRE zmienia kolory. Reset zachowuje kartridż. W tym samym menu możesz go wysunąć.\n\nStany pod ekranem otwierają trzy miejsca na zapis. W poziomie użyj menu ☰. Wczytanie przywraca również dyskietkę, kartridż i ROM-y. Po wczytaniu dotknij obrazu, aby wznowić. Ostatnie wczytanie można cofnąć.\n\nW Edytorze możesz zmienić przykład Fala albo otworzyć plik BAS z telefonu. Szkic zostaje w aplikacji. Zapisz kopię jako BAS lub PRG. Przycisk Do RAM wczytuje program bez uruchamiania.\n\nWczytaj → Snake 64 uruchamia grę. FIRE rozpoczyna rundę, włącza i wyłącza pauzę. Użyj joysticka w porcie 2. Orbita również używa portu 2. Przytrzymaj kierunek i FIRE. W poziomie ekran gry jest większy.\n\nW menu ☰ znajdziesz Stację 8. Aby wyświetlić katalog, wpisz LOAD\"$\",8 i LIST. Polecenie SAVE\"MOJE\",8 zapisze program w lokalnej kopii, a LOAD\"MOJE\",8 go wczyta. Zmiany pozostaną po restarcie. Eksportuj D64 przed wymianą dyskietki.\n\nObsługiwane są również PRG, P00 i pojedyncze programy z T64. W Stacji 8 przełączysz tryb LOAD i SAVE. Szybki kopiuje program do RAM. Tryb IEC przesyła bity przez port C64 i ładuje duże gry wolniej. Tryb 1541 używa własnego ROM-u stacji i czyta D64 bez zapisu. Opcja przyspieszania działa podczas LOAD i wycisza dźwięk. Magnetofon jest planowany w kolejnym wydaniu.\n\nWybierz REFLEKS z dyskietki z przykładami. Na zielonym ekranie naciśnij spację. Stacja zapisze Twój rekord w pliku SEQ. Z własnego BASIC-a użyj OPEN, PRINT#, INPUT#, GET# i CLOSE. Zapis pliku kończy się przy CLOSE.\n\nOpen ROMs nie implementują pełnego BASIC V2. Rozszerzenie dodaje m.in. tablice DIM, DATA, READ, RESTORE, ON GOTO, ON GOSUB i wielopolowe INPUT. W menu można użyć własnego zestawu ROM. Zapis PRG obejmuje program BASIC, bez stanu gry.")
            .setPositiveButton("OK",null).show();
    }
    private void about(){
        new AlertDialog.Builder(this).setTitle("Puls 64   /   0.8.1")
            .setMessage("BoldMerge · Niezależny emulator C64 PAL. Autorski rdzeń Java. Copyright (C) 2026 Marcin Petrów (BoldMerge). GPL-3.0-or-later. Bez gwarancji w zakresie dopuszczonym prawem.\n\nŹródła tej wersji: https://github.com/MarcinPetrow/Puls64 (docelowa strona: https://boldmerge.io/puls64/sources/)\nKontakt: info@boldmerge.io. Wybierz Licencje, aby przeczytać warunki.\n\nOpen ROMs, kompilacja generic, ad178dbe. Paul Gardner-Stephen, Roman Standzikowski i współtwórcy. LGPL-3.0-or-later oraz MIT. Odpowiadające źródła ROM: 5192c683a098204e835b8c5529ecd24c808eba92. Repozytorium: github.com/MEGA65/open-roms. Źródła firmware i informacje licencyjne: https://boldmerge.io/puls64/sources/.\n\nSpace Grotesk i DM Mono na licencji SIL OFL 1.1.\n\nAplikacja działa lokalnie i nie wymaga dostępu do sieci.")
            .setNeutralButton("Licencje",(d,i)->licenses()).setPositiveButton("OK",null).show();
    }
    private void privacyPolicy(){
        try{
            new AlertDialog.Builder(this).setTitle("Polityka prywatności")
                .setMessage(new String(asset("privacy-pl.txt"),StandardCharsets.UTF_8))
                .setPositiveButton("OK",null).show();
        }catch(IOException e){problem(e);}
    }
    private void licenses(){
        String[] list={"legal/puls64.txt","legal/GPL-3.0.txt","rom/LICENSE","rom/COPYING.LESSER","rom/COPYING","rom/CONTRIBUTORS.md","rom/CREDITS.md","type/OFL-Space.txt","type/OFL-DM.txt"};
        new AlertDialog.Builder(this).setTitle("Licencje").setItems(list,(d,i)->{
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
        toast("Przywrócono stan. Dotknij obrazu, żeby wznowić.");
    }
    void cartridgeMenu(){
        Cartridge c=engine.cartridge;
        String[] options=c==null?new String[]{"Otwórz plik CRT","Pryzmat 64   ·   demo Magic Desk"}
                :new String[]{"Zmień kartridż z pliku CRT","Pryzmat 64   ·   demo Magic Desk","Wysuń kartridż"};
        new AlertDialog.Builder(this).setTitle(c==null?"Kartridże CRT":c.name+"\n"+c.model)
            .setItems(options,(dialog,i)->{
                if(i==0){pick(CARTRIDGE);return;}
                try{confirmCartridge(i==1?new Cartridge(asset("pryzmat64.crt"),"Pryzmat 64"):null,i==1);}
                catch(Exception e){problem(e);}
            }).setNegativeButton("Zamknij",null).show();
    }
    void confirmCartridge(Cartridge next,boolean demo){
        String details=next==null?"Po wyjęciu kartridża uruchomi się BASIC.":next.model+"   ·   "+((next.image.length-64)/1024)+" KB";
        if(demo)details+="\n\nNaciśnij FIRE w porcie 2, żeby przełączyć bank ROM i zmienić kolory.";
        if(next!=null&&next.type==Cartridge.SUPER&&"IMPULS 64".equals(next.name))
            details+="\n\nZłap kryształy statkiem. Poruszaj się w lewo i w prawo. FIRE rozpoczyna grę i przyspiesza ruch. Masz trzy życia.";
        if(next!=null&&next.type==Cartridge.GMOD2)details+="\n\nGMod2 obsługuje odczyt banków ROM. Zapis Flash i EEPROM jest niedostępny.";
        if(next!=null&&next.type==Cartridge.EASY)details+="\n\nEasyFlash działa w trybie odczytu. Programowanie pamięci Flash jest niedostępne.";
        details+="\n\nKomputer zresetuje się. Zawartość RAM zostanie wyczyszczona.";
        if(engine.drive.dos.pendingFiles>0)details+=" Otwarte zapisy do stacji zostaną porzucone.";
        new AlertDialog.Builder(this).setTitle(next==null?"Wysunąć kartridż?":next.name)
            .setMessage(details).setNegativeButton("Anuluj",null)
            .setPositiveButton(next==null?"Wysuń":"Uruchom",(d,i)->{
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
        String[] opts={"Plik z telefonu   ·   ZIP, CRT, PRG, BAS…","Gry i programy   ·   zestaw startowy",
            "Snake 64   ·   gra w BASIC-u","Edytor BASIC   ·   otwórz szkic","Fala   ·   tablice i grafika",
            "Orbita   ·   joystick 2 i dźwięk","Kolory   ·   program w BASIC-u",
            "Kartridże CRT   ·   plik lub demo","Stany komputera   ·   wznów grę",
            "Test PAL   ·   raster i joystick"};
        new AlertDialog.Builder(this).setTitle("Wczytaj program").setItems(opts,(d,i)->{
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
        }).setNegativeButton("Anuluj",null).show();
    }
    private void prompt(Media.Program p,boolean demoJoy,boolean demoBasic){
        prompt(p,demoJoy,demoBasic,null);
    }
    private void prompt(Media.Program p,boolean demoJoy,boolean demoBasic,GameFiles.Item item){
        String info="Komputer zresetuje się. Program zastąpi zawartość RAM.\n"+p.caption()+"\n\nStart poleceniem "+p.command()+".";
        if(item!=null){
            info+="\n\nDysk "+item.number()+"/"+item.sides()+"   ·   "+item.disk().title;
            info+="\nOtworzę kopię na czas gry. Twoja poprzednia dyskietka pozostanie w aplikacji.";
            if(p.name.equals("SYGNAL 64"))
                info+="\n\nTraf trzy sygnały. Ustaw statek pod celem i naciśnij FIRE. Gdy gra poprosi o dysk 2, użyj przycisku DYSK 1/2 lub ☰ → Stacja 8.";
            Drive.Pack old=engine.drive.pack;
            if(old!=null&&old.dirty())info+="\nUwaga! Utracisz zmiany w poprzednim zestawie. Aby je zachować, anuluj i zapisz stan.";
        }
        if(engine.drive.serial && (item!=null||engine.drive.state.disk!=null && engine.drive.state.disk.programs.contains(p)))
            info+=engine.drive.iec.unit==null?"\nTryb IEC. Wczytywanie może potrwać dłużej.":"\n1541  ·  tylko odczyt. Wczytywanie może potrwać dłużej.";
        if(p.name.equals("REFLEKS"))info+="\nPo zmianie ekranu na zielony naciśnij spację. Rekord zapisze się na dyskietce w REFLEKS.REK.";
        if(engine.cartridge!=null)info+="\nKartridż zostanie wysunięty.";
        if(engine.drive.dos.pendingFiles>0)info+="\nUwaga! Reset porzuci otwarty zapis. Wybierz Anuluj i użyj CLOSE, aby go zakończyć.";
        if(p.name.equals("Snake 64")||p.name.equals("SNAKE64")||p.name.equalsIgnoreCase("Snake 64.prg"))
            info+="\n\nZbieraj jabłka. Omijaj ściany i własny ogon. FIRE zaczyna grę i przełącza pauzę.";
        if(p.name.equals("Test PAL")||p.name.equalsIgnoreCase("pal64.prg")||p.name.equalsIgnoreCase("Test PAL.prg"))
            info+="\n\nSprawdź wielobarwne pasy i ruchomy punkt pod napisem IRQ. Przytrzymaj FIRE, aby zatrzymać kolory. Reset kończy test.";
        if(demoJoy)info+="\nSterowanie joystickiem w porcie 2.";
        if(demoBasic && !custom && !extended)info+="\nTen przykład wymaga rozszerzenia BASIC lub własnego BASIC V2.";
        new AlertDialog.Builder(this).setTitle(p.name).setMessage(info)
            .setPositiveButton("Uruchom",(d,i)->load(p,true,demoJoy,item))
            .setNeutralButton("Tylko wczytaj",(d,i)->load(p,false,false,item)).setNegativeButton("Anuluj",null).show();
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
                    if(snapshot.disk==null)throw new IOException("W stacji nie ma dyskietki.");
                    try(OutputStream out=getContentResolver().openOutputStream(uri,"wt")){
                        if(out==null)throw new IOException("Nie można zapisać obrazu.");
                        out.write(snapshot.disk.image());
                    }
                    engine.dispatch(m->{
                        try{
                            m.drive.exported(snapshot);
                            runOnUiThread(()->{exportSnapshot=null;panel.refresh();toast("Wyeksportowano plik D64.");});
                        }catch(IOException e){problem(e);}
                    });
                    return;
                }
                if(request==SAVE){
                    try(InputStream src=openFileInput(PENDING);OutputStream out=getContentResolver().openOutputStream(uri,"wt")){
                        if(out==null)throw new IOException("Nie można zapisać pliku.");
                        out.write(Media.limited(src,4*BasicText.MAX));
                    }
                    deleteFile(PENDING);runOnUiThread(()->toast("Zapisano program."));return;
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
                    if(listing.indexOf(0)>=0)throw new IOException("Wybierz tekst BAS lub program BASIC w PRG.");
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
