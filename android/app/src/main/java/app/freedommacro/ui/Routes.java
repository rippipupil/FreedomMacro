package app.freedommacro.ui;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import app.freedommacro.core.Config;
import app.freedommacro.core.Field;
import app.freedommacro.core.Pickup;
import app.freedommacro.core.Route;

/** Las rutas que se pueden grabar, con nombre legible, y su copia en texto. */
final class Routes {
    private Routes() { }

    /** Primero las que hacen falta con los ajustes actuales. */
    static Map<String, String> all(Config c) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put(c.field().route(), c.field().label);
        m.put("reclamar", "Entrada → colmena");
        for (Pickup p : Pickup.values()) if (c.on("recoger." + p)) m.put(p.route(), p.label);
        for (Field f : Field.values()) m.putIfAbsent(f.route(), f.label);
        for (Pickup p : Pickup.values()) m.putIfAbsent(p.route(), p.label);
        return m;
    }

    static String export(Config c) {
        StringBuilder b = new StringBuilder();
        for (String k : all(c).keySet()) { Route r = c.route(k); if (r != null) b.append(k).append('=').append(r).append('\n'); }
        return b.toString();
    }

    /** Guarda las líneas válidas y devuelve cuántas eran. */
    static int load(Config c, String text) {
        List<String> known = new ArrayList<>(all(c).keySet());
        int n = 0;
        for (String line : text.split("\n")) {
            int i = line.indexOf('=');
            if (i < 1 || !known.contains(line.substring(0, i).trim())) continue;
            try { c.route(line.substring(0, i).trim(), Route.parse(line.substring(i + 1))); n++; } catch (RuntimeException ignored) { }
        }
        return n;
    }
}
