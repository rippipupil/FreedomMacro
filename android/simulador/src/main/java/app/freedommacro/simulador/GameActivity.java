package app.freedommacro.simulador;

import android.app.Activity;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Bundle;
import android.os.SystemClock;
import android.util.Log;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;

import java.util.HashSet;
import java.util.Set;

/**
 * Imita lo justo de Bee Swarm para probar la macro sin Roblox: colmena en (0,0), un campo azul en (0,100), un reloj en
 * (-60,0) y un cañón. PINE y CLOCK están donde acaban las rutas de Natro con cañón desde la colmena 1, a velocidad 28. Solo atiende al teclado y al ratón, y anota en el registro («Sim») lo que ocurre.
 */
public final class GameActivity extends Activity {
    private static final double SPEED = 28;
    private static final int[] CANNON = {-60, -30}, PINE = {-181, 77}, CLOCK = {108, -148};
    private final Set<Integer> held = new HashSet<>();
    private double x, y, pack, honey;
    private int camera, menu, sprinklers;
    private boolean mouse, converting;
    private long last = SystemClock.uptimeMillis(), deadUntil, clockAt = -3_600_000L, logged;
    private World world;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(world = new World());
    }

    @Override public boolean dispatchKeyEvent(KeyEvent e) {
        int k = e.getKeyCode();
        if (e.getAction() == KeyEvent.ACTION_UP) { tick(); held.remove(k); world.invalidate(); return true; }
        if (!held.add(k)) return true;
        tick();
        if (k == KeyEvent.KEYCODE_ESCAPE) menu = 1;
        else if (k == KeyEvent.KEYCODE_R && menu == 1) menu = 2;
        else if (k == KeyEvent.KEYCODE_ENTER && menu == 2) {
            menu = 0;
            x = y = 0;
            sprinklers = 0;
            converting = false;
            camera = (camera + 2) % 8;   // al reaparecer, la cámara queda en otra dirección
            deadUntil = SystemClock.uptimeMillis() + 5_000;
            Log.i("Sim", "reset");
        } else if (k == KeyEvent.KEYCODE_PERIOD) camera = (camera + 1) % 8;
        else if (k == KeyEvent.KEYCODE_COMMA) camera = (camera + 7) % 8;
        else if (k == KeyEvent.KEYCODE_1) { sprinklers++; Log.i("Sim", "sprinkler " + sprinklers + " en " + (int) x + "," + (int) y); }
        else if (k == KeyEvent.KEYCODE_E) {
            if (atHive()) { converting = !converting; Log.i("Sim", "convertir " + converting + " con " + (int) pack + " %"); }
            else if (atCannon()) { x = CANNON[0]; y = CANNON[1]; Log.i("Sim", "cañón"); }
            else if (atClock() && SystemClock.uptimeMillis() - clockAt >= 3_600_000) { clockAt = SystemClock.uptimeMillis(); Log.i("Sim", "reloj usado"); }
        }
        return true;
    }

    @Override public boolean dispatchTouchEvent(MotionEvent e) {
        if (e.isFromSource(InputDevice.SOURCE_MOUSE)) mouse = e.getActionMasked() != MotionEvent.ACTION_UP && e.getActionMasked() != MotionEvent.ACTION_CANCEL;
        return true;
    }

    private boolean atHive() { return Math.hypot(x, y) < 6; }
    private boolean atCannon() { return Math.hypot(x - CANNON[0], y - CANNON[1]) < 8; }
    private boolean atClock() { return Math.hypot(x + 60, y) < 8 || Math.hypot(x - CLOCK[0], y - CLOCK[1]) < 8; }
    private static boolean field(double x, double y) { return Math.abs(x) < 62 && Math.abs(y - 100) < 46 || Math.abs(x - PINE[0]) < 46 && Math.abs(y - PINE[1]) < 62; }
    private boolean inField() { return field(x, y); }

    private void tick() {
        long now = SystemClock.uptimeMillis();
        double d = (now - last) / 1000.0;
        last = now;
        if (now < deadUntil) return;
        int right = (held.contains(KeyEvent.KEYCODE_D) ? 1 : 0) - (held.contains(KeyEvent.KEYCODE_A) ? 1 : 0), up = (held.contains(KeyEvent.KEYCODE_W) ? 1 : 0) - (held.contains(KeyEvent.KEYCODE_S) ? 1 : 0);
        if (right != 0 || up != 0) {
            double a = -camera * Math.PI / 4, n = Math.hypot(right, up);
            x += (right * Math.cos(a) - up * Math.sin(a)) / n * SPEED * d;
            y += (right * Math.sin(a) + up * Math.cos(a)) / n * SPEED * d;
        }
        if (inField() && mouse) pack = Math.min(100, pack + 4 * d);
        if (converting && atHive()) { double c = Math.min(pack, 12 * d); pack -= c; honey += c; }
        if (now - logged > 4_000) { logged = now; Log.i("Sim", "pos " + (int) x + "," + (int) y + " camara " + camera + " mochila " + (int) pack + " miel " + (int) honey + " raton " + mouse); }
    }

    private final class World extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        World() { super(GameActivity.this); }

        private void box(Canvas c, double l, double t, double w, double h, int color) { p.setColor(color); c.drawRect((float) l, (float) t, (float) (l + w), (float) (t + h), p); }

        private void text(Canvas c, String s, double l, double t, double size, int color) { p.setColor(color); p.setTextSize((float) size); c.drawText(s, (float) l, (float) t, p); }

        @Override protected void onDraw(Canvas c) {
            tick();
            double u = getHeight() / 738.0, cx = getWidth() / 2.0, cy = getHeight() * .6;
            c.drawColor(0xFF3C7A35);
            c.save();
            c.translate((float) cx, (float) cy);
            c.rotate(-camera * 45);
            double s = 7 * u;
            for (int i = -6; i <= 6; i++) for (int j = -6; j <= 6; j++) {
                int wx = (int) Math.floor(x / 20) + i, wy = (int) Math.floor(y / 20) + j, seed = wx * 73856093 ^ wy * 19349663;
                boolean field = field(wx * 20 + 10, wy * 20 + 10);
                int base = field ? 0xFF2F55B0 : 0xFF3C7A35;
                box(c, (wx * 20 - x) * s, -(wy * 20 + 20 - y) * s, 20 * s, 20 * s, base + (seed >>> 8 & 31) * 0x010101);
            }
            box(c, (-8 - x) * s, -(-6 - y) * s, 16 * s, 40 * s, 0xFFE0A020);    // colmenas detrás del punto de aparición
            box(c, (-66 - x) * s, -(6 - y) * s, 12 * s, 12 * s, 0xFFB03030);
            box(c, (CANNON[0] - 8 - x) * s, -(CANNON[1] + 8 - y) * s, 16 * s, 16 * s, 0xFFD02020);
            c.restore();
            box(c, cx - 14 * u, cy - 26 * u, 28 * u, 52 * u, 0xFFF0E0C0);
            for (int side = 0; side < 2; side++) {
                double l = side == 0 ? cx - 340 * u : cx;
                p.setColor(0xF0E4E4E4);
                c.drawRoundRect((float) l, (float) (42 * u), (float) (l + (side == 0 ? 332 : 352) * u), (float) (84 * u), (float) (16 * u), (float) (16 * u), p);
                text(c, side == 0 ? "Honey" : "Pollen", l + 10 * u, 71 * u, 20 * u, 0xFF101010);
                box(c, l + 85 * u, 46 * u, 246 * u, 34 * u, 0xFF696967);
                if (side == 1) box(c, l + 85 * u, 46 * u, 246 * u * pack / 100, 34 * u, 0xFF5DD673);
                text(c, side == 0 ? "" + (int) (honey * 1000) : (int) (pack * 1000) + "/100,000", l + 92 * u, 70 * u, 17 * u, 0xFFFFF6EA);
            }
            if (SystemClock.uptimeMillis() > deadUntil && (atHive() || atClock() || atCannon())) {
                box(c, cx - 140 * u, 120 * u, 78 * u, 66 * u, 0xFFF0F0F0);
                text(c, "E", cx - 112 * u, 166 * u, 36 * u, 0xFF202020);
                box(c, cx - 62 * u, 120 * u, 230 * u, 66 * u, 0xFF4C64B8);
                text(c, atHive() ? "Make Honey" : atCannon() ? "Use Red Cannon" : "Use Wealth Clock", cx - 48 * u, 162 * u, 24 * u, 0xFFFFFFFF);
            }
            if (menu > 0) box(c, cx - 200 * u, 250 * u, 400 * u, 200 * u, 0xEE202428);
            postInvalidateDelayed(250);
        }
    }
}
