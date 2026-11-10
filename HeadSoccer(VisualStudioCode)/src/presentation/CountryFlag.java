package presentation;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Arc2D;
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
    private static final Color BLACK = new Color(0x000000);
    private static final Color COLOMBIA_YELLOW = new Color(0xFCD116);
    private static final Color COLOMBIA_BLUE = new Color(0x003893);
    private static final Color COLOMBIA_RED = new Color(0xCE1126);
    private static final Color KOREA_RED = new Color(0xCD2E3A);
    private static final Color KOREA_BLUE = new Color(0x0047A0);
    private static final Color CAMEROON_GREEN = new Color(0x007A5E);
    private static final Color CAMEROON_RED = new Color(0xCE1126);
    private static final Color CAMEROON_YELLOW = new Color(0xFCD116);
    private static final Color NIGERIA_GREEN = new Color(0x008751);
    private static final Color USA_RED = new Color(0xB22234);
    private static final Color USA_BLUE = new Color(0x3C3B6E);
    private static final Color GERMANY_RED = new Color(0xDD0000);
    private static final Color GERMANY_GOLD = new Color(0xFFCE00);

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
            case "Corea del Sur":
                southKorea(g2, w, h);
                break;
            case "Camerún":
                vertical(g2, w, h, new Color[] { CAMEROON_GREEN, CAMEROON_RED, CAMEROON_YELLOW }, null);
                g2.setColor(CAMEROON_YELLOW);
                g2.fill(star(w / 2, h / 2, h * 0.2f));
                break;
            case "Nigeria":
                vertical(g2, w, h, new Color[] { NIGERIA_GREEN, WHITE, NIGERIA_GREEN }, null);
                break;
            case "Estados Unidos":
                unitedStates(g2, w, h);
                break;
            case "Alemania":
                horizontal(g2, w, h, new Color[] { BLACK, GERMANY_RED, GERMANY_GOLD }, null);
                break;
            default:
                fill(g2, UNKNOWN, 0, 0, w, h);
        }
    }

    /**
     * Fondo blanco, el taegeuk (círculo rojo arriba y azul abajo, con la curva en S) y los cuatro
     * trigramas negros en las esquinas, simplificados a tres barras cada uno.
     */
    private static void southKorea(Graphics2D g2, float w, float h) {
        fill(g2, WHITE, 0, 0, w, h);
        float r = h * 0.25f;
        float cx = w / 2;
        float cy = h / 2;
        g2.setColor(KOREA_RED);
        g2.fill(new Arc2D.Float(cx - r, cy - r, 2 * r, 2 * r, 0, 180, Arc2D.PIE));
        g2.setColor(KOREA_BLUE);
        g2.fill(new Arc2D.Float(cx - r, cy - r, 2 * r, 2 * r, 180, 180, Arc2D.PIE));
        // La curva en S: medio círculo pequeño de cada color sobre el diámetro.
        disc(g2, KOREA_RED, cx - r / 2, cy, r / 2);
        disc(g2, KOREA_BLUE, cx + r / 2, cy, r / 2);

        float barLength = h * 0.2f;
        float barThickness = Math.max(1f, h * 0.045f);
        float[][] corners = { { w * 0.17f, h * 0.22f }, { w * 0.83f, h * 0.22f },
            { w * 0.17f, h * 0.78f }, { w * 0.83f, h * 0.78f } };
        double[] angles = { Math.toRadians(-33.7), Math.toRadians(33.7), Math.toRadians(33.7),
            Math.toRadians(-33.7) };
        g2.setColor(BLACK);
        for (int i = 0; i < corners.length; i++) {
            Graphics2D trigram = (Graphics2D) g2.create();
            trigram.translate(corners[i][0], corners[i][1]);
            trigram.rotate(angles[i] + Math.PI / 2);
            for (int bar = -1; bar <= 1; bar++) {
                trigram.fill(new Rectangle2D.Float(-barLength / 2, bar * barThickness * 1.8f - barThickness / 2,
                        barLength, barThickness));
            }
            trigram.dispose();
        }
    }

    /** Trece franjas rojas y blancas y el cantón azul con estrellas (simplificadas a puntos). */
    private static void unitedStates(Graphics2D g2, float w, float h) {
        Color[] stripes = new Color[13];
        for (int i = 0; i < stripes.length; i++) {
            stripes[i] = i % 2 == 0 ? USA_RED : WHITE;
        }
        horizontal(g2, w, h, stripes, null);
        float cantonWidth = w * 0.42f;
        float cantonHeight = h * 7 / 13f;
        fill(g2, USA_BLUE, 0, 0, cantonWidth, cantonHeight);
        int columns = 4;
        int rows = 3;
        float dot = Math.max(0.6f, h * 0.035f);
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                disc(g2, WHITE, cantonWidth * (column + 0.5f) / columns, cantonHeight * (row + 0.5f) / rows, dot);
            }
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

    /** Estrella de cinco puntas con la punta hacia arriba. */
    private static Shape star(float cx, float cy, float radius) {
        Path2D path = new Path2D.Float();
        for (int i = 0; i < 10; i++) {
            double r = i % 2 == 0 ? radius : radius * 0.4;
            double a = -Math.PI / 2 + i * Math.PI / 5;
            float px = (float) (cx + Math.cos(a) * r);
            float py = (float) (cy + Math.sin(a) * r);
            if (i == 0) {
                path.moveTo(px, py);
            } else {
                path.lineTo(px, py);
            }
        }
        path.closePath();
        return path;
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
