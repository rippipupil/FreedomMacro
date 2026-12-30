package app.freedommacro.input;

/** Las teclas que usa la macro, con su código en cada sistema: HID (USB), Linux (evdev) y Android. */
public enum Key {
    W(0x1A, 17, 51), A(0x04, 30, 29), S(0x16, 31, 47), D(0x07, 32, 32),
    E(0x08, 18, 33), R(0x15, 19, 46), I(0x0C, 23, 37), O(0x12, 24, 43),
    SPACE(0x2C, 57, 62), ENTER(0x28, 28, 66), ESC(0x29, 1, 111), SLASH(0x38, 53, 76),
    COMMA(0x36, 51, 55), PERIOD(0x37, 52, 56),
    LEFT(0x50, 105, 21), RIGHT(0x4F, 106, 22), UP(0x52, 103, 19), DOWN(0x51, 108, 20),
    PAGE_UP(0x4B, 104, 92), PAGE_DOWN(0x4E, 109, 93),
    N1(0x1E, 2, 8), N2(0x1F, 3, 9), N3(0x20, 4, 10), N4(0x21, 5, 11),
    N5(0x22, 6, 12), N6(0x23, 7, 13), N7(0x24, 8, 14),
    SHIFT(0xE1, 42, 59);

    public final int hid, linux, android;

    Key(int hid, int linux, int android) { this.hid = hid; this.linux = linux; this.android = android; }

    public static int[] linuxCodes() {
        int[] out = new int[values().length];
        for (Key k : values()) out[k.ordinal()] = k.linux;
        return out;
    }
}
