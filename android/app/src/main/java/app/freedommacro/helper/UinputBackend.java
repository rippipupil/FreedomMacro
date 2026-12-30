package app.freedommacro.helper;

import java.io.IOException;

import app.freedommacro.input.Key;

/** Teclado y ratón creados con /dev/uinput. */
final class UinputBackend implements Backend {
    private static final int EV_KEY = 1, EV_REL = 2, REL_X = 0, REL_Y = 1, BTN_LEFT = 0x110;
    private final int fd;

    UinputBackend(String libDir) throws IOException {
        System.load(libDir + "/libfminput.so");
        fd = check(nativeOpen(DEVICE_NAME, Key.linuxCodes()));
    }

    @Override public void key(Key key, boolean down) throws IOException { check(nativeEmit(fd, EV_KEY, key.linux, down ? 1 : 0)); }

    @Override public void mouseMove(int dx, int dy) throws IOException {
        if (dx != 0) check(nativeEmit(fd, EV_REL, REL_X, dx));
        if (dy != 0) check(nativeEmit(fd, EV_REL, REL_Y, dy));
    }

    @Override public void mouseLeft(boolean down) throws IOException { check(nativeEmit(fd, EV_KEY, BTN_LEFT, down ? 1 : 0)); }

    @Override public void close() { nativeClose(fd); }

    private static int check(int r) throws IOException {
        if (r < 0) throw new IOException("/dev/uinput: errno " + -r);
        return r;
    }

    private static native int nativeOpen(String name, int[] keys);
    private static native int nativeEmit(int fd, int type, int code, int value);
    private static native void nativeClose(int fd);
}
