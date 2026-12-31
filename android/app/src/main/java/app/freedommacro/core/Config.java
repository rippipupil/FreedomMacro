package app.freedommacro.core;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Properties;

/** Ajustes, rutas grabadas y relojes de la macro, guardados juntos en un archivo. */
public final class Config {
    /** Posición del sprinkler dentro del campo, en fracción de la mitad de su tamaño. */
    public enum Spot {
        CENTRO("Centro", 0, 0), ARRIBA("Arriba", 0, 1), ABAJO("Abajo", 0, -1), IZQUIERDA("Izquierda", -1, 0), DERECHA("Derecha", 1, 0),
        ARRIBA_IZQ("Arriba izquierda", -1, 1), ARRIBA_DER("Arriba derecha", 1, 1), ABAJO_IZQ("Abajo izquierda", -1, -1), ABAJO_DER("Abajo derecha", 1, -1);

        public final String label;
        public final int x, y;

        Spot(String label, int x, int y) { this.label = label; this.x = x; this.y = y; }
    }

    private final Properties p = new Properties();
    private final File file;

    public Config(File file) {
        this.file = file;
        if (file != null && file.exists()) try (InputStream in = new FileInputStream(file)) { p.load(in); } catch (IOException | IllegalArgumentException ignored) { }
    }

    public synchronized String get(String key, String def) { return p.getProperty(key, def); }

    public synchronized void set(String key, Object value) {
        if (value == null) p.remove(key); else p.setProperty(key, value.toString());
        if (file == null) return;
        File tmp = new File(file.getPath() + ".tmp");   // si el móvil se apaga a medias, queda el archivo anterior
        try (OutputStream out = new FileOutputStream(tmp)) { p.store(out, null); }
        catch (IOException e) { return; }
        if (!tmp.renameTo(file)) tmp.delete();
    }

    public int num(String key, int def) { try { return Integer.parseInt(get(key, "" + def)); } catch (NumberFormatException e) { return def; } }
    public long time(String key) { try { return Long.parseLong(get(key, "0")); } catch (NumberFormatException e) { return 0; } }
    public boolean on(String key) { return "true".equals(get(key, "false")); }

    public <T extends Enum<T>> T pick(String key, T def) {
        try { return Enum.valueOf(def.getDeclaringClass(), get(key, def.name())); } catch (IllegalArgumentException e) { return def; }
    }

    public Route route(String name) {
        String s = get("ruta." + name, "");
        try { return s.isEmpty() ? null : Route.parse(s); } catch (RuntimeException e) { return null; }
    }

    public void route(String name, Route r) { set("ruta." + name, r); }

    /** Si se puede ir: por una ruta grabada o por una de Natro. La grabada manda. */
    public boolean reachable(String name) { return route(name) != null || slot() > 0 && ("reclamar".equals(name) || Natro.has(name, cannon())); }

    /** Al campo para plantar: si hay ruta grabada, esa; si no, la de Natro para macetas, que deja libre el centro. */
    public String planterRoute(Field f) { return route(f.route()) != null ? f.route() : "maceta." + f; }

    // Ajustes con su valor inicial, pensados para una colmena azul
    public String method() { return get("metodo", "uhid"); }
    public double speed() {
        try { double v = Double.parseDouble(get("velocidad", "28").replace(',', '.')); return v >= 10 && v <= 100 ? v : 28; } catch (NumberFormatException e) { return 28; }
    }
    /** Hueco de la colmena, de 1 (junto al cañón) a 6, o 0 si no se ha dicho. */
    public int slot() { int n = num("hueco", 0); return n >= 1 && n <= 6 ? n : 0; }
    public int bees() { return Math.max(1, Math.min(50, num("abejas", 25))); }
    /** El cañón rojo solo deja pasar con 25 abejas. */
    public boolean cannon() { return bees() >= 25 && !on("andando"); }
    public Field field() { return pick("campo", Field.PINE_TREE); }
    public Pattern pattern() { return pick("patron", Pattern.SERPIENTE); }
    public int span() { return Math.max(8, Math.min(100, num("tamano", 40))); }
    public int gap() { return Math.max(3, Math.min(40, num("separacion", 8))); }
    public int gatherMinutes() { return Math.max(1, Math.min(120, num("minutos", 10))); }
    public int packLimit() { return Math.max(10, Math.min(100, num("mochila", 95))); }
    public Spot spot() { return pick("posicion", Spot.CENTRO); }
    public int sprinklers() { return Math.max(0, Math.min(4, num("sprinklers", 1))); }
    public int sprinklerKey() { return Math.max(1, Math.min(7, num("sprinkler.tecla", 1))); }
    public int convertMinutes() { return Math.max(1, Math.min(30, num("convertir.max", 8))); }
    public int convertBlindSeconds() { return Math.max(10, Math.min(1800, num("convertir.ciego", 90))); }
    public int balloonSeconds() { return Math.max(0, Math.min(900, num("globo", 30))); }
    public String link() { return get("servidor", ""); }
    public int target(Nectar n) { return Math.max(0, Math.min(100, num("nectar." + n, n.blueTarget))); }
}
