package presentation;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.AffineTransform;
import java.util.function.Consumer;
import javax.swing.Timer;

/**
 * Tarjeta de un personaje de la tienda: la de {@link CharacterCard} (retrato y nombre) más un pie.
 * <ul>
 * <li><b>Destacada</b> (centro del carrusel): precio con {@link CoinIcon}, una línea de estado y el
 * botón "Comprar". Si no alcanzan las monedas, el botón queda gris y la línea dice en rojo
 * "Te faltan N monedas". Si ya es del usuario: sello "ADQUIRIDO", "Ya es tuyo" en verde y sin
 * botón.</li>
 * <li><b>Lateral</b>: solo el precio (o "Ya es tuyo"), sin botón; el sello sale más pequeño
 * porque la tarjeta lo es.</li>
 * </ul>
 * Al comprar, {@link #popStamp()} hace aparecer el sello con un pequeño rebote.
 */
public class ShopCharacterCard extends CharacterCard implements CarouselCard {

    private static final String STAMP_TEXT = "ADQUIRIDO";
    private static final String OWNED_TEXT = "Ya es tuyo";
    private static final String AFFORDABLE_TEXT = "¡Disponible!";
    private static final Color STAMP_COLOR = Theme.OWNED;
    private static final Color STAMP_FILL = new Color(15, 23, 42, 170);
    private static final BasicStroke STAMP_STROKE = new BasicStroke(3);
    /** Rebote del sello: de esta escala a 1 en {@value #POP_MILLIS} ms. */
    private static final double POP_START_SCALE = 1.3;
    private static final int POP_MILLIS = 200;

    private final int price;
    private final ArcadeButton btnBuy;
    private final Timer popTimer;
    private boolean owned;
    private int coins;
    private double stampScale = 1;
    private long popStart;

    /**
     * @param price precio en monedas (del dominio)
     * @param onBuy acción del botón "Comprar"
     */
    public ShopCharacterCard(CharacterSkin skin, int price, Consumer<CharacterSkin> onBuy) {
        super(skin, null);
        this.price = price;
        setLayout(null);
        btnBuy = new ArcadeButton("Comprar");
        btnBuy.addActionListener(e -> onBuy.accept(getSkin()));
        add(btnBuy);
        popTimer = new Timer(15, e -> stepPop());
    }

    /**
     * Actualiza el estado con el perfil actual.
     * @param owned true si el usuario ya tiene el personaje
     * @param coins monedas del usuario
     */
    public void update(boolean owned, int coins) {
        this.owned = owned;
        this.coins = coins;
        boolean affordable = coins >= price;
        btnBuy.setEnabled(affordable);
        btnBuy.setToolTipText(affordable ? "Comprar por " + price + " monedas" : missingText());
        setToolTipText(owned ? getSkin().getDisplayName() + " (adquirido)" : getSkin().getDisplayName());
        updateButtonVisibility();
        repaint();
    }

    /** Destacada (centro, con estado y botón) o lateral (solo precio). */
    @Override
    public void setFeatured(boolean featured) {
        super.setFeatured(featured);
        updateButtonVisibility();
    }

    /** Hace aparecer el sello "ADQUIRIDO" con un rebote (escala 1.3 → 1.0). */
    public void popStamp() {
        popStart = System.nanoTime();
        stampScale = POP_START_SCALE;
        popTimer.restart();
    }

    public boolean isOwned() {
        return owned;
    }

    /** Punto verde si ya es suyo; gris si no. */
    @Override
    public Color dotColor() {
        return owned ? Theme.OWNED : Theme.DOT_NEUTRAL;
    }

    private void stepPop() {
        double t = Math.min(1, (System.nanoTime() - popStart) / (POP_MILLIS * 1_000_000.0));
        double eased = 1 - (1 - t) * (1 - t);
        stampScale = POP_START_SCALE + (1 - POP_START_SCALE) * eased;
        if (t >= 1) {
            stampScale = 1;
            popTimer.stop();
        }
        repaint();
    }

    private void updateButtonVisibility() {
        btnBuy.setVisible(isFeatured() && !owned);
    }

    private String missingText() {
        int missing = price - coins;
        return "Te faltan " + missing + (missing == 1 ? " moneda" : " monedas");
    }

    /** La lateral es angosta: dos renglones para el nombre. */
    @Override
    protected int nameLines() {
        return isFeatured() ? 1 : 2;
    }

    /** Destacada: precio, estado y botón. Lateral: solo la línea del precio. */
    @Override
    protected int footerHeight(int cardHeight) {
        int line = lineHeight();
        return isFeatured() ? 2 * line + buttonHeight() + padding() / 2 : line;
    }

    private int lineHeight() {
        return Math.round(priceFont().getSize() * 1.4f);
    }

    private int buttonHeight() {
        return clamp(Math.round(getHeight() * 0.12f), 28, 54);
    }

    private Font priceFont() {
        return font(Font.BOLD, clamp(Math.round(getHeight() * 0.06f), 12, 22));
    }

    @Override
    public void doLayout() {
        int padding = padding();
        int buttonH = buttonHeight();
        int buttonW = Math.min(getWidth() - 2 * padding, Math.round(getWidth() * 0.8f));
        btnBuy.setBounds((getWidth() - buttonW) / 2, getHeight() - padding - buttonH, buttonW, buttonH);
        // El texto del botón crece con la tarjeta (la fuente base del botón es de 24 pt).
        btnBuy.setTextScale(clamp(Math.round(buttonH * 0.45f), 12, 24) / 24f);
    }

    @Override
    protected void paintFooter(Graphics2D g2, Rectangle area) {
        Font font = priceFont();
        int line = lineHeight();
        if (owned) {
            // Sin precio ni botón: "Ya es tuyo" ocupa el pie, centrado.
            int top = isFeatured() ? area.y + (area.height - line) / 2 : area.y;
            drawCentered(g2, OWNED_TEXT, font, STAMP_COLOR, area.x, top, area.width, line);
            return;
        }
        drawPrice(g2, font, area.x, area.y, area.width, line);
        if (isFeatured()) {
            boolean affordable = coins >= price;
            drawCentered(g2, affordable ? AFFORDABLE_TEXT : missingText(), font,
                    affordable ? Theme.TEXT_MUTED : Theme.EFFECT_ALERT, area.x, area.y + line, area.width, line);
        }
    }

    /** Moneda y precio centrados en el renglón. */
    private void drawPrice(Graphics2D g2, Font font, int x, int top, int width, int line) {
        g2.setFont(font);
        FontMetrics metrics = g2.getFontMetrics();
        int baseline = top + (line - metrics.getHeight()) / 2 + metrics.getAscent();
        String text = String.valueOf(price);
        int coinSize = metrics.getAscent();
        int gap = coinSize / 3;
        int start = x + (width - (coinSize + gap + metrics.stringWidth(text))) / 2;
        CoinIcon.paint(g2, start, baseline - coinSize + 1, coinSize);
        g2.setColor(Theme.POWER);
        g2.drawString(text, start + coinSize + gap, baseline);
    }

    /** Texto centrado en el renglón; se achica (y si hace falta se recorta) para caber. */
    private static void drawCentered(Graphics2D g2, String text, Font font, Color color, int x, int top,
            int width, int line) {
        FontMetrics metrics = shrinkToFit(g2, font, new String[] { text }, width);
        g2.setFont(metrics.getFont());
        g2.setColor(color);
        String shown = fitText(text, metrics, width);
        int baseline = top + (line - metrics.getHeight()) / 2 + metrics.getAscent();
        g2.drawString(shown, x + (width - metrics.stringWidth(shown)) / 2, baseline);
    }

    /**
     * Sello "ADQUIRIDO" inclinado sobre el retrato (con el rebote de {@link #popStamp()}): la imagen
     * {@link StampImage#OWNED} o, si falta el archivo, el recuadro con texto dibujado en código.
     * Ambos miden lo mismo de ancho, proporcional al retrato, para que no lo tape del todo.
     */
    @Override
    protected void paintOverlay(Graphics2D g2, Rectangle portraitBox) {
        if (!owned) {
            return;
        }
        if (StampImage.OWNED.isAvailable()) {
            paintStampImage(g2, portraitBox, StampImage.OWNED, stampScale);
            return;
        }
        g2.setFont(stampFont(portraitBox));
        FontMetrics metrics = g2.getFontMetrics();
        int boxW = metrics.stringWidth(STAMP_TEXT) + 2 * Theme.SPACE_8;
        int boxH = metrics.getHeight() + Theme.SPACE_8;
        AffineTransform previous = g2.getTransform();
        double cx = portraitBox.getCenterX();
        double cy = portraitBox.getCenterY();
        g2.rotate(Math.toRadians(STAMP_ANGLE_DEGREES), cx, cy);
        if (stampScale != 1) {
            g2.translate(cx, cy);
            g2.scale(stampScale, stampScale);
            g2.translate(-cx, -cy);
        }
        int x = (int) Math.round(cx - boxW / 2.0);
        int y = (int) Math.round(cy - boxH / 2.0);
        g2.setColor(STAMP_FILL);
        g2.fillRoundRect(x, y, boxW, boxH, 8, 8);
        g2.setColor(STAMP_COLOR);
        g2.setStroke(STAMP_STROKE);
        g2.drawRoundRect(x, y, boxW, boxH, 8, 8);
        g2.drawString(STAMP_TEXT, x + Theme.SPACE_8, y + Theme.SPACE_8 / 2 + metrics.getAscent());
        g2.setTransform(previous);
    }
}
