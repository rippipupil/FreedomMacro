package app.freedommacro.helper;

import android.system.ErrnoException;
import android.system.Os;
import android.system.OsConstants;

import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.EnumSet;

import app.freedommacro.input.HidReports;
import app.freedommacro.input.Key;
import app.freedommacro.input.UhidEvents;

/** Teclado y ratón USB simulados con /dev/uhid. */
final class UhidBackend implements Backend {
    private final FileDescriptor fd;
    private final FileOutputStream dev;
    private final EnumSet<Key> held = EnumSet.noneOf(Key.class);
    private int buttons;

    UhidBackend() throws IOException, ErrnoException {
        // Os.open y no FileOutputStream(ruta): siendo root, este último crearía un archivo normal si /dev/uhid no existe
        fd = Os.open("/dev/uhid", OsConstants.O_RDWR, 0);
        dev = new FileOutputStream(fd);
        try { dev.write(UhidEvents.create(DEVICE_NAME, HidReports.DESCRIPTOR)); }
        catch (IOException e) { Os.close(fd); throw e; }
    }

    @Override public void key(Key key, boolean down) throws IOException {
        if (down) held.add(key); else held.remove(key);
        send(HidReports.keyboard(held));
    }

    @Override public void mouseMove(int dx, int dy) throws IOException { send(HidReports.mouse(buttons, dx, dy, 0)); }

    @Override public void mouseLeft(boolean down) throws IOException {
        buttons = down ? 1 : 0;
        send(HidReports.mouse(buttons, 0, 0, 0));
    }

    private void send(byte[] report) throws IOException { dev.write(UhidEvents.input(report)); }

    @Override public void close() {
        try { dev.write(UhidEvents.destroy()); } catch (IOException ignored) { }
        try { Os.close(fd); } catch (ErrnoException ignored) { }
    }
}
