package presentation;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JLabel;
import javax.swing.SwingConstants;

/**
 * Etiqueta con una sombra suave de 1 px para que el texto se lea sobre imágenes de fondo.
 * Respeta la alineación horizontal de {@link JLabel} (izquierda, centro o derecha).
 */
public class ShadowLabel extends JLabel {

    public ShadowLabel(String text, Font font, Color color, int horizontalAlignment) {
        super(text, horizontalAlignment);
        setFont(font);
        setForeground(color);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setFont(getFont());
        FontMetrics metrics = g2.getFontMetrics();
        int textWidth = metrics.stringWidth(getText());
        int x;
        switch (getHorizontalAlignment()) {
            case SwingConstants.CENTER:
                x = (getWidth() - textWidth) / 2;
                break;
            case SwingConstants.RIGHT:
            case SwingConstants.TRAILING:
                x = getWidth() - textWidth - 1;
                break;
            default:
                x = 0;
        }
        int baseline = (getHeight() - metrics.getHeight()) / 2 + metrics.getAscent();
        g2.setColor(Theme.TEXT_SHADOW);
        g2.drawString(getText(), x + 1, baseline + 1);
        g2.setColor(getForeground());
        g2.drawString(getText(), x, baseline);
        g2.dispose();
    }
}
