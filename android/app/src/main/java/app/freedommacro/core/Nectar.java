package app.freedommacro.core;

/** Los cinco néctares, con el objetivo de la colmena azul (porcentaje de las 24 h máximas). */
public enum Nectar {
    COMFORTING("Comforting", 80), MOTIVATING("Motivating", 80), SATISFYING("Satisfying", 70), REFRESHING("Refreshing", 70), INVIGORATING("Invigorating", 40);

    public final String label;
    public final int blueTarget;

    Nectar(String label, int blueTarget) { this.label = label; this.blueTarget = blueTarget; }
}
