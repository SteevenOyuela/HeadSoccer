package presentation;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.swing.SwingUtilities;

/**
 * Íconos de las estadísticas (stat_speed, stat_jump, stat_kick y stat_survival.jpg en
 * {@value ImageLoader#ICON_FOLDER}), sin el fondo magenta (relleno desde los bordes, igual que los
 * íconos de poder: {@link PowerIcons#keyedSquare}). Carga perezosa en caché, también cada tamaño
 * escalado. Si falta el archivo, se dibuja un ícono de respaldo con Java2D en el color de la
 * estadística.
 */
public final class StatIcons {

    private static final int FALLBACK_SIZE = 256;
    private static final Color FALLBACK_EDGE = new Color(0x0F172A);

    private static final Map<StatVisual, BufferedImage> ICONS = new ConcurrentHashMap<>();
    private static final Map<String, BufferedImage> SCALED = new ConcurrentHashMap<>();

    private StatIcons() {
    }

    /** @return el ícono (o el de respaldo); nunca null */
    public static BufferedImage icon(StatVisual visual) {
        return ICONS.computeIfAbsent(visual, StatIcons::load);
    }

    /** @return el ícono escalado a un cuadrado de {@code size} px (en caché por tamaño) */
    public static BufferedImage icon(StatVisual visual, int size) {
        int clamped = Math.max(1, size);
        return SCALED.computeIfAbsent(visual.name() + "@" + clamped,
                key -> CharacterImages.scale(icon(visual), clamped, clamped));
    }

    /** @return true si ya está cargado (para no leer el disco mientras se pinta) */
    static boolean isLoaded(StatVisual visual) {
        return ICONS.containsKey(visual);
    }

    /** Carga los 4 íconos en segundo plano y luego avisa en el hilo de Swing. */
    static void preload(Runnable onLoaded) {
        Thread thread = new Thread(() -> {
            for (StatVisual visual : StatVisual.values()) {
                icon(visual);
            }
            SwingUtilities.invokeLater(onLoaded);
        }, "carga-iconos-estadisticas");
        thread.setDaemon(true);
        thread.start();
    }

    private static BufferedImage load(StatVisual visual) {
        BufferedImage raw = ImageLoader.loadIcon(visual.getIconFile());
        return raw != null ? PowerIcons.keyedSquare(raw) : fallback(visual);
    }

    /** Respaldo: cuadrado redondeado del color de la estadística con un dibujo sencillo. */
    private static BufferedImage fallback(StatVisual visual) {
        int s = FALLBACK_SIZE;
        BufferedImage image = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = image.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int inset = 10;
        int arc = 60;
        Color color = visual.getColor();
        g2.setPaint(new GradientPaint(0, 0, color.brighter(), 0, s, color.darker()));
        g2.fillRoundRect(inset, inset, s - 2 * inset, s - 2 * inset, arc, arc);
        g2.setColor(FALLBACK_EDGE);
        g2.setStroke(new BasicStroke(12));
        g2.drawRoundRect(inset, inset, s - 2 * inset, s - 2 * inset, arc, arc);
        g2.setColor(Color.WHITE);
        g2.setStroke(new BasicStroke(22, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (visual) {
            case SPEED:
                // Dos chevrones hacia la derecha.
                for (int dx = 0; dx <= 70; dx += 70) {
                    Path2D chevron = new Path2D.Float();
                    chevron.moveTo(60 + dx, 70);
                    chevron.lineTo(120 + dx, 128);
                    chevron.lineTo(60 + dx, 186);
                    g2.draw(chevron);
                }
                break;
            case JUMP:
                // Flecha hacia arriba.
                Path2D arrow = new Path2D.Float();
                arrow.moveTo(128, 55);
                arrow.lineTo(195, 130);
                arrow.lineTo(155, 130);
                arrow.lineTo(155, 200);
                arrow.lineTo(101, 200);
                arrow.lineTo(101, 130);
                arrow.lineTo(61, 130);
                arrow.closePath();
                g2.fill(arrow);
                break;
            case KICK:
                // Balón.
                g2.draw(new Ellipse2D.Float(68, 68, 120, 120));
                g2.fill(new Ellipse2D.Float(108, 108, 40, 40));
                break;
            default:
                // Cruz de vida.
                g2.fillRoundRect(103, 58, 50, 140, 16, 16);
                g2.fillRoundRect(58, 103, 140, 50, 16, 16);
        }
        g2.dispose();
        return image;
    }
}
