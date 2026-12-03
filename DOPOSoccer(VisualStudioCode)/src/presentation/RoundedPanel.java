package presentation;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JPanel;

/**
 * Contenedor con fondo de esquinas redondeadas y borde sutil de 1 px.
 * Admite colores con transparencia para superponerse a la escena.
 */
public class RoundedPanel extends JPanel {

    private final Color fill;
    private final Color border;
    private final int radius;

    public RoundedPanel(LayoutManager layout, Color fill, Color border, int radius) {
        super(layout);
        this.fill = fill;
        this.border = border;
        this.radius = radius;
        setOpaque(false);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        RoundRectangle2D shape = new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
        g2.setColor(fill);
        g2.fill(shape);
        if (border != null) {
            g2.setColor(border);
            g2.draw(shape);
        }
        g2.dispose();
        super.paintComponent(g);
    }
}
