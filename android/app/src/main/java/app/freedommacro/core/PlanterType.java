package app.freedommacro.core;

import static app.freedommacro.core.Nectar.*;

/** Macetas permanentes: horas de crecimiento y qué néctares multiplican. */
public enum PlanterType {
    PLASTIC("Plastic", 2, 1), CANDY("Candy", 4, 1.2, MOTIVATING), RED_CLAY("Red Clay", 6, 1.2, INVIGORATING, SATISFYING),
    BLUE_CLAY("Blue Clay", 6, 1.2, REFRESHING, COMFORTING), TACKY("Tacky", 8, 1.25, SATISFYING, COMFORTING),
    PESTICIDE("Pesticide", 10, 1.3, SATISFYING, MOTIVATING), HEAT_TREATED("Heat-Treated", 12, 1.4, INVIGORATING, MOTIVATING),
    HYDROPONIC("Hydroponic", 12, 1.4, REFRESHING, COMFORTING), PETAL("Petal", 14, 1.5, COMFORTING, SATISFYING),
    PLENTY("Planter Of Plenty", 16, 1.5, Nectar.values());

    public final String label;
    public final int hours;
    private final double bonus;
    private final Nectar[] boosted;

    PlanterType(String label, int hours, double bonus, Nectar... boosted) { this.label = label; this.hours = hours; this.bonus = bonus; this.boosted = boosted; }

    public double multiplier(Nectar n) {
        for (Nectar b : boosted) if (b == n) return bonus;
        return 1;
    }
}
