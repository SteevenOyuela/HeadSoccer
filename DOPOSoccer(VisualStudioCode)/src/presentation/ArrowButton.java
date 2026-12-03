package presentation;

import java.awt.BasicStroke;
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Path2D;
import javax.swing.JButton;

/**
 * Botón circular con una flecha (◀ o ▶) al estilo del HUD: fondo oscuro translúcido, borde claro y
 * la flecha en ámbar al pasar el mouse. La flecha se dibuja con Java2D (no depende de la fuente).
 */
public class ArrowButton extends JButton {

    private static final BasicStroke BORDER = new BasicStroke(2f);

    /** -1 apunta a la izquierda, 1 a la derecha. */
    private final int direction;
    private boolean hovered;
    private boolean pressed;

    public ArrowButton(int direction, String tooltip) {
        this.direction = direction;
        setContentAreaFilled(false);
        setFocusPainted(false);
        setBorderPainted(false);
        setFocusable(false);
        setOpaque(false);
        setToolTipText(tooltip);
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
                pressed = false;
                repaint();
            }

            @Override
            public void mousePressed(MouseEvent e) {
                pressed = true;
                repaint();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                pressed = false;
                repaint();
            }
        });
    }

    @Override
    protected void paintComponent(Graphics g) {
        int size = Math.min(getWidth(), getHeight()) - 4;
        if (size <= 0) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int x = (getWidth() - size) / 2;
        int y = (getHeight() - size) / 2 + (pressed ? 2 : 0);
        g2.setColor(hovered ? Theme.PRIMARY_HOVER : Theme.HUD_CARD);
        g2.fillOval(x, y, size, size);
        g2.setColor(hovered ? Theme.POWER : Theme.HUD_CARD_BORDER);
        g2.setStroke(BORDER);
        g2.drawOval(x, y, size, size);

        double cx = x + size / 2.0 + direction * size * 0.04;
        double cy = y + size / 2.0;
        double half = size * 0.2;
        Path2D arrow = new Path2D.Double();
        arrow.moveTo(cx + direction * half, cy);
        arrow.lineTo(cx - direction * half * 0.8, cy - half);
        arrow.lineTo(cx - direction * half * 0.8, cy + half);
        arrow.closePath();
        g2.setColor(hovered ? Theme.POWER : Theme.TEXT_ON_DARK);
        g2.fill(arrow);
        g2.dispose();
    }
}
