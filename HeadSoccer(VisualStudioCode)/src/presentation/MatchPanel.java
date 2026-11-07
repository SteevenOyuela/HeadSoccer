package presentation;

import domain.HeadSoccer;
import domain.Match;
import domain.Profile;
import domain.DOPOSoccerException;
import domain.ScoreBoard;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.Timer;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.SwingConstants;

/**
 * Pantalla de partido: HUD superior con tarjetas translúcidas y lienzo 2D de la cancha.
 */
public class MatchPanel extends JPanel {

    private static final int HUD_BUTTON_HEIGHT = 40;

    /** 16 ms por cuadro ≈ 60 FPS. */
    private static final int FRAME_DELAY_MS = 16;
    /** Paso nominal (0.016 s) y tope del paso real, para que un cuadro tardío no teletransporte. */
    private static final float FRAME_DT = FRAME_DELAY_MS / 1000f;
    private static final float MAX_FRAME_DT = 1f / 30f;

    /** Controles en el orden de la pantalla: el jugador 2 a la izquierda y el 1 a la derecha. */
    private static final String CONTROLS_TEXT =
            "Jugador 2:  A / D mover  ·  W saltar  ·  S patear          "
            + "Jugador 1:  ← / → mover  ·  ↑ saltar  ·  ↓ patear";
    private static final String CONTROLS_TEXT_VS_MACHINE =
            "Máquina:  sin teclado          Jugador 1:  ← / → mover  ·  ↑ saltar  ·  ↓ patear";

    /** Teclas de patada: ↓ para el jugador 1 y S para el jugador 2. */
    private static final int KICK_KEY_P1 = KeyEvent.VK_DOWN;
    private static final int KICK_KEY_P2 = KeyEvent.VK_S;

    /** Destello de la explosión de la bomba (colores de la escena de juego). */
    private static final Color EXPLOSION_OUTER = new Color(249, 115, 22);
    private static final Color EXPLOSION_INNER = new Color(253, 224, 71);
    /** Teclas que pausan o reanudan el partido, además del botón. */
    private static final int PAUSE_KEY = KeyEvent.VK_P;
    private static final int PAUSE_KEY_ALT = KeyEvent.VK_ESCAPE;
    private static final String PAUSE_TEXT = "Pausa";
    private static final String RESUME_TEXT = "Reanudar";
    /** Tarjeta central del velo de pausa. */
    private static final int PAUSE_CARD_WIDTH = 360;
    private static final int PAUSE_CARD_HEIGHT = 112;

    /** Imagen "¡GOL!" (PNG transparente) que aparece en el centro de la cancha tras cada gol. */
    private static final String GOAL_IMAGE = "Imagen_Capa_5_Gol";
    /** Ancho final de la imagen de gol: algo menos de la mitad de la cancha; el alto es proporcional. */
    private static final int GOAL_IMAGE_WIDTH = 448;
    /** La imagen entra con un rebote hasta el 25 % de la celebración y se desvanece desde el 75 %. */
    private static final float GOAL_POP_END = 0.25f;
    private static final float GOAL_FADE_START = 0.75f;

    /** Filas inferiores de cada imagen que se descartan porque traen un borde claro. */
    private static final int STADIUM_BOTTOM_TRIM = 4;

    private HeadSoccerGUI gui;

    private JLabel lblScoreP1;
    private JLabel lblScoreP2;
    private JLabel lblTimer;
    private JLabel lblPlayer1Info;
    private JLabel lblPlayer2Info;
    private JProgressBar barEnergyP1;
    private JProgressBar barEnergyP2;
    private JProgressBar barPowerP1;
    private JProgressBar barPowerP2;
    private JButton btnPause;
    private JButton btnSurrender;
    private JLabel lblControlsFooter;

    private Timer renderTimer;
    /** Teclas presionadas en este momento; permite que ambos jugadores actúen a la vez. */
    private final Set<Integer> activeKeys = Collections.synchronizedSet(new HashSet<>());
    private CharacterSprite spriteP1;
    private CharacterSprite spriteP2;
    private BallSprite ballSprite;
    private BufferedImage imgGoal;
    /**
     * Patadas pedidas desde el último cuadro. Patear se dispara al presionar la tecla (no al
     * mantenerla), así una tecla sostenida no patea en cada cuadro.
     */
    private final Set<Integer> pendingKicks = Collections.synchronizedSet(new HashSet<>());
    /** Instante (System.nanoTime) del cuadro anterior; 0 antes del primer cuadro. */
    private long lastTickNanos;
    /** Evita mostrar dos veces el resultado de un mismo partido. */
    private boolean resultShown;

    public MatchPanel(HeadSoccerGUI gui) {
        this.gui = gui;
        prepareElements();
        prepareActions();
    }

    public void prepareElements() {
        setLayout(new BorderLayout());
        setFocusable(true);

        spriteP1 = new CharacterSprite(1);
        spriteP2 = new CharacterSprite(2);
        ballSprite = new BallSprite(HeadSoccer.PLAYER_BASE_WIDTH / 2);
        imgGoal = ImageLoader.load(GOAL_IMAGE);

        lblPlayer1Info = textLabel("Jugador 1", Theme.SECTION, Theme.PLAYER_ONE);
        lblPlayer2Info = textLabel("Jugador 2", Theme.SECTION, Theme.PLAYER_TWO);
        barEnergyP1 = new EnergyBar(Theme.PLAYER_ONE);
        barEnergyP2 = new EnergyBar(Theme.PLAYER_TWO);
        barPowerP1 = new EnergyBar(Theme.POWER);
        barPowerP2 = new EnergyBar(Theme.POWER);

        lblScoreP1 = textLabel("0", Theme.SCORE, Theme.TEXT_ON_DARK);
        lblScoreP2 = textLabel("0", Theme.SCORE, Theme.TEXT_ON_DARK);
        lblTimer = textLabel("01:00", Theme.SECTION, Theme.TEXT_ON_DARK);

        btnPause = new ArcadeButton(PAUSE_TEXT);
        btnSurrender = new ArcadeButton("Rendirse");
        for (JButton button : new JButton[] { btnPause, btnSurrender }) {
            button.setFont(Theme.HUD_BUTTON);
            button.setPreferredSize(new Dimension(0, HUD_BUTTON_HEIGHT));
            // Sin foco propio: así el teclado sigue llegando al panel después de un clic.
            button.setFocusable(false);
        }

        JPanel pnlHud = new JPanel(new GridLayout(1, 3, Theme.SPACE_16, 0));
        pnlHud.setOpaque(false);
        pnlHud.setBorder(BorderFactory.createEmptyBorder(Theme.SPACE_8, Theme.SPACE_16, 0, Theme.SPACE_16));
        // El jugador 2 juega a la izquierda y el 1 (usuario registrado) a la derecha.
        pnlHud.add(playerCard(lblPlayer2Info, barEnergyP2, barPowerP2, true));
        pnlHud.add(scoreCard());
        pnlHud.add(playerCard(lblPlayer1Info, barEnergyP1, barPowerP1, false));
        add(pnlHud, BorderLayout.NORTH);

        JPanel pnlCanvas = new JPanel();
        pnlCanvas.setOpaque(false);
        add(pnlCanvas, BorderLayout.CENTER);

        lblControlsFooter = textLabel(CONTROLS_TEXT, Theme.LABEL, Theme.TEXT_ON_DARK);
        RoundedPanel pnlControls = new RoundedPanel(new FlowLayout(FlowLayout.CENTER, 0, 0),
                Theme.HUD_CARD, Theme.HUD_CARD_BORDER, Theme.RADIUS);
        pnlControls.setBorder(BorderFactory.createEmptyBorder(4, Theme.SPACE_16, 4, Theme.SPACE_16));
        pnlControls.add(lblControlsFooter);
        JPanel pnlFooter = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        pnlFooter.setOpaque(false);
        pnlFooter.setBorder(BorderFactory.createEmptyBorder(0, 0, Theme.SPACE_8, 0));
        pnlFooter.add(pnlControls);
        add(pnlFooter, BorderLayout.SOUTH);
    }

    private void prepareActions() {
        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                int key = e.getKeyCode();
                if (key == PAUSE_KEY || key == PAUSE_KEY_ALT) {
                    if (!activeKeys.contains(key)) {
                        togglePause();
                    }
                    activeKeys.add(key);
                    return;
                }
                boolean firstPress = activeKeys.add(key);
                if (firstPress && (key == KICK_KEY_P1 || key == KICK_KEY_P2)) {
                    pendingKicks.add(key);
                }
            }

            @Override
            public void keyReleased(KeyEvent e) {
                activeKeys.remove(e.getKeyCode());
            }
        });
        // Si se pierde el foco (un diálogo, otra ventana) no se reciben los keyReleased:
        // se vacía el conjunto para que ningún jugador quede "pegado" moviéndose.
        addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                activeKeys.clear();
                pendingKicks.clear();
            }
        });
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
            }
        });

        renderTimer = new Timer(FRAME_DELAY_MS, e -> gameTick());

        btnSurrender.addActionListener(e -> askSurrender());
        btnPause.addActionListener(e -> togglePause());
    }

    /** Pausa o reanuda el partido; al reanudar, descarta las patadas pedidas durante la pausa. */
    private void togglePause() {
        HeadSoccer domain = gui.getDomain();
        if (domain.getCurrentMatch() == null || domain.isMatchOver()) {
            return;
        }
        domain.togglePause();
        pendingKicks.clear();
        updatePauseButton();
        repaint();
        requestFocusInWindow();
    }

    /** El botón dice "Reanudar" mientras el partido está en pausa y "Pausa" mientras se juega. */
    private void updatePauseButton() {
        String text = gui.getDomain().isMatchPaused() ? RESUME_TEXT : PAUSE_TEXT;
        if (!text.equalsIgnoreCase(btnPause.getText())) {
            btnPause.setText(text);
        }
    }

    /**
     * Pregunta quién se rinde: contra la máquina solo puede hacerlo el jugador 1; entre dos
     * jugadores se elige cuál. La rendición termina el partido y gana el rival.
     */
    private void askSurrender() {
        HeadSoccer domain = gui.getDomain();
        if (domain.getCurrentMatch() == null || domain.isMatchOver()) {
            return;
        }
        // El partido se congela mientras se decide; si se cancela, sigue como estaba.
        boolean wasPaused = domain.isMatchPaused();
        domain.pauseMatch();
        int surrenderingPlayer = 0;
        if (domain.isMachineControlled(2)) {
            int option = JOptionPane.showConfirmDialog(this,
                    "¿Te rindes? El partido contará como derrota.", "Rendirse", JOptionPane.YES_NO_OPTION);
            surrenderingPlayer = option == JOptionPane.YES_OPTION ? 1 : 0;
        } else {
            String[] options = { domain.getPlayerName(2), domain.getPlayerName(1), "Cancelar" };
            int option = JOptionPane.showOptionDialog(this, "¿Quién se rinde? Su rival gana el partido.",
                    "Rendirse", JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, options, options[2]);
            surrenderingPlayer = option == 0 ? 2 : option == 1 ? 1 : 0;
        }
        if (surrenderingPlayer == 0) {
            if (!wasPaused) {
                domain.resumeMatch();
            }
            requestFocusInWindow();
            return;
        }
        try {
            domain.surrender(surrenderingPlayer);
            finishMatch();
        } catch (DOPOSoccerException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Rendirse", JOptionPane.WARNING_MESSAGE);
            requestFocusInWindow();
        }
    }

    /** Detiene el partido terminado, muestra el resultado y vuelve al menú con el perfil al día. */
    private void finishMatch() {
        if (resultShown) {
            return;
        }
        resultShown = true;
        stopMatchLoop();
        updateHUD();
        repaint();
        JOptionPane.showMessageDialog(this, resultMessage(gui.getDomain()), "Fin del partido",
                JOptionPane.INFORMATION_MESSAGE);
        gui.returnToMenuAfterMatch();
    }

    /** Ganador, marcador (en el orden de la pantalla), monedas ganadas y el perfil actualizado. */
    private String resultMessage(HeadSoccer domain) {
        String player1 = domain.getPlayerName(1);
        String player2 = opponentName(domain);
        int winner = domain.getWinnerId();
        String headline = winner == 1 ? "¡Victoria de " + player1 + "!"
                : winner == 2 ? "Ganó " + player2 + "." : "¡Empate!";
        ScoreBoard score = domain.getCurrentMatch().getScoreBoard();
        Profile profile = domain.getActiveProfile();
        return headline
                + "\nMarcador final: " + player2 + " " + score.getScorePlayer2() + " - "
                + score.getScorePlayer1() + " " + player1
                + "\n\n" + profile.getUsername() + " recibe +" + domain.getLastCoinsEarned() + " monedas."
                + "\nMonedas: " + profile.getCoins() + "   ·   Victorias: " + profile.getWins()
                + "   ·   Racha: " + profile.getWinStreak();
    }

    /** Arranca el bucle de juego a 60 FPS y toma el foco del teclado. */
    public void startMatchLoop() {
        activeKeys.clear();
        pendingKicks.clear();
        ballSprite.resetRotation();
        resultShown = false;
        updatePauseButton();
        lblControlsFooter.setText(gui.getDomain().isMachineControlled(2) ? CONTROLS_TEXT_VS_MACHINE : CONTROLS_TEXT);
        spriteP1.resetFacing();
        spriteP2.resetFacing();
        lastTickNanos = 0;
        renderTimer.start();
        requestFocusInWindow();
    }

    public void stopMatchLoop() {
        renderTimer.stop();
        activeKeys.clear();
        pendingKicks.clear();
    }

    /** Un cuadro: entrada → física del dominio → HUD → repintado; al terminar, el resultado. */
    private void gameTick() {
        HeadSoccer domain = gui.getDomain();
        processSimultaneousInput(domain);
        domain.updateMatchLogic(elapsedSeconds());
        updateHUD();
        repaint();
        if (domain.isMatchOver()) {
            finishMatch();
        }
    }

    /**
     * Segundos reales desde el cuadro anterior. El Timer de Swing no garantiza 16 ms exactos
     * (en Windows suele dispararse cada 16–31 ms); usar el tiempo real mantiene la velocidad del
     * juego constante. El primer cuadro usa el paso nominal.
     */
    private float elapsedSeconds() {
        long now = System.nanoTime();
        float dt = lastTickNanos == 0 ? FRAME_DT : (now - lastTickNanos) / 1_000_000_000f;
        lastTickNanos = now;
        return Math.min(dt, MAX_FRAME_DT);
    }

    /**
     * Lee las teclas presionadas de los dos jugadores en el mismo cuadro:
     * ← / → / ↑ / ↓ para el jugador 1 (derecha) y A / D / W / S para el jugador 2 (izquierda).
     * Contra la máquina, el jugador 2 no responde al teclado.
     */
    private void processSimultaneousInput(HeadSoccer domain) {
        boolean kickP1 = pendingKicks.remove(KICK_KEY_P1);
        boolean kickP2 = pendingKicks.remove(KICK_KEY_P2);
        applyPlayerInput(domain, 1, KeyEvent.VK_LEFT, KeyEvent.VK_RIGHT, KeyEvent.VK_UP, kickP1);
        if (!domain.isMachineControlled(2)) {
            applyPlayerInput(domain, 2, KeyEvent.VK_A, KeyEvent.VK_D, KeyEvent.VK_W, kickP2);
        }
    }

    /**
     * Mueve, hace saltar y patear a un jugador. Si está aturdido (o el partido en pausa) el dominio
     * lanza la excepción y la acción se ignora: las estrellas sobre la cabeza ya lo indican, sin
     * diálogos que detengan el bucle.
     */
    private void applyPlayerInput(HeadSoccer domain, int playerId, int leftKey, int rightKey, int jumpKey,
            boolean kick) {
        int direction = (activeKeys.contains(rightKey) ? 1 : 0) - (activeKeys.contains(leftKey) ? 1 : 0);
        try {
            if (direction != 0) {
                domain.movePlayer(playerId, direction);
            }
            if (activeKeys.contains(jumpKey)) {
                domain.jumpPlayer(playerId);
            }
            if (kick) {
                domain.playerKick(playerId);
            }
        } catch (DOPOSoccerException e) {
            // Aturdido o partido en pausa: el dominio rechaza la acción y el jugador no se mueve.
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        HeadSoccer domain = gui.getDomain();
        Rectangle field = domain.getStadiumBounds();
        int groundY = field.y + field.height;

        drawStadiumImage(g2, groundY);

        // Porterías: siempre desde los límites del dominio, que son los que evalúan el gol.
        drawGoal(g2, domain.getLeftGoalBounds(), true);
        drawGoal(g2, domain.getRightGoalBounds(), false);

        drawPlayer(g2, domain, 1, spriteP1);
        drawPlayer(g2, domain, 2, spriteP2);
        drawBall(g2, domain);
        drawExplosion(g2, domain);
        drawGoalImage(g2, domain);
        drawPauseOverlay(g2, domain);

        g2.dispose();
    }

    /** Dibuja el balón en la caja que le asigna el dominio. */
    private void drawBall(Graphics2D g2, HeadSoccer domain) {
        if (domain.getCurrentMatch() == null) {
            return;
        }
        Rectangle bounds = domain.getBallBounds();
        ballSprite.setDiameter(bounds.width);
        ballSprite.draw(g2, bounds.x, bounds.y, domain.getBallType(), false, domain.getBallFuseTime());
    }

    /** Onda de la explosión de la bomba: crece hasta el radio de impacto mientras se desvanece. */
    private static void drawExplosion(Graphics2D g2, HeadSoccer domain) {
        float flash = domain.getExplosionFlash();
        if (flash <= 0) {
            return;
        }
        Point center = domain.getExplosionCenter();
        float radius = domain.getBombImpactRadius() * (1 - flash * 0.6f);
        int alpha = Math.round(200 * flash);
        g2.setColor(new Color(EXPLOSION_OUTER.getRed(), EXPLOSION_OUTER.getGreen(), EXPLOSION_OUTER.getBlue(), alpha));
        g2.fill(new Ellipse2D.Float(center.x - radius, center.y - radius, radius * 2, radius * 2));
        float inner = radius * 0.55f;
        g2.setColor(new Color(EXPLOSION_INNER.getRed(), EXPLOSION_INNER.getGreen(), EXPLOSION_INNER.getBlue(), alpha));
        g2.fill(new Ellipse2D.Float(center.x - inner, center.y - inner, inner * 2, inner * 2));
    }

    /**
     * Imagen "¡GOL!" en el centro de la cancha mientras dura la celebración: entra con un rebote
     * (crece un poco más de su tamaño y se asienta) y se desvanece al final. Conserva la
     * proporción del archivo.
     */
    private void drawGoalImage(Graphics2D g2, HeadSoccer domain) {
        float progress = domain.getGoalCelebrationProgress();
        if (progress <= 0 || imgGoal == null) {
            return;
        }
        float scale = progress < GOAL_POP_END ? easeOutBack(progress / GOAL_POP_END) : 1f;
        float alpha = progress > GOAL_FADE_START ? (1 - progress) / (1 - GOAL_FADE_START) : 1f;
        int width = Math.round(GOAL_IMAGE_WIDTH * scale);
        int height = Math.round(width * imgGoal.getHeight() / (float) imgGoal.getWidth());
        if (width <= 0 || height <= 0) {
            return;
        }
        Rectangle field = domain.getStadiumBounds();
        int x = (getWidth() - width) / 2;
        int y = (int) Math.round(field.getCenterY()) - height / 2;

        Graphics2D g = (Graphics2D) g2.create();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0f, Math.min(1f, alpha))));
        g.drawImage(imgGoal, x, y, width, height, null);
        g.dispose();
    }

    /** Curva con rebote: pasa un poco de 1 y vuelve (t de 0 a 1). */
    private static float easeOutBack(float t) {
        float overshoot = 1.70158f;
        float shifted = t - 1;
        return 1 + (overshoot + 1) * shifted * shifted * shifted + overshoot * shifted * shifted;
    }

    /**
     * Velo oscuro sobre la cancha y una tarjeta central con "PAUSA" mientras el partido está en
     * pausa. El HUD queda por encima del velo, así el botón Reanudar se sigue viendo.
     */
    private void drawPauseOverlay(Graphics2D g2, HeadSoccer domain) {
        if (!domain.isMatchPaused()) {
            return;
        }
        g2.setColor(Theme.PAUSE_VEIL);
        g2.fillRect(0, 0, getWidth(), getHeight());

        Rectangle field = domain.getStadiumBounds();
        int cardX = (getWidth() - PAUSE_CARD_WIDTH) / 2;
        int cardY = (int) Math.round(field.getCenterY()) - PAUSE_CARD_HEIGHT / 2;
        RoundRectangle2D card = new RoundRectangle2D.Float(cardX, cardY, PAUSE_CARD_WIDTH, PAUSE_CARD_HEIGHT,
                Theme.RADIUS * 2, Theme.RADIUS * 2);
        g2.setColor(Theme.HUD_CARD);
        g2.fill(card);
        g2.setColor(Theme.HUD_CARD_BORDER);
        g2.draw(card);

        drawCentered(g2, "PAUSA", Theme.TITLE, Theme.TEXT_ON_DARK, cardY + Theme.SPACE_48);
        drawCentered(g2, "Pulsa Reanudar, P o Esc para seguir jugando", Theme.BODY, Theme.TEXT_MUTED,
                cardY + Theme.SPACE_48 + Theme.SPACE_32);
    }

    private void drawCentered(Graphics2D g2, String text, Font font, Color color, int baseline) {
        g2.setFont(font);
        g2.setColor(color);
        g2.drawString(text, (getWidth() - g2.getFontMetrics().stringWidth(text)) / 2, baseline);
    }

    /**
     * Dibuja al jugador en la caja de colisión que le asigna el dominio, mirando hacia donde mira
     * en el dominio (que es hacia donde patea), con las estrellas si está aturdido y el guayo
     * levantado si acaba de patear.
     */
    private static void drawPlayer(Graphics2D g2, HeadSoccer domain, int playerId, CharacterSprite sprite) {
        if (domain.getCurrentMatch() == null) {
            return;
        }
        Rectangle bounds = domain.getPlayerBounds(playerId);
        sprite.setFacingRight(domain.isPlayerFacingRight(playerId));
        sprite.draw(g2, bounds.x, bounds.y, domain.getPlayerCountry(playerId),
                domain.getPlayerScale(playerId), domain.isPlayerStunned(playerId), false,
                domain.isPlayerKicking(playerId));
    }

    /**
     * Pinta el estadio elegido para el partido en curso, escalado sin deformarlo, de modo que su
     * línea del suelo caiga exactamente en el suelo de la cancha ({@code groundY}). Si la imagen
     * no llega al borde inferior, estira la franja de suelo para cubrir el hueco.
     */
    private void drawStadiumImage(Graphics2D g2, int groundY) {
        StadiumBackground stadium = StadiumBackground.byStadiumName(gui.getDomain().getCurrentStadiumName());
        BufferedImage imgStadium = stadium.getImage();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        int sourceWidth = imgStadium.getWidth();
        int sourceHeight = imgStadium.getHeight() - STADIUM_BOTTOM_TRIM;
        double groundRow = imgStadium.getHeight() * stadium.getGroundLine();

        double scale = Math.max(groundY / groundRow, getWidth() / (double) sourceWidth);
        int width = (int) Math.round(sourceWidth * scale);
        int height = (int) Math.round(sourceHeight * scale);
        int x = (getWidth() - width) / 2;
        int y = groundY - (int) Math.round(groundRow * scale);
        g2.drawImage(imgStadium, x, y, x + width, y + height, 0, 0, sourceWidth, sourceHeight, null);

        int imageBottom = y + height;
        if (imageBottom < getHeight()) {
            int grassTop = (int) Math.round(groundRow) + STADIUM_BOTTOM_TRIM;
            g2.drawImage(imgStadium, x, imageBottom, x + width, getHeight(),
                    0, grassTop, sourceWidth, sourceHeight, null);
        }
    }

    private void drawGoal(Graphics2D g2, Rectangle goal, boolean left) {
        // Red
        g2.setColor(new Color(255, 255, 255, 120));
        g2.setStroke(new BasicStroke(1));
        for (int x = goal.x; x <= goal.x + goal.width; x += 10) {
            g2.drawLine(x, goal.y, x, goal.y + goal.height);
        }
        for (int y = goal.y; y <= goal.y + goal.height; y += 10) {
            g2.drawLine(goal.x, y, goal.x + goal.width, y);
        }
        // Estructura: travesaño y poste frontal (hacia el centro de la cancha)
        g2.setColor(Color.WHITE);
        g2.setStroke(new BasicStroke(6));
        int postX = left ? goal.x + goal.width : goal.x;
        g2.drawLine(goal.x, goal.y, goal.x + goal.width, goal.y);
        g2.drawLine(postX, goal.y, postX, goal.y + goal.height);
    }

    /** Sincroniza los textos y barras del HUD con el estado del dominio. */
    public void updateHUD() {
        HeadSoccer domain = gui.getDomain();
        Match match = domain.getCurrentMatch();
        ScoreBoard scoreBoard = match != null ? match.getScoreBoard() : null;
        lblScoreP1.setText(String.valueOf(scoreBoard != null ? scoreBoard.getScorePlayer1() : 0));
        lblScoreP2.setText(String.valueOf(scoreBoard != null ? scoreBoard.getScorePlayer2() : 0));
        // Por tiempo: cuenta del reloj. Por goles: la meta para ganar.
        lblTimer.setText(HeadSoccer.MATCH_BY_GOALS.equals(domain.getMatchType())
                ? "Meta: " + domain.getTargetGoals() + " goles"
                : domain.getFormattedTime());
        lblPlayer1Info.setText(nameOrDefault(domain.getPlayerName(1), HeadSoccer.DEFAULT_PLAYER1_NAME));
        lblPlayer2Info.setText(opponentName(domain));
        barEnergyP1.setValue(0);
        barEnergyP2.setValue(0);
        barPowerP1.setValue(Math.round(domain.getPlayerEnergy(1)));
        barPowerP2.setValue(Math.round(domain.getPlayerEnergy(2)));
        updatePauseButton();
    }

    /**
     * Marcador central: goles a cada lado del tiempo (los del jugador 2 a la izquierda y los del
     * jugador 1 a la derecha, como en la cancha) y, debajo, los botones del partido.
     */
    private JPanel scoreCard() {
        JPanel pnlButtons = new JPanel(new GridLayout(1, 2, Theme.SPACE_16, 0));
        pnlButtons.setOpaque(false);
        pnlButtons.add(btnPause);
        pnlButtons.add(btnSurrender);

        RoundedPanel card = hudCard();
        card.add(lblScoreP2, cell(0, 0, 1, 0, GridBagConstraints.NONE));
        card.add(pill(lblTimer, Theme.SPACE_16), cell(1, 0, 1, 0, GridBagConstraints.NONE));
        card.add(lblScoreP1, cell(2, 0, 1, 0, GridBagConstraints.NONE));
        card.add(pnlButtons, cell(0, 1, 3, Theme.SPACE_8, GridBagConstraints.HORIZONTAL));
        return card;
    }

    /**
     * Tarjeta de jugador: nombre y, debajo, las barras de energía y de poder con su título.
     * La tarjeta de la derecha (jugador 1) se alinea a la derecha, hacia el borde de la pantalla.
     */
    private static JPanel playerCard(JLabel name, JProgressBar energy, JProgressBar power, boolean leftSide) {
        int alignment = leftSide ? SwingConstants.LEFT : SwingConstants.RIGHT;
        name.setHorizontalAlignment(alignment);
        JLabel lblEnergy = textLabel("Vida", Theme.LABEL, Theme.TEXT_MUTED);
        lblEnergy.setHorizontalAlignment(alignment);
        JLabel lblPower = textLabel("Poder", Theme.LABEL, Theme.TEXT_MUTED);
        lblPower.setHorizontalAlignment(alignment);

        RoundedPanel card = hudCard();
        card.add(name, row(0, 0));
        card.add(lblEnergy, row(1, Theme.SPACE_8));
        card.add(energy, row(2, 4));
        card.add(lblPower, row(3, Theme.SPACE_8));
        card.add(power, row(4, 4));
        return card;
    }

    private static RoundedPanel hudCard() {
        RoundedPanel card = new RoundedPanel(new GridBagLayout(), Theme.HUD_CARD, Theme.HUD_CARD_BORDER, Theme.RADIUS);
        card.setBorder(BorderFactory.createEmptyBorder(Theme.SPACE_8, Theme.SPACE_16, Theme.SPACE_8, Theme.SPACE_16));
        return card;
    }

    /** Envuelve una etiqueta en una píldora translúcida con el acento del tema. */
    private static RoundedPanel pill(JLabel label, int horizontalPadding) {
        RoundedPanel pill = new RoundedPanel(new FlowLayout(FlowLayout.CENTER, 0, 0), Theme.HUD_PILL, null, Theme.RADIUS);
        pill.setBorder(BorderFactory.createEmptyBorder(2, horizontalPadding, 2, horizontalPadding));
        pill.add(label);
        return pill;
    }

    /** Fila de una sola columna que ocupa todo el ancho de la tarjeta. */
    private static GridBagConstraints row(int index, int topGap) {
        return cell(0, index, 1, topGap, GridBagConstraints.HORIZONTAL);
    }

    /** Celda de la rejilla de una tarjeta; el contenido queda centrado verticalmente. */
    private static GridBagConstraints cell(int column, int rowIndex, int columnSpan, int topGap, int fill) {
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = column;
        constraints.gridy = rowIndex;
        constraints.gridwidth = columnSpan;
        constraints.weightx = 1;
        constraints.fill = fill;
        constraints.insets = new Insets(topGap, 0, 0, 0);
        return constraints;
    }

    /** Nombre del jugador 2, o "Máquina (perfil)" en Jugador vs Máquina. */
    private static String opponentName(HeadSoccer domain) {
        String aiProfile = domain.getAIProfile();
        return aiProfile != null
                ? HeadSoccer.MACHINE_NAME + " (" + aiProfile + ")"
                : nameOrDefault(domain.getPlayerName(2), HeadSoccer.DEFAULT_PLAYER2_NAME);
    }

    private static String nameOrDefault(String name, String defaultName) {
        return name == null || name.isEmpty() ? defaultName : name;
    }

    private static JLabel textLabel(String text, Font font, Color color) {
        JLabel label = new JLabel(text, SwingConstants.CENTER);
        label.setFont(font);
        label.setForeground(color);
        return label;
    }
}
