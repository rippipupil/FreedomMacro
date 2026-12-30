package app.freedommacro.core;

import java.io.IOException;

/** Lo que la macro ve. */
public interface Eyes {
    /** Lo último que se vio, sin esperar. */
    Look latest() throws IOException;
    /** Una mirada posterior a esta llamada. */
    Look fresh() throws IOException, InterruptedException;
    /** Miniatura de la vista para reconocer hacia dónde apunta la cámara. */
    byte[] view() throws IOException, InterruptedException;
}
