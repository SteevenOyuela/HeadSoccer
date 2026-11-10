package presentation;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;

/**
 * Partículas de los efectos del partido (chispas, humo, llamas, escarcha y estrellas), en
 * coordenadas del dominio (se dibujan dentro de {@code fieldTransform()}).
 * <p>Usa arreglos preasignados de {@value #MAX_PARTICLES} posiciones: no crea objetos en cada
 * cuadro. Una partícula que muere se reemplaza por la última (orden sin importancia). Si se llena
 * el presupuesto ({@link #setBudget}), las nuevas se descartan. Quien la usa no la avanza en pausa
 * y la vacía al empezar o terminar un partido.
 */
public final class ParticleSystem {

    /** Tipos de partícula; cada uno se mueve y se dibuja distinto. */
    public enum Type {
        /** Chispa: cae con gravedad y deja una rayita. */
        SPARK,
        /** Humo o polvo: sube despacio, crece y se desvanece. */
        SMOKE,
        /** Llama: sube rápido y se achica. */
        FLAME,
        /** Escarcha: cae lento. */
        FROST,
        /** Estrella o destello: flota y se frena. */
        STAR
    }

    public static final int MAX_PARTICLES = 400;
    private static final float SPARK_GRAVITY = 600f;
    private static final float FROST_GRAVITY = 150f;
    private static final float SMOKE_LIFT = 25f;
    private static final float FLAME_LIFT = 140f;
    private static final float STAR_DRAG = 2.5f;
    private static final int SMOKE_MAX_ALPHA = 130;
    private static final Stroke SPARK_STROKE = new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);

    private final float[] x = new float[MAX_PARTICLES];
    private final float[] y = new float[MAX_PARTICLES];
    private final float[] vx = new float[MAX_PARTICLES];
    private final float[] vy = new float[MAX_PARTICLES];
    private final float[] life = new float[MAX_PARTICLES];
    private final float[] maxLife = new float[MAX_PARTICLES];
    private final float[] size = new float[MAX_PARTICLES];
    private final Color[] color = new Color[MAX_PARTICLES];
    private final Type[] type = new Type[MAX_PARTICLES];
    private int count;
    private int budget = MAX_PARTICLES;

    /** Formas reutilizadas al dibujar (sin crear objetos por partícula). */
    private final Ellipse2D.Float ellipse = new Ellipse2D.Float();
    private final Line2D.Float line = new Line2D.Float();
    private final Path2D.Float star = new Path2D.Float();

    /**
     * Agrega una partícula si queda presupuesto.
     * @param lifetime segundos que vive
     * @param radius   radio inicial (px del dominio)
     */
    public void spawn(Type kind, float px, float py, float pvx, float pvy, float lifetime, float radius, Color tint) {
        if (count >= budget || lifetime <= 0) {
            return;
        }
        int i = count++;
        x[i] = px;
        y[i] = py;
        vx[i] = pvx;
        vy[i] = pvy;
        life[i] = lifetime;
        maxLife[i] = lifetime;
        size[i] = radius;
        color[i] = tint;
        type[i] = kind;
    }

    /** Avanza {@code dt} segundos: mueve, aplica gravedad o empuje y quita las que mueren. */
    public void update(float dt) {
        int i = 0;
        while (i < count) {
            life[i] -= dt;
            if (life[i] <= 0) {
                removeAt(i);
                continue;
            }
            switch (type[i]) {
                case SPARK:
                    vy[i] += SPARK_GRAVITY * dt;
                    break;
                case FROST:
                    vy[i] += FROST_GRAVITY * dt;
                    break;
                case SMOKE:
                    vy[i] -= SMOKE_LIFT * dt;
                    break;
                case FLAME:
                    vy[i] -= FLAME_LIFT * dt;
                    break;
                default:
                    float drag = Math.max(0, 1 - STAR_DRAG * dt);
                    vx[i] *= drag;
                    vy[i] *= drag;
            }
            x[i] += vx[i] * dt;
            y[i] += vy[i] * dt;
            i++;
        }
    }

    private void removeAt(int i) {
        int last = --count;
        x[i] = x[last];
        y[i] = y[last];
        vx[i] = vx[last];
        vy[i] = vy[last];
        life[i] = life[last];
        maxLife[i] = maxLife[last];
        size[i] = size[last];
        color[i] = color[last];
        type[i] = type[last];
        color[last] = null;
    }

    /** Dibuja todas las partículas (coordenadas del dominio). */
    public void draw(Graphics2D g2) {
        Stroke oldStroke = g2.getStroke();
        for (int i = 0; i < count; i++) {
            float left = life[i] / maxLife[i];
            switch (type[i]) {
                case SPARK:
                    g2.setStroke(SPARK_STROKE);
                    g2.setColor(FxPalette.alpha(color[i], Math.round(255 * left)));
                    line.setLine(x[i], y[i], x[i] - vx[i] * 0.025f, y[i] - vy[i] * 0.025f);
                    g2.draw(line);
                    break;
                case SMOKE:
                    float grown = size[i] * (1 + 1.4f * (1 - left));
                    g2.setColor(FxPalette.alpha(color[i], Math.round(SMOKE_MAX_ALPHA * left)));
                    ellipse.setFrame(x[i] - grown, y[i] - grown, grown * 2, grown * 2);
                    g2.fill(ellipse);
                    break;
                case FLAME:
                    float r = size[i] * (0.35f + 0.65f * left);
                    g2.setColor(FxPalette.alpha(color[i], Math.round(230 * left)));
                    ellipse.setFrame(x[i] - r, y[i] - r * 1.4f, r * 2, r * 2.8f);
                    g2.fill(ellipse);
                    break;
                case FROST:
                    g2.setColor(FxPalette.alpha(color[i], Math.round(220 * left)));
                    ellipse.setFrame(x[i] - size[i], y[i] - size[i], size[i] * 2, size[i] * 2);
                    g2.fill(ellipse);
                    break;
                default:
                    g2.setColor(FxPalette.alpha(color[i], Math.round(255 * Math.min(1, left * 1.5f))));
                    fourPointStar(star, x[i], y[i], size[i]);
                    g2.fill(star);
            }
        }
        g2.setStroke(oldStroke);
    }

    /** Llena {@code path} con una estrella de 4 puntas (un destello) centrada en (cx, cy). */
    static void fourPointStar(Path2D.Float path, float cx, float cy, float radius) {
        float inner = radius * 0.3f;
        path.reset();
        path.moveTo(cx, cy - radius);
        path.lineTo(cx + inner, cy - inner);
        path.lineTo(cx + radius, cy);
        path.lineTo(cx + inner, cy + inner);
        path.lineTo(cx, cy + radius);
        path.lineTo(cx - inner, cy + inner);
        path.lineTo(cx - radius, cy);
        path.lineTo(cx - inner, cy - inner);
        path.closePath();
    }

    /** Vacía el sistema (al empezar o terminar un partido). */
    public void clear() {
        for (int i = 0; i < count; i++) {
            color[i] = null;
        }
        count = 0;
    }

    /** Cuántas partículas puede haber a la vez (se baja si el juego va lento). */
    public void setBudget(int maxParticles) {
        budget = Math.max(0, Math.min(MAX_PARTICLES, maxParticles));
    }

    public int getBudget() {
        return budget;
    }

    public int size() {
        return count;
    }
}
