package app.freedommacro.core;

/** Compara miniaturas de la vista. Normaliza el brillo, porque de noche todo se oscurece. */
public final class ViewRef {
    private ViewRef() { }

    /** Parecido de -1 a 1. */
    public static double similarity(byte[] a, byte[] b) {
        if (a.length != b.length || a.length == 0) return -1;
        double ma = 0, mb = 0;
        for (int i = 0; i < a.length; i++) { ma += a[i] & 255; mb += b[i] & 255; }
        ma /= a.length;
        mb /= b.length;
        double ab = 0, aa = 0, bb = 0;
        for (int i = 0; i < a.length; i++) {
            double x = (a[i] & 255) - ma, y = (b[i] & 255) - mb;
            ab += x * y;
            aa += x * x;
            bb += y * y;
        }
        return aa == 0 || bb == 0 ? -1 : ab / Math.sqrt(aa * bb);
    }

    public static String toHex(byte[] b) {
        StringBuilder s = new StringBuilder(b.length * 2);
        for (byte v : b) s.append(Character.forDigit((v >> 4) & 15, 16)).append(Character.forDigit(v & 15, 16));
        return s.toString();
    }

    public static byte[] fromHex(String s) {
        byte[] b = new byte[s.length() / 2];
        for (int i = 0; i < b.length; i++) b[i] = (byte) Integer.parseInt(s.substring(i * 2, i * 2 + 2), 16);
        return b;
    }
}
