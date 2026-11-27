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
 * <li>{@link #kickPortrait}: solo la imagen kick, igual (la tarjeta elegida o la central del carrusel).</li>
 * <li>{@link #frames}: las seis poses, recortadas con el MISMO recuadro (la unión de los seis
 * contornos) para que el personaje no "salte" al cambiar de pose.</li>
 * </ul>
 */
final class CharacterImages {

    /** Alfa mínimo para que un píxel cuente en el contorno del personaje. */
    private static final int MIN_VISIBLE_ALPHA = 32;
    /** Margen (px) alrededor del contorno al recortar. */
    private static final int CROP_MARGIN = 2;

    private static final Map<CharacterSkin, BufferedImage[]> PORTRAITS = new ConcurrentHashMap<>();
    private static final Map<CharacterSkin, BufferedImage[]> KICK_PORTRAITS = new ConcurrentHashMap<>();
    private static final Map<CharacterSkin, BufferedImage[]> FRAMES = new ConcurrentHashMap<>();

    private CharacterImages() {
    }

    /** @return la imagen idle del personaje recortada a su contorno, o null si no se pudo cargar */
    static BufferedImage portrait(CharacterSkin skin) {
        return PORTRAITS.computeIfAbsent(skin, s -> croppedPose(s, CharacterSkin.Pose.IDLE))[0];
    }

    /** @return el retrato si ya está cargado; null mientras no (no bloquea) */
    static BufferedImage peekPortrait(CharacterSkin skin) {
        BufferedImage[] cached = PORTRAITS.get(skin);
        return cached != null ? cached[0] : null;
    }

    /**
     * @return la imagen kick del personaje recortada a su contorno (la tarjeta elegida o la central
     *         del carrusel), o null si no se pudo cargar
     */
    static BufferedImage kickPortrait(CharacterSkin skin) {
        return KICK_PORTRAITS.computeIfAbsent(skin, s -> croppedPose(s, CharacterSkin.Pose.KICK))[0];
    }

    /** @return el retrato kick si ya está cargado; null mientras no o si falta la imagen (no bloquea) */
    static BufferedImage peekKickPortrait(CharacterSkin skin) {
        BufferedImage[] cached = KICK_PORTRAITS.get(skin);
        return cached != null ? cached[0] : null;
    }

    /** @return la pose recortada a su propio contorno, en un arreglo de un elemento (null si falta) */
    private static BufferedImage[] croppedPose(CharacterSkin skin, CharacterSkin.Pose pose) {
        BufferedImage image = load(skin, pose);
        return new BufferedImage[] { image == null ? null : crop(image, visibleBounds(image)) };
    }

    /**
     * @return las seis poses (índice = {@link CharacterSkin.Pose#ordinal()}) con el mismo recorte;
     *         una pose que no se pudo cargar queda en null
     */
    static BufferedImage[] frames(CharacterSkin skin) {
        return FRAMES.computeIfAbsent(skin, CharacterImages::loadFrames);
    }

    /**
     * Carga en segundo plano los retratos (idle y kick) de todos los personajes y luego avisa en el
     * hilo de Swing. Primero todos los idle, para que las tarjetas aparezcan cuanto antes.
     */
    static void preloadPortraits(Runnable onLoaded) {
        background(() -> {
            for (CharacterSkin skin : CharacterSkin.values()) {
                portrait(skin);
            }
            SwingUtilities.invokeLater(onLoaded);
            for (CharacterSkin skin : CharacterSkin.values()) {
                kickPortrait(skin);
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

    /** Copia la imagen a ARGB sin el fondo magenta (ver {@link MagentaKey#removeAll}). */
    static BufferedImage removeMagenta(BufferedImage source) {
        return MagentaKey.removeAll(source);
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
    static BufferedImage crop(BufferedImage image, Rectangle box) {
        Rectangle clipped = box.intersection(new Rectangle(0, 0, image.getWidth(), image.getHeight()));
        BufferedImage result = new BufferedImage(clipped.width, clipped.height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = result.createGraphics();
        g2.drawImage(image, -clipped.x, -clipped.y, null);
        g2.dispose();
        return result;
    }

    /**
     * Recorta la imagen (ya sin fondo) a su contorno visible y la centra en un cuadrado, para que
     * los íconos (poderes, estadísticas, moneda) se dibujen todos igual.
     */
    static BufferedImage cropToSquare(BufferedImage keyed) {
        BufferedImage cropped = crop(keyed, visibleBounds(keyed));
        int side = Math.max(cropped.getWidth(), cropped.getHeight());
        BufferedImage square = new BufferedImage(side, side, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = square.createGraphics();
        g2.drawImage(cropped, (side - cropped.getWidth()) / 2, (side - cropped.getHeight()) / 2, null);
        g2.dispose();
        return square;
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
