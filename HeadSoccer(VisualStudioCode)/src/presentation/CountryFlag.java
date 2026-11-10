package presentation;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JComponent;

/**
 * Bandera simplificada de un país de {@link domain.HeadSoccer#COUNTRIES}, dibujada con Java2D:
 * esquinas redondeadas y un borde fino oscuro para que se lea sobre las tarjetas oscuras del HUD.
 * Un país desconocido se muestra como una bandera gris.
 */
public class CountryFlag extends JComponent {

    public static final int DEFAULT_WIDTH = 36;
    public static final int DEFAULT_HEIGHT = 24;
    private static final float CORNER = 6f;
    private static final Color EDGE = new Color(15, 23, 42, 150);
    private static final Color UNKNOWN = new Color(0x94A3B8);

    private static final Color WHITE = Color.WHITE;
    private static final Color COLOMBIA_YELLOW = new Color(0xFCD116);
    private static final Color COLOMBIA_BLUE = new Color(0x003893);
    private static final Color COLOMBIA_RED = new Color(0xCE1126);
    private static final Color BRAZIL_GREEN = new Color(0x009C3B);
    private static final Color BRAZIL_YELLOW = new Color(0xFFDF00);
    private static final Color BRAZIL_BLUE = new Color(0x002776);
    private static final Color ARGENTINA_BLUE = new Color(0x74ACDF);
    private static final Color SUN = new Color(0xF6B40E);
    private static final Color SPAIN_RED = new Color(0xAA151B);
    private static final Color SPAIN_YELLOW = new Color(0xF1BF00);
    private static final Color FRANCE_BLUE = new Color(0x0055A4);
    private static final Color FRANCE_RED = new Color(0xEF4135);
    private static final Color GERMANY_BLACK = new Color(0x000000);
    private static final Color GERMANY_RED = new Color(0xDD0000);
    private static final Color GERMANY_GOLD = new Color(0xFFCE00);
    private static final Color ITALY_GREEN = new Color(0x009246);
    private static final Color ITALY_RED = new Color(0xCE2B37);
    private static final Color ENGLAND_RED = new Color(0xCF142B);
    private static final Color MEXICO_GREEN = new Color(0x006847);
    private static final Color MEXICO_RED = new Color(0xCE1126);
    private static final Color MEXICO_EMBLEM = new Color(0x8C5A2B);
    private static final Color PORTUGAL_GREEN = new Color(0x006600);
    private static final Color PORTUGAL_RED = new Color(0xFF0000);
    private static final Color NETHERLANDS_RED = new Color(0xAE1C28);
    private static final Color NETHERLANDS_BLUE = new Color(0x21468B);
    private static final Color BELGIUM_BLACK = new Color(0x000000);
    private static final Color BELGIUM_YELLOW = new Color(0xFAE042);
    private static final Color BELGIUM_RED = new Color(0xED2939);
    private static final Color URUGUAY_BLUE = new Color(0x0038A8);
    private static final Color CROATIA_RED = new Color(0xFF0000);
    private static final Color CROATIA_BLUE = new Color(0x171796);
    private static final Color JAPAN_RED = new Color(0xBC002D);

    private String country;

    public CountryFlag() {
        setOpaque(false);
        Dimension size = new Dimension(DEFAULT_WIDTH, DEFAULT_HEIGHT);
        setPreferredSize(size);
        setMinimumSize(size);
        setMaximumSize(size);
    }

    /** Cambia el país de la bandera (sin repintar si no cambió). */
    public void setCountry(String country) {
        if (country == null ? this.country != null : !country.equals(this.country)) {
            this.country = country;
            setToolTipText(country);
            repaint();
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        if (country == null || country.isEmpty()) {
            return;
        }
        int w = Math.min(getWidth(), DEFAULT_WIDTH);
        int h = Math.min(getHeight(), DEFAULT_HEIGHT);
        Graphics2D g2 = (Graphics2D) g.create();
        paintFlag(g2, country, (getWidth() - w) / 2f, (getHeight() - h) / 2f, w, h);
        g2.dispose();
    }

    /** Dibuja la bandera del país en el rectángulo dado. */
    public static void paintFlag(Graphics2D g, String country, float x, float y, float w, float h) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Shape outline = new RoundRectangle2D.Float(x, y, w, h, CORNER, CORNER);
        g2.clip(outline);
        g2.translate(x, y);
        paintDesign(g2, country == null ? "" : country, w, h);
        g2.dispose();

        Graphics2D border = (Graphics2D) g.create();
        border.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        border.setColor(EDGE);
        border.setStroke(new BasicStroke(1f));
        border.draw(new RoundRectangle2D.Float(x + 0.5f, y + 0.5f, w - 1, h - 1, CORNER, CORNER));
        border.dispose();
    }

    private static void paintDesign(Graphics2D g2, String country, float w, float h) {
        switch (country) {
            case "Colombia":
                horizontal(g2, w, h, new Color[] { COLOMBIA_YELLOW, COLOMBIA_BLUE, COLOMBIA_RED },
                        new float[] { 2, 1, 1 });
                break;
            case "Argentina":
                horizontal(g2, w, h, new Color[] { ARGENTINA_BLUE, WHITE, ARGENTINA_BLUE }, null);
                disc(g2, SUN, w / 2, h / 2, h * 0.11f);
                break;
            case "España":
                horizontal(g2, w, h, new Color[] { SPAIN_RED, SPAIN_YELLOW, SPAIN_RED }, new float[] { 1, 2, 1 });
                break;
            case "Alemania":
                horizontal(g2, w, h, new Color[] { GERMANY_BLACK, GERMANY_RED, GERMANY_GOLD }, null);
                break;
            case "Países Bajos":
                horizontal(g2, w, h, new Color[] { NETHERLANDS_RED, WHITE, NETHERLANDS_BLUE }, null);
                break;
            case "Croacia":
                horizontal(g2, w, h, new Color[] { CROATIA_RED, WHITE, CROATIA_BLUE }, null);
                croatianShield(g2, w, h);
                break;
            case "Uruguay":
                uruguay(g2, w, h);
                break;
            case "Francia":
                vertical(g2, w, h, new Color[] { FRANCE_BLUE, WHITE, FRANCE_RED }, null);
                break;
            case "Italia":
                vertical(g2, w, h, new Color[] { ITALY_GREEN, WHITE, ITALY_RED }, null);
                break;
            case "México":
                vertical(g2, w, h, new Color[] { MEXICO_GREEN, WHITE, MEXICO_RED }, null);
                disc(g2, MEXICO_EMBLEM, w / 2, h / 2, h * 0.13f);
                break;
            case "Bélgica":
                vertical(g2, w, h, new Color[] { BELGIUM_BLACK, BELGIUM_YELLOW, BELGIUM_RED }, null);
                break;
            case "Portugal":
                vertical(g2, w, h, new Color[] { PORTUGAL_GREEN, PORTUGAL_RED }, new float[] { 2, 3 });
                disc(g2, SUN, w * 0.4f, h / 2, h * 0.17f);
                break;
            case "Brasil":
                brazil(g2, w, h);
                break;
            case "Japón":
                fill(g2, WHITE, 0, 0, w, h);
                disc(g2, JAPAN_RED, w / 2, h / 2, h * 0.3f);
                break;
            case "Inglaterra":
                fill(g2, WHITE, 0, 0, w, h);
                float bar = h * 0.2f;
                fill(g2, ENGLAND_RED, 0, (h - bar) / 2, w, bar);
                fill(g2, ENGLAND_RED, (w - bar) / 2, 0, bar, h);
                break;
            default:
                fill(g2, UNKNOWN, 0, 0, w, h);
        }
    }

    /** Franjas horizontales de arriba hacia abajo; {@code weights} da el alto relativo (null = iguales). */
    private static void horizontal(Graphics2D g2, float w, float h, Color[] colors, float[] weights) {
        float total = sum(weights, colors.length);
        float y = 0;
        for (int i = 0; i < colors.length; i++) {
            float stripe = h * weight(weights, i) / total;
            fill(g2, colors[i], 0, y, w, stripe + 0.5f);
            y += stripe;
        }
    }

    /** Franjas verticales de izquierda a derecha; {@code weights} da el ancho relativo (null = iguales). */
    private static void vertical(Graphics2D g2, float w, float h, Color[] colors, float[] weights) {
        float total = sum(weights, colors.length);
        float x = 0;
        for (int i = 0; i < colors.length; i++) {
            float stripe = w * weight(weights, i) / total;
            fill(g2, colors[i], x, 0, stripe + 0.5f, h);
            x += stripe;
        }
    }

    /** Nueve franjas blancas y azules y el cantón blanco con el sol. */
    private static void uruguay(Graphics2D g2, float w, float h) {
        Color[] stripes = new Color[9];
        for (int i = 0; i < stripes.length; i++) {
            stripes[i] = i % 2 == 0 ? WHITE : URUGUAY_BLUE;
        }
        horizontal(g2, w, h, stripes, null);
        float canton = h * 5 / 9f;
        fill(g2, WHITE, 0, 0, canton, canton);
        disc(g2, SUN, canton / 2, canton / 2, canton * 0.28f);
    }

    /** Verde con el rombo amarillo y el círculo azul. */
    private static void brazil(Graphics2D g2, float w, float h) {
        fill(g2, BRAZIL_GREEN, 0, 0, w, h);
        float inset = h * 0.12f;
        Path2D rhombus = new Path2D.Float();
        rhombus.moveTo(w / 2, inset);
        rhombus.lineTo(w - inset, h / 2);
        rhombus.lineTo(w / 2, h - inset);
        rhombus.lineTo(inset, h / 2);
        rhombus.closePath();
        g2.setColor(BRAZIL_YELLOW);
        g2.fill(rhombus);
        disc(g2, BRAZIL_BLUE, w / 2, h / 2, h * 0.22f);
    }

    /** Escudo ajedrezado rojo y blanco en el centro (simplificado a 3×3). */
    private static void croatianShield(Graphics2D g2, float w, float h) {
        float size = h * 0.42f;
        float cell = size / 3;
        float left = (w - size) / 2;
        float top = (h - size) / 2;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                fill(g2, (row + col) % 2 == 0 ? CROATIA_RED : WHITE, left + col * cell, top + row * cell,
                        cell + 0.3f, cell + 0.3f);
            }
        }
    }

    private static void fill(Graphics2D g2, Color color, float x, float y, float w, float h) {
        g2.setColor(color);
        g2.fill(new Rectangle2D.Float(x, y, w, h));
    }

    private static void disc(Graphics2D g2, Color color, float cx, float cy, float radius) {
        g2.setColor(color);
        g2.fill(new Ellipse2D.Float(cx - radius, cy - radius, radius * 2, radius * 2));
    }

    private static float weight(float[] weights, int index) {
        return weights == null ? 1 : weights[index];
    }

    private static float sum(float[] weights, int count) {
        if (weights == null) {
            return count;
        }
        float total = 0;
        for (float weight : weights) {
            total += weight;
        }
        return total;
    }
}
