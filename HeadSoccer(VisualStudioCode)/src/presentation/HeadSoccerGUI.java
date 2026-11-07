package presentation;

import domain.HeadSoccer;
import domain.Profile;
import java.awt.CardLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

/**
 * Ventana principal. Navega entre pantallas usando CardLayout.
 */
public class HeadSoccerGUI extends JFrame {

    public static final String START = "START";
    public static final String REGISTER = "REGISTER";
    public static final String MENU = "MENU";
    public static final String PLAYER_SELECT = "PLAYER_SELECT";
    public static final String STADIUM_SELECT = "STADIUM_SELECT";
    public static final String MATCH = "MATCH";

    private HeadSoccer domain;
    private CardLayout cardLayout;
    private JPanel pnlMainContainer;
    private StartPanel pnlStart;
    private RegisterPanel pnlRegister;
    private MenuPanel pnlMenu;
    private PlayerSelectPanel pnlPlayerSelect;
    private StadiumSelectPanel pnlStadiumSelect;
    private MatchPanel pnlMatch;

    public HeadSoccerGUI() {
        super("DOPOSoccer 2026-2");
        prepareElements();
        prepareActions();
    }

    public void prepareElements() {
        setSize(1024, 640);
        setResizable(false);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);

        domain = new HeadSoccer();

        cardLayout = new CardLayout();
        pnlMainContainer = new JPanel(cardLayout);
        pnlStart = new StartPanel(this);
        pnlRegister = new RegisterPanel(this);
        pnlMenu = new MenuPanel(this);
        pnlPlayerSelect = new PlayerSelectPanel(this);
        pnlStadiumSelect = new StadiumSelectPanel(this);
        pnlMatch = new MatchPanel(this);
        pnlMainContainer.add(pnlStart, START);
        pnlMainContainer.add(pnlRegister, REGISTER);
        pnlMainContainer.add(pnlMenu, MENU);
        pnlMainContainer.add(pnlPlayerSelect, PLAYER_SELECT);
        pnlMainContainer.add(pnlStadiumSelect, STADIUM_SELECT);
        pnlMainContainer.add(pnlMatch, MATCH);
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
    }

    /** Pide confirmación y, si el usuario acepta, cierra la ventana y termina la aplicación. */
    public void requestExit() {
        int option = JOptionPane.showConfirmDialog(this,
                "¿Desea salir de POOBSoccer?", "Salir",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (option == JOptionPane.YES_OPTION) {
            dispose();
            System.exit(0);
        }
    }

    public void showScreen(String screenName) {
        cardLayout.show(pnlMainContainer, screenName);
    }

    /** Muestra el registro del usuario (segunda pantalla, después de la portada). */
    public void showRegister() {
        showScreen(REGISTER);
        pnlRegister.prepareRegistration();
    }

    /**
     * Muestra la selección de jugadores con la modalidad (botón del menú) y el tipo de partido
     * elegidos en el menú.
     */
    public void showPlayerSelect(String modality, String matchType) {
        showScreen(PLAYER_SELECT);
        pnlPlayerSelect.prepareSelection(modality, matchType);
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

    /** Detiene el bucle de juego si está activo (por ejemplo, al volver al menú). */
    public void stopMatchLoop() {
        pnlMatch.stopMatchLoop();
    }

    /** Muestra el partido recién creado en el dominio (con el estadio elegido) y arranca el bucle. */
    public void showMatch() {
        refresh();
        showScreen(MATCH);
        pnlMatch.startMatchLoop();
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

    public HeadSoccer getDomain() {
        return domain;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            HeadSoccerGUI gui = new HeadSoccerGUI();
            gui.refresh();
            gui.setVisible(true);
        });
    }
}
