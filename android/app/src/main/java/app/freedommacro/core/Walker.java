package app.freedommacro.core;

import java.io.IOException;

import app.freedommacro.input.Key;

/** Convierte distancias en pulsaciones y reproduce rutas. */
public final class Walker {
    private final Hands hands;
    private final Clock clock;
    private final double speed;
    private double owedX, owedY;   // studs que faltan (o sobran, en negativo) por errores de tiempo

    public Walker(Hands hands, Clock clock, double speed) { this.hands = hands; this.clock = clock; this.speed = speed; }

    /**
     * Cada tecla dura algo más de lo pedido, y en un patrón ese exceso puede sumar siempre hacia el mismo lado. Por eso
     * se mide lo andado de verdad y la diferencia se descuenta en los pasos siguientes.
     */
    public void step(Step s) throws IOException, InterruptedException {
        double len = s.length();
        if (len < 1e-6) return;
        double ux = s.x / len, uy = s.y / len;
        long millis = Math.round((len + owedX * ux + owedY * uy) / speed * 1000);
        if (millis >= 15) {
            Key h = Math.abs(s.x) < 1e-6 ? null : s.x > 0 ? Key.D : Key.A, v = Math.abs(s.y) < 1e-6 ? null : s.y > 0 ? Key.W : Key.S;
            // En diagonal las teclas no llegan a la vez: al empezar se anda un instante solo en horizontal y al acabar solo en vertical
            if (h != null) hands.key(h, true);
            long first = clock.now();
            if (v != null) hands.key(v, true);
            long both = clock.now();
            clock.sleep(millis);
            if (h != null) hands.key(h, false);
            long one = clock.now();
            if (v != null) hands.key(v, false);
            long end = clock.now();
            if (h == null) one = end;
            double studs = (one - both) * speed / 1000;
            owedX -= ux * studs;
            owedY -= uy * studs;
            if (h != null && v != null) {
                owedX -= Math.signum(ux) * (both - first) * speed / 1000;
                owedY -= Math.signum(uy) * (end - one) * speed / 1000;
            }
        }
        owedX += s.x;
        owedY += s.y;
    }

    /** Dos tramos, uno por eje: sirve para cualquier desplazamiento. */
    public void go(double x, double y) throws IOException, InterruptedException {
        step(new Step(x, 0));
        step(new Step(0, y));
    }

    public void tap(Key k, int millis) throws IOException, InterruptedException {
        hands.key(k, true);
        clock.sleep(millis);
        hands.key(k, false);
        clock.sleep(60);
    }

    /** Olvida los errores acumulados: se está en un sitio conocido. */
    void restart() { owedX = owedY = 0; }

    /** Se guía por la hora de inicio, para que los pequeños retrasos no se acumulen. */
    public void play(Route r) throws IOException, InterruptedException {
        restart();
        long at = clock.now();
        for (Route.Event e : r.events) {
            at += e.wait;
            clock.sleep(Math.max(0, at - clock.now()));
            hands.key(e.key, e.down);
        }
        clock.sleep(r.tail);
    }
}
