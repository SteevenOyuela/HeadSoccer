package presentation;

import java.awt.BasicStroke;
import java.awt.Cursor;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.function.Consumer;
import javax.swing.JComponent;

/**
 * Tarjeta seleccionable de un estadio: miniatura de su imagen (gradas y cancha) con el nombre
 * abajo. Estados: normal, hover (borde claro) y seleccionada (borde ámbar grueso).
 */
public class StadiumCard extends JComponent {

    /** Fracción de la altura de la miniatura donde queda la línea del suelo del estadio. */
    private static final double GROUND_IN_THUMBNAIL = 0.82;
    private static final int NAME_STRIP_HEIGHT = 24;

    private final StadiumBackground stadium;
    private final Consumer<StadiumBackground> onSelect;
    private boolean selected;
    private boolean hovered;
    /** Miniatura ya escalada al tamaño actual de la tarjeta; se rehace si cambia el tamaño. */
    private BufferedImage imgThumbnail;

    public StadiumCard(StadiumBackground stadium, Consumer<StadiumBackground> onSelect) {
        this.stadium = stadium;
        this.onSelect = onSelect;
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setToolTipText(stadium.getStadiumName());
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
                onSelect.accept(StadiumCard.this.stadium);
            }
        });
    }

    public StadiumBackground getStadium() {
        return stadium;
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
        repaint();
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
        Shape card = new RoundRectangle2D.Float(1, 1, w - 2, h - 2, Theme.RADIUS, Theme.RADIUS);

        g2.setColor(Theme.HUD_CARD);
        g2.fill(card);
        Shape oldClip = g2.getClip();
        g2.clip(card);
        BufferedImage thumbnail = thumbnail(w, h);
        if (thumbnail != null) {
            g2.drawImage(thumbnail, 0, 0, null);
        }
        g2.setColor(Theme.HUD_CARD);
        g2.fill(new Rectangle2D.Float(0, h - NAME_STRIP_HEIGHT, w, NAME_STRIP_HEIGHT));
        g2.setClip(oldClip);

        g2.setFont(Theme.LABEL);
        FontMetrics metrics = g2.getFontMetrics();
        String name = stadium.getStadiumName();
        int textX = (w - metrics.stringWidth(name)) / 2;
        int textY = h - NAME_STRIP_HEIGHT + (NAME_STRIP_HEIGHT - metrics.getHeight()) / 2 + metrics.getAscent();
        g2.setColor(selected ? Theme.POWER : Theme.TEXT_ON_DARK);
        g2.drawString(name, textX, textY);

        if (selected) {
            g2.setColor(Theme.POWER);
            g2.setStroke(new BasicStroke(4));
        } else if (hovered) {
            g2.setColor(Theme.TEXT_ON_DARK);
            g2.setStroke(new BasicStroke(2));
        } else {
            g2.setColor(Theme.HUD_CARD_BORDER);
            g2.setStroke(new BasicStroke(1));
        }
        g2.draw(card);
        g2.dispose();
    }

    /**
     * Recorta de la imagen del estadio un rectángulo con la proporción de la tarjeta, centrado en
     * x y con la línea del suelo hacia abajo (gradas arriba, cancha abajo), y lo escala una vez.
     */
    private BufferedImage thumbnail(int w, int h) {
        if (imgThumbnail != null && imgThumbnail.getWidth() == w && imgThumbnail.getHeight() == h) {
            return imgThumbnail;
        }
        BufferedImage source = stadium.getImage();
        if (source == null) {
            return null;
        }
        int srcW = source.getWidth();
        int srcH = source.getHeight();
        double aspect = (double) h / w;
        int cropW = srcW;
        int cropH = (int) Math.round(srcW * aspect);
        if (cropH > srcH) {
            cropH = srcH;
            cropW = (int) Math.round(srcH / aspect);
        }
        int cropX = (srcW - cropW) / 2;
        int groundRow = (int) Math.round(srcH * stadium.getGroundLine());
        int cropY = groundRow - (int) Math.round(cropH * GROUND_IN_THUMBNAIL);
        cropY = Math.max(0, Math.min(cropY, srcH - cropH));

        imgThumbnail = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2 = imgThumbnail.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.drawImage(source, 0, 0, w, h, cropX, cropY, cropX + cropW, cropY + cropH, null);
        g2.dispose();
        return imgThumbnail;
    }
}
