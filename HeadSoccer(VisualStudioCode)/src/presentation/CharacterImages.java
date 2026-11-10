package presentation;

import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.swing.SwingUtilities;

/**
 * Imágenes de los personajes ya listas para dibujar: sin el fondo magenta, sin halo rosado en el
 * borde y recortadas al personaje. Se cargan de forma perezosa (la primera vez que se piden) y
 * quedan en caché para el resto de la sesión.
 * <ul>
 * <li>{@link #portrait}: solo la imagen idle, recortada a su propio contorno (tarjetas y aros).</li>
 * <li>{@link #frames}: las seis poses, recortadas con el MISMO recuadro (la unión de los seis
 * contornos) para que el personaje no "salte" al cambiar de pose.</li>
 * </ul>
 */
final class CharacterImages {

    /*
     * Quitar el fondo. El JPG altera el magenta (255, 0, 255), así que se mide el "exceso de
     * magenta" de cada píxel: spill = min(R, B) - G. En un color neutro mezclado con magenta en
     * proporción m, spill ≈ 255·m; la piel, el pelo y los guayos tienen spill ≤ 0.
     *   spill ≤ SPILL_OPAQUE        → píxel del personaje, intacto.
     *   spill ≥ SPILL_TRANSPARENT   → fondo, transparente (también R>180, B>180 y G<90).
     *   entre ambos (borde)         → alfa gradual y se "desmezcla" el magenta del color.
     */
    private static final int SPILL_OPAQUE = 50;
    private static final int SPILL_TRANSPARENT = 170;
    private static final int KEY_MIN_RED_BLUE = 180;
    private static final int KEY_MAX_GREEN = 90;
    /** Alfa mínimo para que un píxel cuente en el contorno del personaje. */
    private static final int MIN_VISIBLE_ALPHA = 32;
    /** Margen (px) alrededor del contorno al recortar. */
    private static final int CROP_MARGIN = 2;

    private static final Map<CharacterSkin, BufferedImage[]> PORTRAITS = new ConcurrentHashMap<>();
    private static final Map<CharacterSkin, BufferedImage[]> FRAMES = new ConcurrentHashMap<>();

    private CharacterImages() {
    }

    /** @return la imagen idle del personaje recortada a su contorno, o null si no se pudo cargar */
    static BufferedImage portrait(CharacterSkin skin) {
        return PORTRAITS.computeIfAbsent(skin, s -> {
            BufferedImage idle = load(s, CharacterSkin.Pose.IDLE);
            return new BufferedImage[] { idle == null ? null : crop(idle, visibleBounds(idle)) };
        })[0];
    }

    /** @return el retrato si ya está cargado; null mientras no (no bloquea) */
    static BufferedImage peekPortrait(CharacterSkin skin) {
        BufferedImage[] cached = PORTRAITS.get(skin);
        return cached != null ? cached[0] : null;
    }

    /**
     * @return las seis poses (índice = {@link CharacterSkin.Pose#ordinal()}) con el mismo recorte;
     *         una pose que no se pudo cargar queda en null
     */
    static BufferedImage[] frames(CharacterSkin skin) {
        return FRAMES.computeIfAbsent(skin, CharacterImages::loadFrames);
    }

    /** Carga en segundo plano los retratos de todos los personajes y luego avisa en el hilo de Swing. */
    static void preloadPortraits(Runnable onLoaded) {
        background(() -> {
            for (CharacterSkin skin : CharacterSkin.values()) {
                portrait(skin);
            }
            SwingUtilities.invokeLater(onLoaded);
        });
    }

    /** Carga en segundo plano las poses de los personajes que van a jugar. */
    static void preloadFrames(CharacterSkin... skins) {
        background(() -> {
            for (CharacterSkin skin : skins) {
                if (skin != null) {
                    frames(skin);
                }
            }
        });
    }

    private static void background(Runnable task) {
        Thread thread = new Thread(task, "carga-personajes");
        thread.setDaemon(true);
        thread.start();
    }

    private static BufferedImage[] loadFrames(CharacterSkin skin) {
        CharacterSkin.Pose[] poses = CharacterSkin.Pose.values();
        BufferedImage[] images = new BufferedImage[poses.length];
        // Unión de los contornos como fracción de cada imagen (por si no miden lo mismo).
        double minX = 1, minY = 1, maxX = 0, maxY = 0;
        for (CharacterSkin.Pose pose : poses) {
            BufferedImage image = load(skin, pose);
            images[pose.ordinal()] = image;
            if (image == null) {
                continue;
            }
            Rectangle box = visibleBounds(image);
            minX = Math.min(minX, box.x / (double) image.getWidth());
            minY = Math.min(minY, box.y / (double) image.getHeight());
            maxX = Math.max(maxX, (box.x + box.width) / (double) image.getWidth());
            maxY = Math.max(maxY, (box.y + box.height) / (double) image.getHeight());
        }
        for (int i = 0; i < images.length; i++) {
            BufferedImage image = images[i];
            if (image != null && maxX > minX && maxY > minY) {
                int x = (int) Math.floor(minX * image.getWidth());
                int y = (int) Math.floor(minY * image.getHeight());
                int right = (int) Math.ceil(maxX * image.getWidth());
                int bottom = (int) Math.ceil(maxY * image.getHeight());
                images[i] = crop(image, new Rectangle(x, y, right - x, bottom - y));
            }
        }
        return images;
    }

    /** Lee una pose (reducida a ~512 px) y le quita el fondo; null si no existe. */
    private static BufferedImage load(CharacterSkin skin, CharacterSkin.Pose pose) {
        BufferedImage raw = ImageLoader.loadCharacter(skin.getFolder(), pose.getFileName());
        return raw == null ? null : removeMagenta(raw);
    }

    /** Copia la imagen a ARGB con el fondo magenta transparente y el borde desmagentizado. */
    static BufferedImage removeMagenta(BufferedImage source) {
        int w = source.getWidth();
        int h = source.getHeight();
        int[] pixels = source.getRGB(0, 0, w, h, null, 0, w);
        for (int i = 0; i < pixels.length; i++) {
            int r = (pixels[i] >> 16) & 0xFF;
            int g = (pixels[i] >> 8) & 0xFF;
            int b = pixels[i] & 0xFF;
            int spill = Math.min(r, b) - g;
            boolean nearMagenta = r > KEY_MIN_RED_BLUE && b > KEY_MIN_RED_BLUE && g < KEY_MAX_GREEN;
            if (nearMagenta || spill >= SPILL_TRANSPARENT) {
                pixels[i] = 0;
            } else if (spill <= SPILL_OPAQUE) {
                pixels[i] = 0xFF000000 | (r << 16) | (g << 8) | b;
            } else {
                // Borde: el píxel es color·(1-m) + magenta·m. Se despeja el color y el alfa baja.
                float m = spill / 255f;
                int alpha = Math.round(255f * (SPILL_TRANSPARENT - spill) / (SPILL_TRANSPARENT - SPILL_OPAQUE));
                r = unmix(r, m, 255);
                g = unmix(g, m, 0);
                b = unmix(b, m, 255);
                pixels[i] = (alpha << 24) | (r << 16) | (g << 8) | b;
            }
        }
        BufferedImage result = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        result.setRGB(0, 0, w, h, pixels, 0, w);
        return result;
    }

    private static int unmix(int channel, float magentaShare, int magentaChannel) {
        float value = (channel - magentaShare * magentaChannel) / (1 - magentaShare);
        return Math.max(0, Math.min(255, Math.round(value)));
    }

    /** @return recuadro de los píxeles visibles con un pequeño margen (toda la imagen si no hay) */
    static Rectangle visibleBounds(BufferedImage image) {
        int w = image.getWidth();
        int h = image.getHeight();
        int minX = w, minY = h, maxX = -1, maxY = -1;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if ((image.getRGB(x, y) >>> 24) >= MIN_VISIBLE_ALPHA) {
                    minX = Math.min(minX, x);
                    maxX = Math.max(maxX, x);
                    minY = Math.min(minY, y);
                    maxY = Math.max(maxY, y);
                }
            }
        }
        if (maxX < 0) {
            return new Rectangle(0, 0, w, h);
        }
        minX = Math.max(0, minX - CROP_MARGIN);
        minY = Math.max(0, minY - CROP_MARGIN);
        maxX = Math.min(w - 1, maxX + CROP_MARGIN);
        maxY = Math.min(h - 1, maxY + CROP_MARGIN);
        return new Rectangle(minX, minY, maxX - minX + 1, maxY - minY + 1);
    }

    /** Copia compacta del recuadro (libera el resto de la imagen original). */
    private static BufferedImage crop(BufferedImage image, Rectangle box) {
        Rectangle clipped = box.intersection(new Rectangle(0, 0, image.getWidth(), image.getHeight()));
        BufferedImage result = new BufferedImage(clipped.width, clipped.height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = result.createGraphics();
        g2.drawImage(image, -clipped.x, -clipped.y, null);
        g2.dispose();
        return result;
    }

    /**
     * Escala con buena calidad (reduce a la mitad en pasos sucesivos y termina con bilineal),
     * para que las imágenes no se vean pixeladas al dibujarse pequeñas.
     */
    static BufferedImage scale(BufferedImage image, int width, int height) {
        BufferedImage current = image;
        while (current.getWidth() / 2 >= width && current.getHeight() / 2 >= height) {
            current = resize(current, current.getWidth() / 2, current.getHeight() / 2);
        }
        return resize(current, width, height);
    }

    private static BufferedImage resize(BufferedImage image, int width, int height) {
        BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = result.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.drawImage(image, 0, 0, width, height, null);
        g2.dispose();
        return result;
    }

    /**
     * @return la caja donde cabe una imagen de {@code imageW}×{@code imageH} dentro de {@code box}
     *         conservando la proporción, centrada en x; abajo del todo si {@code alignBottom},
     *         o centrada en y si no
     */
    static Rectangle fit(int imageW, int imageH, Rectangle box, boolean alignBottom) {
        double factor = Math.min(box.width / (double) imageW, box.height / (double) imageH);
        int w = Math.max(1, (int) Math.round(imageW * factor));
        int h = Math.max(1, (int) Math.round(imageH * factor));
        int x = box.x + (box.width - w) / 2;
        int y = alignBottom ? box.y + box.height - h : box.y + (box.height - h) / 2;
        return new Rectangle(x, y, w, h);
    }

    /** Dibuja la imagen ocupando {@code target}; volteada horizontalmente si {@code mirrored}. */
    static void draw(Graphics2D g2, BufferedImage image, Rectangle target, boolean mirrored) {
        int x1 = mirrored ? target.x + target.width : target.x;
        int x2 = mirrored ? target.x : target.x + target.width;
        g2.drawImage(image, x1, target.y, x2, target.y + target.height,
                0, 0, image.getWidth(), image.getHeight(), null);
    }
}
