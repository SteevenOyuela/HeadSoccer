package presentation;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.function.Consumer;
import javax.swing.JPanel;
import javax.swing.Timer;

/**
 * Tarjeta de una estadística en la pantalla de mejoras, dibujada en código: ícono, nombre, barra
 * de 10 segmentos con "Nivel N/10", el valor en juego antes → después ("Vida 120 → 130"), el
 * precio con {@link CoinIcon} y el botón "Mejorar". Si no alcanzan las monedas, el botón queda
 * gris y se ve "Te faltan N monedas"; en el nivel máximo dice "MÁXIMO" y no hay botón. Al mejorar,
 * {@link #popNewSegment()} hace aparecer el segmento nuevo con un rebote.
 */
public class UpgradeCard extends JPanel {

    private static final int SEGMENTS = 10;
    /** Rebote del segmento nuevo: de esta escala a 1 en {@value #POP_MILLIS} ms. */
    private static final double POP_START_SCALE = 1.7;
    private static final int POP_MILLIS = 260;
    private static final int POP_TICK_MILLIS = 15;
    private static final int ARC = 18;
    /** Alto de diseño del botón de navegación: el texto del botón se escala a partir de él. */
    private static final float BUTTON_TEXT_BASE_HEIGHT = ArcadeButton.NAV_BUTTON_HEIGHT;
    private static final Color POP_FLASH = new Color(255, 255, 255, 170);

    private final StatVisual visual;
    private final String statName;
    private final Color borderColor;
    private final ArcadeButton btnUpgrade;
    private final Timer popTimer;

    private int level = 1;
    private int maxLevel = SEGMENTS;
    private int price;
    private int coins;
    private int currentValue;
    private int nextValue;
    private double popScale = 1;
    private long popStart;

    /**
     * @param visual    apariencia de la estadística
     * @param statName  nombre visible (del catálogo del dominio)
     * @param onUpgrade acción del botón "Mejorar"
     */
    public UpgradeCard(StatVisual visual, String statName, Consumer<StatVisual> onUpgrade) {
        this.visual = visual;
        this.statName = statName;
        Color c = visual.getColor();
        this.borderColor = new Color(c.getRed(), c.getGreen(), c.getBlue(), 200);
        setOpaque(false);
        setLayout(null);
        btnUpgrade = new ArcadeButton("Mejorar");
        btnUpgrade.addActionListener(e -> onUpgrade.accept(visual));
        add(btnUpgrade);
        popTimer = new Timer(POP_TICK_MILLIS, e -> stepPop());
        setToolTipText(statName + ": cada punto suma +10 %");
    }

    /**
     * Actualiza la tarjeta con el estado del perfil.
     * @param level        nivel actual
     * @param maxLevel     nivel máximo
     * @param price        precio del siguiente punto (cualquier valor si está en el máximo)
     * @param coins        monedas del usuario
     * @param currentValue valor en juego con el nivel actual
     * @param nextValue    valor en juego con el siguiente nivel
     */
    public void update(int level, int maxLevel, int price, int coins, int currentValue, int nextValue) {
        this.level = level;
        this.maxLevel = maxLevel;
        this.price = price;
        this.coins = coins;
        this.currentValue = currentValue;
        this.nextValue = nextValue;
        btnUpgrade.setVisible(!isMaxed());
        btnUpgrade.setEnabled(isAffordable());
        btnUpgrade.setToolTipText(isAffordable() ? "Subir al nivel " + (level + 1) + " por " + price + " monedas"
                : missingText());
        repaint();
    }

    /** Hace aparecer el segmento recién ganado con un rebote. */
    public void popNewSegment() {
        popStart = System.nanoTime();
        popScale = POP_START_SCALE;
        popTimer.restart();
    }

    public StatVisual getVisual() {
        return visual;
    }

    private boolean isMaxed() {
        return level >= maxLevel;
    }

    private boolean isAffordable() {
        return !isMaxed() && coins >= price;
    }

    private String missingText() {
        int missing = price - coins;
        return "Te faltan " + missing + (missing == 1 ? " moneda" : " monedas");
    }

    private void stepPop() {
        double t = Math.min(1, (System.nanoTime() - popStart) / (POP_MILLIS * 1_000_000.0));
        double eased = 1 - (1 - t) * (1 - t);
        popScale = POP_START_SCALE + (1 - POP_START_SCALE) * eased;
        if (t >= 1) {
            popScale = 1;
            popTimer.stop();
        }
        repaint();
    }

    private int padding() {
        return CharacterCard.clamp(Math.round(getHeight() * 0.04f), 6, 16);
    }

    private int buttonHeight() {
        return CharacterCard.clamp(Math.round(getHeight() * 0.13f), 26, 54);
    }

    /** El botón ocupa el ancho de la tarjeta, abajo. */
    @Override
    public void doLayout() {
        int p = padding();
        int buttonH = buttonHeight();
        btnUpgrade.setBounds(p, getHeight() - p - buttonH, getWidth() - 2 * p, buttonH);
        btnUpgrade.setTextScale(buttonH / BUTTON_TEXT_BASE_HEIGHT);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        int w = getWidth();
        int h = getHeight();
        int p = padding();

        g2.setColor(Theme.HUD_CARD);
        g2.fillRoundRect(0, 0, w - 1, h - 1, ARC, ARC);
        g2.setColor(borderColor);
        g2.setStroke(new BasicStroke(2f));
        g2.drawRoundRect(1, 1, w - 3, h - 3, ARC, ARC);

        int y = p;
        int iconSize = Math.min(Math.round(h * 0.25f), w - 2 * p);
        if (StatIcons.isLoaded(visual)) {
            BufferedImage icon = StatIcons.icon(visual, iconSize);
            g2.drawImage(icon, (w - iconSize) / 2, y, null);
        }
        y += iconSize + p / 2;

        Font nameFont = CharacterCard.font(Font.BOLD, CharacterCard.clamp(Math.round(h * 0.07f), 12, 28));
        y = drawCentered(g2, statName, nameFont, Theme.TEXT_ON_DARK, p, y, w - 2 * p);

        int barH = CharacterCard.clamp(Math.round(h * 0.045f), 8, 18);
        drawSegments(g2, p, y + p / 3, w - 2 * p, barH);
        y += barH + p / 3 + p / 3;

        Font smallFont = CharacterCard.font(Font.PLAIN, CharacterCard.clamp(Math.round(h * 0.05f), 10, 20));
        y = drawCentered(g2, "Nivel " + level + "/" + maxLevel, smallFont, Theme.TEXT_MUTED, p, y, w - 2 * p);

        int valueSize = CharacterCard.clamp(Math.round(h * 0.06f), 11, 24);
        y = drawPreview(g2, valueSize, p, y + p / 3, w - 2 * p);

        Font priceFont = CharacterCard.font(Font.BOLD, valueSize);
        if (isMaxed()) {
            drawCentered(g2, "MÁXIMO", CharacterCard.font(Font.BOLD, Math.round(valueSize * 1.3f)), Theme.OWNED,
                    p, y + p / 2, w - 2 * p);
        } else {
            y = drawPrice(g2, priceFont, p, y + p / 3, w - 2 * p);
            if (!isAffordable()) {
                drawCentered(g2, missingText(), smallFont, Theme.EFFECT_ALERT, p, y, w - 2 * p);
            }
        }
        g2.dispose();
    }

    /** Barra de 10 segmentos: llenos hasta el nivel; el último ganado rebota tras mejorar. */
    private void drawSegments(Graphics2D g2, int x, int y, int width, int height) {
        int gap = Math.max(2, width / 80);
        float segment = (width - gap * (SEGMENTS - 1)) / (float) SEGMENTS;
        for (int i = 0; i < SEGMENTS; i++) {
            boolean filled = i < level;
            float sx = x + i * (segment + gap);
            double scale = (i == level - 1) ? popScale : 1;
            float sw = (float) (segment * scale);
            float sh = (float) (height * scale);
            int rx = Math.round(sx + (segment - sw) / 2);
            int ry = Math.round(y + (height - sh) / 2);
            g2.setColor(filled ? visual.getColor() : Theme.ENERGY_TRACK);
            g2.fillRoundRect(rx, ry, Math.round(sw), Math.round(sh), 4, 4);
            if (scale > 1) {
                g2.setColor(POP_FLASH);
                g2.fillRoundRect(rx, ry, Math.round(sw), Math.round(sh), 4, 4);
            }
        }
    }

    /** "Vida 120 → 130" con el valor nuevo en verde; en el máximo, solo "Vida 190". */
    private int drawPreview(Graphics2D g2, int size, int x, int top, int width) {
        String before = visual.getValueLabel() + " " + currentValue + (isMaxed() ? "" : " → ");
        String after = isMaxed() ? "" : String.valueOf(nextValue);
        Font font = fitFont(g2, Font.BOLD, size, before + after, width);
        g2.setFont(font);
        FontMetrics metrics = g2.getFontMetrics();
        int start = x + (width - metrics.stringWidth(before + after)) / 2;
        int baseline = top + metrics.getAscent();
        g2.setColor(Theme.TEXT_ON_DARK);
        g2.drawString(before, start, baseline);
        g2.setColor(Theme.OWNED);
        g2.drawString(after, start + metrics.stringWidth(before), baseline);
        return top + metrics.getHeight();
    }

    /** Moneda y precio centrados. */
    private int drawPrice(Graphics2D g2, Font font, int x, int top, int width) {
        g2.setFont(font);
        FontMetrics metrics = g2.getFontMetrics();
        String text = String.valueOf(price);
        int coin = metrics.getAscent();
        int gap = Math.max(4, coin / 3);
        int total = coin + gap + metrics.stringWidth(text);
        int start = x + (width - total) / 2;
        CoinIcon.paint(g2, start, top + (metrics.getHeight() - coin) / 2, coin);
        g2.setColor(Theme.POWER);
        g2.drawString(text, start + coin + gap, top + metrics.getAscent());
        return top + metrics.getHeight();
    }

    /** Texto centrado (achicando la fuente si no cabe); devuelve la y debajo de la línea. */
    private static int drawCentered(Graphics2D g2, String text, Font font, Color color, int x, int top, int width) {
        Font fitted = fitFont(g2, font.getStyle(), font.getSize(), text, width);
        g2.setFont(fitted);
        FontMetrics metrics = g2.getFontMetrics();
        g2.setColor(color);
        g2.drawString(text, x + (width - metrics.stringWidth(text)) / 2, top + metrics.getAscent());
        return top + metrics.getHeight();
    }

    /** @return la fuente en caché más grande (hasta {@code size}) con la que el texto cabe */
    private static Font fitFont(Graphics2D g2, int style, int size, String text, int width) {
        int current = size;
        Font font = CharacterCard.font(style, current);
        while (current > 8 && g2.getFontMetrics(font).stringWidth(text) > width) {
            current--;
            font = CharacterCard.font(style, current);
        }
        return font;
    }
}
