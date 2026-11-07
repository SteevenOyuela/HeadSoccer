package presentation;

import domain.DOPOSoccerException;
import domain.HeadSoccer;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/**
 * Selección de estadio: último paso antes del partido. Muestra el catálogo de estadios del
 * dominio en una cuadrícula de tarjetas; el usuario elige uno y el balón del partido, y pulsa
 * "Iniciar Partida".
 */
public class StadiumSelectPanel extends BackgroundPanel {

    private static final String BACKGROUND_IMAGE = "Imagen_Capa_5";

    /*
     * Área verde libre de Imagen_Capa_5 (debajo del rótulo "Choose your arena"), como fracción
     * del ancho/alto de la imagen; la imagen se escala al panel, así que las fracciones se conservan.
     */
    private static final double GRID_LEFT = 0.075;
    private static final double GRID_RIGHT = 0.925;
    private static final double GRID_TOP = 0.305;
    private static final double GRID_BOTTOM = 0.775;
    private static final int GRID_COLUMNS = 4;

    private static final int BUTTON_HEIGHT = 50;
    private static final int BACK_BUTTON_WIDTH = 184;
    private static final int START_BUTTON_WIDTH = 248;
    /** Selector del balón, entre el estadio elegido y "Iniciar Partida". */
    private static final int BALL_LABEL_WIDTH = 64;
    private static final int BALL_COMBO_WIDTH = 144;

    private final HeadSoccerGUI gui;
    /** Configuración traída desde la selección de jugadores. */
    private MatchSetup setup;
    private StadiumBackground selectedStadium;

    private JPanel pnlGrid;
    private final List<StadiumCard> stadiumCards = new ArrayList<>();
    private JLabel lblSelectedStadium;
    private JLabel lblBallType;
    private JComboBox<String> cmbBallType;
    private JButton btnBack;
    private JButton btnStart;

    public StadiumSelectPanel(HeadSoccerGUI gui) {
        super(BACKGROUND_IMAGE);
        this.gui = gui;
        prepareElements();
        prepareActions();
    }

    public void prepareElements() {
        setLayout(null);

        String[] stadiumNames = gui.getDomain().getAvailableStadiumNames();
        int rows = (stadiumNames.length + GRID_COLUMNS - 1) / GRID_COLUMNS;
        pnlGrid = new JPanel(new GridLayout(rows, GRID_COLUMNS, Theme.SPACE_16, Theme.SPACE_16));
        pnlGrid.setOpaque(false);
        for (String name : stadiumNames) {
            StadiumCard card = new StadiumCard(StadiumBackground.byStadiumName(name), this::selectStadium);
            stadiumCards.add(card);
            pnlGrid.add(card);
        }

        lblSelectedStadium = new ShadowLabel("", Theme.SUBTITLE, Theme.TEXT_ON_DARK, SwingConstants.CENTER);
        lblBallType = new ShadowLabel("Balón", Theme.SECTION, Theme.TEXT_ON_DARK, SwingConstants.RIGHT);
        cmbBallType = FormFields.styledCombo(new JComboBox<>(HeadSoccer.BALL_TYPES));
        cmbBallType.setSelectedItem(HeadSoccer.DEFAULT_BALL_TYPE);
        cmbBallType.setToolTipText("Clásico: rebote normal · Baloncesto: más pesado y rebota más · "
                + "Bomba: explota a los 10 s y aturde a quien esté cerca");
        btnBack = new ArcadeButton("Volver");
        btnStart = new ArcadeButton("Iniciar Partida");

        add(pnlGrid);
        add(lblSelectedStadium);
        add(lblBallType);
        add(cmbBallType);
        add(btnBack);
        add(btnStart);

        selectStadium(stadiumCards.get(0).getStadium());
    }

    public void prepareActions() {
        btnBack.addActionListener(e -> gui.backToPlayerSelect());
        btnStart.addActionListener(e -> startMatch());
    }

    /** Recibe la configuración de los jugadores; conserva el estadio elegido la vez anterior. */
    public void prepareSelection(MatchSetup setup) {
        this.setup = setup;
    }

    private void selectStadium(StadiumBackground stadium) {
        selectedStadium = stadium;
        for (StadiumCard card : stadiumCards) {
            card.setSelected(card.getStadium() == stadium);
        }
        lblSelectedStadium.setText("Estadio: " + stadium.getStadiumName());
    }

    /** Crea el partido en el dominio con toda la configuración y el estadio elegido, y lo muestra. */
    private void startMatch() {
        try {
            gui.getDomain().createNewMatch(setup.getModality(), setup.getAIProfile(), setup.getMatchType(),
                    setup.getTargetValue(), setup.getPlayer1Name(), setup.getPlayer1Country(),
                    setup.getPlayer2Name(), setup.getPlayer2Country(), selectedStadium.getStadiumName(),
                    (String) cmbBallType.getSelectedItem());
            gui.showMatch();
        } catch (DOPOSoccerException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error de Configuración", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** Cuadrícula en el área verde; botones en las esquinas y el estadio elegido entre ellos. */
    @Override
    public void doLayout() {
        int w = getWidth();
        int h = getHeight();
        int gridX = (int) Math.round(w * GRID_LEFT);
        int gridY = (int) Math.round(h * GRID_TOP);
        pnlGrid.setBounds(gridX, gridY, (int) Math.round(w * GRID_RIGHT) - gridX,
                (int) Math.round(h * GRID_BOTTOM) - gridY);

        int buttonY = h - Theme.SPACE_16 - BUTTON_HEIGHT;
        btnBack.setBounds(Theme.SPACE_16, buttonY, BACK_BUTTON_WIDTH, BUTTON_HEIGHT);
        btnStart.setBounds(w - Theme.SPACE_16 - START_BUTTON_WIDTH, buttonY, START_BUTTON_WIDTH, BUTTON_HEIGHT);
        int comboX = w - Theme.SPACE_16 - START_BUTTON_WIDTH - Theme.SPACE_16 - BALL_COMBO_WIDTH;
        cmbBallType.setBounds(comboX, buttonY + (BUTTON_HEIGHT - FormFields.FIELD_HEIGHT) / 2,
                BALL_COMBO_WIDTH, FormFields.FIELD_HEIGHT);
        int ballLabelX = comboX - Theme.SPACE_8 - BALL_LABEL_WIDTH;
        lblBallType.setBounds(ballLabelX, buttonY, BALL_LABEL_WIDTH, BUTTON_HEIGHT);
        int labelX = Theme.SPACE_16 + BACK_BUTTON_WIDTH + Theme.SPACE_16;
        lblSelectedStadium.setBounds(labelX, buttonY, ballLabelX - Theme.SPACE_16 - labelX, BUTTON_HEIGHT);
    }
}
