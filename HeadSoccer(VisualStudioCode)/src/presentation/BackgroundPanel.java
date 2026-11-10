package presentation;

import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import javax.swing.JButton;
import javax.swing.JPanel;

/**
* Panel que pinta una imagen de fondo escalada al tamaño del contenedor.
* Si la imagen no está disponible, usa un color de respaldo.
*/
public class BackgroundPanel extends JPanel {

    /** Tope del crecimiento de botones y márgenes al maximizar, para que no se vean enormes. */
    private static final double MAX_LAYOUT_SCALE = 1.5;

    private final Image background;

    public BackgroundPanel(String imageBaseName) {
        background = ImageLoader.load(imageBaseName);
        setBackground(Theme.FALLBACK_BACKGROUND);
        setOpaque(true);
    }

    /**
     * @return cuánto más grande es el panel que en el tamaño base de la ventana (1 en el tamaño
     *         base), limitado a [1, {@value #MAX_LAYOUT_SCALE}]. Sirve para escalar medidas fijas
     *         en píxeles (botones, márgenes) en doLayout.
     */
    protected double layoutScale() {
        Dimension base = HeadSoccerGUI.baseContentSize(this);
        if (base.width <= 0 || base.height <= 0 || getWidth() <= 0 || getHeight() <= 0) {
            return 1;
        }
        double scale = Math.min(getWidth() / (double) base.width, getHeight() / (double) base.height);
        return Math.max(1, Math.min(MAX_LAYOUT_SCALE, scale));
    }

    /** @return la medida de diseño {@code px} escalada con {@link #layoutScale()} */
    protected int scaled(int px) {
        return (int) Math.round(px * layoutScale());
    }

    /** Escala el texto de los botones arcade del panel con {@link #layoutScale()}. */
    protected void scaleButtonText(JButton... buttons) {
        float scale = (float) layoutScale();
        for (JButton button : buttons) {
            if (button instanceof ArcadeButton) {
                ((ArcadeButton) button).setTextScale(scale);
            }
        }
    }

    public boolean hasBackgroundImage() {
        return background != null;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (background == null) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.drawImage(background, 0, 0, getWidth(), getHeight(), this);
        g2.dispose();
    }
}