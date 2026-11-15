package presentation;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;

/**
 * Tarjeta del inventario: la de {@link CharacterCard} (retrato y nombre) más, en la central, una
 * línea con cómo se obtuvo: "Adquirido por N" con {@link CoinIcon} si se compró, o "Personaje
 * inicial" si es base. No tiene botón.
 * <p>Sobre el retrato va el sello de imagen {@link StampImage#BASE} o {@link StampImage#BOUGHT},
 * inclinado como el "ADQUIRIDO" de la tienda (central y laterales). Si falta el archivo, se ve en
 * su lugar la etiqueta "Base" o "Comprado" de {@link #setTag}.
 */
public class InventoryCharacterCard extends CharacterCard implements CarouselCard {

    private static final String TAG_BASE = "Base";
    private static final String TAG_BOUGHT = "Comprado";
    private static final String BASE_TEXT = "Personaje inicial";
    private static final String BOUGHT_PREFIX = "Adquirido por ";

    /** Precio pagado; 0 si es base. */
    private final int price;

    public InventoryCharacterCard(CharacterSkin skin, int price) {
        super(skin, null);
        this.price = price;
        setTag(isBase() ? TAG_BASE : TAG_BOUGHT, isBase() ? Theme.TEXT_MUTED : Theme.OWNED);
    }

    private boolean isBase() {
        return price == 0;
    }

    private StampImage stamp() {
        return isBase() ? StampImage.BASE : StampImage.BOUGHT;
    }

    /** La etiqueta "Base"/"Comprado" solo se ve si falta la imagen del sello (respaldo). */
    @Override
    protected boolean showTag() {
        return !stamp().isAvailable();
    }

    /** Sello "BASE" o "COMPRADO" inclinado sobre el retrato, si existe su imagen. */
    @Override
    protected void paintOverlay(Graphics2D g2, Rectangle portraitBox) {
        StampImage stamp = stamp();
        if (stamp.isAvailable()) {
            paintStampImage(g2, portraitBox, stamp, 1);
        }
    }

    /** Punto verde si se compró; neutro si es base. */
    @Override
    public Color dotColor() {
        return isBase() ? Theme.DOT_NEUTRAL : Theme.OWNED;
    }

    /** La lateral es angosta: dos renglones para el nombre. */
    @Override
    protected int nameLines() {
        return isFeatured() ? 1 : 2;
    }

    /** Solo la central lleva la línea de cómo se obtuvo. */
    @Override
    protected int footerHeight(int cardHeight) {
        return isFeatured() ? Math.round(lineFont().getSize() * 1.8f) : 0;
    }

    private Font lineFont() {
        return font(Font.BOLD, clamp(Math.round(getHeight() * 0.06f), 12, 22));
    }

    @Override
    protected void paintFooter(Graphics2D g2, Rectangle area) {
        Font font = lineFont();
        if (isBase()) {
            FontMetrics metrics = shrinkToFit(g2, font, new String[] { BASE_TEXT }, area.width);
            g2.setFont(metrics.getFont());
            g2.setColor(Theme.TEXT_MUTED);
            int baseline = area.y + (area.height - metrics.getHeight()) / 2 + metrics.getAscent();
            g2.drawString(BASE_TEXT, area.x + (area.width - metrics.stringWidth(BASE_TEXT)) / 2, baseline);
            return;
        }
        String amount = String.valueOf(price);
        FontMetrics metrics = shrinkToFit(g2, font, new String[] { BOUGHT_PREFIX + "00" + amount }, area.width);
        g2.setFont(metrics.getFont());
        int coinSize = metrics.getAscent();
        int gap = coinSize / 3;
        int prefixW = metrics.stringWidth(BOUGHT_PREFIX);
        int totalW = prefixW + coinSize + gap + metrics.stringWidth(amount);
        int x = area.x + (area.width - totalW) / 2;
        int baseline = area.y + (area.height - metrics.getHeight()) / 2 + metrics.getAscent();
        g2.setColor(Theme.OWNED);
        g2.drawString(BOUGHT_PREFIX, x, baseline);
        x += prefixW;
        CoinIcon.paint(g2, x, baseline - coinSize + 1, coinSize);
        g2.setColor(Theme.POWER);
        g2.drawString(amount, x + coinSize + gap, baseline);
    }
}
