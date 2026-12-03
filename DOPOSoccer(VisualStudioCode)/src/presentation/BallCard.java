package presentation;

import domain.HeadSoccer;
import java.awt.BasicStroke;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.function.Consumer;
import javax.swing.JComponent;

/**
 * Tarjeta seleccionable de un tipo de balón: el balón dibujado con {@link BallSprite} (sin
 * imágenes) y su nombre debajo. Estados como las demás tarjetas: normal, hover (borde claro) y
 * seleccionada (borde ámbar grueso).
 */
public class BallCard extends JComponent {

    /** Mecha que se dibuja en la vista previa de la bomba (no está en la cuenta regresiva final). */
    private static final float BOMB_PREVIEW_TIMER = 10f;
    private static final BasicStroke BORDER_SELECTED = new BasicStroke(4);
    private static final BasicStroke BORDER_HOVER = new BasicStroke(2);
    private static final BasicStroke BORDER_NORMAL = new BasicStroke(1);

    private final String ballType;
    private final BallSprite sprite = new BallSprite(1);
    private boolean selected;
    private boolean hovered;

    public BallCard(String ballType, Consumer<String> onSelect) {
        this.ballType = ballType;
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setToolTipText(ballType);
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
                onSelect.accept(BallCard.this.ballType);
            }
        });
    }

    public String getBallType() {
        return ballType;
    }

    public void setSelected(boolean selected) {
        if (this.selected != selected) {
            this.selected = selected;
            repaint();
        }
    }

    /** El balón centrado en la parte de arriba y el nombre debajo, juntos en el centro de la tarjeta. */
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

        int padding = Math.max(6, Math.round(h * 0.05f));
        int diameter = Math.max(16, Math.round(Math.min(w * 0.6f, h * 0.5f)));
        if (sprite.getDiameter() != diameter) {
            sprite.setDiameter(diameter);
        }
        Font nameFont = CharacterCard.font(Font.BOLD, CharacterCard.clamp(Math.round(h * 0.1f), 12, 26));
        FontMetrics metrics = CharacterCard.shrinkToFit(g2, nameFont, new String[] { ballType }, w - 2 * padding);
        int gap = padding * 2;
        int top = (h - (diameter + gap + metrics.getHeight())) / 2;
        sprite.draw(g2, (w - diameter) / 2f, top, ballType, false,
                HeadSoccer.BALL_BOMB.equals(ballType) ? BOMB_PREVIEW_TIMER : -1);

        g2.setFont(metrics.getFont());
        g2.setColor(selected ? Theme.POWER : Theme.TEXT_ON_DARK);
        g2.drawString(ballType, (w - metrics.stringWidth(ballType)) / 2, top + diameter + gap + metrics.getAscent());

        drawBorder(g2, card);
        g2.dispose();
    }

    private void drawBorder(Graphics2D g2, Shape card) {
        if (selected) {
            g2.setColor(Theme.POWER);
            g2.setStroke(BORDER_SELECTED);
        } else if (hovered) {
            g2.setColor(Theme.TEXT_ON_DARK);
            g2.setStroke(BORDER_HOVER);
        } else {
            g2.setColor(Theme.HUD_CARD_BORDER);
            g2.setStroke(BORDER_NORMAL);
        }
        g2.draw(card);
    }
}
