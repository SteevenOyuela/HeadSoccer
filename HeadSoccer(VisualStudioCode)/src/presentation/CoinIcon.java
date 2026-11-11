package presentation;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import javax.swing.Icon;

/**
 * Moneda dibujada con Java2D (sin imágenes): disco dorado con borde y una barra en relieve. Se usa
 * como ícono de un JLabel (monedas del perfil) o se pinta directo en una tarjeta con
 * {@link #paint}.
 */
public class CoinIcon implements Icon {

    private static final Color FACE = new Color(0xFBBF24);
    private static final Color RIM = new Color(0xB45309);
    private static final Color SHINE = new Color(255, 255, 255, 150);

    private final int size;

    public CoinIcon(int size) {
        this.size = size;
    }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        paint(g2, x, y, size);
        g2.dispose();
    }

    /** Pinta una moneda de {@code size} px con su esquina superior izquierda en (x, y). */
    public static void paint(Graphics2D g2, int x, int y, int size) {
        float stroke = Math.max(1f, size / 10f);
        Ellipse2D coin = new Ellipse2D.Float(x + stroke / 2, y + stroke / 2, size - stroke, size - stroke);
        g2.setColor(FACE);
        g2.fill(coin);
        g2.setColor(RIM);
        g2.setStroke(new BasicStroke(stroke));
        g2.draw(coin);
        float inset = size * 0.3f;
        g2.draw(new Line2D.Float(x + size / 2f, y + inset, x + size / 2f, y + size - inset));
        g2.setColor(SHINE);
        g2.fill(new Ellipse2D.Float(x + size * 0.22f, y + size * 0.2f, size * 0.22f, size * 0.16f));
    }

    @Override
    public int getIconWidth() {
        return size;
    }

    @Override
    public int getIconHeight() {
        return size;
    }
}
