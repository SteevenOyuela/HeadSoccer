package presentation;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.swing.JComponent;

/**
 * Bandera de un país de {@link domain.HeadSoccer#COUNTRIES}, leída de
 * {@value ImageLoader#FLAG_FOLDER} (el archivo lo da {@link PowerVisual#getFlagFile()}):
 * esquinas redondeadas y un borde fino oscuro para que se lea sobre las tarjetas oscuras del HUD.
 * <p>Las imágenes se cargan de forma perezosa y quedan en caché, igual que las copias escaladas a
 * cada tamaño (no se crean imágenes en cada cuadro). La imagen se estira al recuadro pedido, sin
 * recortarla (a estos tamaños la deformación no se nota). Un país desconocido o sin archivo se
 * muestra como una bandera gris.
 */
public class CountryFlag extends JComponent {

    public static final int DEFAULT_WIDTH = 36;
    public static final int DEFAULT_HEIGHT = 24;
    private static final float CORNER = 6f;
    private static final Color EDGE = new Color(15, 23, 42, 150);
    private static final Color UNKNOWN = new Color(0x94A3B8);
    private static final BasicStroke EDGE_STROKE = new BasicStroke(1f);

    /** Imagen de la bandera de cada país, ya leída (o {@link #MISSING} si no hay). */
    private static final Map<String, BufferedImage> FLAGS = new ConcurrentHashMap<>();
    /** Copias escaladas, con clave "país@anchoxalto" en píxeles de pantalla. */
    private static final Map<String, BufferedImage> SCALED = new ConcurrentHashMap<>();
    /** Marca en caché de un país sin bandera (ConcurrentHashMap no acepta null). */
    private static final BufferedImage MISSING = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);

    private String country;

    public CountryFlag() {
        setOpaque(false);
        Dimension size = new Dimension(DEFAULT_WIDTH, DEFAULT_HEIGHT);
        setPreferredSize(size);
        setMinimumSize(size);
        setMaximumSize(size);
    }

    /** Cambia el país de la bandera (sin repintar si no cambió). */
    public void setCountry(String country) {
        if (country == null ? this.country != null : !country.equals(this.country)) {
            this.country = country;
            setToolTipText(country);
            repaint();
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        if (country == null || country.isEmpty()) {
            return;
        }
        int w = Math.min(getWidth(), DEFAULT_WIDTH);
        int h = Math.min(getHeight(), DEFAULT_HEIGHT);
        Graphics2D g2 = (Graphics2D) g.create();
        paintFlag(g2, country, (getWidth() - w) / 2f, (getHeight() - h) / 2f, w, h);
        g2.dispose();
    }

    /** Dibuja la bandera del país en el rectángulo dado. */
    public static void paintFlag(Graphics2D g, String country, float x, float y, float w, float h) {
        if (w <= 0 || h <= 0) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.clip(new RoundRectangle2D.Float(x, y, w, h, CORNER, CORNER));
        BufferedImage image = scaledFlag(country, g2.getTransform(), w, h);
        if (image == null) {
            g2.setColor(UNKNOWN);
            g2.fill(new Rectangle2D.Float(x, y, w, h));
        } else {
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            AffineTransform place = new AffineTransform(w / image.getWidth(), 0, 0, h / image.getHeight(), x, y);
            g2.drawImage(image, place, null);
        }
        g2.dispose();

        Graphics2D border = (Graphics2D) g.create();
        border.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        border.setColor(EDGE);
        border.setStroke(EDGE_STROKE);
        border.draw(new RoundRectangle2D.Float(x + 0.5f, y + 0.5f, w - 1, h - 1, CORNER, CORNER));
        border.dispose();
    }

    /** @return true si el país tiene su bandera en {@value ImageLoader#FLAG_FOLDER} */
    public static boolean hasFlagFile(String country) {
        return flag(country) != null;
    }

    /** Carga las banderas de todos los países (para llamarlo en segundo plano). */
    static void preload() {
        for (PowerVisual visual : PowerVisual.values()) {
            flag(visual.getCountry());
        }
    }

    /** @return la bandera original del país (en caché), o null si no existe el país o el archivo */
    private static BufferedImage flag(String country) {
        if (country == null) {
            return null;
        }
        BufferedImage image = FLAGS.computeIfAbsent(country, key -> {
            PowerVisual visual = PowerVisual.byCountry(key);
            BufferedImage loaded = visual == null ? null : ImageLoader.loadFlag(visual.getFlagFile());
            return loaded == null ? MISSING : loaded;
        });
        return image == MISSING ? null : image;
    }

    /**
     * @return la bandera escalada con buena calidad al tamaño en píxeles de pantalla que ocupará el
     *         recuadro (tiene en cuenta la escala de {@code transform}), en caché por tamaño
     */
    private static BufferedImage scaledFlag(String country, AffineTransform transform, float w, float h) {
        BufferedImage source = flag(country);
        if (source == null) {
            return null;
        }
        double sx = Math.hypot(transform.getScaleX(), transform.getShearY());
        double sy = Math.hypot(transform.getShearX(), transform.getScaleY());
        int pw = Math.max(1, (int) Math.round(w * sx));
        int ph = Math.max(1, (int) Math.round(h * sy));
        return SCALED.computeIfAbsent(country + "@" + pw + "x" + ph,
                key -> CharacterImages.scale(source, pw, ph));
    }
}
