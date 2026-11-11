package presentation;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Íconos de los tiros de poder ya listos para dibujar: leídos de {@value ImageLoader#ICON_FOLDER}
 * reducidos a ~256 px, sin el fondo magenta (relleno desde los bordes, ver
 * {@link MagentaKey#removeConnectedToBorder}) y recortados a su contorno. Se cargan de forma
 * perezosa y quedan en caché; también las copias escaladas a cada tamaño, para no crear imágenes
 * en cada cuadro. Si el archivo falta, se usa un ícono de respaldo dibujado con los colores del país.
 */
public final class PowerIcons {

    private static final int FALLBACK_SIZE = 256;
    private static final Color FALLBACK_EDGE = new Color(0x0F172A);
    private static final Font FALLBACK_FONT = new Font("SansSerif", Font.BOLD, 150);

    private static final Map<PowerVisual, BufferedImage> ICONS = new ConcurrentHashMap<>();
    private static final Map<String, BufferedImage> SCALED = new ConcurrentHashMap<>();

    private PowerIcons() {
    }

    /** @return el ícono del poder (o el de respaldo si no se encontró el archivo); nunca null */
    public static BufferedImage icon(PowerVisual visual) {
        return ICONS.computeIfAbsent(visual, PowerIcons::load);
    }

    /** @return el ícono escalado a un cuadrado de {@code size} px (en caché por tamaño) */
    public static BufferedImage icon(PowerVisual visual, int size) {
        int clamped = Math.max(1, size);
        return SCALED.computeIfAbsent(visual.name() + "@" + clamped, key -> {
            BufferedImage source = icon(visual);
            return CharacterImages.scale(source, clamped, clamped);
        });
    }

    /** @return true si el ícono del país viene del archivo (false si es el de respaldo) */
    public static boolean hasIconFile(PowerVisual visual) {
        return ImageLoader.loadIcon(visual.getIconFile()) != null;
    }

    /** Carga los íconos y las banderas en segundo plano y luego avisa en el hilo de Swing. */
    static void preload(Runnable onLoaded) {
        Thread thread = new Thread(() -> {
            for (PowerVisual visual : PowerVisual.values()) {
                icon(visual);
            }
            CountryFlag.preload();
            javax.swing.SwingUtilities.invokeLater(onLoaded);
        }, "carga-iconos");
        thread.setDaemon(true);
        thread.start();
    }

    private static BufferedImage load(PowerVisual visual) {
        BufferedImage raw = ImageLoader.loadIcon(visual.getIconFile());
        if (raw == null) {
            return fallback(visual);
        }
        BufferedImage keyed = MagentaKey.removeConnectedToBorder(raw);
        BufferedImage cropped = CharacterImages.crop(keyed, CharacterImages.visibleBounds(keyed));
        // Cuadrado, centrado, para que todos los íconos se dibujen igual.
        int side = Math.max(cropped.getWidth(), cropped.getHeight());
        BufferedImage square = new BufferedImage(side, side, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = square.createGraphics();
        g2.drawImage(cropped, (side - cropped.getWidth()) / 2, (side - cropped.getHeight()) / 2, null);
        g2.dispose();
        return square;
    }

    /** Ícono de respaldo: cuadrado redondeado con los colores del país y la inicial del país. */
    private static BufferedImage fallback(PowerVisual visual) {
        int s = FALLBACK_SIZE;
        BufferedImage image = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = image.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int inset = 10;
        int arc = 60;
        g2.setPaint(new java.awt.GradientPaint(0, 0, visual.getPrimary(), 0, s, visual.getSecondary()));
        g2.fillRoundRect(inset, inset, s - 2 * inset, s - 2 * inset, arc, arc);
        g2.setColor(FALLBACK_EDGE);
        g2.setStroke(new BasicStroke(12));
        g2.drawRoundRect(inset, inset, s - 2 * inset, s - 2 * inset, arc, arc);
        g2.setFont(FALLBACK_FONT);
        FontMetrics metrics = g2.getFontMetrics();
        String letter = visual.getCountry().substring(0, 1);
        int x = (s - metrics.stringWidth(letter)) / 2;
        int y = (s - metrics.getHeight()) / 2 + metrics.getAscent();
        g2.setColor(FALLBACK_EDGE);
        g2.drawString(letter, x + 5, y + 5);
        g2.setColor(Color.WHITE);
        g2.drawString(letter, x, y);
        g2.dispose();
        return image;
    }
}
