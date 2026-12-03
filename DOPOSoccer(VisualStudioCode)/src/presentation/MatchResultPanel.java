package presentation;

import domain.DOPOSoccerException;
import domain.HeadSoccer;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.HierarchyEvent;
import java.awt.event.KeyEvent;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;
import javax.swing.AbstractAction;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JOptionPane;
import javax.swing.KeyStroke;
import javax.swing.Timer;

/**
 * Resultado del partido (fondo {@code Imagen_Capa_8}, "MATCH RESULTS · FULL TIME"): reemplaza al
 * diálogo de fin de partido y cumple "Mostrar un mensaje notificando el ganador y los puntos
 * obtenidos".
 * <ul>
 * <li>En el podio, el personaje ganador en pose {@code kick}, que aparece con un "pop".</li>
 * <li>A la derecha, una tarjeta con el ganador, el marcador (en el orden de la pantalla), el tipo
 * de partido, las monedas ganadas contándose hasta su valor y el total del perfil, más victorias y
 * racha. Si el partido guardado ya se había pagado, lo dice.</li>
 * <li>En la barra oscura, qué hace cada botón.</li>
 * <li>MENU (izquierda) vuelve al menú; REPLAY (derecha) juega la revancha con la misma
 * configuración ({@link HeadSoccer#createRematch}). También Esc y Enter.</li>
 * </ul>
 * Todo se lee de la fachada al mostrarse ({@link #prepareResult}); las animaciones corren con un
 * {@link Timer} de Swing solo mientras la pantalla se ve y hasta que terminan.
 */
public class MatchResultPanel extends BackgroundPanel {

    private static final String BACKGROUND_IMAGE = "Imagen_Capa_8";

    /*
     * Zonas medidas sobre Imagen_Capa_8 como fracción del ancho/alto de la imagen: el personaje
     * sobre el podio (los pies en la cara superior del podio), la tarjeta del resultado en el área
     * verde a la derecha del reflector (debajo del rótulo "FULL TIME") y el interior de la barra
     * oscura inferior.
     */
    private static final double CHARACTER_LEFT = 0.165;
    private static final double CHARACTER_RIGHT = 0.390;
    private static final double CHARACTER_TOP = 0.270;
    private static final double CHARACTER_FEET = 0.685;
    private static final double CARD_LEFT = 0.440;
    private static final double CARD_RIGHT = 0.920;
    private static final double CARD_TOP = 0.315;
    private static final double CARD_BOTTOM = 0.775;
    private static final double BAR_LEFT = 0.342;
    private static final double BAR_RIGHT = 0.658;
    private static final double BAR_TOP = 0.818;
    private static final double BAR_BOTTOM = 0.862;

    /** Alto de cada fila de la tarjeta como fracción de su alto (el resto es margen). */
    private static final double HEADLINE_SHARE = 0.20;
    private static final double SUBLINE_SHARE = 0.09;
    private static final double SCORE_SHARE = 0.23;
    private static final double DETAIL_SHARE = 0.08;
    private static final double COINS_SHARE = 0.15;
    private static final double STATS_SHARE = 0.08;
    private static final double CARD_PADDING_SHARE = 0.055;

    /** Animaciones, en segundos desde que se muestra la pantalla. */
    private static final double POP_DURATION = 0.45;
    private static final double POP_START_SCALE = 0.6;
    private static final double COUNT_START = 0.5;
    private static final double COUNT_DURATION = 1.2;
    private static final int FRAME_DELAY_MS = 16;

    private static final int MIN_FONT_SIZE = 10;
    private static final int BAR_FONT_SIZE = 14;
    private static final String BAR_TEXT = "REPLAY: revancha  ·  MENU: volver al menú";

    private static final Map<Integer, Font> IMPACT_FONTS = new HashMap<>();

    private final HeadSoccerGUI gui;
    private final Timer animationTimer;
    private long shownAtNanos;

    private JButton btnMenu;
    private JButton btnReplay;

    // Lo que se muestra, leído de la fachada al terminar el partido.
    private CharacterSkin winnerSkin;
    private String headline = "";
    private String subline = "";
    private String leftName = "";
    private String rightName = "";
    private Color leftColor = Theme.PLAYER_ONE;
    private Color rightColor = Theme.PLAYER_TWO;
    private String scoreText = "0 - 0";
    private String detail = "";
    private int coinsEarned;
    private int coinsTotal;
    private boolean alreadyPaid;
    private String username = "";
    private String statsText = "";

    public MatchResultPanel(HeadSoccerGUI gui) {
        super(BACKGROUND_IMAGE);
        this.gui = gui;
        animationTimer = new Timer(FRAME_DELAY_MS, e -> onAnimationFrame());
        prepareElements();
        prepareActions();
    }

    public void prepareElements() {
        setLayout(null);
        btnMenu = ArcadeButton.navigation("MENU");
        btnMenu.setToolTipText("Volver al menú principal (Esc)");
        btnReplay = ArcadeButton.navigation("REPLAY");
        btnReplay.setToolTipText("Revancha: el mismo partido otra vez (Enter)");
        add(btnMenu);
        add(btnReplay);
    }

    public void prepareActions() {
        btnMenu.addActionListener(e -> goToMenu());
        btnReplay.addActionListener(e -> replay());
        bindKey(KeyEvent.VK_ESCAPE, "resultMenu", this::goToMenu);
        bindKey(KeyEvent.VK_ENTER, "resultReplay", this::replay);
        // La animación solo corre mientras la pantalla se ve.
        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && !isShowing()) {
                animationTimer.stop();
            }
        });
    }

    /** Tecla de la ventana que solo actúa mientras esta pantalla se ve (como el carrusel). */
    private void bindKey(int keyCode, String name, Runnable action) {
        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(keyCode, 0), name);
        getActionMap().put(name, new AbstractAction() {
            @Override
            public boolean isEnabled() {
                return isShowing();
            }

            @Override
            public void actionPerformed(ActionEvent e) {
                action.run();
            }
        });
    }

    /**
     * Lee el resultado del partido que acaba de terminar (ganador, marcador, monedas y perfil) y
     * reinicia las animaciones. Se llama justo antes de mostrar la pantalla.
     */
    public void prepareResult() {
        HeadSoccer domain = gui.getDomain();
        int winner = domain.getWinnerId();
        String name1 = MatchPanel.playerName(domain, 1);
        String name2 = MatchPanel.playerName(domain, 2);
        int shownId = winner == 2 ? 2 : 1;
        winnerSkin = CharacterSkin.byId(domain.getPlayerCharacterId(shownId));
        if (winnerSkin != null) {
            CharacterImages.kickPortrait(winnerSkin);
        }
        String winnerName = winner == 1 ? name1 : name2;
        headline = winner == HeadSoccer.NO_WINNER ? "¡EMPATE!"
                : domain.isMachineControlled(winner) ? "¡GANA LA MÁQUINA!" : "¡GANA " + winnerName.toUpperCase() + "!";
        subline = characterLine(domain, shownId);

        boolean firstOnLeft = HeadSoccer.isLeftSide(1);
        leftName = firstOnLeft ? name1 : name2;
        rightName = firstOnLeft ? name2 : name1;
        leftColor = firstOnLeft ? Theme.PLAYER_ONE : Theme.PLAYER_TWO;
        rightColor = firstOnLeft ? Theme.PLAYER_TWO : Theme.PLAYER_ONE;
        int leftGoals = domain.getPlayerScore(firstOnLeft ? 1 : 2);
        int rightGoals = domain.getPlayerScore(firstOnLeft ? 2 : 1);
        scoreText = leftGoals + " - " + rightGoals;

        String type = HeadSoccer.MATCH_BY_GOALS.equals(domain.getMatchType())
                ? "Por goles (primero a " + domain.getTargetGoals() + ")"
                : domain.isSuddenDeath() ? "Por tiempo · Muerte súbita" : "Por tiempo";
        detail = type + "  ·  " + domain.getCurrentStadiumName();

        username = domain.getActiveProfile().getUsername();
        alreadyPaid = domain.isLastResultAlreadyPaid();
        coinsEarned = domain.getLastCoinsEarned();
        coinsTotal = domain.getCoins();
        statsText = "Victorias: " + domain.getWins() + "   ·   Racha: " + domain.getWinStreak();

        shownAtNanos = System.nanoTime();
        animationTimer.start();
        repaint();
    }

    /** "con Shakira · Colombia" (y el perfil si es la máquina). */
    private static String characterLine(HeadSoccer domain, int playerId) {
        String character = domain.getPlayerCharacterId(playerId);
        try {
            character = HeadSoccer.getCharacterName(character);
        } catch (DOPOSoccerException e) {
            // Un id del partido siempre está en el catálogo; si no, se deja el id tal cual.
        }
        String line = "con " + character + " · " + domain.getPlayerCountry(playerId);
        String profile = domain.isMachineControlled(playerId) ? domain.getMachineProfile() : null;
        return profile != null ? "Perfil " + profile + " · " + line : line;
    }

    private void goToMenu() {
        animationTimer.stop();
        gui.returnToMenuAfterMatch();
    }

    /** Revancha con la misma configuración; si el dominio la rechaza, muestra su mensaje. */
    private void replay() {
        try {
            gui.getDomain().createRematch();
        } catch (DOPOSoccerException e) {
            JOptionPane.showMessageDialog(this, e.getMessage(), "Revancha", JOptionPane.WARNING_MESSAGE);
            return;
        }
        animationTimer.stop();
        gui.showMatch();
    }

    /** Segundos desde que se mostró la pantalla. */
    private double elapsed() {
        return (System.nanoTime() - shownAtNanos) / 1_000_000_000.0;
    }

    private void onAnimationFrame() {
        if (elapsed() > COUNT_START + COUNT_DURATION) {
            animationTimer.stop();
        }
        repaint();
    }

    @Override
    public void doLayout() {
        layoutNavButtons(btnMenu, btnReplay);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        double t = elapsed();
        drawWinner(g2, w, h, t);
        drawCard(g2, w, h, t);
        Rectangle bar = fraction(w, h, BAR_LEFT, BAR_TOP, BAR_RIGHT, BAR_BOTTOM);
        drawCentered(g2, BAR_TEXT, CharacterCard.font(Font.BOLD, scaled(BAR_FONT_SIZE)), bar, Theme.TEXT_ON_DARK);
        g2.dispose();
    }

    /** El ganador sobre el podio, con los pies en su cara superior y un "pop" al aparecer. */
    private void drawWinner(Graphics2D g2, int w, int h, double t) {
        BufferedImage image = winnerSkin != null ? CharacterImages.peekKickPortrait(winnerSkin) : null;
        if (image == null && winnerSkin != null) {
            image = CharacterImages.peekPortrait(winnerSkin);
        }
        if (image == null) {
            return;
        }
        Rectangle box = fraction(w, h, CHARACTER_LEFT, CHARACTER_TOP, CHARACTER_RIGHT, CHARACTER_FEET);
        Rectangle target = CharacterImages.fit(image.getWidth(), image.getHeight(), box, true);
        double progress = Math.min(1, t / POP_DURATION);
        double scale = POP_START_SCALE + (1 - POP_START_SCALE) * easeOutBack(progress);
        AffineTransform saved = g2.getTransform();
        double anchorX = target.getCenterX();
        double anchorY = target.getMaxY();
        g2.translate(anchorX, anchorY);
        g2.scale(scale, scale);
        g2.translate(-anchorX, -anchorY);
        CharacterImages.draw(g2, image, target, false);
        g2.setTransform(saved);
    }

    /** Tarjeta oscura con el ganador, el marcador, las monedas y el perfil. */
    private void drawCard(Graphics2D g2, int w, int h, double t) {
        Rectangle card = fraction(w, h, CARD_LEFT, CARD_TOP, CARD_RIGHT, CARD_BOTTOM);
        int arc = scaled(Theme.RADIUS) * 2;
        g2.setColor(Theme.HUD_CARD);
        g2.fillRoundRect(card.x, card.y, card.width, card.height, arc, arc);
        g2.setColor(Theme.HUD_CARD_BORDER);
        g2.drawRoundRect(card.x, card.y, card.width, card.height, arc, arc);

        int pad = (int) Math.round(card.height * CARD_PADDING_SHARE);
        int x = card.x + 2 * pad;
        int width = card.width - 4 * pad;
        int y = card.y + pad;

        Rectangle row = new Rectangle(x, y, width, rowHeight(card, HEADLINE_SHARE));
        drawCentered(g2, headline, impact(row.height), row, Theme.POWER);
        y += row.height;

        row = new Rectangle(x, y, width, rowHeight(card, SUBLINE_SHARE));
        drawCentered(g2, subline, CharacterCard.font(Font.BOLD, fontFor(row.height)), row, Theme.TEXT_ON_DARK);
        y += row.height;

        row = new Rectangle(x, y, width, rowHeight(card, SCORE_SHARE));
        drawScore(g2, row);
        y += row.height;

        row = new Rectangle(x, y, width, rowHeight(card, DETAIL_SHARE));
        drawCentered(g2, detail, CharacterCard.font(Font.PLAIN, fontFor(row.height)), row, Theme.TEXT_MUTED);
        y += row.height;

        g2.setColor(Theme.HUD_CARD_BORDER);
        g2.drawLine(x, y + pad / 2, x + width, y + pad / 2);
        y += pad;

        row = new Rectangle(x, y, width, rowHeight(card, COINS_SHARE));
        drawCoins(g2, row, t);
        y += row.height;

        row = new Rectangle(x, y, width, rowHeight(card, STATS_SHARE));
        drawCentered(g2, statsText, CharacterCard.font(Font.BOLD, fontFor(row.height)), row, Theme.TEXT_MUTED);
    }

    /** "Ana   3 - 1   Máquina · Experta": el marcador grande al centro y cada nombre de su color. */
    private void drawScore(Graphics2D g2, Rectangle row) {
        Font scoreFont = impact((int) Math.round(row.height * 0.95));
        FontMetrics metrics = g2.getFontMetrics(scoreFont);
        int scoreW = metrics.stringWidth(scoreText);
        int gap = row.height / 3;
        int sideW = Math.max(1, (row.width - scoreW) / 2 - gap);
        drawCentered(g2, scoreText, scoreFont, new Rectangle(row.x + (row.width - scoreW) / 2, row.y, scoreW, row.height),
                Theme.TEXT_ON_DARK);
        Font nameFont = CharacterCard.font(Font.BOLD, fontFor((int) Math.round(row.height * 0.55)));
        drawCentered(g2, leftName, nameFont, new Rectangle(row.x, row.y, sideW, row.height), leftColor);
        drawCentered(g2, rightName, nameFont, new Rectangle(row.x + row.width - sideW, row.y, sideW, row.height),
                rightColor);
    }

    /** "+100 monedas para Ana" contándose desde 0, y el total del perfil contándose a la par. */
    private void drawCoins(Graphics2D g2, Rectangle row, double t) {
        if (alreadyPaid) {
            drawCentered(g2, "Este partido guardado ya se había pagado: no suma monedas otra vez.",
                    CharacterCard.font(Font.BOLD, fontFor((int) Math.round(row.height * 0.6))), row, Theme.EFFECT_ALERT);
            return;
        }
        double progress = Math.max(0, Math.min(1, (t - COUNT_START) / COUNT_DURATION));
        int shown = (int) Math.round(coinsEarned * easeOutCubic(progress));
        int total = coinsTotal - coinsEarned + shown;
        String earned = "+" + shown + " monedas para " + username;
        String totalText = "Total: " + total;
        int iconSize = (int) Math.round(row.height * 0.8);
        Font earnedFont = CharacterCard.font(Font.BOLD, fontFor((int) Math.round(row.height * 0.62)));
        Font totalFont = CharacterCard.font(Font.BOLD, fontFor((int) Math.round(row.height * 0.5)));
        int gap = iconSize / 3;
        FontMetrics earnedMetrics = fit(g2, earnedFont, earned, row.width * 2 / 3 - iconSize - gap);
        FontMetrics totalMetrics = g2.getFontMetrics(totalFont);
        int contentW = iconSize + gap + earnedMetrics.stringWidth(earned) + 2 * gap + totalMetrics.stringWidth(totalText);
        int x = row.x + Math.max(0, (row.width - contentW) / 2);
        CoinIcon.paint(g2, x, row.y + (row.height - iconSize) / 2, iconSize);
        x += iconSize + gap;
        drawText(g2, earned, earnedMetrics, x, row, Theme.POWER);
        x += earnedMetrics.stringWidth(earned) + 2 * gap;
        drawText(g2, totalText, totalMetrics, x, row, Theme.TEXT_ON_DARK);
    }

    private static int rowHeight(Rectangle card, double share) {
        return (int) Math.round(card.height * share);
    }

    /** Tamaño de fuente para una fila de {@code rowHeight} px (sin bajar del mínimo). */
    private static int fontFor(int rowHeight) {
        return Math.max(MIN_FONT_SIZE, (int) Math.round(rowHeight * 0.7));
    }

    /** Impact cursiva (la de los títulos y botones) en caché por tamaño. */
    private static Font impact(int size) {
        return IMPACT_FONTS.computeIfAbsent(Math.max(MIN_FONT_SIZE, size), s -> new Font("Impact", Font.ITALIC, s));
    }

    /** Achica la fuente hasta que el texto quepa en {@code width}. */
    private static FontMetrics fit(Graphics2D g2, Font font, String text, int width) {
        FontMetrics metrics = g2.getFontMetrics(font);
        int size = font.getSize();
        while (size > MIN_FONT_SIZE && metrics.stringWidth(text) > width) {
            size--;
            Font smaller = "Impact".equals(font.getName()) ? impact(size) : CharacterCard.font(font.getStyle(), size);
            metrics = g2.getFontMetrics(smaller);
        }
        return metrics;
    }

    /** Texto centrado en el rectángulo, con una sombra de 1 px para leerse sobre cualquier fondo. */
    private static void drawCentered(Graphics2D g2, String text, Font font, Rectangle box, Color color) {
        FontMetrics metrics = fit(g2, font, text, box.width);
        int x = box.x + (box.width - metrics.stringWidth(text)) / 2;
        drawText(g2, text, metrics, x, box, color);
    }

    private static void drawText(Graphics2D g2, String text, FontMetrics metrics, int x, Rectangle box, Color color) {
        int y = box.y + (box.height - metrics.getHeight()) / 2 + metrics.getAscent();
        g2.setFont(metrics.getFont());
        g2.setColor(Theme.TEXT_SHADOW);
        g2.drawString(text, x + 1, y + 1);
        g2.setColor(color);
        g2.drawString(text, x, y);
    }

    private static Rectangle fraction(int w, int h, double left, double top, double right, double bottom) {
        int x = (int) Math.round(w * left);
        int y = (int) Math.round(h * top);
        return new Rectangle(x, y, (int) Math.round(w * right) - x, (int) Math.round(h * bottom) - y);
    }

    private static double easeOutBack(double p) {
        double c1 = 1.70158;
        double c3 = c1 + 1;
        return 1 + c3 * Math.pow(p - 1, 3) + c1 * Math.pow(p - 1, 2);
    }

    private static double easeOutCubic(double p) {
        return 1 - Math.pow(1 - p, 3);
    }
}
