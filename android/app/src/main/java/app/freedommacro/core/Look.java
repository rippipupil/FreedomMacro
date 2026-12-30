package app.freedommacro.core;

/** Lo que se lee de una captura. */
public final class Look {
    /** Si Roblox está en primer plano, detrás de otra app o cerrado. */
    public enum App { FRONT, BACK, GONE }

    public static final Look NOTHING = new Look(-1, false, 0, App.FRONT);

    /** Mochila de 0 a 100, o -1 si no se ve la barra «Pollen». */
    public final int pack;
    /** Hay un aviso de acción («Make Honey», «Use…») en pantalla. */
    public final boolean prompt;
    /** Porcentaje de la vista que cambió respecto a la captura anterior. */
    public final int moved;

    public final App app;

    public Look(int pack, boolean prompt, int moved, App app) { this.pack = pack; this.prompt = prompt; this.moved = moved; this.app = app; }

    public boolean hud() { return pack >= 0; }
}
