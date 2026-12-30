package app.freedommacro.helper;

import android.app.ActivityManager;
import android.content.ComponentName;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.function.Supplier;

import app.freedommacro.core.Look;

/**
 * Si una app está abierta y en primer plano. Se mira antes de cada tecla, así que tiene que ser rápido: nada de lanzar
 * dumpsys. Que siga abierta se sabe por /proc; que esté delante, preguntando a Android por la tarea de arriba.
 */
final class Front {
    private final File proc;
    private final String app;
    private final Supplier<String> top;
    private File found;

    Front(File proc, String app, Supplier<String> top) { this.proc = proc; this.app = app; this.top = top; }

    Look.App state() {
        if (found == null || !app.equals(name(found))) found = find();
        if (found == null) return Look.App.GONE;
        String t = top.get();
        if (t != null) return t.equals(app) ? Look.App.FRONT : Look.App.BACK;
        // Respaldo si este Android no deja preguntar: prioridad 0 es la app en uso, aunque tarda unos segundos en cambiar
        try { return read(new File(found, "oom_score_adj")).trim().equals("0") ? Look.App.FRONT : Look.App.BACK; }
        catch (IOException e) { return Look.App.GONE; }   // acaba de cerrarse
    }

    /** Paquete de la tarea que está arriba del todo, o null si no se puede saber. Usa una función interna de Android, permitida a root. */
    static Supplier<String> topTask() {
        try {
            Object manager = Class.forName("android.app.ActivityManager").getMethod("getService").invoke(null);
            Method tasks = Class.forName("android.app.IActivityManager").getMethod("getTasks", int.class);
            return () -> {
                try {
                    List<?> l = (List<?>) tasks.invoke(manager, 1);
                    if (l == null || l.isEmpty()) return "";
                    ComponentName c = ((ActivityManager.RunningTaskInfo) l.get(0)).topActivity;
                    return c == null ? "" : c.getPackageName();
                } catch (ReflectiveOperationException | RuntimeException e) { return null; }
            };
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) { return () -> null; }
    }

    private File find() {
        File[] all = proc.listFiles((d, n) -> Character.isDigit(n.charAt(0)));
        if (all != null) for (File f : all) if (app.equals(name(f))) return f;
        return null;
    }

    private static String name(File process) {
        try { String s = read(new File(process, "cmdline")); int end = s.indexOf(0); return end < 0 ? s : s.substring(0, end); }
        catch (IOException e) { return ""; }
    }

    private static String read(File f) throws IOException { return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8); }
}
