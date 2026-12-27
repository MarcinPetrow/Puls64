// SPDX-FileCopyrightText: 2026 Marcin Petrów (BoldMerge)
// SPDX-License-Identifier: GPL-3.0-or-later

package pl.puls64;

import android.app.AlertDialog;
import android.content.pm.PackageManager;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadow.api.Shadow;
import org.robolectric.shadows.ShadowAlertDialog;
import org.robolectric.shadows.ShadowLooper;
import java.nio.charset.StandardCharsets;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk={28,35})
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class PrivacyTest {
    @Test @Config(qualifiers="pl-rPL")
    public void defaultMenuIsEnglishOnPolishDevice() {
        ActivityController<MainActivity> controller = Robolectric.buildActivity(MainActivity.class).setup();
        MainActivity main = controller.get();
        try {
            main.engine.sound=false;
            main.action("MENU");
            AlertDialog menu=ShadowAlertDialog.getLatestAlertDialog();
            CharSequence[] items=Shadow.<ShadowAlertDialog>extract(menu).getItems();
            assertEquals("Save states   ·   save or load",items[0].toString());
            assertEquals("BASIC editor   ·   draft and BAS files",items[2].toString());
            assertEquals("Drive 8   ·   disks and 1541 mode",items[3].toString());
            assertEquals("About and licenses",items[items.length-2].toString());
            assertEquals("Privacy policy",items[items.length-1].toString());
            menu.dismiss();
        }finally{controller.pause().stop().destroy();}
    }
    @Test public void menuShowsBundledPrivacyPolicyWithoutNetworkPermission() throws Exception {
        ActivityController<MainActivity> controller = Robolectric.buildActivity(MainActivity.class).setup();
        MainActivity main = controller.get();
        try {
            main.engine.sound=false;
            main.action("MENU");
            AlertDialog menu=ShadowAlertDialog.getLatestAlertDialog();
            assertTrue(menu.isShowing());
            ShadowAlertDialog menuShadow=Shadow.extract(menu);
            CharSequence[] items=menuShadow.getItems();
            int last=items.length-1;
            assertEquals("Privacy policy",items[last].toString());
            assertTrue(menu.getListView().performItemClick(null,last,last));
            ShadowLooper.idleMainLooper();
            AlertDialog policy=ShadowAlertDialog.getLatestAlertDialog();
            assertTrue(policy.isShowing());
            ShadowAlertDialog policyShadow=Shadow.extract(policy);
            assertEquals("Privacy policy",policyShadow.getTitle().toString());
            assertEquals(new String(main.asset("privacy-en.txt"),StandardCharsets.UTF_8),policyShadow.getMessage().toString());
            assertTrue(policyShadow.getMessage().toString().contains("info@boldmerge.io"));
            assertTrue(policyShadow.getMessage().toString().contains("OVHcloud"));
            assertTrue(policyShadow.getMessage().toString().contains("https://marcin.petrow.pl/Puls64/privacy/"));
            assertTrue(policyShadow.getMessage().toString().contains("GitHub Pages"));
            assertEquals(PackageManager.PERMISSION_DENIED,main.checkSelfPermission("android.permission.INTERNET"));
            policy.dismiss();
        }finally{controller.pause().stop().destroy();}
    }
    @Test public void menuShowsOpenSourceNoticeAndFullLicense() throws Exception {
        ActivityController<MainActivity> controller = Robolectric.buildActivity(MainActivity.class).setup();
        MainActivity main = controller.get();
        try {
            main.engine.sound=false;
            main.action("MENU");
            AlertDialog menu=ShadowAlertDialog.getLatestAlertDialog();
            ShadowAlertDialog menuShadow=Shadow.extract(menu);
            CharSequence[] items=menuShadow.getItems();
            int about=items.length-2;
            assertEquals("About and licenses",items[about].toString());
            assertTrue(menu.getListView().performItemClick(null,about,about));
            ShadowLooper.idleMainLooper();
            AlertDialog box=ShadowAlertDialog.getLatestAlertDialog();
            String message=Shadow.<ShadowAlertDialog>extract(box).getMessage().toString();
            assertTrue(message.contains("GPL-3.0-or-later"));
            assertTrue(message.contains("info@boldmerge.io"));
            assertTrue(message.contains("https://github.com/MarcinPetrow/Puls64"));
            assertTrue(message.contains("https://marcin.petrow.pl/Puls64/sources/"));
            assertTrue(box.getButton(AlertDialog.BUTTON_NEUTRAL).performClick());
            ShadowLooper.idleMainLooper();
            AlertDialog licenses=ShadowAlertDialog.getLatestAlertDialog();
            CharSequence[] entries=Shadow.<ShadowAlertDialog>extract(licenses).getItems();
            assertEquals("legal/puls64.txt",entries[0].toString());
            assertEquals("legal/GPL-3.0.txt",entries[1].toString());
            assertTrue(licenses.getListView().performItemClick(null,1,1));
            ShadowLooper.idleMainLooper();
            AlertDialog gpl=ShadowAlertDialog.getLatestAlertDialog();
            assertEquals(new String(main.asset("legal/GPL-3.0.txt"),StandardCharsets.UTF_8),Shadow.<ShadowAlertDialog>extract(gpl).getMessage().toString());
            gpl.dismiss();
        }finally{controller.pause().stop().destroy();}
    }
}
