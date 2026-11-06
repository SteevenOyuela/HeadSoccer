package presentation;

import domain.HeadSoccer;
import domain.Match;
import domain.POOBSoccerException;
import domain.ScoreBoard;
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
import java.awt.Rectangle;
import java.awt.RenderingHints;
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

    private static final String CONTROLS_TEXT =
            "Jugador 1:  A / D mover  ·  W saltar          Jugador 2:  ← / → mover  ·  ↑ saltar";

    /** Filas inferiores de cada imagen que se descartan porque traen un borde claro. */
    private static final int STADIUM_BOTTOM_TRIM = 4;

    /**
     * Fondos de estadio que se alternan en cada partida nueva, en este orden.
     * {@code groundLine} es la fila de la línea del suelo como fracción del alto de la imagen,
     * medida sobre cada archivo: ahí se apoya el suelo de la cancha del dominio.
     */
    private enum StadiumBackground {
        STADIUM_1("Imagen_Capa_3(Estadio1)", 0.949),
        STADIUM_2("Imagen_Capa_3(Estadio2)", 0.949),
        STADIUM_3("Imagen_Capa_3(Estadio3)", 0.935),
        STADIUM_4("Imagen_Capa_3(Estadio4)", 0.972),
        STADIUM_5("Imagen_Capa_3(Estadio5)", 0.900),
        STADIUM_6("Imagen_Capa_3(Estadio6)", 0.949),
        STADIUM_7("Imagen_Capa_3(Estadio7)", 0.949),
        STADIUM_8("Imagen_Capa_3(Estadio8)", 0.949);

        private final String imageName;
        private final double groundLine;

        StadiumBackground(String imageName, double groundLine) {
            this.imageName = imageName;
            this.groundLine = groundLine;
        }
    }

    private static final StadiumBackground[] STADIUMS = StadiumBackground.values();

    private HeadSoccerGUI gui;
    /** Imágenes precargadas, en el mismo orden que {@link #STADIUMS}. */
    private final BufferedImage[] imgStadiums = new BufferedImage[STADIUMS.length];
    /** Arranca en el último para que la primera partida use el primer estadio. */
    private int currentStadium = STADIUMS.length - 1;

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
    /** Instante (System.nanoTime) del cuadro anterior; 0 antes del primer cuadro. */
    private long lastTickNanos;

    public MatchPanel(HeadSoccerGUI gui) {
        this.gui = gui;
        for (int i = 0; i < STADIUMS.length; i++) {
            imgStadiums[i] = ImageLoader.load(STADIUMS[i].imageName);
        }
        prepareElements();
        prepareActions();
    }

    /** Pasa al siguiente estadio de la rotación; se llama al empezar cada partida. */
    public void nextStadium() {
        currentStadium = (currentStadium + 1) % STADIUMS.length;
        repaint();
    }

    public void prepareElements() {
        setLayout(new BorderLayout());
        setFocusable(true);

        spriteP1 = new CharacterSprite(1);
        spriteP2 = new CharacterSprite(2);

        lblPlayer1Info = textLabel("Jugador 1", Theme.SECTION, Theme.PLAYER_ONE);
        lblPlayer2Info = textLabel("Jugador 2", Theme.SECTION, Theme.PLAYER_TWO);
        barEnergyP1 = new EnergyBar(Theme.PLAYER_ONE);
        barEnergyP2 = new EnergyBar(Theme.PLAYER_TWO);
        barPowerP1 = new EnergyBar(Theme.POWER);
        barPowerP2 = new EnergyBar(Theme.POWER);

        lblScoreP1 = textLabel("0", Theme.SCORE, Theme.TEXT_ON_DARK);
        lblScoreP2 = textLabel("0", Theme.SCORE, Theme.TEXT_ON_DARK);
        lblTimer = textLabel("01:00", Theme.SECTION, Theme.TEXT_ON_DARK);

        btnPause = new ArcadeButton("Pausa");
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
        pnlHud.add(playerCard(lblPlayer1Info, barEnergyP1, barPowerP1, true));
        pnlHud.add(scoreCard());
        pnlHud.add(playerCard(lblPlayer2Info, barEnergyP2, barPowerP2, false));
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
                activeKeys.add(e.getKeyCode());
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
            }
        });
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
            }
        });

        renderTimer = new Timer(FRAME_DELAY_MS, e -> gameTick());

        // Temporal hasta implementar la rendición: vuelve al menú.
        btnSurrender.addActionListener(e -> {
            int option = JOptionPane.showConfirmDialog(this, "¿Volver al menú principal?",
                    "Rendirse", JOptionPane.YES_NO_OPTION);
            if (option == JOptionPane.YES_OPTION) {
                stopMatchLoop();
                gui.showScreen(HeadSoccerGUI.MENU);
            } else {
                requestFocusInWindow();
            }
        });
    }

    /** Arranca el bucle de juego a 60 FPS y toma el foco del teclado. */
    public void startMatchLoop() {
        activeKeys.clear();
        spriteP1.resetFacing();
        spriteP2.resetFacing();
        lastTickNanos = 0;
        renderTimer.start();
        requestFocusInWindow();
    }

    public void stopMatchLoop() {
        renderTimer.stop();
        activeKeys.clear();
    }

    /** Un cuadro: entrada → física del dominio → HUD → repintado. */
    private void gameTick() {
        HeadSoccer domain = gui.getDomain();
        processSimultaneousInput(domain);
        domain.updateMatchLogic(elapsedSeconds());
        updateHUD();
        repaint();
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
     * A / D / W para el jugador 1 y ← / → / ↑ para el jugador 2.
     */
    private void processSimultaneousInput(HeadSoccer domain) {
        applyPlayerInput(domain, 1, spriteP1, KeyEvent.VK_A, KeyEvent.VK_D, KeyEvent.VK_W);
        applyPlayerInput(domain, 2, spriteP2, KeyEvent.VK_LEFT, KeyEvent.VK_RIGHT, KeyEvent.VK_UP);
    }

    private void applyPlayerInput(HeadSoccer domain, int playerId, CharacterSprite sprite,
            int leftKey, int rightKey, int jumpKey) {
        int direction = (activeKeys.contains(rightKey) ? 1 : 0) - (activeKeys.contains(leftKey) ? 1 : 0);
        try {
            if (direction != 0) {
                domain.movePlayer(playerId, direction);
                sprite.setFacingRight(direction > 0);
            }
            if (activeKeys.contains(jumpKey)) {
                domain.jumpPlayer(playerId);
            }
        } catch (POOBSoccerException e) {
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

        g2.dispose();
    }

    /** Dibuja al jugador en la caja de colisión que le asigna el dominio. */
    private static void drawPlayer(Graphics2D g2, HeadSoccer domain, int playerId, CharacterSprite sprite) {
        if (domain.getCurrentMatch() == null) {
            return;
        }
        Rectangle bounds = domain.getPlayerBounds(playerId);
        sprite.draw(g2, bounds.x, bounds.y, domain.getPlayerCountry(playerId),
                domain.getPlayerScale(playerId), domain.isPlayerStunned(playerId), false);
    }

    /**
     * Pinta el estadio actual escalado sin deformarlo, de modo que su línea del suelo caiga
     * exactamente en el suelo de la cancha ({@code groundY}). Si la imagen no llega al borde
     * inferior, estira la franja de suelo para cubrir el hueco.
     */
    private void drawStadiumImage(Graphics2D g2, int groundY) {
        BufferedImage imgStadium = imgStadiums[currentStadium];
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        int sourceWidth = imgStadium.getWidth();
        int sourceHeight = imgStadium.getHeight() - STADIUM_BOTTOM_TRIM;
        double groundRow = imgStadium.getHeight() * STADIUMS[currentStadium].groundLine;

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
        lblTimer.setText(domain.getFormattedTime());
        String modality = match != null ? match.getModality() : "PvsP";
        lblPlayer1Info.setText(modality.startsWith("M") ? "Máquina 1"
                : nameOrDefault(domain.getPlayerName(1), HeadSoccer.DEFAULT_PLAYER1_NAME));
        lblPlayer2Info.setText(modality.endsWith("M") ? "Máquina 2"
                : nameOrDefault(domain.getPlayerName(2), HeadSoccer.DEFAULT_PLAYER2_NAME));
        barEnergyP1.setValue(0);
        barEnergyP2.setValue(0);
        barPowerP1.setValue(Math.round(domain.getPlayerEnergy(1)));
        barPowerP2.setValue(Math.round(domain.getPlayerEnergy(2)));
    }

    /** Marcador central: goles a cada lado del tiempo y, debajo, los botones del partido. */
    private JPanel scoreCard() {
        JPanel pnlButtons = new JPanel(new GridLayout(1, 2, Theme.SPACE_16, 0));
        pnlButtons.setOpaque(false);
        pnlButtons.add(btnPause);
        pnlButtons.add(btnSurrender);

        RoundedPanel card = hudCard();
        card.add(lblScoreP1, cell(0, 0, 1, 0, GridBagConstraints.NONE));
        card.add(pill(lblTimer, Theme.SPACE_16), cell(1, 0, 1, 0, GridBagConstraints.NONE));
        card.add(lblScoreP2, cell(2, 0, 1, 0, GridBagConstraints.NONE));
        card.add(pnlButtons, cell(0, 1, 3, Theme.SPACE_8, GridBagConstraints.HORIZONTAL));
        return card;
    }

    /**
     * Tarjeta de jugador: nombre y, debajo, las barras de energía y de poder con su título.
     * La del jugador 2 se alinea a la derecha para que quede hacia el borde de la pantalla.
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
