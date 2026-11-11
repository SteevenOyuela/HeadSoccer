package presentation;

import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/**
 * Selección de estadio: último paso antes del partido. Muestra el catálogo de estadios del
 * dominio en una cuadrícula de tarjetas; el usuario elige uno y pulsa "Siguiente" para pasar a los
 * detalles del partido (balón y duración o goles), donde se crea el partido.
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


    private final HeadSoccerGUI gui;
    /** Configuración traída desde la selección de jugadores. */
    private MatchSetup setup;
    private StadiumBackground selectedStadium;

    private JPanel pnlGrid;
    private final List<StadiumCard> stadiumCards = new ArrayList<>();
    private JLabel lblSelectedStadium;
    private JButton btnBack;
    private JButton btnNext;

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

        // Negro sobre el césped claro de la franja inferior.
        lblSelectedStadium = new ShadowLabel("", Theme.SUBTITLE, Theme.TEXT_BLACK, SwingConstants.CENTER);
        btnBack = ArcadeButton.navigation("RETURN");
        btnNext = ArcadeButton.navigation("NEXT");

        add(pnlGrid);
        add(lblSelectedStadium);
        add(btnBack);
        add(btnNext);

        selectStadium(stadiumCards.get(0).getStadium());
    }

    public void prepareActions() {
        btnBack.addActionListener(e -> gui.backToPlayerSelect());
        btnNext.addActionListener(e -> goToMatchSettings());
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

    /** Pasa a los detalles del partido con la configuración y el estadio elegido. */
    private void goToMatchSettings() {
        gui.showMatchSettings(setup.withStadium(selectedStadium.getStadiumName()));
    }

    /** Cuadrícula en el área verde; botones en las esquinas y el estadio elegido centrado. */
    @Override
    public void doLayout() {
        int w = getWidth();
        int h = getHeight();
        int gridX = (int) Math.round(w * GRID_LEFT);
        int gridY = (int) Math.round(h * GRID_TOP);
        pnlGrid.setBounds(gridX, gridY, (int) Math.round(w * GRID_RIGHT) - gridX,
                (int) Math.round(h * GRID_BOTTOM) - gridY);

        layoutNavButtons(btnBack, btnNext);
        // Centrado en la ventana (no entre los botones, que miden distinto).
        int side = navButtonSpan();
        lblSelectedStadium.setBounds(side, navButtonsTop(), w - 2 * side, scaled(ArcadeButton.NAV_BUTTON_HEIGHT));
    }
}
