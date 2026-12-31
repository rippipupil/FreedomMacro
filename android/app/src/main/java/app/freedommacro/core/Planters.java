package app.freedommacro.core;

import java.util.ArrayList;
import java.util.List;

/** Decide qué maceta va en qué campo para llenar los néctares, y recuerda cuáles están creciendo. */
public final class Planters {
    public static final int SLOTS = 3;
    private static final long HOUR = 3_600_000L;

    private final Config c;

    public Planters(Config c) { this.c = c; }

    /** Tipo de la maceta del hueco, o null si está apagado. */
    public PlanterType type(int slot) {
        String s = c.get("maceta." + slot + ".tipo", "");
        try { return s.isEmpty() ? null : PlanterType.valueOf(s); } catch (IllegalArgumentException e) { return null; }
    }

    public int key(int slot) { return Math.max(1, Math.min(7, c.num("maceta." + slot + ".tecla", slot + 5))); }

    /** Dónde está plantada, o null si el hueco está libre. */
    public Field planted(int slot) {
        String s = c.get("maceta." + slot + ".campo", "");
        try { return s.isEmpty() ? null : Field.valueOf(s); } catch (IllegalArgumentException e) { return null; }
    }

    /** Por dónde se fue a plantarla. Las de la 0.2, que no lo guardaba, se plantaron siempre por la ruta grabada del campo. */
    public String routeTo(int slot) { return c.get("maceta." + slot + ".ruta", planted(slot).route()); }

    public long readyAt(int slot) { return c.time("maceta." + slot + ".lista"); }

    public int harvestDue(long now) {
        for (int i = 0; i < SLOTS; i++) if (planted(i) != null && readyAt(i) <= now) return i;
        return -1;
    }

    public int emptySlot(long now) {
        for (int i = 0; i < SLOTS; i++) if (type(i) != null && planted(i) == null && c.time("maceta." + i + ".espera") <= now) return i;
        return -1;
    }

    /** Néctar estimado (0-100). Se gasta el 100 % en 24 h; es un cálculo propio, no lo que marca el juego. */
    public double nectar(Nectar n, long now) {
        double at = Double.parseDouble(c.get("nectar." + n + ".valor", "0"));
        return Math.max(0, at - (now - c.time("nectar." + n + ".hora")) / (double) HOUR / 24 * 100);
    }

    /** El mejor campo para esa maceta entre los que se puede llegar, o null. */
    public Field choose(PlanterType type, long now) {
        List<Field> busy = new ArrayList<>();
        double[] coming = new double[Nectar.values().length];   // lo que darán las que ya están creciendo
        for (int i = 0; i < SLOTS; i++) {
            Field f = planted(i);
            if (f == null) continue;
            busy.add(f);
            if (type(i) != null) coming[f.nectar.ordinal()] += gain(type(i), f.nectar);
        }
        Field best = null;
        double bestScore = Double.NEGATIVE_INFINITY;
        for (Field f : Field.values()) {
            if (busy.contains(f) || f.bees > c.bees() || !c.reachable(c.planterRoute(f))) continue;
            double missing = c.target(f.nectar) - nectar(f.nectar, now) - coming[f.nectar.ordinal()];
            double score = missing * type.multiplier(f.nectar);
            long since = now - c.time("cosecha." + f);
            if (since < 24 * HOUR) score -= 40 * (1 - since / (24.0 * HOUR));   // el campo sigue degradado
            if (score > bestScore) { bestScore = score; best = f; }
        }
        return best;
    }

    private static double gain(PlanterType t, Nectar n) { return t.hours / 24.0 * 100 * t.multiplier(n); }

    public void onPlanted(int slot, Field f, long now) {
        c.set("maceta." + slot + ".campo", f);
        c.set("maceta." + slot + ".ruta", c.planterRoute(f));
        c.set("maceta." + slot + ".lista", now + Math.round(type(slot).hours * HOUR * 1.05));
    }

    public void onHarvested(int slot, long now) {
        Field f = planted(slot);
        PlanterType t = type(slot);
        if (f != null) {
            double v = Math.min(100, nectar(f.nectar, now) + (t == null ? 0 : gain(t, f.nectar)));
            c.set("nectar." + f.nectar + ".valor", v);
            c.set("nectar." + f.nectar + ".hora", now);
            c.set("cosecha." + f, now);
        }
        forget(slot);
    }

    public void postponeHarvest(int slot, long until) { c.set("maceta." + slot + ".lista", until); }
    public void postponePlanting(int slot, long until) { c.set("maceta." + slot + ".espera", until); }

    /** El hueco vuelve a estar libre (también desde los ajustes, si se recoge la maceta a mano). */
    public void forget(int slot) { for (String k : new String[]{"campo", "lista", "ruta"}) c.set("maceta." + slot + "." + k, null); }
}
