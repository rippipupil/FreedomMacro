package app.freedommacro.ui;

import static org.junit.Assert.*;

import android.app.AlertDialog;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.Switch;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAlertDialog;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import app.freedommacro.core.Pickup;
import app.freedommacro.core.Route;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = {29, 33})
public class ScreensTest {
    @Test public void mainScreenOpensAndCollectsDeviceData() throws Exception {
        Robolectric.buildActivity(MainActivity.class).setup();
        Lab.WORK.submit(() -> { }).get();
        assertTrue(Lab.report().contains("Android: "));
    }

    /** Pulsa todas las filas de ajustes: cada una debe abrir su diálogo o cambiar su interruptor sin fallar. */
    @Test public void everySettingResponds() {
        MainActivity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        int dialogs = 0, switches = 0;
        for (View v : all(a.getWindow().getDecorView())) {
            if (v instanceof Switch) { v.performClick(); switches++; }
            else if (v instanceof LinearLayout && v.hasOnClickListeners()) {
                v.performClick();
                AlertDialog d = ShadowAlertDialog.getLatestAlertDialog();
                assertTrue(d.isShowing());
                d.dismiss();
                dialogs++;
            }
        }
        assertEquals(Pickup.values().length + 1, switches);   // y «siempre andando»
        assertTrue("solo " + dialogs, dialogs > 25);
        for (Pickup p : Pickup.values()) assertTrue(Lab.config(a).on("recoger." + p));
    }

    @Test public void routesCanBeCopiedAndPasted() throws Exception {
        app.freedommacro.core.Config a = new app.freedommacro.core.Config(File.createTempFile("rutas", ".a")), b = new app.freedommacro.core.Config(File.createTempFile("rutas", ".b"));
        a.route("reclamar", Route.parse("28.0;0;0:+W,900:-W"));
        a.route(Pickup.WEALTH_CLOCK.route(), Route.parse("28.0;0;0:+D,1200:-D"));
        assertEquals(2, Routes.load(b, "texto suelto\n" + Routes.export(a) + "vista=robada\ncampo.PINE_TREE=basura\n"));
        assertEquals(Routes.export(a), Routes.export(b));
        assertEquals("", b.get("vista", ""));
    }

    private static List<View> all(View v) {
        List<View> out = new ArrayList<>(List.of(v));
        if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) out.addAll(all(((ViewGroup) v).getChildAt(i)));
        return out;
    }

    @Test public void overlayOpensAndCloses() { Robolectric.buildService(OverlayService.class).create().destroy(); }
}
