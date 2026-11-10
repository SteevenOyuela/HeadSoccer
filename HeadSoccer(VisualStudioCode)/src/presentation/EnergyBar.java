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
 * Barra redondeada con relleno degradado y texto centrado: el porcentaje, "valor / máximo" si se
 * activa {@link #setShowValueOfMaximum}, o un texto propio ({@link #setOverrideText}).
 * Efectos: "apagada" ({@link #setDisabledLook}: fondo gris que parpadea, por ejemplo la vida
 * durante el nocaut) y "pulsando" ({@link #setPulsing}: el relleno brilla, por ejemplo la barra
 * de poder lista). Los efectos avanzan en cada repintado: quien usa la barra debe repintarla
 * mientras duren (el HUD del partido lo hace en cada cuadro).
 */
public class EnergyBar extends JProgressBar {

    private static final int HEIGHT = 16;
    /** Parpadeo del estado apagado: medio periodo en milisegundos. */
    private static final long BLINK_HALF_PERIOD_MS = 250;
    private static final Color DISABLED_TRACK = new Color(148, 163, 184, 150);
    private static final Color DISABLED_TRACK_DIM = new Color(148, 163, 184, 60);
    /** Pulso de brillo: 2 veces por segundo, con un velo blanco de hasta este alfa. */
    private static final double PULSE_PER_SECOND = 2.0;
    private static final int PULSE_MAX_ALPHA = 120;

    private final Color color;
    private boolean showValueOfMaximum;
    private boolean disabledLook;
    private boolean pulsing;
    /** Color del brillo del pulso (por ejemplo, el del país del jugador). */
    private Color pulseColor = Color.WHITE;
    /** Texto que reemplaza al valor; null muestra el valor. */
    private String overrideText;

    public EnergyBar(Color color) {
        super(0, 100);
        this.color = color;
        setOpaque(false);
        setBorderPainted(false);
        setFont(Theme.LABEL);
        setPreferredSize(new Dimension(0, HEIGHT));
    }

    /** Con true el texto es "valor / máximo" (por ejemplo "106 / 120") en vez del porcentaje. */
    public void setShowValueOfMaximum(boolean showValueOfMaximum) {
        this.showValueOfMaximum = showValueOfMaximum;
        repaint();
    }

    /** Con true la barra se ve gris y parpadea. */
    public void setDisabledLook(boolean disabledLook) {
        this.disabledLook = disabledLook;
        repaint();
    }

    /** Con true el relleno pulsa de brillo. */
    public void setPulsing(boolean pulsing) {
        this.pulsing = pulsing;
        repaint();
    }

    /** Color del brillo del pulso; por defecto, blanco. */
    public void setPulseColor(Color color) {
        this.pulseColor = color != null ? color : Color.WHITE;
    }

    /** Muestra {@code text} en lugar del valor; null vuelve a mostrar el valor. */
    public void setOverrideText(String text) {
        this.overrideText = text;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int width = getWidth();
        int height = getHeight();

        boolean blinkOn = (System.currentTimeMillis() / BLINK_HALF_PERIOD_MS) % 2 == 0;
        g2.setColor(!disabledLook ? Theme.ENERGY_TRACK : blinkOn ? DISABLED_TRACK : DISABLED_TRACK_DIM);
        g2.fillRoundRect(0, 0, width, height, height, height);

        int filled = (int) Math.round(width * getPercentComplete());
        if (filled > 0) {
            Color fill = disabledLook ? Theme.DISABLED : color;
            int fillWidth = Math.max(filled, height);
            g2.setPaint(new GradientPaint(0, 0, fill.brighter(), 0, height, fill));
            g2.fillRoundRect(0, 0, fillWidth, height, height, height);
            if (pulsing) {
                double phase = System.nanoTime() / 1e9 * PULSE_PER_SECOND * 2 * Math.PI;
                int alpha = (int) Math.round(PULSE_MAX_ALPHA * (0.5 + 0.5 * Math.sin(phase)));
                g2.setColor(FxPalette.alpha(pulseColor, alpha));
                g2.fillRoundRect(0, 0, fillWidth, height, height, height);
            }
        }

        String text = overrideText != null ? overrideText
                : showValueOfMaximum ? getValue() + " / " + getMaximum() : getValue() + "%";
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
