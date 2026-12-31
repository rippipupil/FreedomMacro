package app.freedommacro.core;

import java.io.IOException;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

import app.freedommacro.input.Key;

/** Un Bee Swarm de mentira con reloj propio: posición, mochila, colmena, máquinas, macetas, resets y desconexiones. */
class SimGame implements Hands, Eyes, Clock {
    static final double SPEED = 28;
    final EnumSet<Key> held = EnumSet.noneOf(Key.class);
    final Map<String, double[]> places = new HashMap<>();
    final Map<Field, Long> planted = new HashMap<>();
    final Map<Pickup, Integer> used = new TreeMap<>();
    final Map<Pickup, Long> usedAt = new HashMap<>();
    final EnumSet<Field> harvested = EnumSet.noneOf(Field.class);
    long now = 1_000_000_000_000L, stopAt, deadUntil, gatheredMs, lastLook;
    double x, y, pack, honey, maxPack, maxDrift;
    int resets, joins, camera, sprinklers, items;
    boolean clicking, converting, connected = true, claimed = true, hud = true, prompts = true;
    /** Dónde está el cañón (null: no hay), dónde se reclama colmena y hacia dónde mira la cámara al entrar. */
    double[] cannon, claim = {100, 0};
    int joinCamera, keyDelay;
    boolean keepsCamera;   // al reaparecer sin colmena, si la cámara se queda como estaba o vuelve a la de entrada
    static final Field FARM = Field.PINE_TREE;   // el campo de los ajustes en todas las pruebas
    long flying;
    Key menu;
    Look.App app = Look.App.FRONT;

    SimGame place(String route, double px, double py) { places.put(route, new double[]{px, py}); return this; }

    /** Ruta recta equivalente a la que grabaría el usuario. */
    static Route routeTo(double px, double py) {
        Route.Recorder r = new Route.Recorder();
        long t = 0;
        r.key(t, py > 0 ? Key.W : Key.S, true);
        r.key(t += Math.round(Math.abs(py) / SPEED * 1000), py > 0 ? Key.W : Key.S, false);
        r.key(t, px > 0 ? Key.D : Key.A, true);
        r.key(t += Math.round(Math.abs(px) / SPEED * 1000), px > 0 ? Key.D : Key.A, false);
        return r.finish(t, SPEED);
    }

    private boolean at(String route, double radius) { double[] p = places.get(route); return p != null && Math.hypot(x - p[0], y - p[1]) <= radius; }
    private boolean atHive() { return claimed && Math.hypot(x, y) < 6; }

    private Field fieldHere() {
        Field best = null;
        double near = Double.MAX_VALUE;
        for (Field f : Field.values()) for (String name : new String[]{f.route(), "maceta." + f}) {
            double[] p = places.get(name);
            if (p == null || Math.abs(x - p[0]) > f.width * 2 || Math.abs(y - p[1]) > f.height * 2) continue;
            double d = Math.hypot(x - p[0], y - p[1]);
            if (d < near) { near = d; best = f; }
        }
        return best;
    }

    @Override public long now() { return now; }

    @Override public void sleep(long ms) throws InterruptedException {
        advance(ms);
        if (stopAt > 0 && now >= stopAt) throw new InterruptedException();
    }

    private boolean atCannon(double radius) { return cannon != null && Math.hypot(x - cannon[0], y - cannon[1]) < radius; }

    private void advance(long ms) {
        for (long left = ms; left > 0; ) {
            long d = Math.min(left, 250);
            left -= d;
            now += d;
            if (!connected || now < deadUntil) continue;
            double vx = (held.contains(Key.D) ? 1 : 0) - (held.contains(Key.A) ? 1 : 0), vy = (held.contains(Key.W) ? 1 : 0) - (held.contains(Key.S) ? 1 : 0);
            double n = Math.hypot(vx, vy);
            double turn = Math.toRadians(camera * 45), step = n == 0 ? 0 : SPEED * d / 1000 / n;   // cada toque de «.» gira la vista 45° a la derecha
            x += (vx * Math.cos(turn) + vy * Math.sin(turn)) * step;
            y += (vy * Math.cos(turn) - vx * Math.sin(turn)) * step;
            Field f = fieldHere();
            if (f != null && clicking) { pack = Math.min(100, pack + d / 6000.0); gatheredMs += d; maxDrift = Math.max(maxDrift, Math.hypot(x - places.get(FARM.route())[0], y - places.get(FARM.route())[1])); }
            if (converting && atHive()) { double c = Math.min(pack, d / 1000.0); pack -= c; honey += c; }
            maxPack = Math.max(maxPack, pack);
        }
    }

    @Override public void key(Key k, boolean down) throws Away {
        if (down && app != Look.App.FRONT) throw new Away();
        advance(keyDelay);
        if (down ? !held.add(k) : !held.remove(k)) throw new IllegalStateException("tecla repetida: " + k + down);
        if (!down || !connected) return;
        if (k == Key.ESC) menu = Key.ESC;
        else if (k == Key.R && menu == Key.ESC) menu = Key.R;
        else if (k == Key.ENTER && menu == Key.R) { menu = null; resets++; x = y = 0; sprinklers = 0; converting = false; deadUntil = now + 6_000; camera = claimed ? resets * 2 % 8 : keepsCamera ? camera : joinCamera; }
        else if (k == Key.PERIOD) camera++;
        else if (k == Key.COMMA) camera--;
        else if (k == Key.E) press();
        else if (k == Key.N1) sprinklers++;
        else if (k == Key.N2) items++;
        else if (k == Key.N5 || k == Key.N6 || k == Key.N7) { Field f = fieldHere(); if (f != null && !planted.containsKey(f)) planted.put(f, now); }
    }

    private void press() {
        if (atHive()) { converting = !converting; return; }
        if (!claimed && Math.hypot(x - claim[0], y - claim[1]) < 6) { claimed = true; x = y = 0; return; }
        if (atCannon(8)) { x = cannon[0]; y = cannon[1]; flying = now; return; }   // el cañón siempre dispara desde el mismo punto
        for (Pickup p : Pickup.values()) if (at(p.route(), 6) && now - usedAt.getOrDefault(p, 0L) >= p.minutes * 60_000L) { usedAt.put(p, now); used.merge(p, 1, Integer::sum); }
        Field f = fieldHere();
        if (f != null && planted.containsKey(f) && now - planted.get(f) > 7 * 3_600_000L) { planted.remove(f); harvested.add(f); }
    }

    @Override public void click(boolean down) throws Away { if (down && app != Look.App.FRONT) throw new Away(); clicking = down; }
    @Override public void releaseAll() { held.clear(); clicking = false; }

    @Override public void join(String link) { joins++; connected = true; app = Look.App.FRONT; claimed = false; pack = pack; x = 100; y = -60; camera = joinCamera; now += 20_000; }

    @Override public Look latest() {
        if (!connected) return new Look(-1, false, 0, app);
        boolean prompt = atHive() || atCannon(8) || !claimed && Math.hypot(x - claim[0], y - claim[1]) < 6;
        for (Pickup p : Pickup.values()) prompt |= at(p.route(), 6);
        Field f = fieldHere();
        prompt |= f != null && planted.containsKey(f) && (at(f.route(), 6) || at("maceta." + f, 6));
        return new Look(hud ? (int) Math.round(pack) : -1, prompts && prompt, 5, app);
    }

    @Override public Look fresh() throws InterruptedException { sleep(400); return latest(); }

    @Override public byte[] view() throws InterruptedException {
        sleep(300);
        byte[] v = new byte[64];
        java.util.Random r = new java.util.Random(camera % 8);
        for (int i = 0; i < v.length; i++) v[i] = (byte) r.nextInt(200);
        return v;
    }

    static Engine.Listener listener(StringBuilder log) {
        return new Engine.Listener() {
            @Override public void status(String t) { }
            @Override public void log(String t) { log.append(t).append('\n'); }
        };
    }
}
