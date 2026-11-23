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
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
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
 * <p>La cancha, los jugadores, el balón y las porterías se dibujan con las coordenadas fijas del
 * dominio, pensadas para el tamaño base de la ventana. Si la ventana crece (por ejemplo, al
 * maximizar), ese lienzo lógico se escala de forma uniforme y se centra, sin deformarse; el fondo
 * del estadio, el velo de pausa y la imagen de gol se dibujan sobre el panel real.
 */
public class MatchPanel extends JPanel {

    private static final int HUD_BUTTON_HEIGHT = 40;

    /** 16 ms por cuadro ≈ 60 FPS. */
    private static final int FRAME_DELAY_MS = 16;
    /** Paso nominal (0.016 s) y tope del paso real, para que un cuadro tardío no teletransporte. */
    private static final float FRAME_DT = FRAME_DELAY_MS / 1000f;
    private static final float MAX_FRAME_DT = 1f / 30f;

    /**
     * Controles en el orden de la pantalla: el jugador 1 a la izquierda (parte izquierda del
     * teclado) y el 2 a la derecha (flechas). Contra la máquina, el J1 acepta los dos juegos.
     */
    private static final String CONTROLS_TEXT =
            "Jugador 1:  A / D mover  ·  W saltar  ·  S patear  ·  Q poder        "
            + "Jugador 2:  ← / → mover  ·  ↑ saltar  ·  ↓ patear  ·  Espacio poder";
    private static final String CONTROLS_TEXT_VS_MACHINE =
            "Jugador 1:  A / D o ← / → mover  ·  W o ↑ saltar  ·  S o ↓ patear  ·  Q o Espacio poder"
            + "        Máquina:  sin teclado";

    /** Movimiento y salto: A / D / W para el jugador 1 (izquierda) y ← / → / ↑ para el 2 (derecha). */
    private static final int LEFT_KEY_P1 = KeyEvent.VK_A;
    private static final int RIGHT_KEY_P1 = KeyEvent.VK_D;
    private static final int JUMP_KEY_P1 = KeyEvent.VK_W;
    private static final int LEFT_KEY_P2 = KeyEvent.VK_LEFT;
    private static final int RIGHT_KEY_P2 = KeyEvent.VK_RIGHT;
    private static final int JUMP_KEY_P2 = KeyEvent.VK_UP;
    /** Teclas de patada: S para el jugador 1 y ↓ para el jugador 2. */
    private static final int KICK_KEY_P1 = KeyEvent.VK_S;
    private static final int KICK_KEY_P2 = KeyEvent.VK_DOWN;
    /**
     * Teclas de poder: Q para el jugador 1 y Espacio para el jugador 2. Los botones del partido no
     * toman el foco (ver {@link #prepareElements}), así que Espacio nunca "presiona" un botón.
     */
    private static final int POWER_KEY_P1 = KeyEvent.VK_Q;
    private static final int POWER_KEY_P2 = KeyEvent.VK_SPACE;
    /** Textos de la barra de poder llena (sin aura) y con el poder activado. */
    private static final String POWER_READY_P1 = "¡LISTO! Q";
    private static final String POWER_READY_P1_VS_MACHINE = "¡LISTO! Q / Espacio";
    private static final String POWER_READY_P2 = "¡LISTO! Espacio";
    private static final String POWER_READY_MACHINE = "¡LISTO!";
    private static final String POWER_ACTIVE = "PODER ACTIVO";
    /** Íconos del HUD: el del tiro junto a "Tiro: <nombre>" y uno más pequeño en la línea del efecto. */
    private static final int SKILL_ICON_SIZE = 22;
    private static final int EFFECT_ICON_SIZE = 16;

    /** Destello de la explosión de la bomba (colores de la escena de juego). */
    private static final Color EXPLOSION_OUTER = new Color(249, 115, 22);
    private static final Color EXPLOSION_INNER = new Color(253, 224, 71);
    /** Teclas que pausan o reanudan el partido, además del botón. */
    private static final int PAUSE_KEY = KeyEvent.VK_P;
    private static final int PAUSE_KEY_ALT = KeyEvent.VK_ESCAPE;
    private static final String PAUSE_TEXT = "Pausa";
    private static final String RESUME_TEXT = "Reanudar";
    /**
     * Tarjeta central del velo de pausa: debajo del texto, Guardar y Abrir en una fila y, en la
     * fila de abajo, Salir centrado entre los dos.
     */
    private static final int PAUSE_CARD_WIDTH = 360;
    private static final int PAUSE_CARD_HEIGHT = 212;
    /** Primera fila de botones de la pausa: distancia desde el borde superior de la tarjeta. */
    private static final int PAUSE_BUTTONS_TOP = 100;
    /** Espacio vertical entre las dos filas de botones de la pausa. */
    private static final int PAUSE_BUTTON_ROW_GAP = 12;
    /** Aviso al salir sin terminar: el partido se descarta sin pago. */
    private static final String LEAVE_MESSAGE =
            "Este partido no tiene bonificación: si sales ahora no suma monedas, victorias ni racha.\n"
            + "Lo que no hayas guardado se perderá.\n\n¿Salir al menú?";

    /** Imagen "¡GOL!" (PNG transparente) que aparece en el centro de la cancha tras cada gol. */
    private static final String GOAL_IMAGE = "Imagen_Capa_5_Gol";
    /** Imagen "MUERTE SÚBITA" (PNG transparente, del mismo tamaño que la de gol). */
    private static final String SUDDEN_DEATH_IMAGE = "Imagen_Capa_5_MuerteSubita";
    /** Texto del HUD en lugar del reloj durante la muerte súbita. */
    private static final String SUDDEN_DEATH_TEXT = "MUERTE SÚBITA";
    /** Fuentes (ya creadas en Theme) para el texto del reloj, de mayor a menor. */
    private static final Font[] TIMER_FONTS = { Theme.SECTION, Theme.BODY_BOLD, Theme.LABEL };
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
    private CountryFlag flagP1;
    private CountryFlag flagP2;
    private EnergyBar barHealthP1;
    private EnergyBar barHealthP2;
    private EnergyBar barPowerP1;
    private EnergyBar barPowerP2;
    /** Nombre del tiro de poder de cada jugador (el de su país), debajo de su barra de poder. */
    private JLabel lblSkillP1;
    private JLabel lblSkillP2;
    /** Efecto que sufre cada jugador con su cuenta regresiva ("Electrocutado 2.1 s"). */
    private JLabel lblEffectP1;
    private JLabel lblEffectP2;
    private JButton btnPause;
    private JButton btnSurrender;
    /** Guardar y abrir partido: solo se ven en la pausa, dentro de su tarjeta. */
    private JButton btnSaveMatch;
    private JButton btnOpenMatch;
    /** Salir al menú sin terminar el partido (sin pago); también solo en la pausa. */
    private JButton btnLeaveMatch;
    /** Zona de la cancha (centro del BorderLayout); ahí van los botones de la pausa. */
    private JPanel pnlCanvas;
    private JLabel lblControlsFooter;

    private Timer renderTimer;
    /** Si en el cuadro anterior había una celebración de gol; el sonido suena al empezar una nueva. */
    private boolean goalCelebrating;
    /** Teclas presionadas en este momento; permite que ambos jugadores actúen a la vez. */
    private final Set<Integer> activeKeys = Collections.synchronizedSet(new HashSet<>());
    private CharacterSprite spriteP1;
    private CharacterSprite spriteP2;
    private BallSprite ballSprite;
    /** Auras al activar, estela del balón, partículas, golpes y sacudida (en coordenadas del dominio). */
    private final MatchVisuals visuals = new MatchVisuals();
    /** Íconos del HUD ya escalados (uno por país y tamaño; no se crean en cada cuadro). */
    private final java.util.Map<PowerVisual, javax.swing.ImageIcon> skillIcons = new java.util.EnumMap<>(PowerVisual.class);
    private final java.util.Map<PowerVisual, javax.swing.ImageIcon> effectIcons = new java.util.EnumMap<>(PowerVisual.class);
    /**
     * Un sprite por balón falso de Ilusión: el mismo dibujo que el real, cada uno con su propio
     * giro (el sprite recuerda su última posición para rodar).
     */
    private final List<BallSprite> decoySprites = new ArrayList<>();
    private BufferedImage imgGoal;
    private BufferedImage imgSuddenDeath;
    /**
     * Patadas pedidas desde el último cuadro. Patear se dispara al presionar la tecla (no al
     * mantenerla), así una tecla sostenida no patea en cada cuadro.
     */
    private final Set<Integer> pendingKicks = Collections.synchronizedSet(new HashSet<>());
    /** Poderes pedidos desde el último cuadro; como la patada, se disparan al presionar. */
    private final Set<Integer> pendingPowers = Collections.synchronizedSet(new HashSet<>());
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

        ballSprite = new BallSprite(HeadSoccer.PLAYER_BASE_WIDTH / 2);
        imgGoal = ImageLoader.load(GOAL_IMAGE);
        imgSuddenDeath = ImageLoader.load(SUDDEN_DEATH_IMAGE);

        lblPlayer1Info = textLabel("Jugador 1", Theme.SECTION, Theme.PLAYER_ONE);
        lblPlayer2Info = textLabel("Jugador 2", Theme.SECTION, Theme.PLAYER_TWO);
        flagP1 = new CountryFlag();
        flagP2 = new CountryFlag();
        barHealthP1 = new EnergyBar(Theme.PLAYER_ONE);
        barHealthP2 = new EnergyBar(Theme.PLAYER_TWO);
        // La vida se muestra como "actual / máxima" (por ejemplo "106 / 120").
        barHealthP1.setShowValueOfMaximum(true);
        barHealthP2.setShowValueOfMaximum(true);
        barPowerP1 = new EnergyBar(Theme.POWER);
        barPowerP2 = new EnergyBar(Theme.POWER);
        lblSkillP1 = textLabel(" ", Theme.LABEL, Theme.TEXT_MUTED);
        lblSkillP2 = textLabel(" ", Theme.LABEL, Theme.TEXT_MUTED);
        lblEffectP1 = textLabel(" ", Theme.LABEL, Theme.EFFECT_ALERT);
        lblEffectP2 = textLabel(" ", Theme.LABEL, Theme.EFFECT_ALERT);

        lblScoreP1 = textLabel("0", Theme.SCORE, Theme.TEXT_ON_DARK);
        lblScoreP2 = textLabel("0", Theme.SCORE, Theme.TEXT_ON_DARK);
        lblTimer = textLabel("01:00", Theme.SECTION, Theme.TEXT_ON_DARK);

        btnPause = new ArcadeButton(PAUSE_TEXT);
        btnSurrender = new ArcadeButton("Rendirse");
        btnSaveMatch = new ArcadeButton("Guardar");
        btnOpenMatch = new ArcadeButton("Abrir");
        btnSaveMatch.setToolTipText("Guardar el partido en un archivo (" + MatchFileChooser.EXTENSION + ")");
        btnOpenMatch.setToolTipText("Abrir un partido guardado");
        btnLeaveMatch = new ArcadeButton("Salir");
        btnLeaveMatch.setToolTipText("Volver al menú sin terminar el partido (sin bonificación)");
        for (JButton button : new JButton[] { btnPause, btnSurrender, btnSaveMatch, btnOpenMatch, btnLeaveMatch }) {
            button.setFont(Theme.HUD_BUTTON);
            button.setPreferredSize(new Dimension(0, HUD_BUTTON_HEIGHT));
            // Sin foco propio: así el teclado sigue llegando al panel después de un clic.
            button.setFocusable(false);
        }

        JPanel pnlHud = new JPanel(new GridLayout(1, 3, Theme.SPACE_16, 0));
        pnlHud.setOpaque(false);
        pnlHud.setBorder(BorderFactory.createEmptyBorder(Theme.SPACE_8, Theme.SPACE_16, 0, Theme.SPACE_16));
        // Cada tarjeta va del lado en que juega su jugador (HeadSoccer.isLeftSide): el 1 (usuario
        // registrado) a la izquierda y el 2 (o la máquina) a la derecha.
        boolean p1Left = HeadSoccer.isLeftSide(1);
        JPanel cardP1 = playerCard(lblPlayer1Info, flagP1, barHealthP1, barPowerP1, lblSkillP1, lblEffectP1, p1Left);
        JPanel cardP2 = playerCard(lblPlayer2Info, flagP2, barHealthP2, barPowerP2, lblSkillP2, lblEffectP2, !p1Left);
        pnlHud.add(p1Left ? cardP1 : cardP2);
        pnlHud.add(scoreCard());
        pnlHud.add(p1Left ? cardP2 : cardP1);
        add(pnlHud, BorderLayout.NORTH);

        // Sin layout: los botones de la pausa se ubican sobre su tarjeta (ver doLayout).
        pnlCanvas = new JPanel(null);
        pnlCanvas.setOpaque(false);
        btnSaveMatch.setVisible(false);
        btnOpenMatch.setVisible(false);
        btnLeaveMatch.setVisible(false);
        pnlCanvas.add(btnSaveMatch);
        pnlCanvas.add(btnOpenMatch);
        pnlCanvas.add(btnLeaveMatch);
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
                int key = keyCode(e);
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
                if (firstPress && (key == POWER_KEY_P1 || key == POWER_KEY_P2)) {
                    pendingPowers.add(key);
                }
            }

            @Override
            public void keyReleased(KeyEvent e) {
                activeKeys.remove(keyCode(e));
            }
        });
        // Si se pierde el foco (un diálogo, otra ventana) no se reciben los keyReleased:
        // se vacía el conjunto para que ningún jugador quede "pegado" moviéndose.
        addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                activeKeys.clear();
                pendingKicks.clear();
                pendingPowers.clear();
            }
        });
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
            }
        });

        // Al maximizar o restaurar durante el partido, el teclado sigue llegando a este panel.
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                if (renderTimer != null && renderTimer.isRunning()) {
                    requestFocusInWindow();
                }
            }
        });

        renderTimer = new Timer(FRAME_DELAY_MS, e -> gameTick());

        btnSurrender.addActionListener(e -> askSurrender());
        btnPause.addActionListener(e -> togglePause());
        btnSaveMatch.addActionListener(e -> saveMatchToFile());
        btnLeaveMatch.addActionListener(e -> askLeaveMatch());
        btnOpenMatch.addActionListener(e -> {
            gui.openSavedMatch(this);
            requestFocusInWindow();
        });
    }

    /**
     * Pregunta si se sale al menú sin terminar el partido, avisando que no tiene bonificación. Si
     * se acepta, el dominio lo descarta sin pago ({@link HeadSoccer#leaveMatch}).
     */
    private void askLeaveMatch() {
        int option = JOptionPane.showConfirmDialog(this, LEAVE_MESSAGE, "Salir sin terminar",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (option != JOptionPane.YES_OPTION) {
            requestFocusInWindow();
            return;
        }
        gui.getDomain().leaveMatch();
        gui.returnToMenuAfterMatch();
    }

    /**
     * Guarda el partido en pausa en el archivo que elija el usuario. Si el dominio lo rechaza
     * (sin partido, sin pausa o error de escritura), muestra su mensaje.
     */
    private void saveMatchToFile() {
        File file = MatchFileChooser.chooseSaveFile(this);
        if (file != null) {
            try {
                gui.getDomain().saveMatch(file.getPath());
                JOptionPane.showMessageDialog(this, "Partido guardado en \"" + file.getName() + "\".",
                        "Guardar partido", JOptionPane.INFORMATION_MESSAGE);
            } catch (DOPOSoccerException e) {
                JOptionPane.showMessageDialog(this, e.getMessage(), "Guardar partido", JOptionPane.WARNING_MESSAGE);
            }
        }
        requestFocusInWindow();
    }

    /**
     * Además del BorderLayout, ubica Guardar, Abrir y Salir en la tarjeta de la pausa, que se dibuja
     * centrada en la cancha (ver {@link #drawPauseOverlay}).
     */
    @Override
    public void doLayout() {
        super.doLayout();
        Rectangle field = gui.getDomain().getStadiumBounds();
        int centerY = (int) Math.round(screenY(fieldTransform(), field.getCenterY()));
        int cardX = (getWidth() - PAUSE_CARD_WIDTH) / 2;
        int cardY = centerY - PAUSE_CARD_HEIGHT / 2;
        int gap = Theme.SPACE_16;
        int buttonW = (PAUSE_CARD_WIDTH - 3 * gap) / 2;
        int x = cardX + gap - pnlCanvas.getX();
        int y = cardY + PAUSE_BUTTONS_TOP - pnlCanvas.getY();
        btnSaveMatch.setBounds(x, y, buttonW, HUD_BUTTON_HEIGHT);
        btnOpenMatch.setBounds(x + buttonW + gap, y, buttonW, HUD_BUTTON_HEIGHT);
        // Fila de abajo: Salir centrado entre Guardar y Abrir, del mismo tamaño.
        int leaveX = cardX + (PAUSE_CARD_WIDTH - buttonW) / 2 - pnlCanvas.getX();
        btnLeaveMatch.setBounds(leaveX, y + HUD_BUTTON_HEIGHT + PAUSE_BUTTON_ROW_GAP, buttonW, HUD_BUTTON_HEIGHT);
    }

    /** Pausa o reanuda el partido; al reanudar, descarta las patadas pedidas durante la pausa. */
    private void togglePause() {
        HeadSoccer domain = gui.getDomain();
        if (domain.getCurrentMatch() == null || domain.isMatchOver()) {
            return;
        }
        domain.togglePause();
        pendingKicks.clear();
        pendingPowers.clear();
        updatePauseButton();
        repaint();
        requestFocusInWindow();
    }

    /** El botón dice "Reanudar" mientras el partido está en pausa y "Pausa" mientras se juega. */
    private void updatePauseButton() {
        boolean paused = gui.getDomain().isMatchPaused();
        String text = paused ? RESUME_TEXT : PAUSE_TEXT;
        if (!text.equalsIgnoreCase(btnPause.getText())) {
            btnPause.setText(text);
        }
        // Guardar, Abrir y Salir solo en la pausa (el dominio solo guarda un partido en pausa).
        boolean showFileButtons = paused && !gui.getDomain().isMatchOver();
        if (btnSaveMatch.isVisible() != showFileButtons) {
            btnSaveMatch.setVisible(showFileButtons);
            btnOpenMatch.setVisible(showFileButtons);
            btnLeaveMatch.setVisible(showFileButtons);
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
        String earned = domain.isLastResultAlreadyPaid()
                ? "Este partido guardado ya se había pagado: no suma monedas otra vez."
                : profile.getUsername() + " recibe +" + domain.getLastCoinsEarned() + " monedas.";
        // En el orden de la pantalla: primero el jugador de la izquierda.
        String finalScore = HeadSoccer.isLeftSide(1)
                ? player1 + " " + score.getScorePlayer1() + " - " + score.getScorePlayer2() + " " + player2
                : player2 + " " + score.getScorePlayer2() + " - " + score.getScorePlayer1() + " " + player1;
        return headline
                + "\nMarcador final: " + finalScore
                + "\n\n" + earned
                + "\nMonedas: " + profile.getCoins() + "   ·   Victorias: " + profile.getWins()
                + "   ·   Racha: " + profile.getWinStreak();
    }

    /**
     * Arranca el bucle de juego a 60 FPS y toma el foco del teclado. Todo se reconstruye
     * preguntando a la fachada (sirve igual para un partido nuevo o abierto de un archivo, que
     * llega en pausa): el sprite de cada jugador según su personaje, los controles según la
     * modalidad y las animaciones desde cero ({@link MatchVisuals#reset}), tomando como punto de
     * partida el aura, el efecto y el último golpe que ya tenga el partido. El estadio, el balón,
     * los nombres y el HUD se leen del dominio en cada cuadro.
     */
    public void startMatchLoop() {
        HeadSoccer domain = gui.getDomain();
        activeKeys.clear();
        pendingKicks.clear();
        pendingPowers.clear();
        ballSprite.resetRotation();
        decoySprites.clear();
        visuals.reset();
        visuals.syncWith(domain);
        resultShown = false;
        updatePauseButton();
        lblControlsFooter.setText(domain.isMachineControlled(2) ? CONTROLS_TEXT_VS_MACHINE : CONTROLS_TEXT);
        CharacterSkin skinP1 = CharacterSkin.byId(domain.getPlayerCharacterId(1));
        CharacterSkin skinP2 = CharacterSkin.byId(domain.getPlayerCharacterId(2));
        // Se cargan aquí (no en el primer cuadro): el de la máquina se sortea al crear el partido.
        for (CharacterSkin skin : new CharacterSkin[] { skinP1, skinP2 }) {
            if (skin != null) {
                CharacterImages.frames(skin);
            }
        }
        spriteP1 = new CharacterSprite(skinP1);
        spriteP2 = new CharacterSprite(skinP2);
        lastTickNanos = 0;
        goalCelebrating = domain.getCelebratingScorer() != 0;
        renderTimer.start();
        requestFocusInWindow();
    }

    public void stopMatchLoop() {
        renderTimer.stop();
        visuals.reset();
        activeKeys.clear();
        pendingKicks.clear();
        pendingPowers.clear();
    }

    /** Un cuadro: entrada → física del dominio → HUD → repintado; al terminar, el resultado. */
    private void gameTick() {
        HeadSoccer domain = gui.getDomain();
        processSimultaneousInput(domain);
        float dt = elapsedSeconds();
        domain.updateMatchLogic(dt);
        boolean celebrating = domain.getCelebratingScorer() != 0;
        if (celebrating && !goalCelebrating) {
            MusicPlayer.playGoal();
        }
        goalCelebrating = celebrating;
        visuals.update(domain, dt);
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
     * A / D / W, S y Q para el jugador 1 (izquierda) y ← / → / ↑, ↓ y Espacio para el
     * jugador 2 (derecha). Contra la máquina, el jugador 2 no responde al teclado y el 1, que
     * juega solo, acepta los dos juegos de teclas.
     */
    private void processSimultaneousInput(HeadSoccer domain) {
        boolean kickP1 = pendingKicks.remove(KICK_KEY_P1);
        boolean kickP2 = pendingKicks.remove(KICK_KEY_P2);
        boolean powerP1 = pendingPowers.remove(POWER_KEY_P1);
        boolean powerP2 = pendingPowers.remove(POWER_KEY_P2);
        boolean left1 = activeKeys.contains(LEFT_KEY_P1);
        boolean right1 = activeKeys.contains(RIGHT_KEY_P1);
        boolean jump1 = activeKeys.contains(JUMP_KEY_P1);
        boolean left2 = activeKeys.contains(LEFT_KEY_P2);
        boolean right2 = activeKeys.contains(RIGHT_KEY_P2);
        boolean jump2 = activeKeys.contains(JUMP_KEY_P2);
        if (domain.isMachineControlled(2)) {
            applyPlayerInput(domain, 1, left1 || left2, right1 || right2, jump1 || jump2,
                    kickP1 || kickP2, powerP1 || powerP2);
        } else {
            applyPlayerInput(domain, 1, left1, right1, jump1, kickP1, powerP1);
            applyPlayerInput(domain, 2, left2, right2, jump2, kickP2, powerP2);
        }
    }

    /** Código de la tecla presionada o soltada. */
    private static int keyCode(KeyEvent e) {
        return e.getKeyCode();
    }

    /**
     * Activa el poder y luego mueve, hace saltar y patear a un jugador. Si la acción no se puede
     * (aturdido, partido en pausa, barra sin llenar o poder ya activo) el dominio lanza la excepción
     * y se ignora: el HUD y las estrellas sobre la cabeza ya lo indican, sin diálogos que detengan
     * el bucle. El poder va aparte para que su rechazo no cancele la patada del mismo cuadro.
     */
    private void applyPlayerInput(HeadSoccer domain, int playerId, boolean left, boolean right, boolean jump,
            boolean kick, boolean power) {
        int direction = (right ? 1 : 0) - (left ? 1 : 0);
        if (power) {
            try {
                domain.activatePower(playerId);
            } catch (DOPOSoccerException e) {
                // Barra sin llenar, poder ya activo, aturdido o en pausa: no pasa nada.
            }
        }
        try {
            if (direction != 0) {
                domain.movePlayer(playerId, direction);
            }
            if (jump) {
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
        AffineTransform toScreen = fieldTransform();

        // El fondo cubre todo el panel (también las franjas laterales del escalado) con su línea
        // del suelo sobre el suelo de la cancha ya escalada.
        drawStadiumImage(g2, (int) Math.round(screenY(toScreen, field.y + field.height)));

        // Lienzo lógico: coordenadas del dominio, escaladas y centradas.
        Graphics2D world = (Graphics2D) g2.create();
        world.transform(toScreen);
        // Sacudida de un tiro de poder: solo la cancha (dentro de fieldTransform), no el HUD.
        world.translate(visuals.shakeX(), visuals.shakeY());
        // Porterías: siempre desde los límites del dominio, que son los que evalúan el gol.
        drawGoal(world, domain.getLeftGoalBounds(), true);
        drawGoal(world, domain.getRightGoalBounds(), false);
        visuals.drawUnderPlayers(world, domain);
        drawPlayer(world, domain, 1, spriteP1);
        drawPlayer(world, domain, 2, spriteP2);
        visuals.drawTrail(world, domain);
        drawBall(world, domain);
        visuals.drawOver(world, domain);
        drawExplosion(world, domain);
        world.dispose();

        // Sobre el panel real, centrados en él.
        int fieldCenterY = (int) Math.round(screenY(toScreen, field.getCenterY()));
        drawBannerImage(g2, imgGoal, domain.getGoalCelebrationProgress(), fieldCenterY, toScreen.getScaleX());
        drawBannerImage(g2, imgSuddenDeath, domain.getSuddenDeathAnnounceProgress(), fieldCenterY,
                toScreen.getScaleX());
        drawPauseOverlay(g2, domain, fieldCenterY);

        g2.dispose();
    }

    /**
     * @return transformación del lienzo lógico (el panel en el tamaño base de la ventana, donde
     *         viven las coordenadas del dominio) al panel real: escala uniforme
     *         {@code s = min(ancho / anchoLógico, alto / altoLógico)} y traslación para centrar.
     *         En el tamaño base es la identidad.
     */
    private AffineTransform fieldTransform() {
        Dimension logical = HeadSoccerGUI.baseContentSize(this);
        double scale = Math.min(getWidth() / (double) logical.width, getHeight() / (double) logical.height);
        if (!(scale > 0)) {
            return new AffineTransform();
        }
        AffineTransform transform = new AffineTransform();
        transform.translate((getWidth() - logical.width * scale) / 2, (getHeight() - logical.height * scale) / 2);
        transform.scale(scale, scale);
        return transform;
    }

    /** @return la coordenada y del panel real que corresponde a {@code logicalY} del dominio */
    private static double screenY(AffineTransform toScreen, double logicalY) {
        return toScreen.getTranslateY() + logicalY * toScreen.getScaleY();
    }

    /**
     * Dibuja el balón en la caja que le asigna el dominio y, si hay un tiro Ilusión, sus balones
     * falsos: con el mismo sprite, el mismo tipo, la misma mecha y el mismo halo (ninguno), para que
     * no se pueda distinguir el real. El halo dorado solo aparece si el tiro lo muestra.
     */
    private void drawBall(Graphics2D g2, HeadSoccer domain) {
        if (domain.getCurrentMatch() == null) {
            return;
        }
        String ballType = domain.getBallType();
        boolean halo = domain.isBallPowerHaloVisible();
        float fuse = domain.getBallFuseTime();
        Rectangle bounds = domain.getBallBounds();
        ballSprite.setDiameter(bounds.width);
        ballSprite.draw(g2, bounds.x, bounds.y, ballType, halo, fuse);

        List<Rectangle> decoys = domain.getDecoyBallBounds();
        if (decoys.size() != decoySprites.size()) {
            // Aparecieron (o desaparecieron) los falsos: un sprite nuevo por cada uno.
            decoySprites.clear();
            for (int i = 0; i < decoys.size(); i++) {
                decoySprites.add(new BallSprite(bounds.width));
            }
        }
        for (int i = 0; i < decoys.size(); i++) {
            Rectangle decoy = decoys.get(i);
            BallSprite sprite = decoySprites.get(i);
            sprite.setDiameter(decoy.width);
            sprite.draw(g2, decoy.x, decoy.y, ballType, halo, fuse);
        }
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
     * Letrero en el centro de la cancha ("¡GOL!" o "MUERTE SÚBITA") mientras dura su aviso: entra
     * con un rebote (crece un poco más de su tamaño y se asienta) y se desvanece al final. Conserva
     * la proporción del archivo y crece con la cancha ({@code fieldScale}). Sin imagen o sin aviso
     * no dibuja nada.
     * @param image    imagen del letrero (puede ser null)
     * @param progress avance del aviso, de 0 a 1 (0 = no hay aviso)
     * @param centerY  centro vertical de la cancha en el panel real
     */
    private void drawBannerImage(Graphics2D g2, BufferedImage image, float progress, int centerY,
            double fieldScale) {
        if (progress <= 0 || image == null) {
            return;
        }
        float scale = progress < GOAL_POP_END ? easeOutBack(progress / GOAL_POP_END) : 1f;
        float alpha = progress > GOAL_FADE_START ? (1 - progress) / (1 - GOAL_FADE_START) : 1f;
        int width = (int) Math.round(GOAL_IMAGE_WIDTH * scale * fieldScale);
        int height = Math.round(width * image.getHeight() / (float) image.getWidth());
        if (width <= 0 || height <= 0) {
            return;
        }
        int x = (getWidth() - width) / 2;
        int y = centerY - height / 2;

        Graphics2D g = (Graphics2D) g2.create();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0f, Math.min(1f, alpha))));
        g.drawImage(image, x, y, width, height, null);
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
     * pausa; debajo del texto van Guardar y Abrir y, abajo, Salir (componentes reales, ubicados en
     * {@link #doLayout}). El HUD queda por encima del velo, así el botón Reanudar se sigue viendo.
     * @param centerY centro vertical de la cancha en el panel real
     */
    private void drawPauseOverlay(Graphics2D g2, HeadSoccer domain, int centerY) {
        if (!domain.isMatchPaused()) {
            return;
        }
        g2.setColor(Theme.PAUSE_VEIL);
        g2.fillRect(0, 0, getWidth(), getHeight());

        int cardX = (getWidth() - PAUSE_CARD_WIDTH) / 2;
        int cardY = centerY - PAUSE_CARD_HEIGHT / 2;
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
     * en el dominio (que es hacia donde patea), con la pose que corresponde a su estado y, si tiene
     * el poder activado, con su aura detrás.
     */
    private static void drawPlayer(Graphics2D g2, HeadSoccer domain, int playerId, CharacterSprite sprite) {
        if (domain.getCurrentMatch() == null || sprite == null) {
            return;
        }
        sprite.draw(g2, domain.getPlayerBounds(playerId), domain.getPlayerScale(playerId),
                domain.isPlayerFacingRight(playerId), domain.isPlayerStunned(playerId), false,
                domain.isPlayerKicking(playerId), domain.isPlayerGrounded(playerId),
                domain.getPlayerVelocityX(playerId), auraVisual(domain, playerId),
                domain.getPlayerEffectName(playerId));
    }

    /** @return el país del jugador cuyo aura se dibuja si tiene el poder activado; null si no */
    private static PowerVisual auraVisual(HeadSoccer domain, int playerId) {
        return domain.playerHasAura(playerId) ? PowerVisual.byCountry(domain.getPlayerCountry(playerId)) : null;
    }

    /**
     * Pinta el estadio elegido para el partido en curso sobre todo el panel real, escalado sin
     * deformarlo, de modo que su línea del suelo caiga exactamente en el suelo de la cancha
     * ({@code groundY}, ya en coordenadas del panel). Si la imagen no llega al borde inferior,
     * estira la franja de suelo para cubrir el hueco.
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
        updateTimerLabel(domain);
        lblPlayer1Info.setText(nameOrDefault(domain.getPlayerName(1), HeadSoccer.DEFAULT_PLAYER1_NAME));
        lblPlayer2Info.setText(opponentName(domain));
        // Contra la máquina, su bandera es la del país elegido para el Jugador 2.
        flagP1.setCountry(domain.getPlayerCountry(1));
        flagP2.setCountry(domain.getPlayerCountry(2));
        updateHealthBar(barHealthP1, domain, 1);
        updateHealthBar(barHealthP2, domain, 2);
        updatePowerBar(barPowerP1, domain, 1, domain.isMachineControlled(2) ? POWER_READY_P1_VS_MACHINE : POWER_READY_P1);
        updatePowerBar(barPowerP2, domain, 2, domain.isMachineControlled(2) ? POWER_READY_MACHINE : POWER_READY_P2);
        lblSkillP1.setText(skillText(domain, 1));
        lblSkillP2.setText(skillText(domain, 2));
        lblSkillP1.setIcon(hudIcon(skillIcons, PowerVisual.byCountry(domain.getPlayerCountry(1)), SKILL_ICON_SIZE));
        lblSkillP2.setIcon(hudIcon(skillIcons, PowerVisual.byCountry(domain.getPlayerCountry(2)), SKILL_ICON_SIZE));
        lblEffectP1.setText(effectText(domain, 1));
        lblEffectP2.setText(effectText(domain, 2));
        lblEffectP1.setIcon(hudIcon(effectIcons, PowerVisual.byEffectName(domain.getPlayerEffectName(1)), EFFECT_ICON_SIZE));
        lblEffectP2.setIcon(hudIcon(effectIcons, PowerVisual.byEffectName(domain.getPlayerEffectName(2)), EFFECT_ICON_SIZE));
        updatePauseButton();
    }

    /** @return ícono del país escalado para el HUD (en caché), o null si no hay país */
    private static javax.swing.Icon hudIcon(java.util.Map<PowerVisual, javax.swing.ImageIcon> cache,
            PowerVisual visual, int size) {
        if (visual == null) {
            return null;
        }
        return cache.computeIfAbsent(visual, v -> new javax.swing.ImageIcon(PowerIcons.icon(v, size)));
    }

    /** @return "Tiro: Rayo" con el tiro del país del jugador; un espacio si no hay partido */
    private static String skillText(HeadSoccer domain, int playerId) {
        String skill = domain.getPlayerSkillName(playerId);
        return skill.isEmpty() ? " " : "Tiro: " + skill;
    }

    /** @return "Electrocutado 2.1 s" mientras el jugador sufre un efecto; un espacio si no */
    private static String effectText(HeadSoccer domain, int playerId) {
        String effect = domain.getPlayerEffectName(playerId);
        if (effect == null) {
            return " ";
        }
        return String.format(Locale.ROOT, "%s %.1f s", effect, domain.getPlayerEffectRemaining(playerId));
    }

    /**
     * Barra de poder: cargando muestra el porcentaje; llena y sin aura dice "¡LISTO!" con la tecla
     * y pulsa de brillo; con el poder activado dice "PODER ACTIVO" aunque se esté recargando.
     */
    private static void updatePowerBar(EnergyBar bar, HeadSoccer domain, int playerId, String readyText) {
        bar.setValue(Math.round(domain.getPlayerPower(playerId)));
        boolean hasAura = domain.playerHasAura(playerId);
        boolean ready = !hasAura && domain.isPlayerPowerReady(playerId);
        bar.setOverrideText(hasAura ? POWER_ACTIVE : ready ? readyText : null);
        bar.setPulsing(ready);
        // El brillo de la barra llena es del color del país del jugador.
        PowerVisual visual = PowerVisual.byCountry(domain.getPlayerCountry(playerId));
        bar.setPulseColor(visual != null ? visual.getPrimary() : Color.WHITE);
    }

    /**
     * Vida del jugador en su barra (máximo según su Survival). Mientras está noqueado (vida en 0,
     * aturdido 3 s) la barra se ve gris y parpadea, para que se note por qué no se mueve.
     */
    private static void updateHealthBar(EnergyBar bar, HeadSoccer domain, int playerId) {
        int maxHealth = domain.getPlayerMaxHealth(playerId);
        if (bar.getMaximum() != maxHealth) {
            bar.setMaximum(maxHealth);
        }
        bar.setValue(domain.getPlayerHealth(playerId));
        bar.setDisabledLook(domain.isPlayerKnockedOut(playerId));
    }

    /**
     * Por tiempo: cuenta del reloj, o "MUERTE SÚBITA" en color de alerta cuando el reloj llegó a 0
     * con empate. Por goles: la meta para ganar. Si el texto no cabe en el espacio del reloj se
     * usa una fuente más pequeña de {@link #TIMER_FONTS} (no se crean fuentes por cuadro).
     */
    private void updateTimerLabel(HeadSoccer domain) {
        boolean suddenDeath = domain.isSuddenDeath();
        String text = HeadSoccer.MATCH_BY_GOALS.equals(domain.getMatchType())
                ? "Meta: " + domain.getTargetGoals() + " goles"
                : suddenDeath ? SUDDEN_DEATH_TEXT : domain.getFormattedTime();
        lblTimer.setText(text);
        lblTimer.setForeground(suddenDeath ? Theme.EFFECT_ALERT : Theme.TEXT_ON_DARK);
        lblTimer.setFont(timerFont(text));
    }

    /** @return la fuente más grande de {@link #TIMER_FONTS} con la que el texto cabe entre los marcadores */
    private Font timerFont(String text) {
        java.awt.Container pill = lblTimer.getParent();
        java.awt.Container card = pill == null ? null : pill.getParent();
        if (card == null || card.getWidth() <= 0) {
            return TIMER_FONTS[0];
        }
        java.awt.Insets insets = card.getInsets();
        int available = card.getWidth() - insets.left - insets.right - lblScoreP1.getWidth()
                - lblScoreP2.getWidth() - 2 * Theme.SPACE_16;
        for (Font font : TIMER_FONTS) {
            if (lblTimer.getFontMetrics(font).stringWidth(text) <= available) {
                return font;
            }
        }
        return TIMER_FONTS[TIMER_FONTS.length - 1];
    }

    /**
     * Marcador central: goles a cada lado del tiempo (los de cada jugador del lado en que juega,
     * como en la cancha: el 1 a la izquierda y el 2 a la derecha) y, debajo, los botones del partido.
     */
    private JPanel scoreCard() {
        JPanel pnlButtons = new JPanel(new GridLayout(1, 2, Theme.SPACE_16, 0));
        pnlButtons.setOpaque(false);
        pnlButtons.add(btnPause);
        pnlButtons.add(btnSurrender);

        RoundedPanel card = hudCard();
        boolean p1Left = HeadSoccer.isLeftSide(1);
        card.add(p1Left ? lblScoreP1 : lblScoreP2, cell(0, 0, 1, 0, GridBagConstraints.NONE));
        card.add(pill(lblTimer, Theme.SPACE_16), cell(1, 0, 1, 0, GridBagConstraints.NONE));
        card.add(p1Left ? lblScoreP2 : lblScoreP1, cell(2, 0, 1, 0, GridBagConstraints.NONE));
        card.add(pnlButtons, cell(0, 1, 3, Theme.SPACE_8, GridBagConstraints.HORIZONTAL));
        return card;
    }

    /**
     * Tarjeta de jugador: arriba el nombre con la bandera de su país en la esquina superior
     * derecha y, debajo, las barras de vida y de poder con su título, el nombre del tiro de poder
     * del jugador y, en color de alerta, el efecto que sufre con su cuenta regresiva. La tarjeta de la derecha
     * (jugador 2 o máquina) se alinea a la derecha: su nombre queda pegado a la izquierda de la bandera.
     */
    private static JPanel playerCard(JLabel name, CountryFlag flag, JProgressBar health, JProgressBar power,
            JLabel skill, JLabel effect, boolean leftSide) {
        int alignment = leftSide ? SwingConstants.LEFT : SwingConstants.RIGHT;
        name.setHorizontalAlignment(alignment);
        JPanel nameRow = new JPanel(new BorderLayout(Theme.SPACE_8, 0));
        nameRow.setOpaque(false);
        nameRow.add(name, BorderLayout.CENTER);
        nameRow.add(flag, BorderLayout.EAST);
        JLabel lblHealth = textLabel("Vida", Theme.LABEL, Theme.TEXT_MUTED);
        lblHealth.setHorizontalAlignment(alignment);
        JLabel lblPower = textLabel("Poder", Theme.LABEL, Theme.TEXT_MUTED);
        lblPower.setHorizontalAlignment(alignment);

        RoundedPanel card = hudCard();
        card.add(nameRow, row(0, 0));
        card.add(lblHealth, row(1, Theme.SPACE_8));
        card.add(health, row(2, 4));
        card.add(lblPower, row(3, Theme.SPACE_8));
        card.add(power, row(4, 4));
        skill.setHorizontalAlignment(alignment);
        card.add(skill, row(5, 2));
        effect.setHorizontalAlignment(alignment);
        card.add(effect, row(6, 0));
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

    /** Nombre del jugador 2, o "Máquina · perfil" en Jugador vs Máquina. */
    private static String opponentName(HeadSoccer domain) {
        String machineProfile = domain.getMachineProfile();
        return machineProfile != null
                ? HeadSoccer.MACHINE_NAME + " · " + machineProfile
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
