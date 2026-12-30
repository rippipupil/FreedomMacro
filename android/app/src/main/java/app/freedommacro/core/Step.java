package app.freedommacro.core;

/** Un tramo recto en studs: x hacia la derecha (D) e y hacia delante (W). Solo en 8 direcciones, como el teclado. */
public final class Step {
    public final double x, y;

    public Step(double x, double y) {
        if (Math.abs(x) > 1e-6 && Math.abs(y) > 1e-6 && Math.abs(Math.abs(x) - Math.abs(y)) > 1e-6) throw new IllegalArgumentException("dirección imposible con WASD: " + x + "," + y);
        this.x = x;
        this.y = y;
    }

    public double length() { return Math.hypot(x, y); }
}
