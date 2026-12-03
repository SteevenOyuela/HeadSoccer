package presentation;

import java.awt.BasicStroke;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.JComponent;

/**
 * Píldora seleccionable con un texto: los interruptores "Por tiempo" / "Por goles" y los chips de
 * goles para ganar. Seleccionada se pinta en ámbar ({@link Theme#POWER}); si no, oscura y con
 * borde claro al pasar el mouse. El texto crece con el alto de la píldora.
 */
public class ToggleChip extends JComponent {

    private static final BasicStroke BORDER = new BasicStroke(2f);

    private final String text;
    private boolean selected;
    private boolean hovered;

    /** @param onClick acción al hacer clic (quien la usa decide qué queda seleccionado) */
    public ToggleChip(String text, Runnable onClick) {
        this.text = text;
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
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
                onClick.run();
            }
        });
    }

    public void setSelected(boolean selected) {
        if (this.selected != selected) {
            this.selected = selected;
            repaint();
        }
    }

    public boolean isSelected() {
        return selected;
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
        int arc = h - 4;
        g2.setColor(selected ? Theme.POWER : Theme.HUD_CARD);
        g2.fillRoundRect(2, 2, w - 4, h - 4, arc, arc);
        g2.setStroke(BORDER);
        g2.setColor(selected ? Theme.PLAYER_ONE : hovered ? Theme.TEXT_ON_DARK : Theme.HUD_CARD_BORDER);
        g2.drawRoundRect(2, 2, w - 4, h - 4, arc, arc);

        Font font = CharacterCard.font(Font.BOLD, CharacterCard.clamp(Math.round(h * 0.42f), 11, 26));
        FontMetrics metrics = CharacterCard.shrinkToFit(g2, font, new String[] { text }, w - h / 2);
        g2.setFont(metrics.getFont());
        g2.setColor(selected ? Theme.TEXT_ON_LIGHT : Theme.TEXT_ON_DARK);
        g2.drawString(text, (w - metrics.stringWidth(text)) / 2, (h - metrics.getHeight()) / 2 + metrics.getAscent());
        g2.dispose();
    }
}
