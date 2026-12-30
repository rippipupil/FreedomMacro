package app.freedommacro.ui;

import android.content.Context;

import java.io.IOException;

import app.freedommacro.core.Clock;
import app.freedommacro.core.Eyes;
import app.freedommacro.core.Hands;
import app.freedommacro.core.Look;
import app.freedommacro.core.ViewRef;
import app.freedommacro.helper.HelperClient;
import app.freedommacro.input.Key;

/**
 * Une el motor con dos ayudantes root: uno para las manos y otro para los ojos. Van separados porque una captura tarda
 * décimas de segundo y, compartiendo proceso, retrasaría las teclas.
 */
final class Rig implements Hands, Eyes {
    private static final int PERIOD_MS = 700;

    private final Context context;
    private final String method;
    private HelperClient hands, eyes;
    private Thread watcher;
    private Look look = Look.NOTHING;
    private long lookStarted, askedAt;
    private String eyesError;

    Rig(Context context, String method) { this.context = context.getApplicationContext(); this.method = method; }

    // ---- Manos

    private synchronized HelperClient hands() throws IOException {
        if (hands == null || !hands.alive()) {
            hands = HelperClient.start(context);
            hands.ask("open " + method);
            hands.ask("guard");
            if (!method.equals("inject")) try { Lab.waitForDevice(context, 5_000); Thread.sleep(1_500); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        }
        return hands;
    }

    @Override public void key(Key k, boolean down) throws IOException { hands().ask((down ? "kd " : "ku ") + k); }
    @Override public void click(boolean down) throws IOException { hands().ask(down ? "md" : "mu"); }
    @Override public void releaseAll() throws IOException { hands().ask("up"); }
    @Override public void join(String link) throws IOException { hands().ask(link.isEmpty() ? "join" : "join " + link); }

    // ---- Ojos

    private synchronized HelperClient eyes() throws IOException {
        if (eyes == null || !eyes.alive()) eyes = HelperClient.start(context);
        return eyes;
    }

    private void watch() {
        while (stillWanted()) {
            long started = Clock.REAL.now();
            try {
                String[] p = eyes().ask("look").split(" ");
                publish(new Look(Integer.parseInt(p[0]), Boolean.parseBoolean(p[1]), Integer.parseInt(p[2]), Look.App.valueOf(p[3])), started, null);
            } catch (IOException | RuntimeException e) { publish(Look.NOTHING, started, e.getMessage()); }
            try { Thread.sleep(Math.max(100, PERIOD_MS - (Clock.REAL.now() - started))); } catch (InterruptedException e) { return; }
        }
    }

    /** Sin nadie que mire (macro parada) deja de capturar, para no gastar. */
    private synchronized boolean stillWanted() {
        if (!Thread.currentThread().isInterrupted() && Clock.REAL.now() - askedAt < 30_000) return true;
        watcher = null;
        look = Look.NOTHING;
        return false;
    }

    private void publish(Look l, long started, String error) { synchronized (this) { look = l; lookStarted = started; eyesError = error; notifyAll(); } }

    private synchronized void startWatching() {
        askedAt = Clock.REAL.now();
        if (watcher != null) return;
        watcher = new Thread(this::watch, "ojos");
        watcher.start();
    }

    @Override public Look latest() throws IOException {
        startWatching();
        synchronized (this) {
            if (eyesError != null) throw new IOException("captura: " + eyesError);
            return look;
        }
    }

    @Override public Look fresh() throws IOException, InterruptedException {
        startWatching();
        long asked = Clock.REAL.now(), end = asked + 45_000;   // la primera vez puede tener que aceptarse el root
        synchronized (this) {
            while (lookStarted < asked) {
                long left = end - Clock.REAL.now();
                if (left <= 0) throw new IOException("las capturas no llegan");
                wait(left);
            }
            if (eyesError != null) throw new IOException("captura: " + eyesError);
            return look;
        }
    }

    @Override public byte[] view() throws IOException { return ViewRef.fromHex(eyes().ask("view")); }

    void close() {
        synchronized (this) {
            if (watcher != null) watcher.interrupt();
            if (hands != null) hands.stop();
            if (eyes != null) eyes.stop();
        }
    }
}
