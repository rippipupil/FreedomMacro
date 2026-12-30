package app.freedommacro.helper;

import static org.junit.Assert.*;

import org.junit.Test;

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

    @Test public void quotesPaths() {
        assertEquals("CLASSPATH='/a b/it'\\''s.apk' exec app_process /system/bin app.freedommacro.helper.HelperMain '/lib'", HelperClient.command("/a b/it's.apk", "/lib"));
    }
}
