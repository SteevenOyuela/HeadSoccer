package presentation;

import domain.DOPOSoccerException;
import domain.HeadSoccer;
import domain.Log;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.JComponent;

/**
 * Tarjeta seleccionable de un país en {@link CountrySelectPanel}. Arriba, el ícono de su tiro de
 * poder (≈40 % del alto) con el nombre del país y "Tiro · Daño N" a su lado, y la bandera en la
 * esquina superior derecha; abajo, el efecto en rojo (nombre y duración) y, tras un espacio, qué
 * hace, en letra más grande y con una barrita del color del país.
 * Los textos salen del dominio; los que no caben se recortan con "…" (la descripción completa
 * queda en el tooltip). Las fuentes se ajustan al alto de la tarjeta, así que se ve bien con 2 o
 * con 3 filas (por ejemplo, con un 7.º país).
 * <p>Estados: normal, hover (borde claro), seleccionada (borde del color del país) y marcada con
 * una etiqueta (por ejemplo "J1" en el turno del Jugador 2), que NO la bloquea.
 */
public class CountryCard extends JComponent {

    private static final long serialVersionUID = 1L;

    /** Fracción del alto que ocupa la franja superior (ícono, nombre y tiro). */
    private static final double TOP_BAND = 0.38;
    private static final double PADDING = 0.06;
    /** Fuentes en caché por tamaño: se crean una vez, no en cada repintado. */
    private static final Map<Integer, Font> BOLD_FONTS = new HashMap<>();
    private static final int MIN_FONT = 9;
    /** Espacio entre la línea del efecto y su descripción, en renglones. */
    private static final float DESCRIPTION_GAP = 0.4f;
    /** La descripción se escribe más grande que la línea del efecto. */
    private static final float DESCRIPTION_SCALE = 1.2f;
    private static final int DESCRIPTION_LINES = 3;

    private final String country;
    private final PowerVisual visual;
    private final String title;
    private final String effectLine;
    private final String effectDescription;
    private boolean selected;
    private boolean hovered;
    /** Etiqueta en la esquina (por ejemplo "J1"); null si no hay. No bloquea la tarjeta. */
    private String badge;

    public CountryCard(String country, Consumer<String> onSelect) {
        this.country = country;
        this.visual = PowerVisual.byCountry(country);
        String shot;
        String effect;
        String description;
        try {
            shot = HeadSoccer.getCountrySkillName(country) + " · Daño " + HeadSoccer.getCountryShotDamage(country);
            effect = HeadSoccer.getCountryEffectName(country) + " "
                    + formatSeconds(HeadSoccer.getCountryEffectDuration(country)) + " s";
            description = HeadSoccer.getCountryEffectDescription(country);
        } catch (DOPOSoccerException e) {
            Log.record("CountryCard (" + country + ")", e);
            shot = "";
            effect = "";
            description = "";
        }
        this.title = shot;
        this.effectLine = "Efecto: " + effect;
        this.effectDescription = description;
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setToolTipText("<html><b>" + country + "</b> — " + shot + "<br>" + effectLine + ": " + description
                + "</html>");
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
                onSelect.accept(CountryCard.this.country);
            }
        });
    }

    /** @return "3" para 3.0 y "1.5" para 1.5 */
    static String formatSeconds(float seconds) {
        return seconds == Math.rint(seconds) ? String.valueOf(Math.round(seconds))
                : String.format(Locale.ROOT, "%.1f", seconds);
    }

    public String getCountry() {
        return country;
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
        repaint();
    }

    /** Muestra {@code label} en la esquina inferior derecha (por ejemplo "J1"); null la quita. */
    public void setBadge(String label) {
        this.badge = label;
        repaint();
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

        int pad = Math.max(4, (int) Math.round(h * PADDING));
        int band = (int) Math.round(h * TOP_BAND);
        int iconSize = Math.max(8, band - pad);
        if (visual != null) {
            BufferedImage icon = PowerIcons.icon(visual, iconSize);
            g2.drawImage(icon, pad, pad, null);
        }

        // Bandera en la esquina superior derecha.
        int flagH = Math.max(10, (int) Math.round(band * 0.42));
        int flagW = Math.round(flagH * 1.5f);
        CountryFlag.paintFlag(g2, country, w - pad - flagW, pad, flagW, flagH);

        // Nombre del país y "Tiro · Daño N" junto al ícono (dejando lugar a la etiqueta "J1").
        int textX = pad + iconSize + pad;
        int topWidth = w - pad - flagW - pad - textX - (badge != null ? flagW : 0);
        Font nameFont = font(BOLD_FONTS, Font.BOLD, band * 0.36f);
        Font shotFont = font(BOLD_FONTS, Font.BOLD, band * 0.27f);
        g2.setFont(nameFont);
        FontMetrics nameMetrics = g2.getFontMetrics();
        int nameBaseline = pad + nameMetrics.getAscent();
        g2.setColor(selected ? accent() : Theme.TEXT_ON_DARK);
        g2.drawString(fitText(country, nameMetrics, topWidth), textX, nameBaseline);
        g2.setFont(shotFont);
        FontMetrics shotMetrics = g2.getFontMetrics();
        g2.setColor(Theme.POWER);
        g2.drawString(fitText(title, shotMetrics, w - pad - textX), textX,
                nameBaseline + nameMetrics.getDescent() + shotMetrics.getAscent());

        // Debajo: el efecto en rojo, un espacio y qué hace (más grande, hasta 3 renglones).
        int lineAreaTop = pad + band;
        int lineAreaHeight = h - pad - lineAreaTop;
        float lineSize = lineAreaHeight
                / ((1 + DESCRIPTION_GAP + DESCRIPTION_LINES * DESCRIPTION_SCALE) * 1.3f);
        Font effectFont = font(BOLD_FONTS, Font.BOLD, lineSize);
        Font descriptionFont = font(BOLD_FONTS, Font.BOLD, lineSize * DESCRIPTION_SCALE);
        int textWidth = w - 2 * pad;
        g2.setFont(effectFont);
        FontMetrics effectMetrics = g2.getFontMetrics();
        int baseline = lineAreaTop + effectMetrics.getAscent();
        g2.setColor(Theme.EFFECT_ALERT);
        g2.drawString(fitText(effectLine, effectMetrics, textWidth), pad, baseline);

        g2.setFont(descriptionFont);
        FontMetrics descriptionMetrics = g2.getFontMetrics();
        int descriptionTop = baseline + effectMetrics.getDescent()
                + Math.round(effectMetrics.getHeight() * DESCRIPTION_GAP);
        int barWidth = Math.max(3, pad / 2);
        int descriptionX = pad + barWidth + pad / 2;
        int lineHeight = descriptionMetrics.getHeight();
        g2.setColor(Theme.TEXT_ON_DARK);
        int descriptionEnd = drawWrapped(g2, effectDescription, descriptionMetrics, w - pad - descriptionX,
                descriptionX, descriptionTop + descriptionMetrics.getAscent(), lineHeight, DESCRIPTION_LINES);
        // Barrita del color del país a la izquierda de la descripción.
        g2.setColor(accent());
        g2.fillRoundRect(pad, descriptionTop, barWidth,
                descriptionEnd - lineHeight + descriptionMetrics.getDescent() - descriptionTop, barWidth, barWidth);

        if (badge != null) {
            drawBadge(g2, badge, w - pad - flagW - pad, pad, shotFont);
        }
        drawBorder(g2, card);
        g2.dispose();
    }

    /** Color del país para el nombre y el borde de la tarjeta elegida. */
    private Color accent() {
        return visual != null ? visual.getPrimary() : Theme.POWER;
    }

    /**
     * Escribe {@code text} en hasta {@code maxLines} renglones partiendo por palabras; si no cabe, el
     * último renglón termina en "…".
     * @return la línea base del renglón siguiente
     */
    private static int drawWrapped(Graphics2D g2, String text, FontMetrics metrics, int width, int x, int baseline,
            int lineHeight, int maxLines) {
        String rest = text;
        for (int line = 0; line < maxLines && !rest.isEmpty(); line++) {
            String piece = rest;
            if (metrics.stringWidth(rest) > width && line < maxLines - 1) {
                int cut = rest.length();
                while (cut > 0 && (rest.charAt(cut - 1) != ' ' || metrics.stringWidth(rest.substring(0, cut - 1)) > width)) {
                    cut--;
                }
                piece = cut > 0 ? rest.substring(0, cut - 1) : fitText(rest, metrics, width);
                rest = cut > 0 ? rest.substring(cut) : "";
            } else {
                piece = fitText(rest, metrics, width);
                rest = "";
            }
            g2.drawString(piece, x, baseline);
            baseline += lineHeight;
        }
        return baseline;
    }

    /** Píldora con la etiqueta en la franja superior, a la izquierda de la bandera (su borde derecho en {@code right}). */
    private static void drawBadge(Graphics2D g2, String label, int right, int top, Font font) {
        g2.setFont(font);
        FontMetrics metrics = g2.getFontMetrics();
        int badgeW = metrics.stringWidth(label) + 2 * Theme.SPACE_8;
        int badgeH = metrics.getHeight() + 2;
        int bx = right - badgeW;
        int by = top;
        g2.setColor(Theme.PLAYER_ONE);
        g2.fillRoundRect(bx, by, badgeW, badgeH, badgeH, badgeH);
        g2.setColor(Theme.TEXT_ON_LIGHT);
        g2.drawString(label, bx + Theme.SPACE_8, by + 1 + metrics.getAscent());
    }

    private void drawBorder(Graphics2D g2, Shape card) {
        if (selected) {
            g2.setColor(accent());
            g2.setStroke(new BasicStroke(4));
        } else if (hovered) {
            g2.setColor(Theme.TEXT_ON_DARK);
            g2.setStroke(new BasicStroke(2));
        } else {
            g2.setColor(Theme.HUD_CARD_BORDER);
            g2.setStroke(new BasicStroke(1));
        }
        g2.draw(card);
    }

    /** @return la fuente de la familia del tema en ese tamaño (creada una sola vez por tamaño) */
    private static Font font(Map<Integer, Font> cache, int style, float size) {
        int px = Math.max(MIN_FONT, Math.round(size));
        return cache.computeIfAbsent(px, s -> new Font(Theme.FONT_FAMILY, style, s));
    }

    /** Recorta el texto con "…" si no cabe en {@code width}. */
    static String fitText(String text, FontMetrics metrics, int width) {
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
