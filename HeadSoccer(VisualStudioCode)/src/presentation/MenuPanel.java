package presentation;

import domain.HeadSoccer;
import domain.POOBSoccerException;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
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

/**
    * Menú principal: perfil, selección de modalidad/tipo de partido y accesos.
    * El contenido se ubica dentro del recuadro azul de la imagen de fondo.
    */
public class MenuPanel extends BackgroundPanel {

    private static final String BACKGROUND_IMAGE = "Imagen_Capa_2";

    public static final String MODALITY_PVP = "PvsP";
    public static final String MODALITY_PVM = "PvsM";
    public static final String MODALITY_MVM = "MvsM";
    public static final String MODALITY_IN_PROGRESS = "Esta modalidad se encuentra en proceso de creación";

    /*
        * Recuadro azul medido sobre Imagen_Capa_2, como fracción del ancho/alto de la imagen
        * (la imagen se escala al panel, por lo que las fracciones se conservan).
        */
    private static final double BOX_LEFT = 0.250;
    private static final double BOX_TOP = 0.318;
    private static final double BOX_RIGHT = 0.814;
    private static final double BOX_BOTTOM = 0.875;

    private static final int BUTTON_HEIGHT = 50; // Aumentado para los ArcadeButtons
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
    }

    public void prepareActions() {
        cmbModality.addItemListener(e -> {
            if (e.getStateChange() == ItemEvent.SELECTED) {
                ensureAvailableModality();
            }
        });
        btnCasual.addActionListener(e -> startCasualMatch());
    }

    /** Ubica el contenido sobre el recuadro azul del fondo, sea cual sea el tamaño del panel. */
    @Override
    public void doLayout() {
        int x = (int) Math.round(getWidth() * BOX_LEFT);
        int y = (int) Math.round(getHeight() * BOX_TOP);
        int width = (int) Math.round(getWidth() * BOX_RIGHT) - x;
        int height = (int) Math.round(getHeight() * BOX_BOTTOM) - y;
        pnlContent.setBounds(x, y, width, height);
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

    private void startCasualMatch() {
        if (!ensureAvailableModality()) {
            return;
        }
        try {
            gui.getDomain().createNewMatch((String) cmbModality.getSelectedItem(),
                    (String) cmbMatchType.getSelectedItem(), HeadSoccer.DEFAULT_STADIUM);
            gui.refresh();
            gui.showScreen(HeadSoccerGUI.MATCH);
        } catch (POOBSoccerException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "POOBSoccer", JOptionPane.ERROR_MESSAGE);
        }
    }

    public void updateProfileHeader(String username, int coins, int wins) {
        pnlProfileInfo.updateData(username, coins, wins);
    }

    /** Título de sección con la misma escala que el perfil y una sombra suave para leerse sobre el fondo. */
    private static JLabel sectionLabel(String text) {
        JLabel label = new JLabel(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setFont(getFont());
                FontMetrics metrics = g2.getFontMetrics();
                int baseline = (getHeight() - metrics.getHeight()) / 2 + metrics.getAscent();
                g2.setColor(Theme.TEXT_SHADOW);
                g2.drawString(getText(), 1, baseline + 1);
                g2.setColor(getForeground());
                g2.drawString(getText(), 0, baseline);
                g2.dispose();
            }
        };
        label.setFont(Theme.SECTION);
        label.setForeground(Theme.TEXT_ON_DARK);
        return label;
    }

    private static void styleCombo(JComboBox<String> combo) {
        combo.setFont(Theme.BODY);
        combo.setBackground(Theme.SURFACE);
        combo.setForeground(Theme.TEXT_ON_LIGHT);
        combo.setFocusable(false);
        combo.setPreferredSize(new Dimension(0, COMBO_HEIGHT));
    }
}