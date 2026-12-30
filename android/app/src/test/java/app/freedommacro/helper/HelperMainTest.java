package app.freedommacro.helper;

import static org.junit.Assert.*;

import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import app.freedommacro.core.Look;
import app.freedommacro.input.Key;

public class HelperMainTest {
    private final HelperMain h = new HelperMain("/none");

    @Test public void answersOneLineEvenWhenItFails() {
        assertEquals("ok", h.handle("ping"));
        for (String bad : new String[]{"kd W", "kd NOPE", "open", "open nope", "open uhid", "open uinput", "shot ../../x", "zzz", "", "move a b"}) {
            String r = h.handle(bad);
            assertTrue(bad + " -> " + r, r.startsWith("err ") && !r.contains("\n"));
        }
        assertEquals("ok", h.handle("close"));
    }

    @Test public void onlyOpensRobloxLinks() {
        for (String bad : new String[]{"http://www.roblox.com/games/1", "https://www.roblox.com.malo.es/x", "https://malo.es/https://www.roblox.com/", "file:///data", "https://www.roblox.com/;reboot", "--user"})
            assertEquals("err el enlace del servidor no es de Roblox", h.handle("join " + bad));
        for (String ok : new String[]{"https://www.roblox.com/games/1537690962/Bee-Swarm-Simulator?privateServerLinkCode=123_a-B", "https://www.roblox.com/share?code=ab12&type=Server", "roblox://experiences/start?placeId=1537690962"})
            assertFalse(h.handle("join " + ok).contains("no es de Roblox"));   // aquí no hay Android: falla después
    }

    @Test public void knowsWhetherTheGameIsInFront() throws Exception {
        Path proc = Files.createTempDirectory("proc");
        String[] top = {null};
        Front f = new Front(proc.toFile(), "com.roblox.client", () -> top[0]);
        assertEquals(Look.App.GONE, f.state());
        process(proc, "12", "com.roblox.client:servicio\0", "0");
        assertEquals(Look.App.GONE, f.state());
        process(proc, "34", "com.roblox.client\0\0\0", "0");
        assertEquals(Look.App.FRONT, f.state());
        process(proc, "34", "com.roblox.client\0\0\0", "700\n");
        assertEquals(Look.App.BACK, f.state());
        process(proc, "34", "otra.app\0", "0");   // Android ha dado su número a otra
        assertEquals(Look.App.GONE, f.state());
        process(proc, "56", "com.roblox.client\0", "0\n");
        assertEquals(Look.App.FRONT, f.state());
        top[0] = "otra.app";   // la prioridad aún no ha cambiado, pero manda lo que está arriba
        assertEquals(Look.App.BACK, f.state());
        top[0] = "com.roblox.client";
        assertEquals(Look.App.FRONT, f.state());
    }

    @Test public void releasesHeldKeysWhenAnotherAppComesToFront() throws Exception {
        Path proc = Files.createTempDirectory("proc");
        process(proc, "34", "com.roblox.client\0", "0");
        HelperMain m = new HelperMain("/none", new Front(proc.toFile(), "com.roblox.client", () -> null));
        Set<String> down = ConcurrentHashMap.newKeySet();
        m.backend = new Backend() {
            @Override public void key(Key k, boolean d) { if (d) down.add(k.name()); else down.remove(k.name()); }
            @Override public void mouseMove(int x, int y) { }
            @Override public void mouseLeft(boolean d) { if (d) down.add("click"); else down.remove("click"); }
            @Override public void close() { }
        };
        assertEquals("ok", m.handle("guard"));
        assertEquals("ok", m.handle("kd W"));
        assertEquals("ok", m.handle("md"));
        Thread.sleep(150);
        assertEquals(2, down.size());
        process(proc, "34", "com.roblox.client\0", "700");
        Thread.sleep(300);
        assertTrue(down.toString(), down.isEmpty());
        assertEquals(HelperMain.AWAY, m.handle("kd W"));
        assertEquals("ok", m.handle("ku W"));
        assertTrue(down.isEmpty());
    }

    private static void process(Path proc, String pid, String name, String priority) throws Exception {
        Path d = Files.createDirectories(proc.resolve(pid));
        Files.write(d.resolve("cmdline"), name.getBytes());
        Files.write(d.resolve("oom_score_adj"), priority.getBytes());
    }

    @Test public void quotesPaths() {
        assertEquals("CLASSPATH='/a b/it'\\''s.apk' exec app_process /system/bin app.freedommacro.helper.HelperMain '/lib'", HelperClient.command("/a b/it's.apk", "/lib"));
    }
}
