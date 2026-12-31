package app.freedommacro.ui;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.os.IBinder;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import app.freedommacro.core.Clock;
import app.freedommacro.core.Config;
import app.freedommacro.core.Engine;
import app.freedommacro.core.Route;
import app.freedommacro.core.ViewRef;
import app.freedommacro.helper.HelperClient;
import app.freedommacro.input.Key;

/** Panel flotante sobre Roblox: arranca y para la macro, graba rutas y prueba los métodos de entrada. */
public final class OverlayService extends Service {
    private final ExecutorService keys = Executors.newSingleThreadExecutor();   // en orden y sin bloquear el panel
    private WindowManager windows;
    private Config config;
    private LinearLayout panel, body;
    private TextView message;
    private volatile boolean closed;

    private Rig rig;
    private String rigMethod;
    private Thread running;
    private Route.Recorder recorder;
    private int routeIndex;

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public void onCreate() {
        super.onCreate();
        config = Lab.config(this);
        getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel("macro", "Macro en marcha", NotificationManager.IMPORTANCE_LOW));
        startForeground(1, new Notification.Builder(this, "macro").setSmallIcon(app.freedommacro.R.drawable.ic_app).setContentTitle("FreedomMacro").setContentText("Panel abierto").build());

        windows = getSystemService(WindowManager.class);
        panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        int p = Style.dp(this, 8);
        panel.setPadding(p, p, p, p);
        panel.setBackground(Style.round(this, 0xEE0E1621, 12));
        message = Style.text(this, "", 13, Style.TEXT, false);
        message.setMaxWidth(Style.dp(this, 172));
        panel.addView(message);
        body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        panel.addView(body);
        home("FreedomMacro");

        // Sin foco: las teclas tienen que llegar a Roblox. A la derecha y bajo la barra de polen, que la macro necesita ver
        WindowManager.LayoutParams at = new WindowManager.LayoutParams(-2, -2, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON, PixelFormat.TRANSLUCENT);
        at.gravity = Gravity.TOP | Gravity.RIGHT;
        at.y = Style.dp(this, 64);
        windows.addView(panel, at);
    }

    @Override public int onStartCommand(Intent i, int flags, int id) { return START_NOT_STICKY; }

    // ---- Piezas del panel

    private LinearLayout row() {
        LinearLayout r = new LinearLayout(this);
        body.addView(r, Style.below(this, 6));
        return r;
    }

    private Button add(LinearLayout row, String label, boolean primary, View.OnClickListener l) {
        Button b = Style.button(this, label, primary, l);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2, 1);
        p.leftMargin = row.getChildCount() == 0 ? 0 : Style.dp(this, 4);
        b.setPadding(Style.dp(this, 6), 0, Style.dp(this, 6), 0);
        b.setMinWidth(Style.dp(this, 54));
        b.setTextSize(13);
        b.setSingleLine(true);
        row.addView(b, p);
        return b;
    }

    private void say(String text) { Lab.UI.post(() -> { if (!closed) message.setText(text); }); }

    private void home(String text) {
        message.setText(text);
        body.removeAllViews();
        LinearLayout r = row();
        add(r, "Empezar", true, v -> begin());
        add(r, "Rutas", false, v -> routes(null));
        r = row();
        add(r, "Teclas", false, v -> methods("Prueba cada una"));
        add(r, "Cerrar", false, v -> stopSelf());
    }

    // ---- Macro

    private Rig rig() {
        String m = config.method();
        if (rig == null || !m.equals(rigMethod)) {
            if (rig != null) rig.close();
            rig = new Rig(this, m);
            rigMethod = m;
        }
        return rig;
    }

    private Engine engine(Rig r) {
        return new Engine(config, r, r, Clock.REAL, new Engine.Listener() {
            @Override public void status(String t) { say(t); }
            @Override public void log(String t) { Lab.log(t); }
        });
    }

    private void begin() {
        String missing = Engine.missing(config);
        if (missing != null) { message.setText(missing); return; }
        Lab.log("Empieza en " + config.field().label + " con " + config.method());
        message.setText("Empezando…");
        launch(engine(rig()), () -> home("Parada"));
        body.removeAllViews();
        add(row(), "Parar", true, v -> { message.setText("Parando…"); stopRunning(); });
    }

    /** Solo una tarea a la vez. Al terminar vuelve al panel que corresponda. */
    private void launch(Runnable task, Runnable after) {
        if (running != null && running.isAlive()) return;
        running = new Thread(() -> {
            task.run();
            Lab.UI.post(() -> { running = null; if (!closed && after != null) after.run(); });
        }, "macro");
        running.start();
    }

    private void stopRunning() { if (running != null) running.interrupt(); }

    // ---- Grabador de rutas

    private void routes(String text) {
        List<Map.Entry<String, String>> all = new ArrayList<>(Routes.all(config).entrySet());
        routeIndex = Math.floorMod(routeIndex, all.size());
        String id = all.get(routeIndex).getKey();
        Route saved = config.route(id);
        boolean ready = config.reachable(id);
        String title = all.get(routeIndex).getValue() + "\n" + (saved != null ? "Grabada por ti · " + saved.millis() / 1000 + " s" : ready ? "Ruta de Natro" : config.slot() == 0 ? "Pon tu número de colmena en los ajustes" : "Pide 25 abejas y el cañón");
        if (text == null && id.equals("reclamar")) text = "Empieza justo al entrar en el servidor, sin moverte antes";
        message.setText(text == null ? title : title + "\n" + text);
        body.removeAllViews();
        LinearLayout r = row();
        add(r, "‹", false, v -> { routeIndex--; routes(null); });
        add(r, "›", false, v -> { routeIndex++; routes(null); });
        add(r, "Salir", false, v -> { stopRunning(); home("FreedomMacro"); });
        r = row();
        add(r, "Grabar", !ready, v -> rehearse(id, false, () -> record(id)));
        if (ready) add(r, "Probar", true, v -> rehearse(id, true, () -> routes("¿Ha llegado bien?")));
        r = row();
        add(r, "Colmena", false, v -> rehearse("", false, this::saveView));
        if (saved != null) add(r, "Borrar", false, v -> { config.route(id, null); routes("Borrada"); });
    }

    private void rehearse(String id, boolean play, Runnable then) {
        message.setText("Preparando…");
        body.removeAllViews();
        String[] failure = {null};
        add(row(), "Cancelar", false, v -> stopRunning());
        Engine e = engine(rig());
        launch(() -> failure[0] = e.rehearse(id, play), () -> { if (failure[0] != null) routes(failure[0]); else then.run(); });
    }

    private void record(String id) {
        recorder = new Route.Recorder();
        message.setText("Grabando. Mantén pulsado para moverte");
        body.removeAllViews();
        pad();
        LinearLayout r = row();
        add(r, "Guardar", true, v -> {
            Route.Recorder done = recorder;
            recorder = null;
            release();
            keys.execute(() -> {   // detrás de las teclas que aún estén en camino
                Route route = done.finish(Clock.REAL.now(), config.speed());
                if (route != null) config.route(id, route);
                Lab.UI.post(() -> { if (!closed) routes(route == null ? "No se ha pulsado nada" : "Guardada"); });
            });
        });
        add(r, "Descartar", false, v -> { recorder = null; release(); routes(null); });
    }

    /** La cámara buena de la colmena: con ella empiezan todas las rutas. */
    private void saveView() {
        message.setText("Gira la cámara hasta tener la colmena a la espalda y guarda");
        body.removeAllViews();
        LinearLayout r = row();
        hold(add(r, "⟲", false, null), Key.COMMA);
        hold(add(r, "⟳", false, null), Key.PERIOD);
        r = row();
        add(r, "Guardar", true, v -> {
            Rig eyes = rig();
            keys.execute(() -> {
                String result;
                try { config.set("vista", ViewRef.toHex(eyes.view())); result = "Vista guardada"; } catch (Exception e) { result = "Fallo: " + e.getMessage(); }
                String t = result;
                Lab.UI.post(() -> { if (!closed) routes(t); });
            });
        });
        add(r, "Salir", false, v -> routes(null));
    }

    private void pad() {
        LinearLayout r = row();
        hold(add(r, "⟲", false, null), Key.COMMA);
        hold(add(r, "W", false, null), Key.W);
        hold(add(r, "⟳", false, null), Key.PERIOD);
        r = row();
        hold(add(r, "A", false, null), Key.A);
        hold(add(r, "S", false, null), Key.S);
        hold(add(r, "D", false, null), Key.D);
        r = row();
        hold(add(r, "Saltar", false, null), Key.SPACE);
        hold(add(r, "E", false, null), Key.E);
    }

    private void hold(Button b, Key k) {
        b.setOnTouchListener((v, e) -> {
            int a = e.getActionMasked();
            if (a != MotionEvent.ACTION_DOWN && a != MotionEvent.ACTION_UP && a != MotionEvent.ACTION_CANCEL) return true;
            boolean down = a == MotionEvent.ACTION_DOWN;
            v.setPressed(down);
            Route.Recorder rec = recorder;
            Rig hands = rig();
            keys.execute(() -> {
                try {
                    hands.key(k, down);
                    if (rec != null) rec.key(Clock.REAL.now(), k, down);   // cuándo llega la tecla al juego, no cuándo se toca
                } catch (Exception x) { say("Fallo: " + x.getMessage()); }
            });
            return true;
        });
    }

    private void release() {
        Rig hands = rig();
        keys.execute(() -> { try { hands.releaseAll(); } catch (Exception ignored) { } });
    }

    // ---- Prueba de los métodos de entrada

    private void methods(String text) {
        message.setText(text);
        body.removeAllViews();
        for (String m : Lab.METHODS) add(row(), m + (m.equals(config.method()) ? " (en uso)" : ""), true, v -> tryMethod(m));
        add(row(), "Salir", false, v -> home("FreedomMacro"));
    }

    private void tryMethod(String method) {
        if (rig != null) { rig.close(); rig = null; }   // un solo teclado virtual a la vez
        panel.setVisibility(View.INVISIBLE);   // fuera de la imagen: se comparan capturas para medir el movimiento
        Lab.WORK.execute(() -> {
            String result;
            try { result = run(Lab.helper(this), method); }
            catch (Exception e) { result = null; Lab.put("Roblox · " + method, "falla: " + e.getMessage()); }
            String r = result;
            Lab.UI.post(() -> { if (!closed) { panel.setVisibility(View.VISIBLE); if (r == null) methods(method + " ha fallado"); else question(method, r); } });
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
            press(h, "W", 1500);
            String walking = h.ask("diff");
            String seen = h.ask("look");
            h.ask("shot roblox-" + method);
            press(h, "S", 1500);
            press(h, "SPACE", 120);
            h.ask("md");
            Thread.sleep(600);
            h.ask("mu");
            return "pantalla " + screen + " · cambio quieto " + still + " % · con W " + walking + " % · mochila, aviso, cambio y juego: " + seen;
        } finally { try { h.ask("close"); } catch (Exception ignored) { } }
    }

    private static void press(HelperClient h, String key, int millis) throws Exception {
        h.ask("kd " + key);
        try { Thread.sleep(millis); } finally { h.ask("ku " + key); }
    }

    private void question(String method, String measured) {
        message.setText("¿El personaje ha avanzado con " + method + "?");
        body.removeAllViews();
        LinearLayout r = row();
        add(r, "Sí", true, v -> { config.set("metodo", method); answer(method, measured, "SÍ"); });
        add(r, "No", false, v -> answer(method, measured, "NO"));
    }

    private void answer(String method, String measured, String yes) {
        Lab.put("Roblox · " + method, "se movió: " + yes + " · " + measured);
        methods(yes.equals("SÍ") ? "La macro usará " + method : "Prueba otra");
    }

    @Override public void onDestroy() {
        closed = true;
        stopRunning();
        Thread t = running;
        Rig r = rig;
        // La tarea suelta las teclas al parar; después se cierran los ayudantes
        new Thread(() -> { try { if (t != null) t.join(5_000); } catch (InterruptedException ignored) { } if (r != null) r.close(); }).start();
        keys.shutdown();
        windows.removeView(panel);
        super.onDestroy();
    }
}
