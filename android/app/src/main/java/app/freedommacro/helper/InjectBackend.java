package app.freedommacro.helper;

import android.os.SystemClock;
import android.view.InputDevice;
import android.view.InputEvent;
import android.view.KeyCharacterMap;
import android.view.KeyEvent;
import android.view.MotionEvent;

import java.io.IOException;
import java.lang.reflect.Method;
import java.util.EnumMap;

import app.freedommacro.input.Key;

/** Eventos inyectados por el sistema de Android, sin crear ningún dispositivo. */
final class InjectBackend implements Backend {
    private final Object manager;
    private final Method inject;
    private final EnumMap<Key, Long> downAt = new EnumMap<>(Key.class);
    private float x, y;
    private long clickAt;

    InjectBackend(int width, int height) throws Exception {
        Object m;
        try { m = Class.forName("android.hardware.input.InputManager").getMethod("getInstance").invoke(null); }
        catch (NoSuchMethodException e) {   // Android 14 en adelante
            m = Class.forName("android.hardware.input.InputManagerGlobal").getMethod("getInstance").invoke(null);
        }
        manager = m;
        inject = manager.getClass().getMethod("injectInputEvent", InputEvent.class, int.class);
        x = width / 2f;
        y = height / 2f;
    }

    @Override public void key(Key key, boolean down) throws Exception {
        long now = SystemClock.uptimeMillis();
        if (down) downAt.put(key, now);
        Long since = down ? Long.valueOf(now) : downAt.remove(key);
        send(new KeyEvent(since == null ? now : since, now, down ? KeyEvent.ACTION_DOWN : KeyEvent.ACTION_UP, key.android, 0, 0,
                KeyCharacterMap.VIRTUAL_KEYBOARD, key.linux, KeyEvent.FLAG_FROM_SYSTEM, InputDevice.SOURCE_KEYBOARD));
    }

    @Override public void mouseMove(int dx, int dy) throws Exception {
        x += dx;
        y += dy;
        mouse(clickAt == 0 ? MotionEvent.ACTION_HOVER_MOVE : MotionEvent.ACTION_MOVE);
    }

    @Override public void mouseLeft(boolean down) throws Exception {
        if (down) { clickAt = SystemClock.uptimeMillis(); mouse(MotionEvent.ACTION_DOWN); }
        else { mouse(MotionEvent.ACTION_UP); clickAt = 0; }
    }

    private void mouse(int action) throws Exception {
        long now = SystemClock.uptimeMillis();
        MotionEvent.PointerProperties p = new MotionEvent.PointerProperties();
        p.id = 0;
        p.toolType = MotionEvent.TOOL_TYPE_MOUSE;
        MotionEvent.PointerCoords c = new MotionEvent.PointerCoords();
        c.x = x;
        c.y = y;
        boolean pressed = action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE;
        c.pressure = pressed ? 1 : 0;
        MotionEvent e = MotionEvent.obtain(clickAt == 0 ? now : clickAt, now, action, 1, new MotionEvent.PointerProperties[]{p},
                new MotionEvent.PointerCoords[]{c}, 0, pressed ? MotionEvent.BUTTON_PRIMARY : 0, 1, 1, 0, 0, InputDevice.SOURCE_MOUSE, 0);
        try { send(e); } finally { e.recycle(); }
    }

    private void send(InputEvent e) throws Exception {
        if (!(Boolean) inject.invoke(manager, e, 0)) throw new IOException("Android rechazó el evento");
    }

    @Override public void close() { }
}
