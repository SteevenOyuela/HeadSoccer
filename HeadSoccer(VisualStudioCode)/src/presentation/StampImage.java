package presentation;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Sello de imagen que se pone sobre el retrato de una tarjeta: un PNG transparente y recto de
 * {@value ImageLoader#ICON_FOLDER} (el giro lo pone quien lo dibuja, ver
 * {@link CharacterCard#paintStampImage}). Hay uno por uso: {@link #OWNED} ("ADQUIRIDO", en la
 * tienda), {@link #BOUGHT} ("COMPRADO") y {@link #BASE} ("BASE"), en el inventario.
 * <p>Cada sello se carga una sola vez, de forma perezosa, y cada tamaño escalado (en píxeles del
 * dispositivo) queda en caché, como {@link CoinIcon}. Mientras una tarjeta cambia de tamaño en cada
 * cuadro (el carrusel anima), se escala al dibujar sin crear imágenes. Si falta el archivo,
 * {@link #isAvailable()} es false y la tarjeta usa su versión en código.
 */
final class StampImage {

    /** "ADQUIRIDO", sobre los personajes ya comprados de la tienda. */
    static final StampImage OWNED = new StampImage("sello_adquirido");
    /** "COMPRADO", sobre los personajes comprados del inventario. */
    static final StampImage BOUGHT = new StampImage("sello_comprado");
    /** "BASE", sobre los personajes iniciales del inventario. */
    static final StampImage BASE = new StampImage("sello_base");

    /** Ancho máximo al leerlas: suficiente para la tarjeta central con la ventana maximizada. */
    private static final int MAX_WIDTH = 1024;

    private final String fileName;
    private final Map<Long, BufferedImage> scaledCache = new ConcurrentHashMap<>();
    private volatile BufferedImage source;
    private volatile boolean loaded;

    private StampImage(String fileName) {
        this.fileName = fileName;
    }

    /** Carga los sellos en segundo plano, para que la primera vez que se ven no se trabe. */
    static void preloadAll() {
        Thread thread = new Thread(() -> {
            OWNED.source();
            BOUGHT.source();
            BASE.source();
        }, "carga-sellos");
        thread.setDaemon(true);
        thread.start();
    }

    /** @return true si la imagen del sello existe */
    boolean isAvailable() {
        return source() != null;
    }

    /** @return alto / ancho de la imagen (para mantener su proporción), o 0 si no hay imagen */
    double aspect() {
        BufferedImage image = source();
        return image == null ? 0 : image.getHeight() / (double) image.getWidth();
    }

    /**
     * Dibuja el sello en el rectángulo dado (en coordenadas del {@code g2}, ya girado y escalado por
     * quien llama), con interpolación bilineal.
     * @param deviceScale escala del dispositivo medida ANTES de girar (para elegir la copia en caché)
     * @param live        true mientras la tarjeta anima: se escala al dibujar, sin crear imágenes
     */
    void paint(Graphics2D g2, int x, int y, int width, int height, double deviceScale, boolean live) {
        BufferedImage image = source();
        if (image == null || width <= 0 || height <= 0) {
            return;
        }
        if (!live) {
            image = scaled((int) Math.round(width * deviceScale), (int) Math.round(height * deviceScale));
        }
        Object old = g2.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.drawImage(image, x, y, width, height, null);
        if (old != null) {
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, old);
        }
    }

    /** @return el sello escalado a {@code w}×{@code h} px (en caché por tamaño) */
    private BufferedImage scaled(int w, int h) {
        int width = Math.max(1, w);
        int height = Math.max(1, h);
        long key = ((long) width << 32) | height;
        return scaledCache.computeIfAbsent(key, k -> CharacterImages.scale(source(), width, height));
    }

    private BufferedImage source() {
        if (!loaded) {
            synchronized (this) {
                if (!loaded) {
                    source = ImageLoader.loadIcon(fileName, MAX_WIDTH);
                    loaded = true;
                }
            }
        }
        return source;
    }
}
