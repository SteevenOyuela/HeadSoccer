package presentation;

import domain.HeadSoccer;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/**
 * Menú principal: perfil, tipo de partido y accesos. La modalidad se elige con los botones
 * "Jugador vs Jugador" y "Jugador vs Máquina", que llevan a la selección de personaje.
 * El contenido se ubica dentro del recuadro azul de la imagen de fondo.
 */
public class MenuPanel extends BackgroundPanel {

    private static final String BACKGROUND_IMAGE = "Imagen_Capa_2";

    /*
     * Recuadro oscuro medido sobre Imagen_Capa_2 (debajo del rótulo "Main Menu" y dentro del
     * marco verde), como fracción del ancho/alto de la imagen
     * (la imagen se escala al panel, por lo que las fracciones se conservan).
     */
    private static final double BOX_LEFT = 0.239;
    private static final double BOX_TOP = 0.245;
    private static final double BOX_RIGHT = 0.822;
    private static final double BOX_BOTTOM = 0.840;

    private static final int BUTTON_HEIGHT = 50;
    private static final int EXIT_BUTTON_WIDTH = 136;
    private static final int COMBO_HEIGHT = 32;

    private final HeadSoccerGUI gui;

    private JPanel pnlContent;
    private ProfileHeaderPanel pnlProfileInfo;
    private JComboBox<String> cmbMatchType;
    private JButton btnPlayerVsPlayer;
    private JButton btnPlayerVsMachine;
    private JButton btnShop;
    private JButton btnInventory;
    private JButton btnExit;

    public MenuPanel(HeadSoccerGUI gui) {
        super(BACKGROUND_IMAGE);
        this.gui = gui;
        prepareElements();
        prepareActions();
    }

    public void prepareElements() {
        setLayout(null);

        pnlContent = new JPanel(new BorderLayout(0, Theme.SPACE_16));
        pnlContent.setOpaque(false);
        pnlContent.setBorder(BorderFactory.createEmptyBorder(
                Theme.SPACE_16, Theme.SPACE_24, Theme.SPACE_16, Theme.SPACE_24));

        pnlProfileInfo = new ProfileHeaderPanel();
        pnlContent.add(pnlProfileInfo, BorderLayout.NORTH);

        // Tipo de partido a todo el ancho: la duración o la meta de goles se eligen al configurar a los jugadores.
        cmbMatchType = new JComboBox<>(new String[] { HeadSoccer.MATCH_BY_TIME, HeadSoccer.MATCH_BY_GOALS });
        styleCombo(cmbMatchType);
        JPanel pnlConfig = new JPanel(new GridLayout(2, 1, 0, Theme.SPACE_8));
        pnlConfig.setOpaque(false);
        pnlConfig.add(sectionLabel("Tipo de partida"));
        pnlConfig.add(cmbMatchType);

        // GridBagLayout centra la configuración respetando su altura preferida.
        JPanel pnlCenter = new JPanel(new GridBagLayout());
        pnlCenter.setOpaque(false);
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.weightx = 1;
        pnlCenter.add(pnlConfig, constraints);
        pnlContent.add(pnlCenter, BorderLayout.CENTER);

        btnPlayerVsPlayer = new ArcadeButton("Jugador vs Jugador");
        btnPlayerVsMachine = new ArcadeButton("Jugador vs Máquina");
        btnShop = new ArcadeButton("Tienda");
        btnInventory = new ArcadeButton("Inventario");
        for (JButton button : new JButton[] { btnPlayerVsPlayer, btnPlayerVsMachine, btnShop, btnInventory }) {
            button.setPreferredSize(new Dimension(0, BUTTON_HEIGHT));
        }

        JPanel pnlModes = new JPanel(new GridLayout(1, 2, Theme.SPACE_16, 0));
        pnlModes.setOpaque(false);
        pnlModes.add(btnPlayerVsPlayer);
        pnlModes.add(btnPlayerVsMachine);

        JPanel pnlStore = new JPanel(new GridLayout(1, 2, Theme.SPACE_16, 0));
        pnlStore.setOpaque(false);
        pnlStore.add(btnShop);
        pnlStore.add(btnInventory);

        JPanel pnlActions = new JPanel(new GridLayout(2, 1, 0, Theme.SPACE_16));
        pnlActions.setOpaque(false);
        pnlActions.add(pnlModes);
        pnlActions.add(pnlStore);
        pnlContent.add(pnlActions, BorderLayout.SOUTH);

        add(pnlContent);

        // Fuera del recuadro azul, anclado a la esquina inferior derecha (ver doLayout).
        btnExit = new ArcadeButton("Exit");
        add(btnExit);
    }

    public void prepareActions() {
        btnPlayerVsPlayer.addActionListener(e -> openCharacterSelect(HeadSoccer.MODALITY_PVP));
        btnPlayerVsMachine.addActionListener(e -> openCharacterSelect(HeadSoccer.MODALITY_PVM));
        btnShop.addActionListener(e -> gui.showShop(HeadSoccerGUI.MENU));
        btnInventory.addActionListener(e -> gui.showInventory());
        btnExit.addActionListener(e -> gui.requestExit());
    }

    /** Ubica el contenido sobre el recuadro azul del fondo, sea cual sea el tamaño del panel. */
    @Override
    public void doLayout() {
        int x = (int) Math.round(getWidth() * BOX_LEFT);
        int y = (int) Math.round(getHeight() * BOX_TOP);
        int width = (int) Math.round(getWidth() * BOX_RIGHT) - x;
        int height = (int) Math.round(getHeight() * BOX_BOTTOM) - y;
        // Los botones del recuadro crecen con la ventana; solo se tocan si cambia la medida.
        int buttonHeight = scaled(BUTTON_HEIGHT);
        for (JButton button : new JButton[] { btnPlayerVsPlayer, btnPlayerVsMachine, btnShop, btnInventory }) {
            if (button.getPreferredSize().height != buttonHeight) {
                button.setPreferredSize(new Dimension(0, buttonHeight));
                button.invalidate();
            }
        }
        pnlContent.setBounds(x, y, width, height);
        // Margen de 8 px: con 16 el botón se monta sobre el marco verde del menú.
        int margin = scaled(Theme.SPACE_8);
        int exitWidth = scaled(EXIT_BUTTON_WIDTH);
        btnExit.setBounds(getWidth() - margin - exitWidth, getHeight() - margin - buttonHeight,
                exitWidth, buttonHeight);
        scaleButtonText(btnPlayerVsPlayer, btnPlayerVsMachine,
                btnShop, btnInventory, btnExit);
    }

    /** Pasa a la selección de personaje con la modalidad del botón y el tipo de partido elegido. */
    private void openCharacterSelect(String modality) {
        gui.showCharacterSelect(modality, (String) cmbMatchType.getSelectedItem());
    }

    /** Muestra el perfil del usuario registrado: nombre, monedas, victorias totales y racha. */
    public void updateProfileHeader(String username, int coins, int wins, int winStreak) {
        pnlProfileInfo.updateData(username, coins, wins, winStreak);
    }

    /** Título de sección con la misma escala que el perfil y una sombra suave para leerse sobre el fondo. */
    private static JLabel sectionLabel(String text) {
        return new ShadowLabel(text, Theme.SECTION, Theme.TEXT_ON_DARK, SwingConstants.LEFT);
    }

    private static void styleCombo(JComboBox<String> combo) {
        combo.setFont(Theme.BODY);
        combo.setBackground(Theme.SURFACE);
        combo.setForeground(Theme.TEXT_ON_LIGHT);
        combo.setFocusable(false);
        combo.setPreferredSize(new Dimension(0, COMBO_HEIGHT));
    }
}
