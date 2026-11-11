package presentation;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JComponent;

/**
 * Espacio "+ Tienda": solo el contorno punteado de una tarjeta con un "+" y un texto ("Tienda" en
 * la selección de personaje; "Desbloquea más en la Tienda" al final del carrusel del inventario).
 * Al hacer clic (o con Enter, si está en el centro del carrusel) lleva a la tienda. Se muestra
 * mientras queden personajes por comprar. En el carrusel, a un lado se atenúa y el clic solo la
 * trae al centro.
 */
public class ShopSlotCard extends JComponent implements CarouselCard {

    /** Texto de la selección de personaje. */
    public static final String SHORT_TEXT = "Tienda";
    /** Texto del final del carrusel del inventario. */
    public static final String LONG_TEXT = "Desbloquea más en la Tienda";
    private static final Color FILL = new Color(15, 23, 42, 70);
    private static final Color FILL_HOVER = new Color(15, 23, 42, 130);
    private static final Color DIM_VEIL = new Color(15, 23, 42, 120);
    private static final Color DOT = new Color(251, 191, 36, 140);
    private static final BasicStroke DASHED = new BasicStroke(2.5f, BasicStroke.CAP_ROUND,
            BasicStroke.JOIN_ROUND, 10f, new float[] { 8f, 6f }, 0f);

    private final String text;
    private final Runnable onClick;
    private boolean hovered;
    private boolean featured = true;
    private boolean dimmed;

    /** Espacio con el texto corto ("Tienda"). */
    public ShopSlotCard(Runnable onClick) {
        this(SHORT_TEXT, onClick);
    }

    public ShopSlotCard(String text, Runnable onClick) {
        this.text = text;
        this.onClick = onClick;
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setToolTipText("Compra más personajes en la tienda");
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hovered = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hovered = false;
                repaint();
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                // A un lado del carrusel, el clic solo la trae al centro (lo hace el carrusel).
                if (featured) {
                    onClick.run();
                }
            }
        });
    }

    @Override
    public void setFeatured(boolean featured) {
        if (this.featured != featured) {
            this.featured = featured;
            repaint();
        }
    }

    @Override
    public void setDimmed(boolean dimmed) {
        if (this.dimmed != dimmed) {
            this.dimmed = dimmed;
            repaint();
        }
    }

    @Override
    public Color dotColor() {
        return DOT;
    }

    /** No es un personaje: no cuenta en "3 / 7". */
    @Override
    public boolean countsInCounter() {
        return false;
    }

    /** Enter en el centro abre la tienda. */
    @Override
    public void activate() {
        onClick.run();
    }

    @Override
    protected void paintComponent(Graphics g) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        Shape card = new RoundRectangle2D.Float(2, 2, w - 4, h - 4, Theme.RADIUS, Theme.RADIUS);
        g2.setColor(hovered && featured ? FILL_HOVER : FILL);
        g2.fill(card);
        Color ink = hovered ? Theme.POWER : Theme.TEXT_ON_DARK;
        g2.setColor(ink);
        g2.setStroke(DASHED);
        g2.draw(card);

        int pad = Math.max(6, w / 12);
        int width = w - 2 * pad;
        Font plusFont = CharacterCard.font(Font.BOLD, Math.max(20, Math.round(Math.min(h, w * 1.2f) * 0.38f)));
        Font textFont = CharacterCard.font(Font.BOLD, CharacterCard.clamp(Math.round(h * 0.11f), 11, 22));
        String[] lines = { text };
        if (g2.getFontMetrics(textFont).stringWidth(text) > width) {
            lines = CharacterCard.splitInTwo(text);
        }
        FontMetrics plus = g2.getFontMetrics(plusFont);
        FontMetrics metrics = CharacterCard.shrinkToFit(g2, textFont, lines, width);
        int blockH = plus.getAscent() + lines.length * metrics.getHeight();
        int top = (h - blockH) / 2;
        g2.setFont(plusFont);
        g2.drawString("+", (w - plus.stringWidth("+")) / 2, top + plus.getAscent() - plus.getDescent() / 2);
        g2.setFont(metrics.getFont());
        int baseline = top + plus.getAscent() + metrics.getAscent();
        for (String line : lines) {
            String shown = CharacterCard.fitText(line, metrics, width);
            g2.drawString(shown, (w - metrics.stringWidth(shown)) / 2, baseline);
            baseline += metrics.getHeight();
        }
        if (dimmed) {
            g2.setColor(DIM_VEIL);
            g2.fill(card);
        }
        g2.dispose();
    }
}
