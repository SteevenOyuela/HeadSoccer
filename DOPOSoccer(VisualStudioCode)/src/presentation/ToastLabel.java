package presentation;

import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JComponent;
import javax.swing.JLayeredPane;
import javax.swing.Timer;

/**
 * Letrero breve arriba al centro de la ventana (por ejemplo, "SONIDO DESACTIVADO" al presionar M).
 * Va en la capa de ventanas emergentes de la ventana, encima de cualquier pantalla, y se oculta
 * solo a los {@value #VISIBLE_MS} ms. Píldora oscura translúcida con el texto claro, como las
 * tarjetas del HUD.
 */
class ToastLabel extends JComponent {

    private static final int VISIBLE_MS = 1600;
    private static final int TOP_MARGIN = 16;
    private static final int PADDING_X = 18;
    private static final int HEIGHT = 34;
    private static final Font FONT = new Font(Theme.FONT_FAMILY, Font.BOLD, 14);

    private final Timer hideTimer;
    private String text = "";

    ToastLabel() {
        setOpaque(false);
        setVisible(false);
        hideTimer = new Timer(VISIBLE_MS, e -> setVisible(false));
        hideTimer.setRepeats(false);
    }

    /** Muestra el texto centrado arriba de {@code layers} y reinicia el tiempo visible. */
    void show(JLayeredPane layers, String message) {
        if (getParent() != layers) {
            layers.add(this, JLayeredPane.POPUP_LAYER);
        }
        text = message;
        FontMetrics metrics = getFontMetrics(FONT);
        int width = metrics.stringWidth(text) + 2 * PADDING_X;
        setBounds((layers.getWidth() - width) / 2, TOP_MARGIN, width, HEIGHT);
        setVisible(true);
        repaint();
        hideTimer.restart();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();
        g2.setColor(Theme.HUD_CARD);
        g2.fillRoundRect(0, 0, w - 1, h - 1, h, h);
        g2.setColor(Theme.HUD_CARD_BORDER);
        g2.drawRoundRect(0, 0, w - 1, h - 1, h, h);
        g2.setFont(FONT);
        FontMetrics metrics = g2.getFontMetrics();
        g2.setColor(Theme.TEXT_ON_DARK);
        g2.drawString(text, (w - metrics.stringWidth(text)) / 2, (h - metrics.getHeight()) / 2 + metrics.getAscent());
        g2.dispose();
    }
}
