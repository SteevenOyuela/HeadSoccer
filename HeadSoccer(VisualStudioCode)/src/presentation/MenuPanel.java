package presentation;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.event.ItemEvent;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/**
    * Menú principal: perfil, selección de modalidad/tipo de partido y accesos.
    * El contenido se ubica dentro del recuadro azul de la imagen de fondo.
    */
public class MenuPanel extends BackgroundPanel {

    private static final String BACKGROUND_IMAGE = "Imagen_Capa_2";

    public static final String MODALITY_PVP = "PvsP";
    public static final String MODALITY_PVM = "PvsM";
    public static final String MODALITY_MVM = "MvsM";
    public static final String MODALITY_IN_PROGRESS = "Para acceder a esta modalidad tienes que adquirir una menbresía";

    /*
        * Recuadro azul medido sobre Imagen_Capa_2, como fracción del ancho/alto de la imagen
        * (la imagen se escala al panel, por lo que las fracciones se conservan).
        */
    private static final double BOX_LEFT = 0.250;
    private static final double BOX_TOP = 0.318;
    private static final double BOX_RIGHT = 0.814;
    private static final double BOX_BOTTOM = 0.875;

    private static final int BUTTON_HEIGHT = 50; // Aumentado para los ArcadeButtons
    private static final int EXIT_BUTTON_WIDTH = 136;
    private static final int COMBO_HEIGHT = 32;

    private final HeadSoccerGUI gui;

    private JPanel pnlContent;
    private ProfileHeaderPanel pnlProfileInfo;
    private JComboBox<String> cmbModality;
    private JComboBox<String> cmbMatchType;
    private JButton btnCasual;
    private JButton btnTournament;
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

        cmbModality = new JComboBox<>(new String[] { MODALITY_PVP, MODALITY_PVM, MODALITY_MVM });
        cmbMatchType = new JComboBox<>(new String[] { "Por Tiempo (60s)", "Por Goles", "Supervivencia" });
        styleCombo(cmbModality);
        styleCombo(cmbMatchType);

        JPanel pnlConfig = new JPanel(new GridLayout(2, 2, Theme.SPACE_16, Theme.SPACE_8));
        pnlConfig.setOpaque(false);
        pnlConfig.add(sectionLabel("Modalidad"));
        pnlConfig.add(sectionLabel("Tipo de partido"));
        pnlConfig.add(cmbModality);
        pnlConfig.add(cmbMatchType);

        // GridBagLayout centra la configuración respetando su altura preferida.
        JPanel pnlCenter = new JPanel(new GridBagLayout());
        pnlCenter.setOpaque(false);
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.weightx = 1;
        pnlCenter.add(pnlConfig, constraints);
        pnlContent.add(pnlCenter, BorderLayout.CENTER);

        // Usar ArcadeButton
        btnCasual = new ArcadeButton("Partida Casual");
        btnTournament = new ArcadeButton("Torneo");
        btnShop = new ArcadeButton("Tienda");
        btnInventory = new ArcadeButton("Inventario");
        
        for (JButton button : new JButton[] { btnCasual, btnTournament, btnShop, btnInventory }) {
            button.setPreferredSize(new Dimension(0, BUTTON_HEIGHT));
        }

        JPanel pnlModes = new JPanel(new GridLayout(1, 2, Theme.SPACE_16, 0));
        pnlModes.setOpaque(false);
        pnlModes.add(btnCasual);
        pnlModes.add(btnTournament);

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
        btnExit = new ArcadeButton("Salir");
        add(btnExit);
    }

    public void prepareActions() {
        cmbModality.addItemListener(e -> {
            if (e.getStateChange() == ItemEvent.SELECTED) {
                ensureAvailableModality();
            }
        });
        btnCasual.addActionListener(e -> openPlayerSelect());
        btnExit.addActionListener(e -> gui.requestExit());
    }

    /** Ubica el contenido sobre el recuadro azul del fondo, sea cual sea el tamaño del panel. */
    @Override
    public void doLayout() {
        int x = (int) Math.round(getWidth() * BOX_LEFT);
        int y = (int) Math.round(getHeight() * BOX_TOP);
        int width = (int) Math.round(getWidth() * BOX_RIGHT) - x;
        int height = (int) Math.round(getHeight() * BOX_BOTTOM) - y;
        pnlContent.setBounds(x, y, width, height);
        // Margen de 8 px: con 16 el botón se monta sobre el marco verde del menú.
        btnExit.setBounds(getWidth() - Theme.SPACE_8 - EXIT_BUTTON_WIDTH,
                getHeight() - Theme.SPACE_8 - BUTTON_HEIGHT,
                EXIT_BUTTON_WIDTH, BUTTON_HEIGHT);
    }

    /**
        * Si la modalidad elegida aún no existe, la restablece a PvsP y avisa al usuario.
        *
        * @return {@code true} si la modalidad seleccionada está disponible.
        */
    private boolean ensureAvailableModality() {
        if (MODALITY_PVP.equals(cmbModality.getSelectedItem())) {
            return true;
        }
        cmbModality.setSelectedItem(MODALITY_PVP);
        JOptionPane.showMessageDialog(this, MODALITY_IN_PROGRESS, "POOBSoccer",
                JOptionPane.INFORMATION_MESSAGE);
        return false;
    }

    /**
     * "Partida Casual": pasa a la selección de jugadores con la modalidad y el tipo de partido
     * elegidos aquí. El partido se crea allí, en {@link PlayerSelectPanel#startCasualMatch()}.
     */
    private void openPlayerSelect() {
        if (!ensureAvailableModality()) {
            return;
        }
        gui.showPlayerSelect((String) cmbModality.getSelectedItem(), (String) cmbMatchType.getSelectedItem());
    }

    public void updateProfileHeader(String username, int coins, int wins) {
        pnlProfileInfo.updateData(username, coins, wins);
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