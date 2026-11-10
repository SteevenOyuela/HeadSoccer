package presentation;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.function.Consumer;
import javax.swing.JComponent;

/**
 * Tarjeta seleccionable de un personaje: su imagen idle (ya sin fondo) a la izquierda y su
 * nombre a la derecha. Los personajes son solo apariencia: las estadísticas son del jugador.
 * Estados: normal, hover (borde claro), seleccionada (borde ámbar grueso) y bloqueada
 * (atenuada, con una etiqueta como "J1", y no se puede elegir).
 */
public class CharacterCard extends JComponent {

    private static final int PADDING = 10;
    private static final Color LOCKED_VEIL = new Color(15, 23, 42, 150);

    private final CharacterSkin skin;
    private boolean selected;
    private boolean hovered;
    /** Etiqueta de la tarjeta bloqueada ("J1"); null si se puede elegir. */
    private String lockLabel;
    /** Retrato ya escalado al tamaño actual; se rehace si cambia el tamaño. */
    private BufferedImage imgPortrait;

    public CharacterCard(CharacterSkin skin, Consumer<CharacterSkin> onSelect) {
        this.skin = skin;
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setToolTipText(skin.getDisplayName());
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
                if (lockLabel == null) {
                    onSelect.accept(CharacterCard.this.skin);
                }
            }
        });
    }

    public CharacterSkin getSkin() {
        return skin;
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
        repaint();
    }

    /** Bloquea la tarjeta mostrando {@code label} (por ejemplo "J1"); null la desbloquea. */
    public void setLocked(String label) {
        this.lockLabel = label;
        setCursor(Cursor.getPredefinedCursor(label == null ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
        setToolTipText(label == null ? skin.getDisplayName() : skin.getDisplayName() + " (ya elegido)");
        repaint();
    }

    public boolean isLocked() {
        return lockLabel != null;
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

        int portraitSize = h - 2 * PADDING;
        Rectangle portraitBox = new Rectangle(PADDING, PADDING, portraitSize, portraitSize);
        drawPortrait(g2, portraitBox);

        int textX = portraitBox.x + portraitBox.width + PADDING;
        drawName(g2, textX, w - PADDING - textX, h);

        if (lockLabel != null) {
            g2.setColor(LOCKED_VEIL);
            g2.fill(card);
            drawBadge(g2, lockLabel, w);
        }
        drawBorder(g2, card);
        g2.dispose();
    }

    private void drawPortrait(Graphics2D g2, Rectangle box) {
        BufferedImage source = CharacterImages.peekPortrait(skin);
        if (source == null) {
            g2.setFont(Theme.LABEL);
            g2.setColor(Theme.TEXT_MUTED);
            String text = "Cargando…";
            FontMetrics metrics = g2.getFontMetrics();
            g2.drawString(text, box.x + (box.width - metrics.stringWidth(text)) / 2, (int) box.getCenterY());
            return;
        }
        Rectangle target = CharacterImages.fit(source.getWidth(), source.getHeight(), box, false);
        if (imgPortrait == null || imgPortrait.getWidth() != target.width || imgPortrait.getHeight() != target.height) {
            imgPortrait = CharacterImages.scale(source, target.width, target.height);
        }
        CharacterImages.draw(g2, imgPortrait, target, false);
    }

    /** Nombre del personaje, centrado verticalmente junto al retrato. */
    private void drawName(Graphics2D g2, int x, int width, int h) {
        g2.setFont(Theme.SUBTITLE);
        FontMetrics metrics = g2.getFontMetrics();
        int baseline = (h - metrics.getHeight()) / 2 + metrics.getAscent();
        g2.setColor(selected ? Theme.POWER : Theme.TEXT_ON_DARK);
        g2.drawString(fitText(skin.getDisplayName(), metrics, width), x, baseline);
    }

    /** Píldora con la etiqueta de bloqueo en la esquina superior derecha. */
    private static void drawBadge(Graphics2D g2, String label, int w) {
        g2.setFont(Theme.SECTION);
        FontMetrics metrics = g2.getFontMetrics();
        int badgeW = metrics.stringWidth(label) + 2 * Theme.SPACE_8;
        int badgeH = metrics.getHeight() + 4;
        int bx = w - PADDING - badgeW;
        int by = PADDING;
        g2.setColor(Theme.PLAYER_ONE);
        g2.fillRoundRect(bx, by, badgeW, badgeH, badgeH, badgeH);
        g2.setColor(Theme.TEXT_ON_LIGHT);
        g2.drawString(label, bx + Theme.SPACE_8, by + 2 + metrics.getAscent());
    }

    private void drawBorder(Graphics2D g2, Shape card) {
        if (selected) {
            g2.setColor(Theme.POWER);
            g2.setStroke(new BasicStroke(4));
        } else if (hovered && lockLabel == null) {
            g2.setColor(Theme.TEXT_ON_DARK);
            g2.setStroke(new BasicStroke(2));
        } else {
            g2.setColor(Theme.HUD_CARD_BORDER);
            g2.setStroke(new BasicStroke(1));
        }
        g2.draw(card);
    }

    /** Recorta el texto con "…" si no cabe en {@code width}. */
    private static String fitText(String text, FontMetrics metrics, int width) {
        if (metrics.stringWidth(text) <= width) {
            return text;
        }
        String ellipsis = "…";
        int end = text.length();
        while (end > 0 && metrics.stringWidth(text.substring(0, end) + ellipsis) > width) {
            end--;
        }
        return text.substring(0, end) + ellipsis;
    }
}
