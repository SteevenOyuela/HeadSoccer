package presentation;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.JComponent;

/**
 * Tarjeta de un personaje: su imagen (ya sin fondo) arriba y su nombre debajo. Muestra la pose
 * kick si está destacada (la elegida en CharacterSelect o la central del carrusel) y la idle en
 * otro caso (ver {@link #showsKickPose()}). Los personajes son solo apariencia: las estadísticas
 * son del jugador.
 * <p>Si recibe una acción al elegirla, es seleccionable: estados normal, hover (borde claro),
 * seleccionada (borde ámbar grueso) y bloqueada (atenuada, con una etiqueta como "J1", y no se
 * puede elegir). Sin acción (tienda, inventario) solo se muestra.
 * <p>Variantes sin duplicar código: {@link #setTag} pone una etiqueta de color arriba a la
 * izquierda ("Base", "Comprado"), y las subclases reservan un pie con {@link #footerHeight} y lo
 * dibujan en {@link #paintFooter}, o dibujan encima con {@link #paintOverlay}. Las fuentes
 * dependen del alto de la tarjeta, así que se ven bien en 1024×640 y con la ventana maximizada.
 */
public class CharacterCard extends JComponent {

    private static final Color LOCKED_VEIL = new Color(15, 23, 42, 150);
    /** Velo de una tarjeta atenuada (por ejemplo, las laterales del carrusel de la tienda). */
    private static final Color DIM_VEIL = new Color(15, 23, 42, 120);
    /** Fuentes por estilo y tamaño, para no crear una por cuadro. */
    private static final Map<Integer, Font> FONTS = new HashMap<>();
    private static final int MIN_NAME_SIZE = 10;

    private final CharacterSkin skin;
    private final boolean selectable;
    private boolean selected;
    private boolean hovered;
    /** Etiqueta de la tarjeta bloqueada ("J1"); null si se puede elegir. */
    private String lockLabel;
    /** Etiqueta informativa arriba a la izquierda ("Base", "Comprado"); null si no hay. */
    private String tagText;
    private Color tagColor;
    /** Retrato ya escalado al tamaño actual; se rehace si cambia el tamaño o la pose (idle / kick). */
    private BufferedImage imgPortrait;
    /** Imagen original de la que salió {@link #imgPortrait}. */
    private BufferedImage imgPortraitSource;
    /** Mientras cambia de tamaño en cada cuadro (animación), se escala al dibujar, sin caché. */
    private boolean liveResize;
    private boolean dimmed;
    /** En un carrusel: true en el centro (contenido completo), false a los lados. */
    private boolean featured = true;

    /**
     * @param onSelect acción al hacer clic; null para una tarjeta que solo se muestra
     */
    public CharacterCard(CharacterSkin skin, Consumer<CharacterSkin> onSelect) {
        this.skin = skin;
        this.selectable = onSelect != null;
        setToolTipText(skin.getDisplayName());
        if (!selectable) {
            return;
        }
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hovered = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hovered = false;
                repaint();
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (lockLabel == null) {
                    onSelect.accept(CharacterCard.this.skin);
                }
            }
        });
    }

    public CharacterSkin getSkin() {
        return skin;
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
        repaint();
    }

    /** Bloquea la tarjeta mostrando {@code label} (por ejemplo "J1"); null la desbloquea. */
    public void setLocked(String label) {
        this.lockLabel = label;
        setCursor(Cursor.getPredefinedCursor(label == null && selectable ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
        setToolTipText(label == null ? skin.getDisplayName() : skin.getDisplayName() + " (ya elegido)");
        repaint();
    }

    public boolean isLocked() {
        return lockLabel != null;
    }

    /**
     * Mientras es true, el retrato se escala al dibujarlo (sin crear imágenes): sirve cuando la
     * tarjeta cambia de tamaño en cada cuadro. Al volver a false, se rehace la caché una vez.
     */
    public void setLiveResize(boolean liveResize) {
        if (this.liveResize != liveResize) {
            this.liveResize = liveResize;
            repaint();
        }
    }

    /**
     * Central (contenido completo) o lateral (resumido) en un carrusel; las subclases deciden qué
     * cambia (ver {@link #isFeatured()}). Fuera de un carrusel siempre es central.
     */
    public void setFeatured(boolean featured) {
        if (this.featured != featured) {
            this.featured = featured;
            revalidate();
            repaint();
        }
    }

    protected boolean isFeatured() {
        return featured;
    }

    /** Atenúa la tarjeta con un velo oscuro (sin bloquearla). */
    public void setDimmed(boolean dimmed) {
        if (this.dimmed != dimmed) {
            this.dimmed = dimmed;
            repaint();
        }
    }

    /** Pone una etiqueta de color arriba a la izquierda (null la quita). */
    public void setTag(String text, Color color) {
        this.tagText = text;
        this.tagColor = color;
        repaint();
    }

    /**
     * Gancho: si dibujar la etiqueta de {@link #setTag}. Una subclase que muestre la misma
     * información como sello de imagen la oculta (y la usa de respaldo si falta la imagen).
     */
    protected boolean showTag() {
        return true;
    }

    /** Texto con el que se mide el ancho de todos los sellos (el más largo: "ADQUIRIDO"). */
    private static final String STAMP_REFERENCE_TEXT = "ADQUIRIDO";
    /** Inclinación de los sellos (las imágenes vienen rectas). */
    protected static final double STAMP_ANGLE_DEGREES = -14;
    /** Las imágenes de los sellos traen margen propio: se dibujan un poco más anchas que el recuadro en código. */
    private static final float STAMP_IMAGE_WIDTH_FACTOR = 1.15f;

    /** Fuente del sello dibujado en código, proporcional al retrato (para que no lo tape del todo). */
    protected Font stampFont(Rectangle portraitBox) {
        int size = Math.round(Math.min(portraitBox.width * 0.11f, portraitBox.height * 0.17f));
        return font(Font.BOLD, clamp(size, 10, 28));
    }

    /**
     * Dibuja un sello de imagen centrado en el retrato, girado {@value #STAMP_ANGLE_DEGREES}° y con la
     * escala dada (el rebote de la tienda; 1 si no hay). Todos los sellos miden lo mismo de ancho: el
     * del recuadro en código con el texto "ADQUIRIDO" × {@value #STAMP_IMAGE_WIDTH_FACTOR}; el alto sale
     * de la proporción de la imagen. Mientras el carrusel anima se escala al dibujar.
     */
    protected void paintStampImage(Graphics2D g2, Rectangle portraitBox, StampImage stamp, double scale) {
        FontMetrics metrics = g2.getFontMetrics(stampFont(portraitBox));
        int boxWidth = metrics.stringWidth(STAMP_REFERENCE_TEXT) + 2 * Theme.SPACE_8;
        int width = Math.min(portraitBox.width, Math.round(boxWidth * STAMP_IMAGE_WIDTH_FACTOR));
        int height = (int) Math.round(width * stamp.aspect());
        // La escala del dispositivo se mide antes de girar (después, getScaleX incluiría el coseno).
        double deviceScale = Math.max(1, g2.getTransform().getScaleX());
        AffineTransform previous = g2.getTransform();
        double cx = portraitBox.getCenterX();
        double cy = portraitBox.getCenterY();
        g2.rotate(Math.toRadians(STAMP_ANGLE_DEGREES), cx, cy);
        if (scale != 1) {
            g2.translate(cx, cy);
            g2.scale(scale, scale);
            g2.translate(-cx, -cy);
        }
        int x = (int) Math.round(cx - width / 2.0);
        int y = (int) Math.round(cy - height / 2.0);
        stamp.paint(g2, x, y, width, height, deviceScale, liveResize);
        g2.setTransform(previous);
    }

    @Override
    protected void paintComponent(Graphics g) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        Shape card = new RoundRectangle2D.Float(1, 1, w - 2, h - 2, Theme.RADIUS, Theme.RADIUS);
        g2.setColor(Theme.HUD_CARD);
        g2.fill(card);

        int padding = padding();
        Font nameFont = nameFont();
        int nameHeight = g2.getFontMetrics(nameFont).getHeight() * nameLines();
        int footer = footerHeight(h);
        int portraitHeight = h - 2 * padding - nameHeight - footer - padding / 2;
        Rectangle portraitBox = new Rectangle(padding, padding, w - 2 * padding, Math.max(1, portraitHeight));
        drawPortrait(g2, portraitBox);

        int nameTop = portraitBox.y + portraitBox.height + padding / 2;
        drawName(g2, nameFont, padding, nameTop, w - 2 * padding, nameHeight);
        if (footer > 0) {
            paintFooter(g2, new Rectangle(padding, nameTop + nameHeight, w - 2 * padding, footer));
        }
        if (tagText != null && showTag()) {
            drawPill(g2, tagText, tagColor, Theme.TEXT_ON_LIGHT, padding, padding, badgeFont());
        }
        if (dimmed) {
            g2.setColor(DIM_VEIL);
            g2.fill(card);
        }
        paintOverlay(g2, portraitBox);

        if (lockLabel != null) {
            g2.setColor(LOCKED_VEIL);
            g2.fill(card);
            Font font = badgeFont();
            int badgeW = g2.getFontMetrics(font).stringWidth(lockLabel) + 2 * Theme.SPACE_8;
            drawPill(g2, lockLabel, Theme.PLAYER_ONE, Theme.TEXT_ON_LIGHT, w - padding - badgeW, padding, font);
        }
        drawBorder(g2, card);
        g2.dispose();
    }

    /** @return alto del pie que la subclase quiere bajo el nombre (0: sin pie) */
    protected int footerHeight(int cardHeight) {
        return 0;
    }

    /** Dibuja el pie de la subclase dentro de {@code area} (debajo del nombre). */
    protected void paintFooter(Graphics2D g2, Rectangle area) {
    }

    /** Dibuja encima del contenido (por ejemplo un sello sobre el retrato), antes del borde. */
    protected void paintOverlay(Graphics2D g2, Rectangle portraitBox) {
    }

    /** @return margen interior, proporcional al alto de la tarjeta */
    protected int padding() {
        return Math.max(4, Math.round(getHeight() * 0.05f));
    }

    /** @return fuente del nombre, proporcional al alto de la tarjeta (entre 11 y 22 pt) */
    protected Font nameFont() {
        return font(Font.BOLD, clamp(Math.round(getHeight() * 0.10f), 11, 22));
    }

    /** @return fuente de las etiquetas pequeñas (entre 10 y 16 pt) */
    protected Font badgeFont() {
        return font(Font.BOLD, clamp(Math.round(getHeight() * 0.075f), 10, 16));
    }

    /** @return fuente en caché de la familia del tema */
    protected static Font font(int style, int size) {
        return FONTS.computeIfAbsent(style * 1000 + size, k -> new Font(Theme.FONT_FAMILY, style, size));
    }

    protected static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    /**
     * Pose kick en la tarjeta destacada: la elegida en una cuadrícula seleccionable
     * (CharacterSelect) o la central del carrusel (Tienda, Inventario). Las demás, idle.
     */
    protected boolean showsKickPose() {
        return selectable ? selected : featured;
    }

    /** @return el retrato a dibujar: kick si la tarjeta está destacada (idle si falta kick o no ha cargado) */
    private BufferedImage portraitSource() {
        if (showsKickPose()) {
            BufferedImage kick = CharacterImages.peekKickPortrait(skin);
            if (kick != null) {
                return kick;
            }
        }
        return CharacterImages.peekPortrait(skin);
    }

    private void drawPortrait(Graphics2D g2, Rectangle box) {
        BufferedImage source = portraitSource();
        if (source == null) {
            g2.setFont(Theme.LABEL);
            g2.setColor(Theme.TEXT_MUTED);
            String text = "Cargando…";
            FontMetrics metrics = g2.getFontMetrics();
            g2.drawString(text, box.x + (box.width - metrics.stringWidth(text)) / 2, (int) box.getCenterY());
            return;
        }
        Rectangle target = CharacterImages.fit(source.getWidth(), source.getHeight(), box, false);
        if (liveResize) {
            Object hint = g2.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            CharacterImages.draw(g2, source, target, false);
            if (hint != null) {
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, hint);
            }
            return;
        }
        if (imgPortrait == null || imgPortraitSource != source
                || imgPortrait.getWidth() != target.width || imgPortrait.getHeight() != target.height) {
            imgPortrait = CharacterImages.scale(source, target.width, target.height);
            imgPortraitSource = source;
        }
        CharacterImages.draw(g2, imgPortrait, target, false);
    }

    /**
     * Nombre del personaje, centrado debajo del retrato dentro de su espacio ({@link #nameLines()}
     * renglones). Si no cabe en un renglón y hay dos, se parte en el espacio más cercano a la
     * mitad; si aun así no cabe, se achica la fuente (hasta {@value #MIN_NAME_SIZE} pt) y solo
     * entonces se recorta con "…".
     */
    private void drawName(Graphics2D g2, Font font, int x, int top, int width, int areaHeight) {
        String name = skin.getDisplayName();
        String[] lines = { name };
        if (nameLines() > 1 && g2.getFontMetrics(font).stringWidth(name) > width) {
            lines = splitInTwo(name);
        }
        FontMetrics metrics = shrinkToFit(g2, font, lines, width);
        g2.setFont(metrics.getFont());
        g2.setColor(selected ? Theme.POWER : Theme.TEXT_ON_DARK);
        int y = top + (areaHeight - lines.length * metrics.getHeight()) / 2 + metrics.getAscent();
        for (String line : lines) {
            String text = fitText(line, metrics, width);
            g2.drawString(text, x + (width - metrics.stringWidth(text)) / 2, y);
            y += metrics.getHeight();
        }
    }

    /** @return renglones reservados para el nombre (1; la tienda usa 2 porque sus tarjetas son angostas) */
    protected int nameLines() {
        return 1;
    }

    /** @return métricas de la fuente más grande (desde {@code font}) con la que caben todos los renglones */
    protected static FontMetrics shrinkToFit(Graphics2D g2, Font font, String[] lines, int width) {
        FontMetrics metrics = g2.getFontMetrics(font);
        int size = font.getSize();
        while (size > MIN_NAME_SIZE && widest(metrics, lines) > width) {
            size--;
            metrics = g2.getFontMetrics(font(font.getStyle(), size));
        }
        return metrics;
    }

    private static int widest(FontMetrics metrics, String[] lines) {
        int max = 0;
        for (String line : lines) {
            max = Math.max(max, metrics.stringWidth(line));
        }
        return max;
    }

    /** Parte el texto en dos en el espacio más cercano a la mitad (sin espacios, lo deja igual). */
    static String[] splitInTwo(String text) {
        int best = -1;
        for (int i = text.indexOf(' '); i >= 0; i = text.indexOf(' ', i + 1)) {
            if (best < 0 || Math.abs(i - text.length() / 2) < Math.abs(best - text.length() / 2)) {
                best = i;
            }
        }
        return best < 0 ? new String[] { text } : new String[] { text.substring(0, best), text.substring(best + 1) };
    }

    /** Píldora de color con texto, con su esquina superior izquierda en (x, y). */
    protected static void drawPill(Graphics2D g2, String label, Color fill, Color text, int x, int y, Font font) {
        g2.setFont(font);
        FontMetrics metrics = g2.getFontMetrics();
        int badgeW = metrics.stringWidth(label) + 2 * Theme.SPACE_8;
        int badgeH = metrics.getHeight() + 4;
        g2.setColor(fill);
        g2.fillRoundRect(x, y, badgeW, badgeH, badgeH, badgeH);
        g2.setColor(text);
        g2.drawString(label, x + Theme.SPACE_8, y + 2 + metrics.getAscent());
    }

    private void drawBorder(Graphics2D g2, Shape card) {
        if (selected) {
            g2.setColor(Theme.POWER);
            g2.setStroke(new BasicStroke(4));
        } else if (hovered && lockLabel == null) {
            g2.setColor(Theme.TEXT_ON_DARK);
            g2.setStroke(new BasicStroke(2));
        } else {
            g2.setColor(Theme.HUD_CARD_BORDER);
            g2.setStroke(new BasicStroke(1));
        }
        g2.draw(card);
    }

    /** Recorta el texto con "…" si no cabe en {@code width}. */
    protected static String fitText(String text, FontMetrics metrics, int width) {
        if (metrics.stringWidth(text) <= width) {
            return text;
        }
        String ellipsis = "…";
        int end = text.length();
        while (end > 0 && metrics.stringWidth(text.substring(0, end) + ellipsis) > width) {
            end--;
        }
        return text.substring(0, end) + ellipsis;
    }
}
