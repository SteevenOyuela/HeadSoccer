package presentation;

import domain.HeadSoccer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.font.FontRenderContext;
import java.awt.font.GlyphVector;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;

/**
 * Lo que se ve SOBRE el personaje mientras sufre el efecto de un tiro de poder (el tinte y la
 * pose los pone {@link CharacterSprite}; el humo, el polvo y los destellos, {@link MatchVisuals}):
 * <ul>
 * <li>Empuje: líneas de velocidad detrás del cuerpo ({@link #drawBehind}).</li>
 * <li>Electrocutado: 3 o 4 rayos que recorren el contorno, regenerados cada ~80 ms.</li>
 * <li>Quemado: llamitas pegadas al cuerpo.</li>
 * <li>Confusión: varios "?" orbitando la cabeza.</li>
 * </ul>
 * Reutiliza sus formas y trazos: no crea fuentes ni formas nuevas en cada cuadro.
 */
final class EffectPainter {

    private static final long BOLT_REFRESH_NANOS = 80_000_000L;
    private static final int CONTOUR_BOLTS = 4;
    private static final int SPEED_LINES = 5;
    private static final int BODY_FLAMES = 5;
    private static final int QUESTION_MARKS = 3;
    private static final Stroke BOLT_GLOW = new BasicStroke(4.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    private static final Stroke BOLT_CORE = new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    private static final Stroke SPEED_STROKE = new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    private static final Stroke MARK_EDGE = new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    private static final Color ELECTRIC_GLOW = new Color(0x60A5FA);
    private static final Color ELECTRIC_CORE = new Color(0xF8FAFC);
    private static final Color SPEED_LINE = Color.WHITE;
    private static final Color FLAME_OUTER = new Color(0xEA580C);
    private static final Color FLAME_INNER = new Color(0xFDE047);
    private static final Color MARK_FILL = Color.WHITE;
    private static final Color MARK_EDGE_COLOR = new Color(0x0F172A);
    private static final Font MARK_FONT = new Font("SansSerif", Font.BOLD, 22);

    private static final Path2D.Float PATH = new Path2D.Float();
    private static final Line2D.Float LINE = new Line2D.Float();
    /** Contorno del "?" en el origen (se calcula una sola vez). */
    private static Shape questionMark;
    private static Rectangle2D questionBounds;

    private EffectPainter() {
    }

    /** Lo que va DETRÁS del personaje: las líneas de velocidad del Empuje. */
    static void drawBehind(Graphics2D g2, String effectName, Rectangle body, float velocityX, long nanoTime) {
        if (!HeadSoccer.EFFECT_PUSH.equals(effectName) || Math.abs(velocityX) < 1) {
            return;
        }
        Stroke old = g2.getStroke();
        g2.setStroke(SPEED_STROKE);
        float back = velocityX > 0 ? -1 : 1;
        float edge = velocityX > 0 ? body.x : body.x + body.width;
        float strength = Math.min(1, Math.abs(velocityX) / 500f);
        int bucket = (int) (nanoTime / 60_000_000L);
        for (int i = 0; i < SPEED_LINES; i++) {
            float y = body.y + body.height * (0.15f + 0.7f * i / (SPEED_LINES - 1));
            float length = body.width * (0.6f + 0.8f * FxPalette.hash(bucket * 11 + i)) * strength;
            float start = edge + back * 4;
            g2.setColor(FxPalette.alpha(SPEED_LINE, Math.round(200 * strength)));
            LINE.setLine(start, y, start + back * length, y);
            g2.draw(LINE);
        }
        g2.setStroke(old);
    }

    /** Lo que va DELANTE del personaje: rayos, llamitas o los "?" orbitando. */
    static void drawFront(Graphics2D g2, String effectName, Rectangle body, Rectangle head, float scale,
            long nanoTime) {
        if (effectName == null) {
            return;
        }
        Stroke old = g2.getStroke();
        if (HeadSoccer.EFFECT_ELECTROCUTED.equals(effectName)) {
            drawContourBolts(g2, body, nanoTime);
        } else if (HeadSoccer.EFFECT_BURNED.equals(effectName)) {
            drawBodyFlames(g2, body, FxPalette.seconds(nanoTime));
        } else if (HeadSoccer.EFFECT_CONFUSION.equals(effectName)) {
            drawOrbitingMarks(g2, head, scale, FxPalette.seconds(nanoTime));
        }
        g2.setStroke(old);
    }

    /** 3 o 4 rayos que recorren el contorno del cuerpo; cambian cada ~80 ms. */
    private static void drawContourBolts(Graphics2D g2, Rectangle body, long nanoTime) {
        int bucket = (int) (nanoTime / BOLT_REFRESH_NANOS);
        int bolts = 3 + (FxPalette.hash(bucket) < 0.5f ? 0 : 1);
        float cx = (float) body.getCenterX();
        float cy = (float) body.getCenterY();
        float rx = body.width * 0.5f;
        float ry = body.height * 0.5f;
        for (int b = 0; b < bolts && b < CONTOUR_BOLTS; b++) {
            int seed = bucket * 53 + b * 7;
            double start = FxPalette.hash(seed) * 2 * Math.PI;
            double span = 0.9 + FxPalette.hash(seed + 1) * 0.8;
            PATH.reset();
            int steps = 6;
            for (int s = 0; s <= steps; s++) {
                double angle = start + span * s / steps;
                float jitter = 1 + (FxPalette.hash(seed * 31 + s) - 0.5f) * 0.35f;
                float x = (float) (cx + Math.cos(angle) * rx * jitter);
                float y = (float) (cy + Math.sin(angle) * ry * jitter);
                if (s == 0) {
                    PATH.moveTo(x, y);
                } else {
                    PATH.lineTo(x, y);
                }
            }
            g2.setStroke(BOLT_GLOW);
            g2.setColor(FxPalette.alpha(ELECTRIC_GLOW, 190));
            g2.draw(PATH);
            g2.setStroke(BOLT_CORE);
            g2.setColor(ELECTRIC_CORE);
            g2.draw(PATH);
        }
    }

    /** Llamitas pegadas al cuerpo que tiemblan (el humo lo sueltan las partículas). */
    private static void drawBodyFlames(Graphics2D g2, Rectangle body, double t) {
        for (int i = 0; i < BODY_FLAMES; i++) {
            float fx = body.x + body.width * (0.12f + 0.76f * FxPalette.hash(i * 19 + 5));
            float fy = body.y + body.height * (0.35f + 0.6f * FxPalette.hash(i * 23 + 11));
            float flicker = (float) (0.6 + 0.4 * Math.sin(t * 14 + i * 2.1));
            float h = body.height * 0.24f * flicker;
            float w = body.width * 0.18f;
            AuraPainter.flameTongue(PATH, fx, fy, w, h);
            g2.setColor(FxPalette.alpha(FLAME_OUTER, 210));
            g2.fill(PATH);
            AuraPainter.flameTongue(PATH, fx, fy, w * 0.5f, h * 0.6f);
            g2.setColor(FxPalette.alpha(FLAME_INNER, 230));
            g2.fill(PATH);
        }
    }

    /** Tres "?" blancos con borde oscuro que giran alrededor de la cabeza. */
    private static void drawOrbitingMarks(Graphics2D g2, Rectangle head, float scale, double t) {
        if (questionMark == null) {
            FontRenderContext context = g2.getFontRenderContext();
            GlyphVector glyph = MARK_FONT.createGlyphVector(context, "?");
            questionMark = glyph.getOutline();
            questionBounds = questionMark.getBounds2D();
        }
        float cx = (float) head.getCenterX();
        float cy = head.y - 6 * scale;
        float rx = Math.max(18, head.width * 0.7f);
        float ry = rx * 0.35f;
        float size = Math.max(0.7f, scale);
        for (int i = 0; i < QUESTION_MARKS; i++) {
            double angle = t * 2.4 + i * 2 * Math.PI / QUESTION_MARKS;
            float x = (float) (cx + Math.cos(angle) * rx);
            float y = (float) (cy + Math.sin(angle) * ry);
            Graphics2D g = (Graphics2D) g2.create();
            g.translate(x, y);
            g.scale(size, size);
            g.translate(-questionBounds.getCenterX(), -questionBounds.getCenterY());
            g.setStroke(MARK_EDGE);
            g.setColor(MARK_EDGE_COLOR);
            g.draw(questionMark);
            g.setColor(MARK_FILL);
            g.fill(questionMark);
            g.dispose();
        }
    }
}
