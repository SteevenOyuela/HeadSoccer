package presentation;

import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.swing.Icon;

/**
 * Moneda del juego: la imagen {@value #COIN_FILE}.jpg de {@value ImageLoader#ICON_FOLDER}. Se usa
 * como ícono de un JLabel (monedas del perfil, píldoras de la Tienda y las Mejoras) o se pinta
 * directo en una tarjeta con {@link #paint}.
 * <p>El fondo magenta se quita con {@link MagentaKey#removeAll} (no desde los bordes): la moneda
 * tiene un hueco cuadrado en el centro cuyo magenta no toca el borde y también debe quedar
 * transparente. Luego se recorta y se centra en un cuadrado ({@link CharacterImages#cropToSquare}).
 * La imagen se carga una vez y cada tamaño escalado queda en caché (no se crean imágenes por
 * cuadro). Si falta el archivo, no se dibuja nada.
 */
public class CoinIcon implements Icon {

    static final String COIN_FILE = "coin";

    private static volatile BufferedImage source;
    private static volatile boolean loaded;
    private static final Map<Integer, BufferedImage> SCALED = new ConcurrentHashMap<>();

    private final int size;

    public CoinIcon(int size) {
        this.size = size;
    }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        Graphics2D g2 = (Graphics2D) g.create();
        paint(g2, x, y, size);
        g2.dispose();
    }

    /** Pinta una moneda de {@code size} px con su esquina superior izquierda en (x, y). */
    public static void paint(Graphics2D g2, int x, int y, int size) {
        // Se escala a los píxeles reales del dispositivo para que no se vea borrosa al maximizar.
        double deviceScale = Math.max(1, g2.getTransform().getScaleX());
        BufferedImage image = scaled((int) Math.round(size * deviceScale));
        if (image == null) {
            return;
        }
        Object old = g2.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.drawImage(image, x, y, size, size, null);
        if (old != null) {
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, old);
        }
    }

    /** Carga la imagen en segundo plano (para que el primer dibujo no lea el disco). */
    static void preload() {
        Thread thread = new Thread(CoinIcon::source, "carga-moneda");
        thread.setDaemon(true);
        thread.start();
    }

    /** @return la moneda escalada a {@code px} (en caché por tamaño), o null si falta el archivo */
    private static BufferedImage scaled(int px) {
        BufferedImage coin = source();
        if (coin == null) {
            return null;
        }
        int clamped = Math.max(1, px);
        return SCALED.computeIfAbsent(clamped, key -> CharacterImages.scale(coin, clamped, clamped));
    }

    private static BufferedImage source() {
        if (!loaded) {
            synchronized (CoinIcon.class) {
                if (!loaded) {
                    BufferedImage raw = ImageLoader.loadIcon(COIN_FILE);
                    source = raw != null ? CharacterImages.cropToSquare(MagentaKey.removeAll(raw)) : null;
                    loaded = true;
                }
            }
        }
        return source;
    }

    @Override
    public int getIconWidth() {
        return size;
    }

    @Override
    public int getIconHeight() {
        return size;
    }
}
