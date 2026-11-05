package presentation;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import javax.swing.ButtonModel;
import javax.swing.JButton;

/**
 * Botón con esquinas redondeadas y estados normal, hover, pressed y disabled.
 */
public class RoundedButton extends JButton {

    private final boolean primary;

    /**
     * @param primary {@code true} para la acción destacada (acento),
     *                {@code false} para una acción secundaria (azul oscuro).
     */
    public RoundedButton(String text, boolean primary) {
        super(text);
        this.primary = primary;
        setFont(Theme.BODY_BOLD);
        setForeground(primary ? Theme.TEXT_ON_LIGHT : Theme.TEXT_ON_DARK);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        setCursor(Cursor.getPredefinedCursor(enabled ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
    }

    private Color currentFill() {
        ButtonModel model = getModel();
        if (!isEnabled()) {
            return Theme.DISABLED;
        }
        if (model.isPressed()) {
            return primary ? Theme.ACCENT_PRESSED : Theme.PRIMARY_PRESSED;
        }
        if (model.isRollover()) {
            return primary ? Theme.ACCENT_HOVER : Theme.PRIMARY_HOVER;
        }
        return primary ? Theme.ACCENT : Theme.PRIMARY;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        RoundRectangle2D shape = new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1,
                Theme.RADIUS, Theme.RADIUS);
        g2.setColor(currentFill());
        g2.fill(shape);
        g2.setColor(isEnabled() ? Theme.BORDER : Theme.SURFACE_ALT);
        g2.draw(shape);
        g2.dispose();
        super.paintComponent(g);
    }
}
