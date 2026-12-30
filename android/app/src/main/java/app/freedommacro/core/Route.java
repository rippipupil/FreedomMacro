package app.freedommacro.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;

import app.freedommacro.input.Key;

/** Una ruta grabada: pulsaciones con el tiempo entre ellas. Texto: «velocidad;espera final;ms:+W,ms:-W,…». */
public final class Route {
    public static final class Event {
        public final int wait;
        public final Key key;
        public final boolean down;

        Event(int wait, Key key, boolean down) { this.wait = wait; this.key = key; this.down = down; }
    }

    private static final int MAX_WAIT = 60_000, IDLE = 200, IDLE_AFTER_ACTION = 8_000;

    public final double speed;
    /** Espera al acabar, en ms: por ejemplo, lo que falta para aterrizar. */
    public final int tail;
    public final List<Event> events;

    private Route(double speed, int tail, List<Event> events) { this.speed = speed; this.tail = tail; this.events = Collections.unmodifiableList(events); }

    public int millis() { int t = tail; for (Event e : events) t += e.wait; return t; }

    public static Route parse(String text) {
        String[] p = text.trim().split(";", 3);
        if (p.length != 3 || p[2].isEmpty()) throw new IllegalArgumentException("ruta vacía o incompleta");
        List<Event> out = new ArrayList<>();
        EnumSet<Key> held = EnumSet.noneOf(Key.class);
        for (String s : p[2].split(",")) {
            int c = s.indexOf(':');
            if (c < 1 || s.length() < c + 3 || "+-".indexOf(s.charAt(c + 1)) < 0) throw new IllegalArgumentException("paso no válido: " + s);
            int wait = Integer.parseInt(s.substring(0, c).trim());
            if (wait < 0 || wait > MAX_WAIT) throw new IllegalArgumentException("espera no válida: " + wait);
            Key k = Key.valueOf(s.substring(c + 2));
            boolean down = s.charAt(c + 1) == '+';
            if (down ? !held.add(k) : !held.remove(k)) throw new IllegalArgumentException("pulsación repetida: " + s);
            out.add(new Event(wait, k, down));
        }
        if (!held.isEmpty()) throw new IllegalArgumentException("teclas sin soltar: " + held);
        double speed = Double.parseDouble(p[0]);
        if (!(speed > 0 && speed < 200)) throw new IllegalArgumentException("velocidad no válida");
        int tail = Integer.parseInt(p[1]);
        if (tail < 0 || tail > MAX_WAIT) throw new IllegalArgumentException("espera final no válida");
        return new Route(speed, tail, out);
    }

    @Override public String toString() {
        StringBuilder b = new StringBuilder().append(speed).append(';').append(tail).append(';');
        for (Event e : events) b.append(b.charAt(b.length() - 1) == ';' ? "" : ",").append(e.wait).append(e.down ? ":+" : ":-").append(e.key);
        return b.toString();
    }

    /** Graba lo que se pulsa y recorta las pausas para pensar. Tras E o saltar respeta la espera: puede ser un vuelo. */
    public static final class Recorder {
        private final List<Event> out = new ArrayList<>();
        private final EnumSet<Key> held = EnumSet.noneOf(Key.class);
        private long last = -1;
        private boolean action;

        public synchronized void key(long now, Key key, boolean down) {
            if (down ? !held.add(key) : !held.remove(key)) return;
            boolean idle = held.isEmpty() || (down && held.size() == 1);
            int wait = last < 0 ? 0 : (int) Math.min(now - last, MAX_WAIT);
            if (down && idle) wait = Math.min(wait, action ? IDLE_AFTER_ACTION : IDLE);
            out.add(new Event(wait, key, down));
            last = now;
            if (down) action = key == Key.E || key == Key.SPACE;
        }

        public synchronized Route finish(long now, double speed) {
            for (Key k : EnumSet.copyOf(held)) key(now, k, false);
            int tail = action ? (int) Math.min(now - last, IDLE_AFTER_ACTION) : 0;
            return out.isEmpty() ? null : new Route(speed, tail, new ArrayList<>(out));
        }
    }
}
