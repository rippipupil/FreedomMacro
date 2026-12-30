package app.freedommacro.core;

import java.util.ArrayList;
import java.util.List;

/** Recorridos para farmear. Todos empiezan y acaban en el centro, para no alejarse del sprinkler. */
public enum Pattern {
    SERPIENTE("Serpiente"), CUADRADOS("Cuadrados"), DIAMANTES("Diamantes"), ESPIRAL("Espiral"), CRUZ("Cruz"), QUIETO("Quieto");

    public final String label;

    Pattern(String label) { this.label = label; }

    /** @param span lado de la zona en studs. @param gap separación entre pasadas. */
    public List<Step> steps(double span, double gap) {
        List<Step> s = new ArrayList<>();
        double half = span / 2;
        int n = Math.max(1, (int) Math.round(span / gap));
        double g = span / n;
        switch (this) {
            case SERPIENTE:
                s.add(new Step(-half, half));
                for (int i = 0; i <= n; i++) {
                    s.add(new Step(i % 2 == 0 ? span : -span, 0));
                    if (i < n) s.add(new Step(0, -g));
                }
                // Acaba abajo, en el lado que toque según el número de pasadas
                s.add(new Step(n % 2 == 0 ? -half : half, half));
                break;
            case CUADRADOS:
                for (int i = 1; i <= Math.max(1, n / 2); i++) {
                    double r = i * half / Math.max(1, n / 2);
                    s.add(new Step(-r, r));
                    s.add(new Step(2 * r, 0));
                    s.add(new Step(0, -2 * r));
                    s.add(new Step(-2 * r, 0));
                    s.add(new Step(0, 2 * r));
                    s.add(new Step(r, -r));
                }
                break;
            case DIAMANTES:
                for (int i = 1; i <= Math.max(1, n / 2); i++) {
                    double r = i * half / Math.max(1, n / 2);
                    s.add(new Step(0, r));
                    s.add(new Step(r, -r));
                    s.add(new Step(-r, -r));
                    s.add(new Step(-r, r));
                    s.add(new Step(r, r));
                    s.add(new Step(0, -r));
                }
                break;
            case ESPIRAL: {
                List<Step> out = new ArrayList<>();
                double x = 0, y = 0;
                for (int i = 1; i * g <= span + 1e-6; i++) {
                    double d = i % 2 == 0 ? -i * g : i * g;
                    out.add(new Step(d, 0));
                    out.add(new Step(0, d));
                    x += d;
                    y += d;
                }
                s.addAll(out);
                for (int i = out.size() - 1; i >= 0; i--) s.add(new Step(-out.get(i).x, -out.get(i).y));   // deshace el camino
                break;
            }
            case CRUZ:
                for (int[] d : new int[][]{{0, 1}, {1, 1}, {1, 0}, {1, -1}, {0, -1}, {-1, -1}, {-1, 0}, {-1, 1}}) {
                    s.add(new Step(d[0] * half, d[1] * half));
                    s.add(new Step(-d[0] * half, -d[1] * half));
                }
                break;
            default: break;
        }
        return s;
    }
}
