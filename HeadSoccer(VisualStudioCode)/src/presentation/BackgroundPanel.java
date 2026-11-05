package presentation;

import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import javax.swing.JPanel;

/**
    * Panel que pinta una imagen de fondo escalada al tamaño del contenedor.
    * Si la imagen no está disponible, usa un color de respaldo.
    */
public class BackgroundPanel extends JPanel {

    private final Image background;

    public BackgroundPanel(String imageBaseName) {
        background = ImageLoader.load(imageBaseName);
        setBackground(Theme.FALLBACK_BACKGROUND);
        setOpaque(true);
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