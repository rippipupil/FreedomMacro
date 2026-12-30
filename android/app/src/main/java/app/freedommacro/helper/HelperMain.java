package app.freedommacro.helper;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.util.EnumSet;

import app.freedommacro.input.Key;

/**
 * Proceso con permisos de root que envía las teclas. Lo arranca la app con «su» y app_process.
 *
 * Solo obedece a su entrada estándar: no abre puertos, así que ninguna otra app puede usarlo. Una orden por línea y
 * una respuesta por línea («ok …» o «err …»). Si la app se cierra, la entrada termina y se sueltan todas las teclas.
 */
public final class HelperMain {
    private static final File SHOTS = new File("/sdcard/Download/FreedomMacro");

    private final String libDir;
    private final EnumSet<Key> held = EnumSet.noneOf(Key.class);
    private Backend backend;
    private boolean mouseDown;
    private RawScreen last;

    HelperMain(String libDir) { this.libDir = libDir; }

    public static void main(String[] args) throws Exception {
        PrintStream out = System.out;
        System.setOut(System.err);   // nada más que las respuestas puede salir por la salida estándar
        HelperMain helper = new HelperMain(args[0]);
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in));
        out.println("ready");
        out.flush();
        try {
            for (String line; (line = in.readLine()) != null && !line.equals("quit"); ) {
                out.println(helper.handle(line));
                out.flush();
            }
        } finally { helper.closeBackend(); }
        System.exit(0);
    }

    String handle(String line) {
        String[] p = line.trim().split(" ");
        try {
            switch (p[0]) {
                case "ping": return "ok";
                case "open": closeBackend(); backend = open(p[1]); return "ok";
                case "close": closeBackend(); return "ok";
                case "kd": held.add(Key.valueOf(p[1])); need().key(Key.valueOf(p[1]), true); return "ok";
                case "ku": need().key(Key.valueOf(p[1]), false); held.remove(Key.valueOf(p[1])); return "ok";
                case "move": need().mouseMove(Integer.parseInt(p[1]), Integer.parseInt(p[2])); return "ok";
                case "md": mouseDown = true; need().mouseLeft(true); return "ok";
                case "mu": need().mouseLeft(false); mouseDown = false; return "ok";
                case "mark": last = capture(); return "ok " + last.width + "x" + last.height + (last.isBlack() ? " negra" : "");
                case "diff": { RawScreen now = capture(); if (last == null) last = now; int d = now.changedPercent(last); last = now; return "ok " + d; }
                case "shot": return "ok " + shot(p[1]);
                case "allow-overlay": run("appops", "set", "app.freedommacro", "SYSTEM_ALERT_WINDOW", "allow"); return "ok";
                default: return "err orden desconocida: " + p[0];
            }
        } catch (Throwable t) {
            Throwable c = t.getCause() != null ? t.getCause() : t;
            return "err " + (c.getClass().getSimpleName() + ": " + c.getMessage()).replace('\n', ' ');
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

    void closeBackend() {
        if (backend == null) return;
        for (Key k : EnumSet.copyOf(held)) try { backend.key(k, false); } catch (Exception ignored) { }
        if (mouseDown) try { backend.mouseLeft(false); } catch (Exception ignored) { }
        held.clear();
        mouseDown = false;
        backend.close();
        backend = null;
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
