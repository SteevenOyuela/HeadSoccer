package presentation;

import domain.HeadSoccer;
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
    public static final String MENU = "MENU";
    public static final String PLAYER_SELECT = "PLAYER_SELECT";
    public static final String MATCH = "MATCH";

    private HeadSoccer domain;
    private CardLayout cardLayout;
    private JPanel pnlMainContainer;
    private StartPanel pnlStart;
    private MenuPanel pnlMenu;
    private PlayerSelectPanel pnlPlayerSelect;
    private MatchPanel pnlMatch;

    public HeadSoccerGUI() {
        super("POOBSoccer");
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
        pnlMenu = new MenuPanel(this);
        pnlPlayerSelect = new PlayerSelectPanel(this);
        pnlMatch = new MatchPanel(this);
        pnlMainContainer.add(pnlStart, START);
        pnlMainContainer.add(pnlMenu, MENU);
        pnlMainContainer.add(pnlPlayerSelect, PLAYER_SELECT);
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

    /**
     * Muestra la selección de jugadores de la "Partida Casual" con la modalidad y el tipo de
     * partido elegidos en el menú.
     */
    public void showPlayerSelect(String modality, String matchType) {
        showScreen(PLAYER_SELECT);
        pnlPlayerSelect.prepareSelection(modality, matchType);
    }

    /** Detiene el bucle de juego si está activo (por ejemplo, al volver al menú). */
    public void stopMatchLoop() {
        pnlMatch.stopMatchLoop();
    }

    /** Muestra la pantalla de partido con el siguiente estadio de la rotación. */
    public void showMatch() {
        pnlMatch.nextStadium();
        refresh();
        showScreen(MATCH);
        pnlMatch.startMatchLoop();
    }

    /** Actualiza las vistas con el estado actual del dominio. */
    public void refresh() {
        pnlMenu.updateProfileHeader(domain.getActiveProfile().getUsername(),
                domain.getActiveProfile().getCoins(), domain.getActiveProfile().getWins());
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
