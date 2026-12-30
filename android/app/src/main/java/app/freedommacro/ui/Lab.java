package app.freedommacro.ui;

import android.content.Context;
import android.hardware.input.InputManager;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.InputDevice;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import app.freedommacro.core.Config;
import app.freedommacro.helper.HelperClient;

/** Lo que comparten la pantalla y el panel flotante: el ayudante, el informe y un único hilo de trabajo. */
final class Lab {
    static final String[] METHODS = {"uhid", "uinput", "inject"};
    static final ExecutorService WORK = Executors.newSingleThreadExecutor();
    static final Handler UI = new Handler(Looper.getMainLooper());

    private static final Map<String, String> report = new LinkedHashMap<>();
    private static HelperClient helper;

    private static final ArrayDeque<String> log = new ArrayDeque<>();
    private static Config config;

    private Lab() { }

    static synchronized Config config(Context c) {
        if (config == null) config = new Config(new File(c.getFilesDir(), "ajustes.properties"));
        return config;
    }

    static void log(String text) {
        Log.i("FreedomMacro", text);
        String line = new SimpleDateFormat("HH:mm:ss", Locale.ROOT).format(new Date()) + " " + text;
        synchronized (log) { log.add(line); while (log.size() > 80) log.poll(); }
    }

    static synchronized HelperClient helper(Context c) throws IOException {
        if (helper == null || !helper.alive()) helper = HelperClient.start(c.getApplicationContext());
        return helper;
    }

    static synchronized boolean ready() { return helper != null && helper.alive(); }

    static void put(String key, String value) { synchronized (report) { report.put(key, value); } }

    static String report() {
        StringBuilder b = new StringBuilder();
        synchronized (report) { for (Map.Entry<String, String> e : report.entrySet()) b.append(e.getKey()).append(": ").append(e.getValue()).append('\n'); }
        synchronized (log) { if (!log.isEmpty()) b.append("\nRegistro\n"); for (String l : log) b.append(l).append('\n'); }
        return b.toString().trim();
    }

    /** Espera a que Android dé de alta nuestro teclado virtual. */
    static boolean waitForDevice(Context c, int millis) throws InterruptedException {
        InputManager m = c.getSystemService(InputManager.class);
        for (int t = 0; ; t += 100) {
            for (int id : m.getInputDeviceIds()) {
                InputDevice d = m.getInputDevice(id);
                if (d != null && d.getName().startsWith("FreedomMacro Input")) return true;
            }
            if (t >= millis) return false;
            Thread.sleep(100);
        }
    }
}
