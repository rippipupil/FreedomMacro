package app.freedommacro.core;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import app.freedommacro.input.Key;

/** Las rutas de Natro Macro (GPL-3.0 o posterior), traducidas por herramientas/natro_rutas.py. El formato se explica en natro.txt. */
public final class Natro {
    enum Op { DOWN, UP, TAP, SLEEP, WALK, RAMP, CANNON }

    static final class Step {
        final Op op;
        final Key key;
        /** Toques, milisegundos o casillas; perSlot se multiplica por el hueco de la colmena. */
        final double n, perSlot;

        Step(Op op, Key key, double n, double perSlot) { this.op = op; this.key = key; this.n = n; this.perSlot = perSlot; }

        double at(int slot) { return n + perSlot * slot; }
    }

    private static final Map<String, List<Step>> ALL = load();

    private Natro() { }

    /** Con cañón (o 25 abejas) si se puede y existe; si no, andando. Null si no hay forma de ir. */
    static List<Step> get(String name, boolean cannon) {
        List<Step> s = cannon ? ALL.get(name + " c") : null;
        return s != null ? s : ALL.get(name + " a");
    }

    public static boolean has(String name, boolean cannon) { return get(name, cannon) != null; }

    static Map<String, List<Step>> all() { return ALL; }

    private static Map<String, List<Step>> load() {
        Map<String, List<Step>> m = new HashMap<>();
        try (InputStream in = Natro.class.getResourceAsStream("natro.txt"); BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            for (String line; (line = r.readLine()) != null; ) {
                if (line.isEmpty() || line.startsWith("#")) continue;
                String[] p = line.split(" ", 3);
                m.put(p[0] + " " + p[1], parse(p[2]));
            }
        } catch (IOException e) { throw new IllegalStateException(e); }
        return m;
    }

    static List<Step> parse(String text) {
        List<Step> out = new ArrayList<>();
        EnumSet<Key> held = EnumSet.noneOf(Key.class);
        for (String t : text.trim().split(" ")) {
            String rest = t.substring(1);
            int times = t.indexOf('*');
            if (t.equals("rampa")) out.add(new Step(Op.RAMP, null, 0, 0));
            else if (t.equals("canon")) out.add(new Step(Op.CANNON, null, 0, 0));
            else if (t.charAt(0) == '+' || t.charAt(0) == '-') {
                Key k = Key.valueOf(rest);
                boolean down = t.charAt(0) == '+';
                if (down ? !held.add(k) : !held.remove(k)) throw new IllegalArgumentException("pulsación repetida: " + t);
                out.add(new Step(down ? Op.DOWN : Op.UP, k, 0, 0));
            } else if (times > 0) out.add(new Step(Op.TAP, Key.valueOf(t.substring(0, times)), Integer.parseInt(t.substring(times + 1)), 0));
            else if (t.charAt(0) == 's') out.add(new Step(Op.SLEEP, null, Integer.parseInt(rest), 0));
            else if (t.charAt(0) == 'a') {
                int minus = rest.endsWith("h") ? rest.indexOf('-') : -1;
                out.add(minus < 0 ? new Step(Op.WALK, null, Double.parseDouble(rest), 0)
                        : new Step(Op.WALK, null, Double.parseDouble(rest.substring(0, minus)), Double.parseDouble(rest.substring(minus, rest.length() - 1))));
            } else throw new IllegalArgumentException("paso no válido: " + t);
        }
        if (!held.isEmpty()) throw new IllegalArgumentException("teclas sin soltar: " + held);
        return Collections.unmodifiableList(out);
    }
}
