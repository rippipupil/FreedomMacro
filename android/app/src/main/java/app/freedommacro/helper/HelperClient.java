package app.freedommacro.helper;

import android.content.Context;
import android.content.pm.ApplicationInfo;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import app.freedommacro.core.Away;

/** Arranca el ayudante con root y habla con él por su entrada y salida estándar. */
public final class HelperClient {
    private static final String END = "\0fin";

    private final Process process;
    private final OutputStream in;
    private final BlockingQueue<String> lines = new LinkedBlockingQueue<>();
    private long count;
    private volatile String lastError = "";

    private HelperClient(Process process) {
        this.process = process;
        in = process.getOutputStream();
        pump(process.getInputStream(), true);
        pump(process.getErrorStream(), false);
    }

    /** Pide root (puede salir un aviso que hay que aceptar) y espera a que el ayudante responda. */
    public static HelperClient start(Context context) throws IOException {
        ApplicationInfo app = context.getApplicationInfo();
        Process su;
        try { su = new ProcessBuilder("su").start(); }
        catch (IOException e) { throw new IOException("este dispositivo no tiene root (no existe «su»)"); }
        HelperClient c = new HelperClient(su);
        try {
            c.write(command(app.sourceDir, app.nativeLibraryDir));
            String first = c.read(40);
            if (!"ready".equals(first)) throw new IOException("respuesta inesperada: " + first);
            return c;
        } catch (IOException e) {
            c.stop();
            throw new IOException("root denegado o el ayudante no arrancó: " + e.getMessage() + (c.lastError.isEmpty() ? "" : " · " + c.lastError));
        }
    }

    static String command(String apk, String libDir) {
        return "CLASSPATH=" + quote(apk) + " exec app_process /system/bin " + HelperMain.class.getName() + " " + quote(libDir);
    }

    private static String quote(String s) { return "'" + s.replace("'", "'\\''") + "'"; }

    /** Envía una orden y devuelve lo que sigue a «ok». Si el ayudante responde «err», lanza ese error. */
    public synchronized String ask(String command) throws IOException {
        String tag = ++count + " ";
        write(tag + command);
        // Las respuestas van numeradas: si una orden anterior se abandonó a medias, la suya se descarta aquí
        String r;
        do r = read(20); while (!r.startsWith(tag));
        r = r.substring(tag.length());
        if (r.startsWith("ok")) return r.substring(2).trim();
        if (r.equals(HelperMain.AWAY)) throw new Away();
        throw new IOException(r.startsWith("err ") ? r.substring(4) : r);
    }

    private void write(String line) throws IOException {
        in.write((line + "\n").getBytes(StandardCharsets.UTF_8));
        in.flush();
    }

    private String read(int seconds) throws IOException {
        String r;
        try { r = lines.poll(seconds, TimeUnit.SECONDS); }
        catch (InterruptedException e) { Thread.currentThread().interrupt(); throw new IOException("interrumpido"); }
        if (r == null) { stop(); throw new IOException("no respondió en " + seconds + " s"); }
        if (r.equals(END)) { lines.add(END); throw new IOException("el ayudante se cerró"); }
        return r;
    }

    private void pump(InputStream from, boolean replies) {
        Thread t = new Thread(() -> {
            try (BufferedReader r = new BufferedReader(new InputStreamReader(from))) {
                for (String l; (l = r.readLine()) != null; ) if (replies) lines.add(l); else lastError = l;
            } catch (IOException ignored) { }
            if (replies) lines.add(END);
        }, "ayudante");
        t.setDaemon(true);
        t.start();
    }

    public boolean alive() { return process.isAlive(); }

    /** Al cerrar la entrada, el ayudante suelta las teclas y termina solo. */
    public void stop() { try { in.close(); } catch (IOException ignored) { } }
}
