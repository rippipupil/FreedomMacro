package app.freedommacro.helper;

import app.freedommacro.input.Key;

/** Una forma de enviar teclado y ratón al sistema. */
interface Backend {
    /** Nombre con el que Android ve los dispositivos que creamos. */
    String DEVICE_NAME = "FreedomMacro Input";

    void key(Key key, boolean down) throws Exception;
    void mouseMove(int dx, int dy) throws Exception;
    void mouseLeft(boolean down) throws Exception;
    void close();
}
