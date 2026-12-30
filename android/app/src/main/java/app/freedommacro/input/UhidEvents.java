package app.freedommacro.input;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

/** Mensajes binarios de /dev/uhid (linux/uhid.h, estructuras empaquetadas). */
public final class UhidEvents {
    private UhidEvents() { }

    static final int DESTROY = 1, CREATE2 = 11, INPUT2 = 12;
    static final int BUS_VIRTUAL = 0x06;
    // u32 tipo + name[128] phys[64] uniq[64] + u16 tamaño, u16 bus, u32 vendor, product, version, country + datos[4096]
    static final int CREATE2_SIZE = 4 + 128 + 64 + 64 + 2 + 2 + 4 * 4 + 4096;

    public static byte[] create(String name, byte[] descriptor) {
        ByteBuffer b = ByteBuffer.allocate(CREATE2_SIZE).order(ByteOrder.nativeOrder());
        b.putInt(CREATE2);
        byte[] n = name.getBytes(StandardCharsets.UTF_8);
        b.put(n, 0, Math.min(n.length, 127));
        b.position(4 + 128 + 64 + 64);
        b.putShort((short) descriptor.length).putShort((short) BUS_VIRTUAL);
        b.putInt(0).putInt(0).putInt(1).putInt(0);
        b.put(descriptor);
        return b.array();
    }

    public static byte[] input(byte[] report) {
        return ByteBuffer.allocate(6 + report.length).order(ByteOrder.nativeOrder())
                .putInt(INPUT2).putShort((short) report.length).put(report).array();
    }

    public static byte[] destroy() {
        return ByteBuffer.allocate(4).order(ByteOrder.nativeOrder()).putInt(DESTROY).array();
    }
}
