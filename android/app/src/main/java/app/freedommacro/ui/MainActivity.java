package app.freedommacro.ui;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import app.freedommacro.helper.HelperClient;

/** Versión 0.1: averigua qué forma de enviar teclado y ratón funciona en este dispositivo. */
public final class MainActivity extends Activity {
    private TextView status, report;
    private Button test, roblox;
    private volatile boolean testing;
    private volatile String keySeen, mouseSeen;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Style.BG);
        getWindow().setNavigationBarColor(Style.BG);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        int pad = Style.dp(this, 20);
        page.setPadding(pad, pad, pad, pad);

        page.addView(Style.text(this, "FreedomMacro", 24, Style.TEXT, true));
        page.addView(Style.text(this, "Versión 0.1 · Prueba de teclado y ratón", 14, Style.DIM, false));

        LinearLayout one = card(page, "1. Probar el teclado", "Pide permiso de root y prueba tres formas de enviar teclas. Si sale un aviso, acéptalo.");
        test = Style.button(this, "Probar teclado", true, v -> runTest());
        one.addView(test, Style.below(this, 12));
        status = Style.text(this, "", 14, Style.HONEY, false);
        one.addView(status, Style.below(this, 8));

        LinearLayout two = card(page, "2. Probar dentro de Roblox", "Entra en Bee Swarm, ponte en un sitio despejado y usa el panel flotante. El personaje debería avanzar solo.");
        roblox = Style.button(this, "Abrir Roblox con el panel", true, v -> openRoblox());
        roblox.setEnabled(false);
        two.addView(roblox, Style.below(this, 12));

        LinearLayout three = card(page, "3. Enviar el resultado", "Copia el informe y pégalo en el chat. Las capturas quedan en Download/FreedomMacro; en ellas se ve tu nombre de usuario.");
        three.addView(Style.button(this, "Copiar informe", false, v -> copy()), Style.below(this, 12));
        report = Style.text(this, "", 12, Style.DIM, false);
        report.setTextIsSelectable(true);
        three.addView(report, Style.below(this, 12));

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Style.BG);
        scroll.setFitsSystemWindows(true);
        scroll.addView(page);
        setContentView(scroll);
        Lab.WORK.execute(() -> { DeviceInfo.collect(this); refresh(); });
    }

    @Override protected void onResume() {
        super.onResume();
        roblox.setEnabled(Lab.ready() && !testing);
        report.setText(Lab.report());
    }

    private LinearLayout card(LinearLayout page, String title, String body) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        int p = Style.dp(this, 16);
        c.setPadding(p, p, p, p);
        c.setBackground(Style.round(this, Style.CARD, 14));
        c.addView(Style.text(this, title, 17, Style.TEXT, true));
        c.addView(Style.text(this, body, 14, Style.DIM, false), Style.below(this, 4));
        page.addView(c, Style.below(this, 16));
        return c;
    }

    private void refresh() { runOnUiThread(() -> report.setText(Lab.report())); }

    private void say(String s) { runOnUiThread(() -> status.setText(s)); }

    private void runTest() {
        test.setEnabled(false);
        roblox.setEnabled(false);
        testing = true;
        status.setText("Pidiendo root…");
        Lab.WORK.execute(() -> {
            int working = 0;
            try {
                HelperClient h = Lab.helper(this);
                Lab.put("Root", "sí");
                for (String m : Lab.METHODS) {
                    say("Probando " + m + "…");
                    if (testMethod(h, m)) working++;
                    refresh();
                }
                try { Lab.put("Captura con root", h.ask("mark")); } catch (Exception e) { Lab.put("Captura con root", "falla: " + e.getMessage()); }
                say(working + " de " + Lab.METHODS.length + " formas funcionan en esta app. Falta probarlas en Roblox.");
            } catch (Exception e) {
                Lab.put("Root", "no: " + e.getMessage());
                say("No se pudo usar root. Copia el informe y envíamelo: hay otras vías según lo que diga.");
            }
            testing = false;
            runOnUiThread(() -> { test.setEnabled(true); roblox.setEnabled(Lab.ready()); report.setText(Lab.report()); });
        });
    }

    private boolean testMethod(HelperClient h, String method) throws InterruptedException {
        String result;
        boolean ok = false;
        try {
            h.ask("open " + method);
            boolean device = method.equals("inject") || Lab.waitForDevice(this, 5000);
            keySeen = mouseSeen = null;
            // Android puede tardar en atender un teclado recién conectado: se repite hasta 4 veces
            for (int i = 0; device && i < 4 && (keySeen == null || mouseSeen == null); i++) {
                Thread.sleep(700);
                h.ask("kd W");
                Thread.sleep(80);
                h.ask("ku W");
                h.ask("move " + (i % 2 == 0 ? 30 : -30) + " 0");
                for (int t = 0; t < 10 && (keySeen == null || mouseSeen == null); t++) Thread.sleep(100);
            }
            ok = keySeen != null;
            result = (device ? "" : "Android no ve el dispositivo · ") + "tecla " + (ok ? "recibida (" + keySeen + ")" : "NO recibida")
                    + " · ratón " + (mouseSeen != null ? "recibido" : "NO recibido");
        } catch (java.io.IOException e) { result = "falla: " + e.getMessage(); }
        try { h.ask("close"); } catch (java.io.IOException ignored) { }
        Lab.put("App · " + method, result);
        return ok;
    }

    @Override public boolean dispatchKeyEvent(KeyEvent e) {
        if (testing && e.getKeyCode() == KeyEvent.KEYCODE_W) {
            InputDevice d = e.getDevice();
            if (e.getAction() == KeyEvent.ACTION_DOWN) keySeen = "dispositivo " + e.getDeviceId() + (d == null ? "" : " «" + d.getName() + "»") + ", fuente " + Integer.toHexString(e.getSource());
            return true;
        }
        return super.dispatchKeyEvent(e);
    }

    @Override public boolean dispatchGenericMotionEvent(MotionEvent e) {
        if (testing && e.isFromSource(InputDevice.SOURCE_MOUSE)) mouseSeen = "sí";
        return super.dispatchGenericMotionEvent(e);
    }

    private void openRoblox() {
        Intent game = getPackageManager().getLaunchIntentForPackage("com.roblox.client");
        if (game == null) { status.setText("Roblox no está instalado en este dispositivo."); return; }
        roblox.setEnabled(false);
        Lab.WORK.execute(() -> {
            // Con root el permiso del panel se concede directamente: hay móviles en la nube sin esa pantalla de ajustes
            if (!Settings.canDrawOverlays(this)) try { Lab.helper(this).ask("allow-overlay"); Thread.sleep(300); } catch (Exception e) { Lab.put("Panel flotante", "falla: " + e.getMessage()); }
            runOnUiThread(() -> {
                roblox.setEnabled(true);
                if (!Settings.canDrawOverlays(this)) {
                    status.setText("Activa «Mostrar sobre otras apps» para FreedomMacro en los ajustes del teléfono.");
                    return;
                }
                startForegroundService(new Intent(this, OverlayService.class));
                startActivity(game);
            });
        });
    }

    private void copy() {
        getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("Informe FreedomMacro", Lab.report()));
        Toast.makeText(this, "Informe copiado", Toast.LENGTH_SHORT).show();
    }
}
