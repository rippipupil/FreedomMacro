package app.freedommacro.core;

/** Máquinas que se usan con E cada cierto tiempo. */
public enum Pickup {
    WEALTH_CLOCK("Wealth Clock", 60), BLUE_BOOSTER("Booster azul", 45), HONEY("Honey Dispenser", 60), TREAT("Treat Dispenser", 60),
    BLUEBERRY("Blueberry Dispenser", 240), STRAWBERRY("Strawberry Dispenser", 240), COCONUT("Coconut Dispenser", 240),
    ANT_PASS("Ant Pass gratis", 120), ROBO_PASS("Robo Pass gratis", 22 * 60), ROYAL_JELLY("Royal Jelly gratis", 22 * 60),
    RED_BOOSTER("Booster rojo", 45), WHITE_BOOSTER("Booster de montaña", 45);

    public final String label;
    public final int minutes;

    Pickup(String label, int minutes) { this.label = label; this.minutes = minutes; }

    public String route() { return "recoger." + name(); }
}
