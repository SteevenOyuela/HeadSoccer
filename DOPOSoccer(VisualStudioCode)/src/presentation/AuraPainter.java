package presentation;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Stroke;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;

/**
 * Aura del poder activo, distinta por país en su FORMA (no solo en el color). Se dibuja DETRÁS del
 * personaje, alrededor de su silueta ({@code body}), en coordenadas del dominio y animada con el
 * reloj real:
 * <ul>
 * <li>Colombia: destellos amarillos, azules y rojos que suben alrededor del cuerpo.</li>
 * <li>Corea del Sur: llama azul ondulante que rodea la silueta.</li>
 * <li>Camerún: crepitar eléctrico, rayitos quebrados que aparecen y desaparecen.</li>
 * <li>Nigeria: tres anillos verdes que giran a distintas alturas.</li>
 * <li>Estados Unidos: dos copias fantasma del personaje (las dibuja {@link CharacterSprite},
 * que tiene la imagen); aquí solo un resplandor tenue.</li>
 * <li>Alemania: lenguas de fuego que suben, con brasas.</li>
 * </ul>
 * No crea fuentes, gradientes ni imágenes en cada cuadro: reutiliza sus formas y los colores en
 * caché de {@link FxPalette}. Solo se usa en el hilo de Swing.
 */
final class AuraPainter {

    private static final int SPARKLES = 12;
    private static final int FLAME_POINTS = 32;
    private static final int BOLTS = 6;
    private static final long BOLT_REFRESH_NANOS = 70_000_000L;
    private static final int FIRE_TONGUES = 7;
    private static final int EMBERS = 8;
    private static final Stroke RING_STROKE = new BasicStroke(2.5f);
    private static final Stroke BOLT_GLOW = new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    private static final Stroke BOLT_CORE = new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    private static final Color WHITE = Color.WHITE;
    private static final Color FIRE_YELLOW = new Color(0xFDE047);

    private static final Path2D.Float PATH = new Path2D.Float();
    private static final Ellipse2D.Float ELLIPSE = new Ellipse2D.Float();

    private AuraPainter() {
    }

    /** Dibuja el aura del país alrededor de {@code body} (la caja de la imagen del personaje). */
    static void draw(Graphics2D g2, PowerVisual visual, Rectangle body, long nanoTime) {
        double t = FxPalette.seconds(nanoTime);
        Stroke oldStroke = g2.getStroke();
        switch (visual) {
            case COLOMBIA:
                drawSparkles(g2, visual, body, t);
                break;
            case SOUTH_KOREA:
                drawBlueFlame(g2, visual, body, t);
                break;
            case CAMEROON:
                drawCrackle(g2, visual, body, nanoTime);
                break;
            case NIGERIA:
                drawRings(g2, visual, body, t);
                break;
            case UNITED_STATES:
                glow(g2, visual.getPrimary(), body, 70, 1.5f);
                break;
            case GERMANY:
                drawFire(g2, visual, body, t);
                break;
            default:
                // País nuevo sin aura propia todavía: un resplandor de sus dos colores.
                glow(g2, visual.getSecondary(), body, 70, 1.6f);
                glow(g2, visual.getPrimary(), body, 110, 1.3f);
        }
        g2.setStroke(oldStroke);
    }

    /** Resplandor elíptico suave (fondo de algunas auras). */
    private static void glow(Graphics2D g2, Color color, Rectangle body, int alpha, float size) {
        float w = body.width * size;
        float h = body.height * size * 0.9f;
        g2.setColor(FxPalette.alpha(color, alpha));
        ELLIPSE.setFrame(body.getCenterX() - w / 2, body.getCenterY() - h / 2, w, h);
        g2.fill(ELLIPSE);
    }

    /** Colombia: destellos tricolor que nacen a los pies y suben alrededor del cuerpo. */
    private static void drawSparkles(Graphics2D g2, PowerVisual visual, Rectangle body, double t) {
        glow(g2, visual.getPrimary(), body, 45, 1.4f);
        float bottom = body.y + body.height;
        for (int i = 0; i < SPARKLES; i++) {
            float phase = FxPalette.fraction(t * 0.7 + i / (double) SPARKLES);
            float side = (FxPalette.hash(i * 31 + 7) - 0.5f) * body.width * 1.5f;
            float x = (float) (body.getCenterX() + side + Math.sin(t * 3 + i) * 4);
            float y = bottom - phase * body.height * 1.3f;
            float radius = 2.5f + 4f * (1 - phase);
            Color color = i % 3 == 0 ? visual.getPrimary() : i % 3 == 1 ? visual.getSecondary() : visual.getAccent();
            g2.setColor(FxPalette.alpha(color, Math.round(255 * (1 - phase))));
            ParticleSystem.fourPointStar(PATH, x, y, radius);
            g2.fill(PATH);
        }
    }

    /** Corea del Sur: llama azul que rodea la silueta, con lenguas que ondulan hacia arriba. */
    private static void drawBlueFlame(Graphics2D g2, PowerVisual visual, Rectangle body, double t) {
        fillFlameShape(g2, body, t, 1.0f, FxPalette.alpha(visual.getPrimary(), 120));
        fillFlameShape(g2, body, t + 0.4, 0.82f, FxPalette.alpha(visual.getSecondary(), 130));
    }

    private static void fillFlameShape(Graphics2D g2, Rectangle body, double t, float size, Color color) {
        float cx = (float) body.getCenterX();
        float cy = (float) body.getCenterY();
        float rx = body.width * 0.78f * size;
        float ry = body.height * 0.62f * size;
        PATH.reset();
        for (int i = 0; i < FLAME_POINTS; i++) {
            double angle = i * 2 * Math.PI / FLAME_POINTS;
            double up = Math.max(0, -Math.sin(angle));
            double wave = 1 + 0.06 * Math.sin(7 * angle - t * 6)
                    + 0.32 * up * up * (0.6 + 0.4 * Math.sin(5 * angle + t * 9));
            float x = (float) (cx + Math.cos(angle) * rx * wave);
            float y = (float) (cy + Math.sin(angle) * ry * wave);
            if (i == 0) {
                PATH.moveTo(x, y);
            } else {
                PATH.lineTo(x, y);
            }
        }
        PATH.closePath();
        g2.setColor(color);
        g2.fill(PATH);
    }

    /** Camerún: chisporroteo de rayitos quebrados alrededor del cuerpo que aparecen y desaparecen. */
    private static void drawCrackle(Graphics2D g2, PowerVisual visual, Rectangle body, long nanoTime) {
        glow(g2, visual.getSecondary(), body, 70, 1.5f);
        int bucket = (int) (nanoTime / BOLT_REFRESH_NANOS);
        float cx = (float) body.getCenterX();
        float cy = (float) body.getCenterY();
        float rx = body.width * 0.62f;
        float ry = body.height * 0.55f;
        for (int b = 0; b < BOLTS; b++) {
            int seed = bucket * 97 + b * 13;
            if (FxPalette.hash(seed) < 0.3f) {
                continue; // este rayito "se apagó" en este instante
            }
            double angle = FxPalette.hash(seed + 1) * 2 * Math.PI;
            float x = (float) (cx + Math.cos(angle) * rx);
            float y = (float) (cy + Math.sin(angle) * ry);
            jaggedLine(PATH, x, y, (float) Math.cos(angle), (float) Math.sin(angle), 16, 4, seed);
            g2.setStroke(BOLT_GLOW);
            g2.setColor(FxPalette.alpha(visual.getSecondary(), 200));
            g2.draw(PATH);
            g2.setStroke(BOLT_CORE);
            g2.setColor(visual.getPrimary());
            g2.draw(PATH);
        }
    }

    /**
     * Llena {@code path} con una línea quebrada de {@code segments} tramos que sale de (x, y) en la
     * dirección (dx, dy) y mide unos {@code length} px; los quiebres salen de {@code seed}.
     */
    static void jaggedLine(Path2D.Float path, float x, float y, float dx, float dy, float length, int segments,
            int seed) {
        path.reset();
        path.moveTo(x, y);
        float step = length / segments;
        for (int s = 1; s <= segments; s++) {
            float side = (FxPalette.hash(seed * 7 + s) - 0.5f) * step * 1.6f;
            x += dx * step - dy * side;
            y += dy * step + dx * side;
            path.lineTo(x, y);
        }
    }

    /** Nigeria: tres anillos verdes que giran, cada uno a su altura y en sentido alterno. */
    private static void drawRings(Graphics2D g2, PowerVisual visual, Rectangle body, double t) {
        float cx = (float) body.getCenterX();
        float rx = body.width * 0.82f;
        float ry = rx * 0.26f;
        float[] heights = { 0.25f, 0.55f, 0.85f };
        g2.setStroke(RING_STROKE);
        for (int r = 0; r < heights.length; r++) {
            float y = body.y + body.height * heights[r];
            g2.setColor(FxPalette.alpha(visual.getPrimary(), 170));
            ELLIPSE.setFrame(cx - rx, y - ry, rx * 2, ry * 2);
            g2.draw(ELLIPSE);
            double speed = (r % 2 == 0 ? 1 : -1) * (3.5 + r);
            for (int k = 0; k < 3; k++) {
                double angle = t * speed + k * 2 * Math.PI / 3;
                float px = (float) (cx + Math.cos(angle) * rx);
                float py = (float) (y + Math.sin(angle) * ry);
                boolean front = Math.sin(angle) > 0;
                float dot = front ? 3.5f : 2.2f;
                g2.setColor(front ? WHITE : FxPalette.alpha(visual.getPrimary(), 220));
                ELLIPSE.setFrame(px - dot, py - dot, dot * 2, dot * 2);
                g2.fill(ELLIPSE);
            }
        }
    }

    /** Alemania: lenguas de fuego que suben desde los pies y por los lados, con brasas. */
    private static void drawFire(Graphics2D g2, PowerVisual visual, Rectangle body, double t) {
        glow(g2, visual.getSecondary(), body, 50, 1.4f);
        float bottom = body.y + body.height;
        for (int i = 0; i < FIRE_TONGUES; i++) {
            float x = body.x - body.width * 0.15f + body.width * 1.3f * i / (FIRE_TONGUES - 1);
            float edge = Math.abs(i - (FIRE_TONGUES - 1) / 2f) / ((FIRE_TONGUES - 1) / 2f);
            float flicker = (float) (0.5 + 0.5 * Math.sin(t * 11 + i * 1.7));
            float height = body.height * (0.55f + 0.45f * edge) * (0.7f + 0.45f * flicker);
            float width = body.width * 0.32f;
            flameTongue(PATH, x, bottom, width, height);
            g2.setColor(FxPalette.alpha(visual.getSecondary(), 170));
            g2.fill(PATH);
            flameTongue(PATH, x, bottom, width * 0.55f, height * 0.65f);
            g2.setColor(FxPalette.alpha(visual.getPrimary(), 200));
            g2.fill(PATH);
        }
        for (int i = 0; i < EMBERS; i++) {
            float phase = FxPalette.fraction(t * 0.9 + i / (double) EMBERS);
            float x = (float) (body.getCenterX() + (FxPalette.hash(i * 17 + 3) - 0.5f) * body.width * 1.4f
                    + Math.sin(t * 4 + i) * 3);
            float y = bottom - phase * body.height * 1.4f;
            float r = 2f * (1 - phase) + 1;
            g2.setColor(FxPalette.alpha(i % 2 == 0 ? FIRE_YELLOW : visual.getPrimary(), Math.round(255 * (1 - phase))));
            ELLIPSE.setFrame(x - r, y - r, r * 2, r * 2);
            g2.fill(ELLIPSE);
        }
    }

    /** Llena {@code path} con una lengua de fuego (gota invertida) con base en (x, baseY). */
    static void flameTongue(Path2D.Float path, float x, float baseY, float width, float height) {
        path.reset();
        path.moveTo(x - width / 2, baseY);
        path.quadTo(x - width / 2, baseY - height * 0.55f, x, baseY - height);
        path.quadTo(x + width / 2, baseY - height * 0.55f, x + width / 2, baseY);
        path.closePath();
    }
}
