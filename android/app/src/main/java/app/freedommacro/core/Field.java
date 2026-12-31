package app.freedommacro.core;

import static app.freedommacro.core.Nectar.*;

/** Campos con su tamaño en flores (wiki), el néctar que dan, las abejas que pide su zona y si las rutas de Natro llegan mirando a lo largo. Una flor mide 4 studs. */
public enum Field {
    PINE_TREE("Pine Tree Forest", 31, 23, COMFORTING, 15, true), BLUE_FLOWER("Blue Flower Field", 43, 17, REFRESHING, 0, true),
    BAMBOO("Bamboo Field", 39, 18, COMFORTING, 5, true), STUMP("Stump Field", 24, 24, MOTIVATING, 10, true),
    SUNFLOWER("Sunflower Field", 20, 33, SATISFYING, 0, false), DANDELION("Dandelion Field", 36, 18, COMFORTING, 0, true),
    MUSHROOM("Mushroom Field", 32, 23, MOTIVATING, 0, false), CLOVER("Clover Field", 29, 26, INVIGORATING, 0, true),
    STRAWBERRY("Strawberry Field", 22, 26, REFRESHING, 5, false), SPIDER("Spider Field", 28, 26, MOTIVATING, 5, true),
    PINEAPPLE("Pineapple Patch", 33, 23, SATISFYING, 10, false), CACTUS("Cactus Field", 33, 18, INVIGORATING, 15, false),
    PUMPKIN("Pumpkin Patch", 33, 17, SATISFYING, 15, false), ROSE("Rose Field", 31, 20, MOTIVATING, 15, true),
    MOUNTAIN_TOP("Mountain Top Field", 24, 28, INVIGORATING, 25, true), PEPPER("Pepper Patch", 27, 21, INVIGORATING, 35, false),
    COCONUT("Coconut Field", 30, 21, REFRESHING, 35, false);

    public static final double FLOWER = 4;
    public final String label;
    public final int width, height;
    public final Nectar nectar;
    public final int bees;
    private final boolean along;

    Field(String label, int width, int height, Nectar nectar, int bees, boolean along) {
        this.label = label; this.width = width; this.height = height; this.nectar = nectar; this.bees = bees; this.along = along;
    }

    /** Medidas en studs, de lado a lado y de frente, tal como queda la cámara al llegar por una ruta de Natro. */
    public double across() { return FLOWER * (along ? Math.min(width, height) : Math.max(width, height)); }
    public double ahead() { return FLOWER * (along ? Math.max(width, height) : Math.min(width, height)); }

    public String route() { return "campo." + name(); }
}
