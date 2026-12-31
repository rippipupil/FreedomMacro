package app.freedommacro.core;

import java.io.IOException;
import java.util.List;

import app.freedommacro.input.Key;

/**
 * Recorre las rutas de Natro. La subida al cañón y la búsqueda de su aviso siguen nm_gotoRamp y nm_gotoCannon de Natro Macro
 * (Copyright © Natro Team, GPL-3.0 o posterior), adaptadas a Android en diciembre de 2026.
 */
final class Guide {
    /** No aparece el aviso del cañón. */
    static final class NoCannon extends Exception { }

    private static final int TILE = 4, TAP_MS = 70, SEEK_STEPS = 25;

    private final Hands hands;
    private final Eyes eyes;
    private final Clock clock;
    private final double speed;
    private long due;   // la hora a la que debería haber acabado el paso anterior
    private long keyCost;   // lo que tarda en llegar una tecla

    Guide(Hands hands, Eyes eyes, Clock clock, double speed) { this.hands = hands; this.eyes = eyes; this.clock = clock; this.speed = speed; }

    /** Empieza en la colmena con la vista guardada, que la tiene a la espalda; Natro parte mirando hacia ella. */
    void fromHive(List<Natro.Step> steps, int slot) throws NoCannon, IOException, InterruptedException {
        fromSpawn(steps, slot, true);
    }

    /** Desde la entrada, dando antes media vuelta a la cámara si se pide. */
    void fromSpawn(List<Natro.Step> steps, int slot, boolean turn) throws NoCannon, IOException, InterruptedException {
        if (turn) { tap(Key.PERIOD, 4); clock.sleep(300); }
        run(steps, slot);
    }

    private void run(List<Natro.Step> steps, int slot) throws NoCannon, IOException, InterruptedException {
        due = clock.now();
        int held = 0;
        for (int i = 0; i < steps.size(); i++) {
            Natro.Step s = steps.get(i), next = i + 1 < steps.size() ? steps.get(i + 1) : null;
            switch (s.op) {
            case DOWN: key(s.key, true); held++; break;
            case UP: key(s.key, false); held--; break;
            case TAP: tap(s.key, (int) s.n); break;
            case SLEEP:
                // Un giro de cámara sin nada pulsado se adelanta: así lo que viene detrás sale a su hora
                long early = held == 0 && next != null && next.op == Natro.Op.TAP && next.key != Key.SPACE ? (long) next.n * TAP_MS : 0;
                sleep((long) s.n, early);
                break;
            case WALK: hold(s.at(slot)); break;
            case RAMP:
                walk(5, Key.W);
                walk(9.2 * slot - 4, Key.D);
                break;
            case CANNON: cannon(); break;
            }
        }
    }

    private void key(Key k, boolean down) throws IOException {
        long start = clock.now();
        hands.key(k, down);
        keyCost = clock.now() - start;
    }

    /** Natro los envía casi a la vez; en el móvil se separan un poco para que no se pierda ninguno. */
    private void tap(Key k, int times) throws IOException, InterruptedException {
        for (int i = 0; i < times; i++) {
            key(k, true);
            clock.sleep(TAP_MS / 2);
            key(k, false);
            clock.sleep(TAP_MS / 2);
        }
    }

    /** Cuenta desde la hora prevista y no desde ahora: en pleno vuelo, cada décima de retraso son 7 studs. */
    private void sleep(long millis, long early) throws InterruptedException {
        clock.sleep(Math.max(Math.min(millis, 60), due + millis - early - clock.now()));
        due = Math.max(due + millis, clock.now());
    }

    private void hold(double tiles) throws InterruptedException {
        clock.sleep(Math.max(0, Math.round(tiles * TILE / speed * 1000) - keyCost));
        due = clock.now();
    }

    private void walk(double tiles, Key k) throws IOException, InterruptedException {
        key(k, true);
        hold(tiles);
        key(k, false);
    }

    /** Salta a la plataforma y va a la derecha a pasos cortos hasta ver el aviso; si se pasa, retrocede. */
    private void cannon() throws NoCannon, IOException, InterruptedException {
        key(Key.SPACE, true);
        key(Key.D, true);
        clock.sleep(100);
        key(Key.SPACE, false);
        hold(2);
        key(Key.W, true);
        hold(1.5);
        key(Key.W, false);
        key(Key.D, false);
        // Natro mira sin parar de andar; aquí se mira parado, porque leer la pantalla de un móvil en la nube puede tardar
        boolean seen = false;
        for (int i = 0; !seen && i < SEEK_STEPS; i++) {
            if (i > 0) walk(2, Key.D);
            clock.sleep(150);   // el aviso tarda un poco en salir
            seen = eyes.fresh().prompt;
        }
        for (int i = 0; seen && i < 10; i++) {
            clock.sleep(500);
            if (eyes.fresh().prompt) { due = clock.now(); return; }
            walk(1.5, Key.A);
        }
        throw new NoCannon();
    }
}
