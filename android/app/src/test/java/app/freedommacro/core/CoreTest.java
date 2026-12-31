package app.freedommacro.core;

import static org.junit.Assert.*;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.util.EnumSet;
import java.util.Random;
import java.util.Set;

import app.freedommacro.input.Key;

public class CoreTest {
    private static final long HOUR = 3_600_000L;

    @Test public void patternsReturnToCentreAndStayInside() {
        for (Pattern p : Pattern.values()) for (int span = 8; span <= 100; span += 7) for (int gap = 3; gap <= 40; gap += 4) {
            double x = 0, y = 0, max = 0;
            for (Step s : p.steps(span, gap)) { x += s.x; y += s.y; max = Math.max(max, Math.max(Math.abs(x), Math.abs(y))); }
            assertEquals(p + " " + span + "/" + gap, 0, Math.hypot(x, y), 1e-6);
            assertTrue(p + " se sale: " + max + " de " + span, max <= span / 2.0 + gap + 1e-6);
        }
    }

    /** Con teclas que tardan lo suyo en llegar, una hora de patrón no debe sacar al personaje del campo. */
    @Test public void patternsDoNotDrift() throws Exception {
        for (Pattern p : Pattern.values()) for (int delay : new int[]{2, 20, 120}) {
            if (p == Pattern.QUIETO) continue;
            long[] now = {0};
            double[] pos = {0, 0};
            Set<Key> held = EnumSet.noneOf(Key.class);
            Random random = new Random(7);
            Clock clock = new Clock() {
                @Override public long now() { return now[0]; }
                @Override public void sleep(long ms) {
                    double x = (held.contains(Key.D) ? 1 : 0) - (held.contains(Key.A) ? 1 : 0), y = (held.contains(Key.W) ? 1 : 0) - (held.contains(Key.S) ? 1 : 0), n = Math.max(1, Math.hypot(x, y));
                    pos[0] += x / n * 28 * ms / 1000;
                    pos[1] += y / n * 28 * ms / 1000;
                    now[0] += ms;
                }
            };
            Hands hands = new Hands() {
                @Override public void key(Key k, boolean down) throws IOException {
                    try { clock.sleep(delay / 2 + random.nextInt(delay)); } catch (InterruptedException e) { throw new AssertionError(e); }
                    if (down) held.add(k); else held.remove(k);
                }
                @Override public void click(boolean down) { }
                @Override public void releaseAll() { }
                @Override public void join(String link) { }
            };
            Walker w = new Walker(hands, clock, 28);
            double worst = 0;   // el último paso de cada vuelta aún no está corregido: eso depende del retraso, pero no crece
            while (now[0] < 3_600_000) {
                for (Step s : p.steps(40, 8)) w.step(s);
                worst = Math.max(worst, Math.hypot(pos[0], pos[1]));
            }
            assertTrue(p + " con " + delay + " ms se va " + worst + " studs", worst < 1 + 0.17 * delay);
        }
    }

    @Test public void recorderTrimsThinkingButKeepsFlights() {
        Route.Recorder r = new Route.Recorder();
        r.key(0, Key.W, true);
        r.key(1000, Key.W, false);
        r.key(31_000, Key.E, true);       // 30 s pensando: se recorta
        r.key(31_100, Key.E, false);
        r.key(33_100, Key.SPACE, true);   // 2 s de vuelo: se respeta
        r.key(33_200, Key.SPACE, false);
        Route route = r.finish(36_200, 28);
        assertEquals("28.0;3000;0:+W,1000:-W,200:+E,100:-E,2000:+SPACE,100:-SPACE", route.toString());
        assertEquals(route.toString(), Route.parse(route.toString()).toString());
        assertEquals(6400, route.millis());
    }

    @Test public void recorderReleasesHeldKeys() {
        Route.Recorder r = new Route.Recorder();
        r.key(0, Key.W, true);
        r.key(500, Key.D, true);
        Route route = r.finish(900, 28);
        Route.parse(route.toString());   // no acepta teclas sin soltar
        assertNull(new Route.Recorder().finish(5, 28));
    }

    @Test public void badRoutesAreRejected() {
        for (String s : new String[]{"", "28;0;", "28;0;0:+W", "28;0;0:-W", "28;0;0:+W,99999999:-W", "x;0;0:+W,1:-W", "28;0;0:+NOPE", "28;0;5"})
            assertThrows(s, RuntimeException.class, () -> Route.parse(s));
    }

    @Test public void configSurvivesRestart() throws Exception {
        File f = File.createTempFile("fmacro", ".cfg");
        Config c = new Config(f);
        c.set("campo", Field.BAMBOO);
        c.route("reclamar", SimGame.routeTo(5, 60));
        Config d = new Config(f);
        assertEquals(Field.BAMBOO, d.field());
        assertNotNull(d.route("reclamar"));
        d.set("campo", "BASURA");
        d.set("velocidad", "abc");
        assertEquals(Field.PINE_TREE, d.field());
        assertEquals(28, d.speed(), 0);
        assertTrue(f.delete());
    }

    @Test public void viewIgnoresNight() {
        byte[] day = new byte[99], night = new byte[99], other = new byte[99];
        java.util.Random r = new java.util.Random(1);
        for (int i = 0; i < 99; i++) { int v = r.nextInt(250); day[i] = (byte) v; night[i] = (byte) (v * 0.4); other[i] = (byte) r.nextInt(250); }
        assertTrue(ViewRef.similarity(day, night) > 0.98);
        assertTrue(ViewRef.similarity(day, other) < 0.5);
        assertArrayEquals(day, ViewRef.fromHex(ViewRef.toHex(day)));
    }

    private static Config blueSetup(SimGame g) {
        Config c = new Config(null);
        put(c, g, Field.PINE_TREE.route(), 60, 300);
        put(c, g, Field.BLUE_FLOWER.route(), -200, 150);
        put(c, g, Field.BAMBOO.route(), -300, 400);
        put(c, g, Field.SUNFLOWER.route(), 250, -150);
        put(c, g, Field.MUSHROOM.route(), 300, 60);
        put(c, g, Pickup.WEALTH_CLOCK.route(), -80, -200);
        put(c, g, Pickup.BLUE_BOOSTER.route(), -120, 60);
        c.route("reclamar", SimGame.routeTo(0.001, 60));
        c.set("recoger.WEALTH_CLOCK", true);
        c.set("recoger.BLUE_BOOSTER", true);
        c.set("vista", ViewRef.toHex(view(0)));
        c.set("maceta.0.tipo", PlanterType.BLUE_CLAY);
        c.set("maceta.1.tipo", PlanterType.TACKY);
        c.set("maceta.2.tipo", PlanterType.PESTICIDE);
        c.set("barra.2", 600);
        return c;
    }

    private static byte[] view(int camera) { try { SimGame g = new SimGame(); g.camera = camera; return g.view(); } catch (InterruptedException e) { throw new AssertionError(e); } }
    private static void put(Config c, SimGame g, String route, double x, double y) { g.place(route, x, y); c.route(route, SimGame.routeTo(x, y)); }

    private static String play(SimGame g, Config c, long millis) {
        StringBuilder log = new StringBuilder();
        g.stopAt = g.now + millis;
        new Engine(c, g, g, g, SimGame.listener(log)).run();
        assertTrue("teclas pulsadas al parar: " + g.held, g.held.isEmpty() && !g.clicking);
        return log.toString();
    }

    @Test public void twoDaysOfBlueHive() {
        SimGame g = new SimGame();
        String log = play(g, blueSetup(g), 48 * HOUR);
        assertTrue("farmea " + g.gatheredMs / 60000 + " min\n" + log, g.gatheredMs > 24 * HOUR);
        assertTrue("convierte: " + g.honey, g.honey > 5000);
        assertTrue("mochila llena de más: " + g.maxPack, g.maxPack < 99);
        assertTrue("reloj: " + g.used, g.used.get(Pickup.WEALTH_CLOCK) >= 36);
        assertTrue("booster: " + g.used, g.used.get(Pickup.BLUE_BOOSTER) >= 48);
        assertTrue("macetas en varios campos: " + g.harvested + "\n" + log, g.harvested.size() >= 4);
        assertTrue("objetos: " + g.items, g.items > 100 && g.items <= 288);
        assertTrue("se aleja del centro: " + g.maxDrift, g.maxDrift < 40);
        assertEquals(log, 0, g.joins);
    }

    @Test public void recoversFromDisconnect() {
        SimGame g = new SimGame() {
            @Override public void sleep(long ms) throws InterruptedException {
                super.sleep(ms);
                if (joins == 0 && gatheredMs > 20 * 60_000) connected = false;
            }
        };
        Config c = blueSetup(g);
        g.place("x", 0, 0);
        String log = play(g, c, 4 * HOUR);
        assertEquals(log, 1, g.joins);
        assertTrue(g.claimed && g.gatheredMs > HOUR);
    }

    @Test public void reopensTheGameWhenItCloses() {
        long[] closed = {0}, reopened = {0};
        SimGame g = new SimGame() {
            @Override public void sleep(long ms) throws InterruptedException {
                super.sleep(ms);
                if (joins == 0 && closed[0] == 0 && gatheredMs > 20 * 60_000) { closed[0] = now; app = Look.App.GONE; }
            }
            @Override public void join(String l) { reopened[0] = now; super.join(l); }
        };
        Config c = blueSetup(g);
        String log = play(g, c, 4 * HOUR);
        assertEquals(log, 1, g.joins);
        assertTrue("tarda " + (reopened[0] - closed[0]), reopened[0] - closed[0] < 30_000);
        assertTrue(log, g.gatheredMs > HOUR);
    }

    @Test public void waitsWhileAnotherAppIsInFront() {
        long[] left = {0};
        SimGame g = new SimGame() {
            @Override public void sleep(long ms) throws InterruptedException {
                super.sleep(ms);
                if (left[0] == 0 && gatheredMs > 20 * 60_000) { left[0] = now; app = Look.App.BACK; }
                if (left[0] > 0 && now > left[0] + 100_000) app = Look.App.FRONT;
            }
        };
        String log = play(g, blueSetup(g), 4 * HOUR);
        assertEquals(log, 0, g.joins);
        assertTrue(log, g.gatheredMs > HOUR);
    }

    @Test public void worksWithoutReadingTheScreen() {
        SimGame g = new SimGame();
        g.hud = g.prompts = false;
        String log = play(g, blueSetup(g), 12 * HOUR);
        assertTrue(log, g.gatheredMs > 4 * HOUR && g.honey > 1000 && g.joins == 0 && g.used.get(Pickup.WEALTH_CLOCK) >= 8);
    }

    @Test public void givesUpWhenTheGameNeverComesBack() {
        SimGame g = new SimGame() { @Override public void join(String l) { joins++; now += 1000; } };
        g.connected = false;
        Config c = blueSetup(g);
        String log = play(g, c, 48 * HOUR);
        // Sin haber visto nunca la pantalla no puede distinguir un fallo; no debe entrar en bucle rápido
        assertTrue(log, g.joins <= 6);
    }

    @Test public void stopsAtAnyMomentWithKeysReleased() {
        for (int s = 1; s < 1500; s += 7) { SimGame g = new SimGame(); play(g, blueSetup(g), s * 1000L); }
    }

    @Test public void planterPlannerFillsMissingNectarAndRotates() {
        Config c = blueSetup(new SimGame());
        Planters p = new Planters(c);
        long now = 5_000 * HOUR;
        Field first = p.choose(PlanterType.HYDROPONIC, now);
        assertEquals(Nectar.COMFORTING, first.nectar);
        p.onPlanted(0, first, now);
        assertNotEquals(first, p.choose(PlanterType.TACKY, now));
        assertEquals(-1, p.harvestDue(now + 5 * HOUR));
        assertEquals(0, p.harvestDue(now + 7 * HOUR));
        p.onHarvested(0, now + 7 * HOUR);
        assertTrue(p.nectar(Nectar.COMFORTING, now + 7 * HOUR) > 25);
        assertEquals(0, p.nectar(Nectar.COMFORTING, now + 40 * HOUR), 0.01);
        assertNotEquals(first, p.choose(PlanterType.HYDROPONIC, now + 7 * HOUR));
        assertNull(new Planters(new Config(null)).choose(PlanterType.PETAL, now));
        assertEquals(EnumSet.allOf(Nectar.class).size(), 5);
    }
}
