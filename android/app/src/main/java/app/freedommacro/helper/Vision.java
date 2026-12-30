package app.freedommacro.helper;

import java.util.HashMap;
import java.util.Map;

/**
 * Lee la interfaz del juego por su forma y sus colores, sin imágenes de referencia ni posiciones fijas: así vale para
 * cualquier resolución y aguanta mejor los cambios del juego.
 */
public final class Vision {
    private Vision() { }

    /**
     * Mochila de 0 a 100, o -1 si no se encuentra. La barra «Pollen» está arriba, a la derecha del centro: una franja
     * gris entre bordes blancos que se rellena de color desde la izquierda.
     */
    public static int pack(RawScreen s) {
        Map<Long, int[]> bars = new HashMap<>();   // (inicio, fin) -> {filas que coinciden, suma del relleno}
        int minLen = s.width / 10, maxLen = s.width * 2 / 5, border = Math.max(4, s.width / 100), blur = Math.max(2, s.width / 160);   // blur: borde difuminado por el vídeo comprimido
        for (int y = 0; y < s.height / 5; y++) {
            int white = 0;
            for (int x = s.width * 45 / 100; x < s.width; x++) {
                int c = s.rgb(x, y);
                if (white(c)) { white++; continue; }
                int skip = 0;
                while (white >= border && skip < blur && x + 1 < s.width && !white(c) && !grey(c) && !vivid(c)) { c = s.rgb(++x, y); skip++; }
                if (white < border || !(grey(c) || vivid(c))) { white = 0; continue; }
                int x0 = x, fill = 0;
                boolean filling = true;
                while (x < s.width) {
                    c = s.rgb(x, y);
                    if (vivid(c)) { if (filling) fill = x - x0 + 1; else if (x - x0 - fill > 3) break; }
                    else if (grey(c)) filling = false;
                    else if (white(c) || x - x0 - fill > 3 || !filling) break;   // el borde del relleno puede ser una mezcla
                    x++;
                }
                int len = x - x0;
                int edge = x;
                while (edge < x + blur && edge < s.width - 1 && !white(s.rgb(edge, y))) edge++;
                boolean closed = edge < s.width - border;
                for (int k = 1; closed && k <= border / 2; k++) closed = white(s.rgb(edge + k, y));
                if (closed && len >= minLen && len <= maxLen && x0 > s.width / 2) {
                    int[] v = null;
                    for (Map.Entry<Long, int[]> e : bars.entrySet())
                        if (Math.abs((e.getKey() >> 32) - x0) <= blur && Math.abs((int) (long) e.getKey() - x) <= blur) v = e.getValue();
                    if (v == null) bars.put((long) x0 << 32 | x, v = new int[2]);
                    v[0]++;
                    v[1] += 100 * fill / len;
                }
                white = 0;
            }
        }
        int[] best = null;
        for (int[] v : bars.values()) if (best == null || v[0] > best[0]) best = v;
        return best == null || best[0] < Math.max(3, s.height / 240) ? -1 : Math.min(100, best[1] / best[0]);
    }

    /** ¿Hay un aviso de acción? Es una etiqueta azul (o roja, si no se puede usar) pegada a un recuadro blanco con la tecla. */
    public static boolean prompt(RawScreen s) {
        Map<Integer, Integer> starts = new HashMap<>();
        int box = Math.max(6, s.width * 3 / 100), minLen = s.width * 7 / 100, need = Math.max(4, s.height * 2 / 100);
        for (int y = s.height / 10; y < s.height * 35 / 100; y++) {
            int white = 0;
            for (int x = s.width / 4; x < s.width * 3 / 4; x++) {
                int c = s.rgb(x, y);
                if (white(c)) { white++; continue; }
                int w = white;
                white = 0;
                if (w < box) continue;
                boolean blue = false, red = false;
                int x0 = x, gap = -s.width / 110;
                for (int k = 0; k < Math.max(6, s.width / 110) && x + k < s.width && !blue && !red; k++) { c = s.rgb(x + k, y); blue = label(c); red = blocked(c); }   // borde suavizado
                if (!blue && !red) continue;
                int end = x;
                for (; x < s.width * 4 / 5 && gap <= 6; x++) {
                    c = s.rgb(x, y);
                    if (blue ? label(c) : blocked(c)) { gap = 0; end = x; } else gap++;
                }
                if (end - x0 < minLen || end - x0 > s.width * 45 / 100) continue;
                int key = x0 / 6;
                starts.merge(key, 1, Integer::sum);
                if (starts.get(key) + starts.getOrDefault(key - 1, 0) + starts.getOrDefault(key + 1, 0) >= need) return true;
            }
        }
        return false;
    }

    /** Miniatura en color de la vista, sin la interfaz de arriba y abajo ni el lado derecho, donde va el panel. */
    public static byte[] view(RawScreen s) {
        int cols = 24, rows = 12, n = 0;
        byte[] out = new byte[cols * rows * 3];
        double x0 = s.width * 0.05, y0 = s.height * 0.34, w = s.width * 0.65 / cols, h = s.height * 0.42 / rows;
        for (int r = 0; r < rows; r++) for (int c = 0; c < cols; c++) {
            int[] sum = new int[3];
            int count = 0;
            for (int j = 0; j < 6; j++) for (int i = 0; i < 6; i++) {
                int p = s.rgb((int) (x0 + (c + (i + .5) / 6) * w), (int) (y0 + (r + (j + .5) / 6) * h));
                sum[0] += p >> 16;
                sum[1] += p >> 8 & 255;
                sum[2] += p & 255;
                count++;
            }
            for (int k = 0; k < 3; k++) out[n++] = (byte) (sum[k] / count);
        }
        return out;
    }

    private static int r(int c) { return c >> 16; }
    private static int g(int c) { return c >> 8 & 255; }
    private static int b(int c) { return c & 255; }
    private static int spread(int c) { return Math.max(r(c), Math.max(g(c), b(c))) - Math.min(r(c), Math.min(g(c), b(c))); }

    // Los fondos del juego son algo transparentes, de ahí los márgenes
    static boolean white(int c) { return Math.min(r(c), Math.min(g(c), b(c))) >= 170 && spread(c) <= 65; }
    static boolean grey(int c) { return spread(c) <= 45 && g(c) >= 45 && g(c) <= 150; }
    static boolean vivid(int c) { return spread(c) >= 75; }
    static boolean label(int c) { return b(c) >= 140 && b(c) - r(c) >= 70 && b(c) - g(c) >= 40; }
    static boolean blocked(int c) { return r(c) >= 160 && r(c) - g(c) >= 80 && r(c) - b(c) >= 80; }
}
