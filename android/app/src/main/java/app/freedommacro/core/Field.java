package app.freedommacro.core;

import static app.freedommacro.core.Nectar.*;

/** Campos con su tamaño en flores (wiki) y el néctar que dan. Una flor mide 4 studs. */
public enum Field {
    PINE_TREE("Pine Tree Forest", 31, 23, COMFORTING), BLUE_FLOWER("Blue Flower Field", 43, 17, REFRESHING),
    BAMBOO("Bamboo Field", 39, 18, COMFORTING), STUMP("Stump Field", 24, 24, MOTIVATING),
    SUNFLOWER("Sunflower Field", 20, 33, SATISFYING), DANDELION("Dandelion Field", 36, 18, COMFORTING),
    MUSHROOM("Mushroom Field", 32, 23, MOTIVATING), CLOVER("Clover Field", 29, 26, INVIGORATING),
    STRAWBERRY("Strawberry Field", 22, 26, REFRESHING), SPIDER("Spider Field", 28, 26, MOTIVATING),
    PINEAPPLE("Pineapple Patch", 33, 23, SATISFYING), CACTUS("Cactus Field", 33, 18, INVIGORATING),
    PUMPKIN("Pumpkin Patch", 33, 17, SATISFYING), ROSE("Rose Field", 31, 20, MOTIVATING),
    MOUNTAIN_TOP("Mountain Top Field", 24, 28, INVIGORATING), PEPPER("Pepper Patch", 27, 21, INVIGORATING),
    COCONUT("Coconut Field", 30, 21, REFRESHING);

    public static final double FLOWER = 4;
    public final String label;
    public final int width, height;
    public final Nectar nectar;

    Field(String label, int width, int height, Nectar nectar) { this.label = label; this.width = width; this.height = height; this.nectar = nectar; }

    public String route() { return "campo." + name(); }
}
