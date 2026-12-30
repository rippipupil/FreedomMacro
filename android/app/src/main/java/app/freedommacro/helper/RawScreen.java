package app.freedommacro.helper;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/** Una captura en el formato crudo de «screencap»: ancho, alto, formato (y espacio de color desde Android 9) y RGBA. */
public final class RawScreen {
    public final int width, height;
    private final byte[] data;
    private final int offset;

    public RawScreen(byte[] data) throws IOException {
        if (data.length < 16) throw new IOException("captura vacía");
        ByteBuffer b = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
        width = b.getInt(0);
        height = b.getInt(4);
        long pixels = (long) width * height * 4;
        if (width <= 0 || height <= 0 || (data.length != pixels + 12 && data.length != pixels + 16))
            throw new IOException("captura con formato desconocido (" + width + "x" + height + ", " + data.length + " bytes)");
        offset = (int) (data.length - pixels);
        this.data = data;
    }

    /** Color 0xRRGGBB. */
    public int rgb(int x, int y) {
        int i = offset + (y * width + x) * 4;
        return (data[i] & 255) << 16 | (data[i + 1] & 255) << 8 | (data[i + 2] & 255);
    }

    /** Porcentaje de puntos que cambian entre dos capturas, mirando el 60 % central (sin botones ni barras). */
    public int changedPercent(RawScreen other) {
        if (other.width != width || other.height != height) return 100;
        int total = 0, changed = 0;
        for (int y = height / 5; y < height * 4 / 5; y += 4)
            for (int x = width / 5; x < width * 4 / 5; x += 4) {
                total++;
                if (distance(other, x, y) > 48) changed++;
            }
        return total == 0 ? 0 : Math.round(100f * changed / total);
    }

    private int distance(RawScreen o, int x, int y) {
        int i = offset + (y * width + x) * 4, j = o.offset + (y * width + x) * 4, d = 0;
        for (int c = 0; c < 3; c++) d += Math.abs((data[i + c] & 255) - (o.data[j + c] & 255));
        return d;
    }

    /** true si la captura es prácticamente negra: la app bloquea las capturas o la pantalla está apagada. */
    public boolean isBlack() {
        for (int y = 0; y < height; y += 8)
            for (int x = 0; x < width; x += 8) {
                int i = offset + (y * width + x) * 4;
                if ((data[i] & 255) + (data[i + 1] & 255) + (data[i + 2] & 255) > 30) return false;
            }
        return true;
    }
}
