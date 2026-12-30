package app.freedommacro.helper;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.util.EnumSet;

import app.freedommacro.core.Look;
import app.freedommacro.core.ViewRef;
import app.freedommacro.input.Key;

/**
 * Proceso con permisos de root que envía las teclas. Lo arranca la app con «su» y app_process.
 *
 * Solo obedece a su entrada estándar: no abre puertos, así que ninguna otra app puede usarlo. Cada orden es una línea
 * «número orden» y se contesta con «número ok …» o «número err …». Si la app se cierra, la entrada termina y se sueltan todas las teclas.
 */
public final class HelperMain {
    static final String AWAY = "err AWAY";
    private static final File SHOTS = new File("/sdcard/Download/FreedomMacro");

    private static final String ROBLOX = "com.roblox.client", BEE_SWARM = "roblox://experiences/start?placeId=1537690962";

    private final String libDir;
    private final EnumSet<Key> held = EnumSet.noneOf(Key.class);
    Backend backend;
    private final Front roblox;
    private boolean mouseDown, guarded;
    private Thread guardian;
    private RawScreen last;

    HelperMain(String libDir) { this(libDir, new Front(new File("/proc"), ROBLOX, Front.topTask())); }

    HelperMain(String libDir, Front roblox) { this.libDir = libDir; this.roblox = roblox; }

    public static void main(String[] args) throws Exception {
        PrintStream out = System.out;
        System.setOut(System.err);   // nada más que las respuestas puede salir por la salida estándar
        HelperMain helper = new HelperMain(args[0]);
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in));
        out.println("ready");
        out.flush();
        try {
            for (String line; (line = in.readLine()) != null && !line.equals("quit"); ) {
                int sp = line.indexOf(' ');
                if (sp < 1) continue;
                out.println(line.substring(0, sp) + ' ' + helper.handle(line.substring(sp + 1)));
                out.flush();
            }
        } finally { helper.closeBackend(); }
        System.exit(0);
    }

    synchronized String handle(String line) {
        String[] p = line.trim().split(" ");
        try {
            switch (p[0]) {
                case "ping": return "ok";
                case "open": closeBackend(); guarded = false; backend = open(p[1]); return "ok";
                case "guard": guard(); return "ok";
                case "close": closeBackend(); return "ok";
                case "kd": if (away()) return AWAY; held.add(Key.valueOf(p[1])); need().key(Key.valueOf(p[1]), true); return "ok";
                case "ku": need().key(Key.valueOf(p[1]), false); held.remove(Key.valueOf(p[1])); return "ok";
                case "move": need().mouseMove(Integer.parseInt(p[1]), Integer.parseInt(p[2])); return "ok";
                case "md": if (away()) return AWAY; mouseDown = true; need().mouseLeft(true); return "ok";
                case "mu": need().mouseLeft(false); mouseDown = false; return "ok";
                case "mark": last = capture(); return "ok " + last.width + "x" + last.height + (last.isBlack() ? " negra" : "");
                case "diff": { RawScreen now = capture(); if (last == null) last = now; int d = now.changedPercent(last); last = now; return "ok " + d; }
                case "up": releaseAll(); return "ok";
                case "look": {
                    RawScreen now = capture();
                    int moved = last == null ? 100 : now.changedPercent(last);
                    last = now;
                    return "ok " + Vision.pack(now) + ' ' + Vision.prompt(now) + ' ' + moved + ' ' + roblox.state();
                }
                case "view": return "ok " + ViewRef.toHex(Vision.view(capture()));
                case "join": join(p.length > 1 ? p[1] : BEE_SWARM); return "ok";
                case "shot": return "ok " + shot(p[1]);
                case "allow-overlay": run("appops", "set", "app.freedommacro", "SYSTEM_ALERT_WINDOW", "allow"); return "ok";
                default: return "err orden desconocida: " + p[0];
            }
        } catch (Throwable t) {
            Throwable c = t.getCause() != null ? t.getCause() : t;
            return "err " + ((c.getClass() == IOException.class ? "" : c.getClass().getSimpleName() + ": ") + c.getMessage()).replace('\n', ' ');
        }
    }

    private Backend open(String name) throws Exception {
        switch (name) {
            case "uhid": return new UhidBackend();
            case "uinput": return new UinputBackend(libDir);
            case "inject": { RawScreen s = capture(); return new InjectBackend(s.width, s.height); }
            default: throw new IOException("método desconocido: " + name);
        }
    }

    private Backend need() throws IOException {
        if (backend == null) throw new IOException("no hay ningún método abierto");
        return backend;
    }

    /** Cierra Roblox y abre la partida. El enlace viene de los ajustes: solo se aceptan los de Roblox. */
    private static void join(String link) throws Exception {
        if (!link.matches("(https://www\\.roblox\\.com/|roblox://)[A-Za-z0-9/?=&%_.:-]*")) throw new IOException("el enlace del servidor no es de Roblox");
        run("am", "force-stop", ROBLOX);
        Thread.sleep(2_000);
        run("am", "start", "-a", "android.intent.action.VIEW", "-d", link, "-p", ROBLOX);
    }

    /**
     * Desde aquí solo pulsa si Roblox está delante. También vigila lo que ya está pulsado: al cambiar de app, Android
     * repetiría esa tecla en la nueva ventana.
     */
    private void guard() {
        guarded = true;
        if (guardian != null) return;
        guardian = new Thread(() -> {
            while (true) {
                try { Thread.sleep(50); } catch (InterruptedException e) { return; }
                synchronized (this) { if ((mouseDown || !held.isEmpty()) && away()) releaseAll(); }
            }
        });
        guardian.setDaemon(true);
        guardian.start();
    }

    private boolean away() { return guarded && roblox.state() != Look.App.FRONT; }

    synchronized void closeBackend() {
        if (backend == null) return;
        releaseAll();
        backend.close();
        backend = null;
    }

    private void releaseAll() {
        if (backend == null) return;
        for (Key k : EnumSet.copyOf(held)) try { backend.key(k, false); } catch (Exception ignored) { }
        if (mouseDown) try { backend.mouseLeft(false); } catch (Exception ignored) { }
        held.clear();
        mouseDown = false;
    }

    private static RawScreen capture() throws Exception { return new RawScreen(run("screencap")); }

    private static String shot(String name) throws Exception {
        if (!name.matches("[a-z0-9_-]{1,40}")) throw new IOException("nombre no válido");
        if (!SHOTS.isDirectory() && !SHOTS.mkdirs()) throw new IOException("no se puede crear " + SHOTS);
        File f = new File(SHOTS, name + ".png");
        run("screencap", "-p", f.getPath());
        return f.getPath();
    }

    private static byte[] run(String... cmd) throws Exception {
        Process p = new ProcessBuilder(cmd).redirectError(new File("/dev/null")).start();
        p.getOutputStream().close();
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        try (InputStream in = p.getInputStream()) {
            byte[] buf = new byte[1 << 16];
            for (int n; (n = in.read(buf)) > 0; ) b.write(buf, 0, n);
        }
        if (p.waitFor() != 0) throw new IOException(cmd[0] + " terminó con error " + p.exitValue());
        return b.toByteArray();
    }
}
