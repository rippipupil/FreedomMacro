package app.freedommacro.helper;

import static org.junit.Assert.*;

import org.junit.Test;

import java.io.File;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.util.Random;

public class VisionTest {
    /** Dibuja una pantalla con el aspecto medido en capturas reales del juego en móvil. */
    private static final class Canvas {
        final int w, h;
        final byte[] d;

        Canvas(int w, int h, long seed) {
            this.w = w;
            this.h = h;
            d = new byte[16 + w * h * 4];
            ByteBuffer.wrap(d).order(ByteOrder.LITTLE_ENDIAN).putInt(w).putInt(h).putInt(1);
            Random r = new Random(seed);
            for (int y = 0; y < h; y += 12) for (int x = 0; x < w; x += 12) rect(x, y, 12, 12, r.nextInt(200) << 16 | r.nextInt(200) << 8 | r.nextInt(200));
        }

        void rect(double x, double y, double rw, double rh, int c) {
            for (int j = (int) y; j < Math.min(h, (int) (y + rh)); j++) for (int i = (int) x; i < Math.min(w, (int) (x + rw)); i++) {
                int k = 16 + (j * w + i) * 4;
                d[k] = (byte) (c >> 16);
                d[k + 1] = (byte) (c >> 8);
                d[k + 2] = (byte) c;
            }
        }

        Canvas hud(double fill, int color) {
            double u = h / 738.0, cx = w / 2.0;
            for (int side = 0; side < 2; side++) {
                double x = side == 0 ? cx - 340 * u : cx;
                rect(x, 42 * u, 352 * u - (side == 0 ? 14 * u : 0), 42 * u, 0xDCDCDC);
                rect(x + 85 * u, 46 * u, 251 * u, 34 * u, 0x696967);
                if (side == 1) rect(x + 85 * u, 46 * u, 251 * u * fill, 34 * u, color);
                for (int i = 0; i < 14; i++) rect(x + (92 + i * 11) * u, 57 * u, 6 * u, 12 * u, 0xF4F0E8);
            }
            return this;
        }

        Canvas prompt(int color) {
            double u = h / 738.0, cx = w / 2.0;
            rect(cx - 140 * u, 120 * u, 78 * u, 66 * u, 0xF0F0F0);
            rect(cx - 62 * u, 120 * u, 200 * u, 66 * u, color);
            for (int i = 0; i < 12; i++) rect(cx + (-50 + i * 14) * u, 142 * u, 7 * u, 18 * u, 0xFFFFFF);
            return this;
        }

        RawScreen done() throws Exception { return new RawScreen(d); }
    }

    private static final int[][] SIZES = {{1600, 738}, {1280, 720}, {960, 540}, {1920, 1080}, {2340, 1080}};

    @Test public void readsTheBackpackAtAnyResolution() throws Exception {
        for (int[] s : SIZES) for (int pct = 0; pct <= 100; pct += 5) {
            int color = pct > 90 ? 0xE8402C : pct > 60 ? 0xD9C04A : 0x5DD673;
            int got = Vision.pack(new Canvas(s[0], s[1], pct).hud(pct / 100.0, color).done());
            assertEquals(s[0] + "x" + s[1] + " al " + pct, pct, got, 2);
        }
    }

    @Test public void doesNotInventAHud() throws Exception {
        for (int[] s : SIZES) for (int i = 0; i < 6; i++) {
            RawScreen r = new Canvas(s[0], s[1], i).done();
            assertEquals(-1, Vision.pack(r));
            assertFalse(Vision.prompt(r));
        }
    }

    @Test public void seesPrompts() throws Exception {
        for (int[] s : SIZES) {
            assertTrue(Vision.prompt(new Canvas(s[0], s[1], 1).hud(.3, 0x5DD673).prompt(0x4C64B8).done()));
            assertTrue(Vision.prompt(new Canvas(s[0], s[1], 1).hud(.3, 0x5DD673).prompt(0xC83232).done()));
            assertFalse(Vision.prompt(new Canvas(s[0], s[1], 1).hud(.3, 0x5DD673).done()));
        }
    }

    /** Capturas de verdad que no están en el repositorio: se indican con la variable FM_SHOTS. */
    @Test public void realShots() throws Exception {
        String dir = System.getenv("FM_SHOTS");
        org.junit.Assume.assumeNotNull(dir);
        File[] files = new File(dir).listFiles((d, n) -> n.endsWith(".raw"));
        java.util.Arrays.sort(files);
        for (File f : files) {
            RawScreen s = new RawScreen(Files.readAllBytes(f.toPath()));
            String[] want = f.getName().replace(".raw", "").split("_");   // nombre_mochila_aviso
            System.out.println(f.getName() + " -> mochila " + Vision.pack(s) + ", aviso " + Vision.prompt(s));
            assertTrue(f.getName() + ": no encuentra la barra", Vision.pack(s) >= 0);
            assertEquals(f.getName(), Integer.parseInt(want[1]), Vision.pack(s), 2);
            assertEquals(f.getName(), want[2].equals("si"), Vision.prompt(s));
        }
    }
}
