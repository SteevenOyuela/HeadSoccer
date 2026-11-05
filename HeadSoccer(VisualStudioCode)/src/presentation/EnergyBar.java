package presentation;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JProgressBar;

/**
 * Barra de energía redondeada con relleno degradado y porcentaje centrado.
 */
public class EnergyBar extends JProgressBar {

    private static final int HEIGHT = 16;

    private final Color color;

    public EnergyBar(Color color) {
        super(0, 100);
        this.color = color;
        setOpaque(false);
        setBorderPainted(false);
        setFont(Theme.LABEL);
        setPreferredSize(new Dimension(0, HEIGHT));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int width = getWidth();
        int height = getHeight();

        g2.setColor(Theme.ENERGY_TRACK);
        g2.fillRoundRect(0, 0, width, height, height, height);

        int filled = (int) Math.round(width * getPercentComplete());
        if (filled > 0) {
            g2.setPaint(new GradientPaint(0, 0, color.brighter(), 0, height, color));
            g2.fillRoundRect(0, 0, Math.max(filled, height), height, height, height);
        }

        String text = getValue() + "%";
        g2.setFont(getFont());
        FontMetrics metrics = g2.getFontMetrics();
        int textX = (width - metrics.stringWidth(text)) / 2;
        int textY = (height - metrics.getHeight()) / 2 + metrics.getAscent();
        g2.setColor(Theme.TEXT_SHADOW);
        g2.drawString(text, textX + 1, textY + 1);
        g2.setColor(Theme.TEXT_ON_DARK);
        g2.drawString(text, textX, textY);
        g2.dispose();
    }
}
