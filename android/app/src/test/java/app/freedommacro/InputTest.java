package app.freedommacro;

import static org.junit.Assert.*;

import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

import app.freedommacro.helper.RawScreen;
import app.freedommacro.input.*;

public class InputTest {
    /** Recorre el descriptor como lo hace el núcleo y suma los bits de entrada de cada informe. */
    @Test public void descriptorMatchesReports() {
        byte[] d = HidReports.DESCRIPTOR;
        int depth = 0, size = 0, count = 0, id = 0;
        int[] bits = new int[3];
        for (int i = 0; i < d.length; ) {
            int h = d[i] & 255, n = (h & 3) == 3 ? 4 : h & 3, v = n == 0 ? 0 : d[i + 1] & 255;
            switch (h & 0xFC) {
                case 0xA0: depth++; break;
                case 0xC0: depth--; break;
                case 0x74: size = v; break;
                case 0x94: count = v; break;
                case 0x84: id = v; break;
                case 0x80: bits[id] += size * count; break;
                default: break;
            }
            i += 1 + n;
        }
        assertEquals(0, depth);
        assertEquals(bits[1], (HidReports.keyboard(EnumSet.noneOf(Key.class)).length - 1) * 8);
        assertEquals(bits[2], (HidReports.mouse(0, 0, 0, 0).length - 1) * 8);
    }

    @Test public void keyboardReportHoldsSeveralKeys() {
        assertArrayEquals(new byte[]{1, 2, 0, 0x1A, 0x04, 0, 0, 0, 0}, HidReports.keyboard(EnumSet.of(Key.W, Key.A, Key.SHIFT)));
        assertArrayEquals(new byte[9 - 1], java.util.Arrays.copyOfRange(HidReports.keyboard(EnumSet.noneOf(Key.class)), 1, 9));
        assertEquals(9, HidReports.keyboard(EnumSet.allOf(Key.class)).length);
    }

    @Test public void mouseIsClamped() { assertArrayEquals(new byte[]{2, 1, 127, -127, 0}, HidReports.mouse(1, 900, -900, 0)); }

    @Test public void keyCodesAreUnique() {
        Set<Integer> hid = new HashSet<>(), linux = new HashSet<>(), android = new HashSet<>();
        for (Key k : Key.values()) assertTrue(k.name(), hid.add(k.hid) & linux.add(k.linux) & android.add(k.android));
    }

    @Test public void androidCodesMatchPlatform() throws Exception {
        for (Key k : Key.values()) {
            String n = k == Key.SHIFT ? "SHIFT_LEFT" : k == Key.ESC ? "ESCAPE" : k.name().matches("N\\d") ? k.name().substring(1)
                    : k.name().matches("LEFT|RIGHT|UP|DOWN") ? "DPAD_" + k.name() : k.name();
            assertEquals(k.name(), android.view.KeyEvent.class.getField("KEYCODE_" + n).getInt(null), k.android);
        }
    }

    @Test public void uhidLayout() {
        ByteBuffer c = ByteBuffer.wrap(UhidEvents.create("X", HidReports.DESCRIPTOR)).order(ByteOrder.nativeOrder());
        assertEquals(4376, c.capacity());   // sizeof(type) + sizeof(struct uhid_create2_req)
        assertEquals(11, c.getInt(0));
        assertEquals('X', c.get(4));
        assertEquals(HidReports.DESCRIPTOR.length, c.getShort(260));
        assertEquals(HidReports.DESCRIPTOR[0], c.get(280));
        assertArrayEquals(new byte[]{12, 0, 0, 0, 2, 0, 7, 8}, UhidEvents.input(new byte[]{7, 8}));
    }

    @Test public void screenDifference() throws Exception {
        RawScreen dark = screen(100, 50, 12, 0), light = screen(100, 50, 16, 200);
        assertTrue(dark.isBlack());
        assertFalse(light.isBlack());
        assertEquals(0, light.changedPercent(screen(100, 50, 12, 200)));
        assertEquals(100, light.changedPercent(dark));
        assertThrows(java.io.IOException.class, () -> new RawScreen(new byte[40]));
    }

    private static RawScreen screen(int w, int h, int header, int value) throws Exception {
        byte[] d = new byte[header + w * h * 4];
        java.util.Arrays.fill(d, header, d.length, (byte) value);
        ByteBuffer.wrap(d).order(ByteOrder.LITTLE_ENDIAN).putInt(w).putInt(h).putInt(1);
        return new RawScreen(d);
    }
}
