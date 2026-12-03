package presentation;

import domain.DOPOSoccerException;
import domain.HeadSoccer;
import domain.Log;
import domain.Profile;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GraphicsEnvironment;
import java.awt.Insets;
import java.awt.KeyboardFocusManager;
import java.awt.Rectangle;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.text.JTextComponent;
import persistence.FileMatchRepository;
import persistence.FileProfileRepository;

/**
 * Ventana principal. Navega entre pantallas usando CardLayout. Se puede maximizar y
 * redimensionar (nunca por debajo del tamaño base); cada pantalla se reacomoda en doLayout y el
 * partido se escala sin deformarse.
 */
public class HeadSoccerGUI extends JFrame {

    /** Tamaño de diseño de la ventana (con bordes): todo se ve exactamente así en este tamaño. */
    public static final int BASE_WIDTH = 1024;
    public static final int BASE_HEIGHT = 640;

    /**
     * Archivo de guardado de los perfiles, dentro de la carpeta del proyecto
     * ({@link ImageLoader#projectFile}), en su propia carpeta de datos.
     */
    public static final String PROFILES_FILE = "profilesData/perfiles.dat";

    /**
     * Registro de errores para los programadores ({@link Log}), dentro de la carpeta del proyecto
     * con la misma regla que {@link #PROFILES_FILE}.
     */
    public static final String LOG_FILE = "logs/headsoccer.log";

    /**
     * Carpeta donde empiezan los diálogos de guardar y abrir partido ({@link MatchFileChooser}),
     * dentro de la carpeta del proyecto con la misma regla que {@link #PROFILES_FILE}.
     */
    public static final String SAVED_MATCHES_DIR = "savedMatches";

    /** Tecla que silencia o devuelve el sonido en todo el juego. */
    public static final int MUTE_KEY = KeyEvent.VK_M;
    static final String MUTED_TEXT = "SONIDO DESACTIVADO  ·  M para activarlo";
    static final String UNMUTED_TEXT = "SONIDO ACTIVADO  ·  M para silenciarlo";

    /** Evita apilar un diálogo de error por cuadro si el mismo fallo se repite en el Timer. */
    private static volatile boolean showingUnexpectedError;

    public static final String START = "START";
    public static final String REGISTER = "REGISTER";
    public static final String MENU = "MENU";
    public static final String CHARACTER_SELECT = "CHARACTER_SELECT";
    public static final String COUNTRY_SELECT = "COUNTRY_SELECT";
    public static final String PLAYER_SELECT = "PLAYER_SELECT";
    public static final String STADIUM_SELECT = "STADIUM_SELECT";
    public static final String MATCH_SETTINGS = "MATCH_SETTINGS";
    public static final String MATCH = "MATCH";
    public static final String MATCH_RESULT = "MATCH_RESULT";
    public static final String SHOP = "SHOP";
    public static final String INVENTORY = "INVENTORY";
    public static final String UPGRADE = "UPGRADE";

    private HeadSoccer domain;
    private CardLayout cardLayout;
    private JPanel pnlMainContainer;
    private StartPanel pnlStart;
    private RegisterPanel pnlRegister;
    private MenuPanel pnlMenu;
    private CharacterSelectPanel pnlCharacterSelect;
    private CountrySelectPanel pnlCountrySelect;
    private PlayerSelectPanel pnlPlayerSelect;
    private StadiumSelectPanel pnlStadiumSelect;
    private MatchSettingsPanel pnlMatchSettings;
    private MatchPanel pnlMatch;
    private MatchResultPanel pnlMatchResult;
    private ShopPanel pnlShop;
    private InventoryPanel pnlInventory;
    private UpgradePanel pnlUpgrade;
    private final ToastLabel muteToast = new ToastLabel();
    /** true mientras M está presionada, para que la repetición de la tecla no cambie el sonido otra vez. */
    private boolean muteKeyDown;

    public HeadSoccerGUI() {
        super("DOPOSoccer");
        prepareElements();
        prepareActions();
    }

    public void prepareElements() {
        // Redimensionable para que funcionen Maximizar/Restaurar y el doble clic en la barra de
        // título; Windows recuerda solo el tamaño y la posición previos al restaurar.
        setSize(BASE_WIDTH, BASE_HEIGHT);
        setMinimumSize(new Dimension(BASE_WIDTH, BASE_HEIGHT));
        setResizable(true);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);

        domain = new HeadSoccer();
        // La imagen de la moneda se usa en el menú, la tienda, el inventario y las mejoras.
        CoinIcon.preload();
        // Los sellos de la tienda y el inventario, para que la primera vez no se trabe.
        StampImage.preloadAll();
        // Persistencia en archivos: las monedas y los personajes comprados se guardan entre
        // sesiones, y los partidos se pueden salvar y abrir. El dominio solo conoce las interfaces.
        domain.useProfileRepository(new FileProfileRepository(ImageLoader.projectFile(PROFILES_FILE).getPath()));
        domain.useMatchRepository(new FileMatchRepository());

        cardLayout = new CardLayout();
        pnlMainContainer = new JPanel(cardLayout);
        pnlStart = new StartPanel(this);
        pnlRegister = new RegisterPanel(this);
        pnlMenu = new MenuPanel(this);
        pnlCharacterSelect = new CharacterSelectPanel(this);
        pnlCountrySelect = new CountrySelectPanel(this);
        pnlPlayerSelect = new PlayerSelectPanel(this);
        pnlStadiumSelect = new StadiumSelectPanel(this);
        pnlMatchSettings = new MatchSettingsPanel(this);
        pnlMatch = new MatchPanel(this);
        pnlMatchResult = new MatchResultPanel(this);
        pnlShop = new ShopPanel(this);
        pnlInventory = new InventoryPanel(this);
        pnlUpgrade = new UpgradePanel(this);
        pnlMainContainer.add(pnlStart, START);
        pnlMainContainer.add(pnlRegister, REGISTER);
        pnlMainContainer.add(pnlMenu, MENU);
        pnlMainContainer.add(pnlCharacterSelect, CHARACTER_SELECT);
        pnlMainContainer.add(pnlCountrySelect, COUNTRY_SELECT);
        pnlMainContainer.add(pnlPlayerSelect, PLAYER_SELECT);
        pnlMainContainer.add(pnlStadiumSelect, STADIUM_SELECT);
        pnlMainContainer.add(pnlMatchSettings, MATCH_SETTINGS);
        pnlMainContainer.add(pnlMatch, MATCH);
        pnlMainContainer.add(pnlMatchResult, MATCH_RESULT);
        pnlMainContainer.add(pnlShop, SHOP);
        pnlMainContainer.add(pnlInventory, INVENTORY);
        pnlMainContainer.add(pnlUpgrade, UPGRADE);
        setContentPane(pnlMainContainer);

        showScreen(START);
    }

    public void prepareActions() {
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                requestExit();
            }
        });
        // M silencia o devuelve el sonido en cualquier pantalla, salvo mientras se escribe en un
        // campo de texto (el nombre del registro). Mantenerla presionada cambia una sola vez.
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(e -> {
            if (e.getKeyCode() != MUTE_KEY || !isActive()) {
                return false;
            }
            if (e.getID() == KeyEvent.KEY_RELEASED) {
                muteKeyDown = false;
            } else if (e.getID() == KeyEvent.KEY_PRESSED && !muteKeyDown && e.getModifiersEx() == 0
                    && !(e.getComponent() instanceof JTextComponent)) {
                muteKeyDown = true;
                toggleMute();
            }
            return false;
        });
    }

    /** Silencia o devuelve todo el sonido del juego y lo avisa con un letrero arriba al centro. */
    public void toggleMute() {
        boolean nowMuted = MusicPlayer.toggleMute();
        muteToast.show(getLayeredPane(), nowMuted ? MUTED_TEXT : UNMUTED_TEXT);
    }

    /** Pide confirmación y, si el usuario acepta, cierra la ventana y termina la aplicación. */
    public void requestExit() {
        int option = JOptionPane.showConfirmDialog(this,
                "¿Desea salir de DOPOSoccer?", "Salir",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (option == JOptionPane.YES_OPTION) {
            dispose();
            Log.close();
            System.exit(0);
        }
    }

    public void showScreen(String screenName) {
        cardLayout.show(pnlMainContainer, screenName);
        if (MATCH.equals(screenName)) {
            MusicPlayer.enterMatch();
        } else {
            MusicPlayer.enterLobby();
        }
    }

    /** Muestra el registro del usuario (segunda pantalla, después de la portada). */
    public void showRegister() {
        showScreen(REGISTER);
        pnlRegister.prepareRegistration();
    }

    /**
     * Muestra la selección de personaje (turno del Jugador 1) con la modalidad elegida en el menú
     * (su botón). El tipo de partido se elige al final, en los detalles del partido.
     */
    public void showCharacterSelect(String modality) {
        pnlCharacterSelect.prepareSelection(modality);
        showScreen(CHARACTER_SELECT);
    }

    /**
     * Muestra la tienda con las monedas y las compras actuales del perfil.
     * @param returnScreen pantalla a la que vuelve su botón "Volver": {@link #MENU},
     *        {@link #INVENTORY} si se abrió desde el inventario, {@link #CHARACTER_SELECT} si se
     *        abrió desde el espacio "+ Tienda" de la selección, o {@link #UPGRADE} si se abrió
     *        desde las mejoras
     */
    public void showShop(String returnScreen) {
        pnlShop.prepareShop(returnScreen);
        showScreen(SHOP);
    }

    /**
     * Muestra la mejora de estadísticas con las monedas y los niveles actuales del perfil.
     * @param returnScreen pantalla a la que vuelve RETURN: {@link #MENU} o {@link #PLAYER_SELECT}
     *        (que conserva lo elegido)
     */
    public void showUpgrade(String returnScreen) {
        pnlUpgrade.prepareUpgrades(returnScreen);
        showScreen(UPGRADE);
    }

    /** Vuelve de la tienda a las mejoras, con las monedas al día y el mismo destino de RETURN. */
    public void resumeUpgrade() {
        pnlUpgrade.refreshState();
        showScreen(UPGRADE);
    }

    /** Muestra el inventario con los personajes actuales del perfil. */
    public void showInventory() {
        pnlInventory.prepareInventory();
        showScreen(INVENTORY);
    }

    /**
     * Vuelve de la tienda a la selección de personaje en el mismo turno y con lo ya elegido,
     * mostrando los personajes recién comprados.
     */
    public void resumeCharacterSelect() {
        pnlCharacterSelect.resumeCurrentTurn();
        showScreen(CHARACTER_SELECT);
    }

    /** Vuelve de la selección de país al último turno de la selección de personaje. */
    public void backToCharacterSelect() {
        pnlCharacterSelect.resumeLastTurn();
        showScreen(CHARACTER_SELECT);
    }

    /**
     * Muestra la selección de país (turno del Jugador 1) con la modalidad del menú y los
     * personajes elegidos.
     * @param player2CharacterId id del personaje del Jugador 2; null contra la máquina
     */
    public void showCountrySelect(String modality, String player1CharacterId, String player2CharacterId) {
        pnlCountrySelect.prepareSelection(modality, player1CharacterId, player2CharacterId);
        showScreen(COUNTRY_SELECT);
    }

    /** Vuelve de la selección de jugadores al último turno de la selección de país. */
    public void backToCountrySelect() {
        pnlCountrySelect.resumeLastTurn();
        showScreen(COUNTRY_SELECT);
    }

    /**
     * Muestra la selección de jugadores con la modalidad del menú, los personajes y los países
     * elegidos.
     * @param player1CharacterId id del dominio del personaje del Jugador 1
     * @param player2CharacterId id del dominio del personaje del Jugador 2; null contra la máquina
     * @param player2Country     país del Jugador 2; null contra la máquina (lo sortea el dominio)
     */
    public void showPlayerSelect(String modality, String player1CharacterId, String player2CharacterId,
            String player1Country, String player2Country) {
        showScreen(PLAYER_SELECT);
        pnlPlayerSelect.prepareSelection(modality, player1CharacterId, player2CharacterId,
                player1Country, player2Country);
    }

    /** Vuelve de la selección de estadio a la de jugadores, conservando lo que ya se eligió. */
    public void backToPlayerSelect() {
        showScreen(PLAYER_SELECT);
        pnlPlayerSelect.resumeSelection();
    }

    /** Muestra la selección de estadio con la configuración reunida en la selección de jugadores. */
    public void showStadiumSelect(MatchSetup setup) {
        pnlStadiumSelect.prepareSelection(setup);
        showScreen(STADIUM_SELECT);
    }

    /** Muestra los detalles del partido (balón, duración o goles) con el estadio ya elegido. */
    public void showMatchSettings(MatchSetup setup) {
        pnlMatchSettings.prepareSettings(setup);
        showScreen(MATCH_SETTINGS);
    }

    /** Vuelve de los detalles del partido a la selección de estadio, conservando lo elegido. */
    public void backToStadiumSelect() {
        showScreen(STADIUM_SELECT);
    }

    /**
     * Pone la ventana en la resolución de la cancha elegida (sin maximizar y centrada). Si la
     * pantalla es más pequeña, la ventana queda del tamaño que quepa ({@link FieldResolution#fittedTo}).
     */
    public void applyResolution(FieldResolution resolution) {
        Rectangle usable = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        Dimension size = resolution.fittedTo(usable.width, usable.height);
        boolean maximized = (getExtendedState() & MAXIMIZED_BOTH) != 0;
        if (!maximized && getWidth() == size.width && getHeight() == size.height) {
            return;
        }
        setExtendedState(NORMAL);
        setSize(size);
        setLocationRelativeTo(null);
        validate();
    }

    /** Detiene el bucle de juego si está activo (por ejemplo, al volver al menú). */
    public void stopMatchLoop() {
        pnlMatch.stopMatchLoop();
    }

    /**
     * Muestra el partido actual del dominio (recién creado o recién abierto de un archivo) y
     * arranca el bucle.
     */
    public void showMatch() {
        refresh();
        showScreen(MATCH);
        pnlMatch.startMatchLoop();
    }

    /**
     * Abre un partido guardado (desde el menú o desde la pausa del partido): elige el archivo,
     * confirma si se va a perder un partido en curso y, si el dominio lo acepta, muestra el
     * partido EN PAUSA, reconstruido con lo que diga la fachada (personajes, estadio, balón,
     * nombres y HUD). Si el dominio lo rechaza, muestra su mensaje y no cambia de pantalla.
     * @param parent componente sobre el que se centran los diálogos
     */
    public void openSavedMatch(Component parent) {
        File file = MatchFileChooser.chooseOpenFile(parent);
        if (file == null) {
            return;
        }
        if (domain.getCurrentMatch() != null && !domain.isMatchOver()) {
            int option = JOptionPane.showConfirmDialog(parent,
                    "Se perderá el partido actual. ¿Abrir el archivo?", "Abrir partido",
                    JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (option != JOptionPane.YES_OPTION) {
                return;
            }
        }
        try {
            domain.openMatch(file.getPath());
        } catch (DOPOSoccerException e) {
            JOptionPane.showMessageDialog(parent, e.getMessage(), "Abrir partido", JOptionPane.WARNING_MESSAGE);
            return;
        }
        showMatch();
    }

    /**
     * Al terminar un partido (por el marcador, el reloj o una rendición): muestra el resultado
     * con el ganador, el marcador y las monedas ganadas, ya pagadas en el perfil.
     */
    public void showMatchResult() {
        stopMatchLoop();
        refresh();
        pnlMatchResult.prepareResult();
        showScreen(MATCH_RESULT);
    }

    /** Al terminar un partido: vuelve al menú con las monedas y victorias del perfil ya actualizadas. */
    public void returnToMenuAfterMatch() {
        stopMatchLoop();
        refresh();
        showScreen(MENU);
    }

    /** Actualiza las vistas con el estado actual del dominio. */
    public void refresh() {
        Profile profile = domain.getActiveProfile();
        pnlMenu.updateProfileHeader(profile.getUsername(), profile.getCoins(), profile.getWins(),
                profile.getWinStreak());
        pnlMatch.updateHUD();
        pnlMatch.repaint();
    }

    /**
     * @return tamaño del área de contenido cuando la ventana mide {@link #BASE_WIDTH} ×
     *         {@link #BASE_HEIGHT}, es decir, sin los bordes de la ventana que contiene a
     *         {@code component}. Las pantallas lo usan como tamaño lógico de su diseño.
     */
    public static Dimension baseContentSize(Component component) {
        Window window = SwingUtilities.getWindowAncestor(component);
        Insets insets = window != null ? window.getInsets() : new Insets(0, 0, 0, 0);
        return new Dimension(BASE_WIDTH - insets.left - insets.right, BASE_HEIGHT - insets.top - insets.bottom);
    }

    public HeadSoccer getDomain() {
        return domain;
    }

    /**
     * Manejador de las excepciones que nadie atrapó, en cualquier hilo (incluidos el de Swing y el
     * Timer del partido, que corre en él): deja el detalle en el log y muestra al usuario solo
     * {@link DOPOSoccerException#UNEXPECTED_ERROR}.
     */
    private static void handleUncaught(Thread thread, Throwable error) {
        Log.record("Error inesperado (hilo " + thread.getName() + ")", error);
        if (showingUnexpectedError) {
            return;
        }
        showingUnexpectedError = true;
        Runnable dialog = () -> {
            try {
                JOptionPane.showMessageDialog(null, DOPOSoccerException.UNEXPECTED_ERROR, "Error",
                        JOptionPane.ERROR_MESSAGE);
            } finally {
                showingUnexpectedError = false;
            }
        };
        if (SwingUtilities.isEventDispatchThread()) {
            dialog.run();
        } else {
            SwingUtilities.invokeLater(dialog);
        }
    }

    public static void main(String[] args) {
        // Antes que todo lo demás, para que quede registrado cualquier fallo del arranque.
        Log.useLogFile(ImageLoader.projectFile(LOG_FILE).getPath());
        Thread.setDefaultUncaughtExceptionHandler(HeadSoccerGUI::handleUncaught);
        SwingUtilities.invokeLater(() -> {
            HeadSoccerGUI gui = new HeadSoccerGUI();
            gui.refresh();
            gui.setVisible(true);
        });
    }
}
