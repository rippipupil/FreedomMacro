package app.freedommacro.ui;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.os.IBinder;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

import app.freedommacro.helper.HelperClient;

/** Panel flotante sobre Roblox: prueba un método y pregunta si el personaje se ha movido. */
public final class OverlayService extends Service {
    private WindowManager windows;
    private LinearLayout panel, buttons;
    private TextView message;
    private volatile boolean closed;

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public void onCreate() {
        super.onCreate();
        getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel("macro", "Macro en marcha", NotificationManager.IMPORTANCE_LOW));
        startForeground(1, new Notification.Builder(this, "macro").setSmallIcon(app.freedommacro.R.drawable.ic_app).setContentTitle("FreedomMacro").setContentText("Panel de pruebas abierto").build());

        windows = getSystemService(WindowManager.class);
        panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        int p = Style.dp(this, 10);
        panel.setPadding(p, p, p, p);
        panel.setBackground(Style.round(this, 0xEE0E1621, 12));
        message = Style.text(this, "", 14, Style.TEXT, false);
        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams grow = new LinearLayout.LayoutParams(-2, -2, 1);
        grow.rightMargin = p;
        top.addView(message, grow);
        top.addView(Style.button(this, "Cerrar", false, v -> stopSelf()));
        panel.addView(top);
        buttons = new LinearLayout(this);
        panel.addView(buttons, Style.below(this, 8));
        choose("Prueba cada una");

        // Sin foco: las teclas tienen que llegar a Roblox, no al panel
        WindowManager.LayoutParams at = new WindowManager.LayoutParams(-2, -2, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT);
        at.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        windows.addView(panel, at);
    }

    @Override public int onStartCommand(Intent i, int flags, int id) { return START_NOT_STICKY; }

    private void choose(String text) {
        message.setText(text);
        buttons.removeAllViews();
        for (int i = 0; i < Lab.METHODS.length; i++) {
            String m = Lab.METHODS[i];
            add((i + 1) + ". " + m, true, v -> start(m));
        }
    }

    private void add(String label, boolean primary, View.OnClickListener l) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
        p.rightMargin = Style.dp(this, 6);
        buttons.addView(Style.button(this, label, primary, l), p);
    }

    private void start(String method) {
        panel.setVisibility(View.INVISIBLE);   // fuera de la imagen: se comparan capturas para medir el movimiento
        Lab.WORK.execute(() -> {
            String result;
            try { result = run(Lab.helper(this), method); }
            catch (Exception e) { result = null; Lab.put("Roblox · " + method, "falla: " + e.getMessage()); }
            String r = result;
            Lab.UI.post(() -> { if (!closed) { panel.setVisibility(View.VISIBLE); if (r == null) choose(method + " ha fallado"); else question(method, r); } });
        });
    }

    private String run(HelperClient h, String method) throws Exception {
        try {
            h.ask("open " + method);
            if (!method.equals("inject")) Lab.waitForDevice(this, 5000);
            Thread.sleep(2500);   // Roblox tarda en pasar de controles táctiles a teclado
            String screen = h.ask("mark");
            Thread.sleep(1500);
            String still = h.ask("diff");
            hold(h, "W", 1500);
            String walking = h.ask("diff");
            h.ask("shot roblox-" + method);
            hold(h, "S", 1500);
            hold(h, "SPACE", 120);
            h.ask("md");
            Thread.sleep(600);
            h.ask("mu");
            return "pantalla " + screen + " · cambio quieto " + still + " % · con W " + walking + " %";
        } finally { try { h.ask("close"); } catch (Exception ignored) { } }
    }

    private static void hold(HelperClient h, String key, int millis) throws Exception {
        h.ask("kd " + key);
        try { Thread.sleep(millis); } finally { h.ask("ku " + key); }
    }

    private void question(String method, String measured) {
        message.setText("¿El personaje ha avanzado con " + method + "?");
        buttons.removeAllViews();
        add("Sí", true, v -> answer(method, measured, "SÍ"));
        add("No", false, v -> answer(method, measured, "NO"));
    }

    private void answer(String method, String measured, String yes) {
        Lab.put("Roblox · " + method, "se movió: " + yes + " · " + measured);
        choose("Guardado. Prueba otra o cierra");
    }

    @Override public void onDestroy() {
        closed = true;
        windows.removeView(panel);
        super.onDestroy();
    }
}
