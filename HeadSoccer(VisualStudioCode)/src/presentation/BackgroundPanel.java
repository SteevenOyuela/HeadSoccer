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
    /** Margen inferior de los botones de navegación: quedan debajo de la barra de la imagen. */
    protected static final int BUTTON_BOTTOM_MARGIN = 6;
    /** Margen lateral de los botones de navegación. */
    private static final int NAV_SIDE_MARGIN = Theme.SPACE_16;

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

    /**
     * Ubica los botones de navegación inferiores con el estándar de todas las pantallas: tamaño
     * {@link ArcadeButton#NAV_BUTTON_WIDTH} × {@link ArcadeButton#NAV_BUTTON_HEIGHT}, el izquierdo
     * (RETURN) abajo a la izquierda y el derecho (NEXT, PLAY, SHOP, ITEMS) abajo a la derecha, con
     * {@value #NAV_SIDE_MARGIN} px a los lados y {@value #BUTTON_BOTTOM_MARGIN} px abajo. Todo crece
     * con {@link #scaled}, y el texto con {@link #scaleButtonText}.
     * @param left  botón de la izquierda, o null si no hay
     * @param right botón de la derecha, o null si no hay
     */
    protected void layoutNavButtons(JButton left, JButton right) {
        int width = scaled(ArcadeButton.NAV_BUTTON_WIDTH);
        int height = scaled(ArcadeButton.NAV_BUTTON_HEIGHT);
        int side = scaled(NAV_SIDE_MARGIN);
        int y = getHeight() - scaled(BUTTON_BOTTOM_MARGIN) - height;
        if (left != null) {
            left.setBounds(side, y, width, height);
            scaleButtonText(left);
        }
        if (right != null) {
            right.setBounds(getWidth() - side - width, y, width, height);
            scaleButtonText(right);
        }
    }

    /**
     * Ubica un botón de navegación en el centro de la fila inferior, entre el izquierdo y el
     * derecho, con el mismo tamaño y la misma altura que ellos (ver {@link #layoutNavButtons}).
     */
    protected void layoutCenterNavButton(JButton center) {
        int width = scaled(ArcadeButton.NAV_BUTTON_WIDTH);
        int height = scaled(ArcadeButton.NAV_BUTTON_HEIGHT);
        center.setBounds((getWidth() - width) / 2, navButtonsTop(), width, height);
        scaleButtonText(center);
    }

    /** @return fila (y, alto) de los botones de navegación, para alinear algo con ellos */
    protected int navButtonsTop() {
        return getHeight() - scaled(BUTTON_BOTTOM_MARGIN) - scaled(ArcadeButton.NAV_BUTTON_HEIGHT);
    }

    /** @return espacio que ocupa un botón de navegación más sus márgenes laterales */
    protected int navButtonSpan() {
        return 2 * scaled(NAV_SIDE_MARGIN) + scaled(ArcadeButton.NAV_BUTTON_WIDTH);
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