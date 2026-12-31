package app.freedommacro.core;

import java.io.IOException;
import java.util.List;

import app.freedommacro.input.Key;

/**
 * El bucle de la macro. Cada vuelta sale de la colmena: resetear, orientar la cámara, convertir y hacer una sola cosa
 * (cosechar, recoger, plantar o farmear). Salir siempre del mismo sitio es lo que permite repetir rutas grabadas.
 * Se detiene interrumpiendo su hilo; al salir suelta todas las teclas.
 */
public final class Engine implements Runnable {
    public interface Listener {
        void status(String text);
        void log(String text);
    }

    /** La partida no responde o no se encuentra la colmena: toca volver a entrar. */
    private static final class Lost extends Exception {
        Lost(String why) { super(why); }
    }

    private static final Key[] NUMBERS = {Key.N1, Key.N2, Key.N3, Key.N4, Key.N5, Key.N6, Key.N7};
    private static final int MAX_FAILURES = 5, FROZEN_MS = 90_000, RESPAWN_MS = 8_000, AWAY_MS = 180_000;

    private final Config c;
    private final Hands hands;
    private final Eyes eyes;
    private final Clock clock;
    private final Listener out;
    private final Walker walk;
    private final Guide guide;
    private final Planters planters;
    private int cannonMisses;
    private boolean hudWorks, promptWorks;   // si este dispositivo ha permitido leerlos alguna vez
    private long movedAt, hudAt;

    public Engine(Config c, Hands hands, Eyes eyes, Clock clock, Listener out) {
        this.c = c;
        this.hands = hands;
        this.eyes = eyes;
        this.clock = clock;
        this.out = out;
        walk = new Walker(hands, clock, c.speed());
        guide = new Guide(hands, eyes, clock, c.speed());
        planters = new Planters(c);
    }

    /** Lo que falta para poder empezar, o null. */
    public static String missing(Config c) {
        // Sin la vista no se puede corregir la cámara al reaparecer, y las rutas saldrían torcidas
        if (c.get("vista", "").isEmpty()) return "Guarda primero la vista de la colmena, en Rutas";
        if (c.route(c.field().route()) != null) return null;
        if (c.slot() == 0) return "Pon el número de tu colmena en los ajustes";
        return c.bees() < c.field().bees ? c.field().label + " pide " + c.field().bees + " abejas" : null;
    }

    @Override public void run() {
        int failures = 0;
        boolean zoomed = false, lost = false, away = false;
        try {
            while (true) {
                String failure;
                try {
                    if (lost) { rejoin(); lost = false; }
                    if (away && !comesBack()) { away = false; throw new Lost("Roblox no está abierto"); }
                    away = false;
                    if (!zoomed) { hands.releaseAll(); zoomOut(); zoomed = true; }
                    cycle();
                    failures = 0;
                    continue;
                } catch (Away e) {
                    away = true;
                    release();
                    continue;
                } catch (Lost e) {
                    lost = true;
                    failure = e.getMessage() + ". Vuelvo a entrar en el juego";
                } catch (IOException e) { failure = "Fallo del ayudante: " + e.getMessage(); }
                release();
                out.log(failure);
                if (++failures > MAX_FAILURES) { out.log("Demasiados fallos seguidos: paro"); break; }
                clock.sleep(5_000L * failures);
            }
        } catch (InterruptedException stopped) {
            // Parada pedida por el usuario
        } finally {
            Thread.interrupted();   // si quedara marcado, tampoco dejaría soltar las teclas
            release();
            out.status("Parada");
        }
    }

    private void release() { try { hands.releaseAll(); } catch (IOException ignored) { } }

    /** Roblox no está delante. Si solo se ha cambiado de app espera un rato; si se ha cerrado, no. */
    private boolean comesBack() throws IOException, InterruptedException {
        for (long end = clock.now() + AWAY_MS; clock.now() < end; clock.sleep(2_000)) {
            Look.App app = eyes.fresh().app;
            if (app == Look.App.FRONT) return true;
            if (app == Look.App.GONE) return false;
            out.status("En pausa: Roblox no está delante");
        }
        return false;
    }

    /**
     * Para grabar y probar rutas: va a la colmena (salvo que la ruta empiece al entrar) y, si se indica, la recorre.
     * Devuelve null si todo fue bien o el motivo por el que no.
     */
    public String rehearse(String route, boolean play) {
        try {
            hands.releaseAll();
            boolean claim = "reclamar".equals(route);
            if (!claim) { zoomOut(); home(); }
            if (!play) return null;
            if (c.route(route) == null && c.slot() == 0) return "Pon el número de tu colmena en los ajustes";
            out.status("Probando la ruta");
            if (claim) claim(); else if (!travel(route)) return "No hay forma de llegar";
            return null;
        } catch (Lost | IOException e) { return "Fallo: " + e.getMessage();
        } catch (InterruptedException e) { return "Cancelado";
        } finally {
            Thread.interrupted();
            release();
        }
    }

    private void cycle() throws Lost, IOException, InterruptedException {
        home();
        convert();
        long now = clock.now();
        int slot = planters.harvestDue(now);
        if (slot >= 0) { harvest(slot); return; }
        for (Pickup p : Pickup.values()) if (due(p, now)) { pickup(p); return; }
        slot = planters.emptySlot(now);
        if (slot >= 0 && plant(slot)) return;
        gather();
    }

    // ---- Colmena

    private void home() throws Lost, IOException, InterruptedException {
        for (int attempt = 1; attempt <= 5; attempt++) {
            out.status("Volviendo a la colmena");
            respawn();
            Look l = look();
            if (l.prompt) { align(); return; }
            if (!promptWorks && attempt == 2) {
                out.log("No veo el aviso de la colmena; sigo sin comprobarlo");
                align();
                return;
            }
        }
        throw new Lost("No encuentro la colmena");
    }

    private void respawn() throws IOException, InterruptedException {
        hands.releaseAll();
        walk.tap(Key.ESC, 80);
        clock.sleep(400);
        walk.tap(Key.R, 80);
        clock.sleep(400);
        walk.tap(Key.ENTER, 80);
        clock.sleep(RESPAWN_MS);
    }

    /** Va de la colmena a un sitio por la ruta grabada o, si no hay, por la de Natro. Falso si no hay forma de ir. */
    private boolean travel(String name) throws Lost, IOException, InterruptedException {
        Route own = c.route(name);
        if (own != null) { walk.play(own); return true; }
        // Sin poder leer avisos no se encuentra el cañón. Tras fallar dos veces ya no se intenta más
        boolean cannon = c.cannon() && promptWorks && cannonMisses < 2;
        List<Natro.Step> steps = Natro.get(name, cannon);
        if (steps == null || c.slot() == 0) return false;
        walk.restart();
        try {
            guide.fromHive(steps, c.slot());
            if (steps == Natro.get(name, true)) cannonMisses = 0;
            return true;
        } catch (Guide.NoCannon e) {
            out.log(++cannonMisses < 2 ? "No encuentro el cañón; voy andando" : "No encuentro el cañón; desde ahora voy siempre andando");
        }
        steps = Natro.get(name, false);
        if (steps == null) return false;
        home();
        try { guide.fromHive(steps, c.slot()); } catch (Guide.NoCannon e) { throw new IllegalStateException(e); }
        return true;
    }

    private void zoomOut() throws IOException, InterruptedException { walk.tap(Key.O, 1_800); }

    /** Gira la cámara (45° por pulsación) hasta que la vista se parezca a la que guardó el usuario. */
    private void align() throws IOException, InterruptedException {
        String saved = c.get("vista", "");
        if (saved.isEmpty()) return;
        byte[] ref = ViewRef.fromHex(saved);
        double best = ViewRef.similarity(ref, eyes.view());
        if (best >= 0.85) return;
        int bestTurn = 0;
        for (int turn = 1; turn < 8; turn++) {
            turn(1);
            double s = ViewRef.similarity(ref, eyes.view());
            if (s > best) { best = s; bestTurn = turn; }
            if (s >= 0.85) return;
        }
        turn(1 + bestTurn);
        if (best < 0.5) out.log("La vista de la colmena no se parece a la guardada (" + Math.round(best * 100) + " %)");
    }

    private void turn(int times) throws IOException, InterruptedException {
        for (int i = 0; i < times; i++) walk.tap(Key.PERIOD, 60);
        clock.sleep(350);
    }

    private void convert() throws Lost, IOException, InterruptedException {
        Look l = look();
        if (l.hud() && l.pack <= 2) return;
        walk.tap(Key.E, 100);
        if (!l.hud()) {
            out.status("Convirtiendo (sin ver la mochila)");
            clock.sleep(c.convertBlindSeconds() * 1000L);
            return;
        }
        long start = clock.now(), end = start + c.convertMinutes() * 60_000L, progress = start;
        int lowest = l.pack, presses = 1;
        watch();
        while (clock.now() < end) {
            clock.sleep(1_500);
            l = look();
            checkAlive(l);
            if (!l.hud()) continue;
            out.status("Convirtiendo: " + l.pack + " %");
            if (l.pack <= 1) {
                if (c.balloonSeconds() > 0) { out.status("Convirtiendo el globo"); clock.sleep(c.balloonSeconds() * 1000L); }
                return;
            }
            if (l.pack < lowest) { lowest = l.pack; progress = clock.now(); }
            else if (clock.now() - progress > 25_000 && presses < 3) { walk.tap(Key.E, 100); presses++; progress = clock.now(); }
        }
        out.log("La conversión no terminó en " + c.convertMinutes() + " min; sigo");
    }

    // ---- Farmear

    private void gather() throws Lost, IOException, InterruptedException {
        Field f = c.field();
        boolean own = c.route(f.route()) != null;
        out.status("Yendo a " + f.label);
        if (!travel(f.route())) throw new Lost("No hay forma de llegar a " + f.label);
        double fx = (own ? f.width * Field.FLOWER : f.across()) / 2 * 0.45, fy = (own ? f.height * Field.FLOWER : f.ahead()) / 2 * 0.45;
        walk.go(c.spot().x * fx, c.spot().y * fy);
        placeSprinklers();
        List<Step> steps = c.pattern().steps(c.span(), c.gap());
        long start = clock.now(), end = start + c.gatherMinutes() * 60_000L;
        watch();
        int full = 0;
        hands.click(true);
        try {
            for (int i = 0; ; i++) {
                if (steps.isEmpty()) clock.sleep(1_000); else walk.step(steps.get(i % steps.size()));
                Look l = eyes.latest();
                checkAlive(l);
                full = l.pack >= c.packLimit() ? full + 1 : 0;   // dos lecturas seguidas: una suelta puede ser un error
                if (full >= 2 || clock.now() >= end) return;
                hotbar();
                out.status(f.label + ": mochila " + (l.hud() ? l.pack + " %" : "?") + ", quedan " + Math.max(0, (end - clock.now()) / 60_000) + " min");
            }
        } finally { hands.click(false); }
    }

    private void placeSprinklers() throws IOException, InterruptedException {
        Key key = NUMBERS[c.sprinklerKey() - 1];
        double d = 18;   // las separa 36 studs: el juego pide 8 flores (32 studs) entre sprinklers
        double[][] at = c.sprinklers() == 0 ? new double[0][] : c.sprinklers() == 1 ? new double[][]{{0, 0}}
                : c.sprinklers() == 2 ? new double[][]{{-d, 0}, {d, 0}}
                : c.sprinklers() == 3 ? new double[][]{{-d, d}, {d, d}, {d, -d}} : new double[][]{{-d, d}, {d, d}, {d, -d}, {-d, -d}};
        double x = 0, y = 0;
        for (double[] p : at) {
            walk.go(p[0] - x, p[1] - y);
            x = p[0];
            y = p[1];
            walk.tap(key, 80);
            clock.sleep(1_200);
        }
        walk.go(-x, -y);
    }

    /** Objetos de la barra rápida que el usuario quiere repetir cada cierto tiempo mientras farmea. */
    private void hotbar() throws IOException, InterruptedException {
        for (int i = 1; i <= NUMBERS.length; i++) {
            int every = c.num("barra." + i, 0);
            if (every <= 0 || clock.now() - c.time("barra." + i + ".hecho") < every * 1000L) continue;
            walk.tap(NUMBERS[i - 1], 80);
            c.set("barra." + i + ".hecho", clock.now());
        }
    }

    // ---- Recoger y macetas

    private boolean due(Pickup p, long now) {
        return c.on("recoger." + p) && c.reachable(p.route()) && now >= c.time("recoger." + p + ".espera")
                && now >= c.time("recoger." + p + ".hecho") + p.minutes * 60_000L + 20_000;
    }

    private void pickup(Pickup p) throws Lost, IOException, InterruptedException {
        out.status("Yendo a " + p.label);
        if (!travel(p.route())) {
            out.log("No puedo llegar a " + p.label + "; lo reintento en 1 hora");
            c.set("recoger." + p + ".espera", clock.now() + 3_600_000);
            return;
        }
        clock.sleep(700);
        long now = clock.now();
        if (!look().prompt && promptWorks) {
            out.log("No llegué a " + p.label + "; lo reintento en 10 min");
            c.set("recoger." + p + ".espera", now + 600_000);
            return;
        }
        walk.tap(Key.E, 120);
        clock.sleep(1_500);
        c.set("recoger." + p + ".hecho", now);
        out.log("Usado: " + p.label);
    }

    private void harvest(int slot) throws Lost, IOException, InterruptedException {
        Field f = planters.planted(slot);
        out.status("Cosechando en " + f.label);
        if (!travel(planters.routeTo(slot))) {
            out.log("No puedo llegar a la maceta de " + f.label + "; lo reintento en 1 hora");
            planters.postponeHarvest(slot, clock.now() + 3_600_000);
            return;
        }
        clock.sleep(700);
        if (!look().prompt && promptWorks) {
            out.log("No veo la maceta de " + f.label + "; lo reintento en 20 min");
            planters.postponeHarvest(slot, clock.now() + 1_200_000);
            return;
        }
        walk.tap(Key.E, 120);
        clock.sleep(1_500);
        if (look().prompt && promptWorks) {   // el aviso sigue ahí: aún no estaba lista
            out.log("La maceta de " + f.label + " aún no está; vuelvo en 30 min");
            planters.postponeHarvest(slot, clock.now() + 1_800_000);
            return;
        }
        planters.onHarvested(slot, clock.now());
        out.log("Maceta cosechada en " + f.label);
        for (Step s : Pattern.CUADRADOS.steps(28, 7)) walk.step(s);   // recoge lo que suelta
    }

    private boolean plant(int slot) throws Lost, IOException, InterruptedException {
        PlanterType t = planters.type(slot);
        Field f = planters.choose(t, clock.now());
        if (f == null) { planters.postponePlanting(slot, clock.now() + 1_800_000); return false; }
        out.status("Plantando " + t.label + " en " + f.label);
        if (!travel(c.planterRoute(f))) {
            out.log("No puedo llegar a " + f.label + " para plantar");
            planters.postponePlanting(slot, clock.now() + 1_800_000);
            return true;
        }
        clock.sleep(500);
        walk.tap(NUMBERS[planters.key(slot) - 1], 100);
        clock.sleep(1_500);
        if (!look().prompt && promptWorks) {   // junto a una maceta recién puesta debería salir su aviso
            out.log("No parece que se haya plantado " + t.label + "; lo reintento en 20 min");
            planters.postponePlanting(slot, clock.now() + 1_200_000);
            return true;
        }
        planters.onPlanted(slot, f, clock.now());
        out.log("Plantada " + t.label + " en " + f.label);
        return true;
    }

    // ---- Vigilancia y reconexión

    private Look look() throws IOException, InterruptedException {
        Look l = eyes.fresh();
        hudWorks |= l.hud();
        promptWorks |= l.prompt;
        return l;
    }

    private void watch() { movedAt = hudAt = clock.now(); }

    private void checkAlive(Look l) throws Lost {
        long now = clock.now();
        if (l.moved > 0) movedAt = now;
        if (l.hud() || !hudWorks) hudAt = now;
        if (now - movedAt > FROZEN_MS) throw new Lost("La imagen lleva " + FROZEN_MS / 1000 + " s quieta");
        if (now - hudAt > FROZEN_MS) throw new Lost("La barra de polen ha desaparecido");
    }

    private void rejoin() throws Lost, IOException, InterruptedException {
        out.status("Entrando en el juego");
        hands.releaseAll();
        hands.join(c.link());
        long end = clock.now() + 180_000;
        if (hudWorks) while (clock.now() < end && !eyes.fresh().hud()) clock.sleep(3_000);
        else clock.sleep(90_000);
        clock.sleep(8_000);
        zoomOut();
        out.status("Reclamando la colmena");
        claim();
    }

    /** Desde la entrada. Con las rutas de Natro prueba primero la colmena de siempre y luego las demás, por si está ocupada. */
    private void claim() throws Lost, IOException, InterruptedException {
        Route own = c.route("reclamar");
        if (own != null) { walk.play(own); press(); return; }
        if (c.slot() == 0) { out.log("Sin el número de colmena solo puedo seguir si ya la tienes"); return; }
        int first = c.slot();
        // Las rutas parten mirando hacia las colmenas, pero al entrar la cámara puede estar al revés: cada colmena se prueba de las dos formas
        for (int i = 0; i < 12; i++) {
            int slot = (first - 1 + i / 2) % 6 + 1;
            if (i > 0) respawn();
            try { guide.fromSpawn(Natro.get("hueco." + slot, false), slot, i % 2 == 1); } catch (Guide.NoCannon e) { throw new IllegalStateException(e); }
            clock.sleep(700);
            boolean here = look().prompt;
            if (promptWorks && !here) continue;
            press();
            if (!here && i == 0) continue;   // sin poder leer avisos: pulsa en los dos sitios
            if (slot != first) { out.log("Colmena " + first + " ocupada: ahora uso la " + slot); c.set("hueco", slot); }
            return;
        }
        throw new Lost("No encuentro ninguna colmena libre");
    }

    private void press() throws IOException, InterruptedException {
        walk.tap(Key.E, 120);
        clock.sleep(3_000);
    }
}
