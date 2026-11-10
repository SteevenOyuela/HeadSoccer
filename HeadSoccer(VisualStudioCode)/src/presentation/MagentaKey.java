package presentation;

import java.awt.image.BufferedImage;

/**
 * Quita el fondo magenta (#FF00FF) de las imágenes del juego. El JPG altera el magenta, así que se
 * mide el "exceso de magenta" de cada píxel: {@code spill = min(R, B) − G}. En un color neutro
 * mezclado con magenta en proporción m, spill ≈ 255·m; la piel, el pelo y los guayos tienen
 * spill ≤ 0.
 * <ul>
 * <li>spill ≤ {@value #SPILL_OPAQUE}: píxel del dibujo, intacto.</li>
 * <li>spill ≥ {@value #SPILL_TRANSPARENT} (o R, B altos y G bajo): fondo, transparente.</li>
 * <li>entre ambos (borde): alfa gradual y se "desmezcla" el magenta del color, para que no quede
 * halo rosado.</li>
 * </ul>
 * Dos formas de aplicarlo:
 * <ul>
 * <li>{@link #removeAll}: en toda la imagen (personajes, que no tienen colores magentas).</li>
 * <li>{@link #removeConnectedToBorder}: solo en el magenta CONECTADO con los bordes de la imagen
 * (relleno por inundación). Lo usan los íconos de los poderes: el de Rayo tiene mucho violeta,
 * que el filtro global borraría; el contorno oscuro grueso de cada ícono detiene el relleno.</li>
 * </ul>
 */
public final class MagentaKey {

    static final int SPILL_OPAQUE = 50;
    static final int SPILL_TRANSPARENT = 170;
    private static final int KEY_MIN_RED_BLUE = 180;
    private static final int KEY_MAX_GREEN = 90;

    private MagentaKey() {
    }

    /** @return copia ARGB de la imagen sin el magenta (en toda la imagen) */
    public static BufferedImage removeAll(BufferedImage source) {
        int w = source.getWidth();
        int h = source.getHeight();
        int[] pixels = source.getRGB(0, 0, w, h, null, 0, w);
        for (int i = 0; i < pixels.length; i++) {
            pixels[i] = keyPixel(pixels[i]);
        }
        return toImage(pixels, w, h);
    }

    /**
     * @return copia ARGB en la que solo el magenta conectado con los 4 bordes se vuelve
     *         transparente (con el mismo borde gradual); el resto queda opaco e intacto
     */
    public static BufferedImage removeConnectedToBorder(BufferedImage source) {
        int w = source.getWidth();
        int h = source.getHeight();
        int[] pixels = source.getRGB(0, 0, w, h, null, 0, w);
        boolean[] background = new boolean[pixels.length];
        int[] queue = new int[pixels.length];
        int head = 0;
        int tail = 0;
        for (int x = 0; x < w; x++) {
            tail = seed(pixels, background, queue, tail, x);
            tail = seed(pixels, background, queue, tail, (h - 1) * w + x);
        }
        for (int y = 0; y < h; y++) {
            tail = seed(pixels, background, queue, tail, y * w);
            tail = seed(pixels, background, queue, tail, y * w + w - 1);
        }
        while (head < tail) {
            int index = queue[head++];
            int x = index % w;
            int y = index / w;
            if (x > 0) {
                tail = seed(pixels, background, queue, tail, index - 1);
            }
            if (x < w - 1) {
                tail = seed(pixels, background, queue, tail, index + 1);
            }
            if (y > 0) {
                tail = seed(pixels, background, queue, tail, index - w);
            }
            if (y < h - 1) {
                tail = seed(pixels, background, queue, tail, index + w);
            }
        }
        for (int i = 0; i < pixels.length; i++) {
            pixels[i] = background[i] ? keyPixel(pixels[i]) : 0xFF000000 | pixels[i];
        }
        return toImage(pixels, w, h);
    }

    /** Marca el píxel como fondo y lo encola si tiene magenta (tolerancia del JPG). */
    private static int seed(int[] pixels, boolean[] background, int[] queue, int tail, int index) {
        if (!background[index] && spill(pixels[index]) > SPILL_OPAQUE) {
            background[index] = true;
            queue[tail++] = index;
        }
        return tail;
    }

    /** @return exceso de magenta del píxel: {@code min(R, B) − G} */
    static int spill(int rgb) {
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        return Math.min(r, b) - g;
    }

    /** @return el píxel sin magenta: intacto, transparente o, en el borde, con alfa gradual y desmezclado */
    static int keyPixel(int rgb) {
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        int spill = Math.min(r, b) - g;
        boolean nearMagenta = r > KEY_MIN_RED_BLUE && b > KEY_MIN_RED_BLUE && g < KEY_MAX_GREEN;
        if (nearMagenta || spill >= SPILL_TRANSPARENT) {
            return 0;
        }
        if (spill <= SPILL_OPAQUE) {
            return 0xFF000000 | (r << 16) | (g << 8) | b;
        }
        // Borde: el píxel es color·(1-m) + magenta·m. Se despeja el color y el alfa baja.
        float m = spill / 255f;
        int alpha = Math.round(255f * (SPILL_TRANSPARENT - spill) / (SPILL_TRANSPARENT - SPILL_OPAQUE));
        r = unmix(r, m, 255);
        g = unmix(g, m, 0);
        b = unmix(b, m, 255);
        return (alpha << 24) | (r << 16) | (g << 8) | b;
    }

    private static int unmix(int channel, float magentaShare, int magentaChannel) {
        float value = (channel - magentaShare * magentaChannel) / (1 - magentaShare);
        return Math.max(0, Math.min(255, Math.round(value)));
    }

    private static BufferedImage toImage(int[] pixels, int w, int h) {
        BufferedImage result = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        result.setRGB(0, 0, w, h, pixels, 0, w);
        return result;
    }
}
