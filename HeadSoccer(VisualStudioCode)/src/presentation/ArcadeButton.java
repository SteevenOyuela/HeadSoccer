package presentation;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.JButton;

/**
 * Botón con estilo arcade/cartoon: gradiente enérgico, bisel 3D,
 * contornos gruesos y feedback al interactuar.
 */
public class ArcadeButton extends JButton {

    private boolean isHovered = false;
    private boolean isPressed = false;
    /** Factor del texto respecto a la fuente del botón (crece con la ventana maximizada). */
    private float textScale = 1f;

    // Paleta al estilo del logo de Head Soccer
    private static final Color COLOR_TOP_NORMAL = new Color(255, 220, 40);   // Amarillo brillante
    private static final Color COLOR_BOTTOM_NORMAL = new Color(255, 110, 0);  // Naranja fuego
    private static final Color COLOR_TOP_HOVER = new Color(255, 240, 90);
    private static final Color COLOR_BOTTOM_HOVER = new Color(255, 140, 20);
    private static final Color COLOR_SHADOW = new Color(170, 50, 0);          // Bisel 3D inferior
    private static final Color COLOR_BORDER = new Color(40, 20, 5);           // Contorno oscuro

    public ArcadeButton(String text) {
        super(text);
        setContentAreaFilled(false);
        setFocusPainted(false);
        setBorderPainted(false);
        setOpaque(false);
        setCursor(new Cursor(Cursor.HAND_CURSOR));
        
        // Tipografía gruesa y deportiva
        setFont(new Font("Impact", Font.ITALIC, 24));
        setForeground(Color.WHITE);

        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                isHovered = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                isHovered = false;
                isPressed = false;
                repaint();
            }

            @Override
            public void mousePressed(MouseEvent e) {
                isPressed = true;
                repaint();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                isPressed = false;
                repaint();
            }
        });
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int w = getWidth() - 8;
        int h = getHeight() - 10;
        int x = 4;
        // Si se presiona, el botón baja 3px simulando el clic físico
        int y = isPressed ? 7 : 3;
        int arc = 28;

        // 1. Sombra / Bisel 3D inferior (le da profundidad)
        if (!isPressed) {
            g2.setColor(COLOR_SHADOW);
            g2.fillRoundRect(x, y + 5, w, h, arc, arc);
        }

        // 2. Fondo con gradiente dinámico
        Color cTop = isHovered ? COLOR_TOP_HOVER : COLOR_TOP_NORMAL;
        Color cBottom = isHovered ? COLOR_BOTTOM_HOVER : COLOR_BOTTOM_NORMAL;
        g2.setPaint(new GradientPaint(0, y, cTop, 0, y + h, cBottom));
        g2.fillRoundRect(x, y, w, h, arc, arc);

        // 3. Brillo superior (specular gloss arcade)
        g2.setPaint(new GradientPaint(0, y, new Color(255, 255, 255, 140), 0, y + (h / 2), new Color(255, 255, 255, 0)));
        g2.fillRoundRect(x + 3, y + 2, w - 6, h / 2, arc - 4, arc - 4);

        // 4. Borde oscuro exterior grueso
        g2.setColor(COLOR_BORDER);
        g2.setStroke(new BasicStroke(3.5f));
        g2.drawRoundRect(x, y, w, h, arc, arc);

        // 5. Dibujar texto con sombra oscura
        if (textScale != 1f) {
            g2.setFont(getFont().deriveFont(getFont().getSize2D() * textScale));
        }
        FontMetrics fm = g2.getFontMetrics();
        int textX = (getWidth() - fm.stringWidth(getText())) / 2;
        int textY = ((getHeight() - fm.getHeight()) / 2) + fm.getAscent() + (isPressed ? 3 : 0);

        // Sombra del texto
        g2.setColor(new Color(40, 10, 0, 220));
        g2.drawString(getText(), textX + 2, textY + 2);

        // Texto principal
        g2.setColor(Color.WHITE);
        g2.drawString(getText(), textX, textY);

        g2.dispose();
    }

    /** Agranda (o reduce) el texto respecto a la fuente del botón; 1 lo deja igual. */
    public void setTextScale(float textScale) {
        if (this.textScale != textScale) {
            this.textScale = textScale;
            repaint();
        }
    }

    /** El texto arcade va siempre en mayúsculas, también si cambia después (p. ej. Pausa → Reanudar). */
    @Override
    public void setText(String text) {
        super.setText(text == null ? null : text.toUpperCase());
    }
}
