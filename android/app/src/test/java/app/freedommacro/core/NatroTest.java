package app.freedommacro.core;

import static org.junit.Assert.*;

import org.junit.Test;

import java.util.List;
import java.util.Map;

import app.freedommacro.input.Key;

public class NatroTest {
    private static final long HOUR = 3_600_000L;
    private static final int BACK = 4;   // Natro mira hacia la colmena; la vista guardada, al revés

    /** Dónde acaba una ruta hecha con tiempos exactos: {x, y, giro}. Escrito aparte de Guide para poder compararlos. */
    private static double[] ideal(String name, boolean cannon, int slot, double[] cannonAt) {
        double x = 0, y = 0;
        int cam = BACK;
        java.util.EnumSet<Key> held = java.util.EnumSet.noneOf(Key.class);
        for (Natro.Step s : Natro.get(name, cannon)) {
            double studs = 0;
            switch (s.op) {
                case DOWN: held.add(s.key); break;
                case UP: held.remove(s.key); break;
                case TAP: cam += s.key == Key.PERIOD ? (int) s.n : s.key == Key.COMMA ? -(int) s.n : 0; break;
                case SLEEP: studs = SimGame.SPEED * s.n / 1000; break;
                case WALK: studs = 4 * (s.n + s.perSlot * slot); break;
                case RAMP: y -= 20; x -= 4 * (9.2 * slot - 4); break;   // de frente y a la derecha, mirando hacia -y
                case CANNON: x = cannonAt[0]; y = cannonAt[1]; break;
            }
            double vx = (held.contains(Key.D) ? 1 : 0) - (held.contains(Key.A) ? 1 : 0), vy = (held.contains(Key.W) ? 1 : 0) - (held.contains(Key.S) ? 1 : 0), n = Math.max(1, Math.hypot(vx, vy)), a = Math.toRadians(cam * 45);
            x += (vx * Math.cos(a) + vy * Math.sin(a)) / n * studs;
            y += (vy * Math.cos(a) - vx * Math.sin(a)) / n * studs;
        }
        return new double[]{x, y, Math.floorMod(cam, 8)};
    }

    private static double[] cannonFor(int slot) { return new double[]{-4 * (9.2 * slot - 4) - 60, -26}; }

    private static Config setup(SimGame g, int slot, boolean cannon) {
        Config c = new Config(null);
        try { c.set("vista", ViewRef.toHex(new SimGame().view())); } catch (InterruptedException e) { throw new AssertionError(e); }
        c.set("hueco", slot);
        c.set("abejas", 35);
        c.set("andando", !cannon);
        g.cannon = cannonFor(slot);
        place(g, slot, cannon);
        for (Pickup p : Pickup.values()) c.set("recoger." + p, true);
        return c;
    }

    private static void place(SimGame g, int slot, boolean cannon) {
        for (String key : Natro.all().keySet()) {
            String name = key.substring(0, key.length() - 2);
            if (name.startsWith("hueco") || Natro.get(name, cannon) == null) continue;
            double[] p = ideal(name, cannon, slot, g.cannon);
            g.place(name, p[0], p[1]);
        }
    }

    private static String play(SimGame g, Config c, long millis) {
        StringBuilder log = new StringBuilder();
        g.stopAt = g.now + millis;
        new Engine(c, g, g, g, SimGame.listener(log)).run();
        assertTrue(g.held.isEmpty() && !g.clicking);
        return log.toString();
    }

    @Test public void everyPlaceHasARoute() {
        for (Field f : Field.values()) for (boolean cannon : new boolean[]{false, true}) {
            assertTrue(f + "", Natro.has(f.route(), cannon));
            assertTrue(f + "", Natro.has("maceta." + f, cannon));
        }
        for (Pickup p : Pickup.values()) { assertTrue(p + "", Natro.has(p.route(), true)); assertEquals(p != Pickup.ROYAL_JELLY, Natro.has(p.route(), false)); }
        for (int i = 1; i <= 6; i++) assertTrue(Natro.has("hueco." + i, false));
        for (Map.Entry<String, List<Natro.Step>> e : Natro.all().entrySet()) if (e.getKey().endsWith(" a"))
            for (Natro.Step s : e.getValue()) assertNotEquals(e.getKey(), Natro.Op.CANNON, s.op);
    }

    /** Todas las rutas, desde todas las colmenas y con teclas lentas, acaban donde dicen las medidas de Natro. */
    @Test public void routesEndWhereNatroSays() throws Exception {
        for (int delay : new int[]{0, 15, 50}) {
            double worst = 0;
            String which = "";
            for (String key : Natro.all().keySet()) for (int slot = 1; slot <= 6; slot++) {
                boolean cannon = key.endsWith(" c");
                String name = key.substring(0, key.length() - 2);
                SimGame g = new SimGame();
                g.keyDelay = delay;
                g.cannon = cannonFor(slot);
                new Guide(g, g, g, SimGame.SPEED).fromHive(Natro.get(name, cannon), slot);
                double[] p = ideal(name, cannon, slot, g.cannon);
                assertEquals(key, (int) p[2], Math.floorMod(g.camera, 8));
                assertTrue(g.held.isEmpty());
                double d = Math.hypot(g.x - p[0], g.y - p[1]);
                if (d > worst) { worst = d; which = key + " desde " + slot; }
            }
            System.out.println("retraso " + delay + " ms: peor " + worst + " studs, " + which);
            assertTrue(which + " a " + worst + " studs", worst < 4 + 0.2 * delay);
        }
    }

    @Test public void aDayWithNatroRoutesOnly() {
        for (boolean cannon : new boolean[]{true, false}) {
            SimGame g = new SimGame();
            Config c = setup(g, 3, cannon);
            c.set("maceta.0.tipo", PlanterType.BLUE_CLAY);
            c.set("maceta.1.tipo", PlanterType.TACKY);
            assertNull(Engine.missing(c));
            String log = play(g, c, 24 * HOUR);
            assertTrue(log, g.gatheredMs > 8 * HOUR);
            assertTrue(log, g.harvested.size() >= 2);
            for (Pickup p : Pickup.values()) assertEquals(p + "\n" + log, cannon || p != Pickup.ROYAL_JELLY, g.used.containsKey(p));
            assertTrue("se aleja " + g.maxDrift, g.maxDrift < 45);
            assertEquals(log, 0, g.joins);
        }
    }

    @Test public void walksWhenTheCannonIsNotThere() {
        SimGame g = new SimGame();
        Config c = setup(g, 5, true);
        place(g, 5, false);
        g.places.remove(Pickup.ROYAL_JELLY.route());
        g.cannon = null;
        String log = play(g, c, 6 * HOUR);
        assertTrue(log, log.contains("voy andando") && log.contains("siempre andando"));
        assertTrue(log, g.gatheredMs > HOUR && g.used.containsKey(Pickup.WEALTH_CLOCK) && g.joins == 0);
    }

    /** Al volver a entrar: la colmena de siempre está ocupada y la cámara puede mirar a cualquiera de los dos lados. */
    @Test public void claimsAFreeHive() {
        for (int camera : new int[]{0, BACK}) for (boolean keeps : new boolean[]{false, true}) for (int free = 1; free <= 6; free++) {
            boolean[] dropped = {false};
            SimGame g = new SimGame() {
                @Override public void sleep(long ms) throws InterruptedException {
                    super.sleep(ms);
                    if (!dropped[0] && gatheredMs > 60_000) { dropped[0] = true; connected = false; }
                }
                @Override public void join(String l) { super.join(l); x = y = 0; }
            };
            g.joinCamera = camera;
            g.keepsCamera = keeps;
            Config c = setup(g, 2, false);
            for (Pickup p : Pickup.values()) c.set("recoger." + p, false);
            g.claim = ideal("hueco." + free, false, free, null);
            String log = play(g, c, HOUR);
            assertTrue("libre " + free + "\n" + log, g.claimed);
            assertEquals(log, 1, g.joins);
            assertEquals(log, free, c.slot());
        }
    }

    @Test public void saysWhatIsMissing() {
        Config c = new Config(null);
        c.set("vista", "00");
        assertTrue(Engine.missing(c).contains("colmena"));
        assertFalse(c.reachable(Field.PINE_TREE.route()));
        assertNull(new Planters(c).choose(PlanterType.PETAL, 0));
        c.set("hueco", 2);
        assertNull(Engine.missing(c));
        c.set("abejas", 9);
        assertTrue(Engine.missing(c).contains("15 abejas"));
        assertFalse(c.cannon());
        for (PlanterType t : PlanterType.values()) assertTrue(new Planters(c).choose(t, 0).bees <= 9);
        c.route(Field.PINE_TREE.route(), SimGame.routeTo(5, 50));
        assertNull("la grabada manda", Engine.missing(c));
        c.set("velocidad", "33,5");
        assertEquals(33.5, c.speed(), 0);
        c.set("hueco", 7);
        assertEquals(0, c.slot());
    }
}
