package presentation;

import domain.HeadSoccer;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/**
 * Selección de país (el país define el tiro de poder), entre la selección de personaje y la de
 * jugadores. Funciona por turnos, como {@link CharacterSelectPanel}: entre dos jugadores, primero
 * el Jugador 1 y luego el Jugador 2 en la misma pantalla; contra la máquina, un solo turno (el país
 * de la máquina lo sortea el dominio). Ambos pueden elegir el mismo país: en el turno 2 la tarjeta
 * del Jugador 1 lleva la etiqueta "J1", pero se puede elegir. El Jugador 1 empieza con su país
 * favorito del perfil.
 */
public class CountrySelectPanel extends BackgroundPanel {

    private static final long serialVersionUID = 1L;

    /** Fondo "POWERS OF EACH COUNTRY / KNOW YOUR POWER"; si cambia la imagen, solo se cambia aquí. */
    private static final String BACKGROUND_IMAGE = "Imagen_Capa_4_1";

    /*
     * Zonas medidas como fracción del ancho/alto de la imagen; son las mismas de
     * CharacterSelectPanel, porque Imagen_Capa_4_1 tiene el mismo marco que Imagen_Capa_4: la
     * cuadrícula en el área verde, debajo del rótulo, y el turno en la barra oscura inferior.
     */
    private static final double GRID_LEFT = 0.07;
    private static final double GRID_RIGHT = 0.93;
    private static final double GRID_TOP = 0.31;
    private static final double GRID_BOTTOM = 0.77;
    private static final int GRID_COLUMNS = 3;
    private static final double TURN_LEFT = 0.345;
    private static final double TURN_RIGHT = 0.66;
    private static final double TURN_TOP = 0.81;
    private static final double TURN_BOTTOM = 0.865;

    private static final int BUTTON_HEIGHT = 50;
    private static final int BACK_BUTTON_WIDTH = 184;
    private static final int NEXT_BUTTON_WIDTH = 248;
    private static final String BADGE_P1 = "J1";

    private final HeadSoccerGUI gui;
    /** Configuración del menú y personajes elegidos; se pasan tal cual a la selección de jugadores. */
    private String modality = HeadSoccer.MODALITY_PVP;
    private String matchType = HeadSoccer.MATCH_BY_TIME;
    private String characterP1;
    private String characterP2;
    /** 1 o 2: jugador que está eligiendo. */
    private int turn = 1;
    private String countryP1 = HeadSoccer.DEFAULT_PLAYER1_COUNTRY;
    private String countryP2 = HeadSoccer.DEFAULT_PLAYER2_COUNTRY;
    /** Usuario cuyo país favorito ya se preseleccionó (para no pisar lo que elija después). */
    private String loadedProfileName;

    private JPanel pnlGrid;
    private final List<CountryCard> cards = new ArrayList<>();
    private JLabel lblTurn;
    private JButton btnBack;
    private JButton btnNext;

    public CountrySelectPanel(HeadSoccerGUI gui) {
        super(BACKGROUND_IMAGE);
        this.gui = gui;
        prepareElements();
        prepareActions();
    }

    public void prepareElements() {
        setLayout(null);
        int rows = (HeadSoccer.COUNTRIES.length + GRID_COLUMNS - 1) / GRID_COLUMNS;
        pnlGrid = new JPanel(new GridLayout(rows, GRID_COLUMNS, Theme.SPACE_16, Theme.SPACE_8));
        pnlGrid.setOpaque(false);
        for (String country : HeadSoccer.COUNTRIES) {
            CountryCard card = new CountryCard(country, this::selectCountry);
            cards.add(card);
            pnlGrid.add(card);
        }
        lblTurn = new ShadowLabel("", Theme.SECTION, Theme.TEXT_ON_DARK, SwingConstants.CENTER);
        btnBack = new ArcadeButton("Volver");
        btnNext = new ArcadeButton("Siguiente");
        add(pnlGrid);
        add(lblTurn);
        add(btnBack);
        add(btnNext);
        // Los íconos se cargan en segundo plano; las tarjetas se repintan al terminar.
        PowerIcons.preload(pnlGrid::repaint);
    }

    public void prepareActions() {
        btnBack.addActionListener(e -> goBack());
        btnNext.addActionListener(e -> confirmTurn());
    }

    /**
     * Empieza en el turno del Jugador 1 con la configuración del menú y los personajes elegidos.
     * Conserva los países elegidos la vez anterior; el del Jugador 1 arranca en su país favorito
     * (una vez por usuario registrado).
     * @param player2CharacterId personaje del Jugador 2; null contra la máquina
     */
    public void prepareSelection(String modality, String matchType, String player1CharacterId,
            String player2CharacterId) {
        this.modality = modality;
        this.matchType = matchType;
        this.characterP1 = player1CharacterId;
        this.characterP2 = player2CharacterId;
        String username = gui.getDomain().getActiveProfile().getUsername();
        if (!username.equals(loadedProfileName)) {
            countryP1 = gui.getDomain().getActiveProfile().getCountry();
            loadedProfileName = username;
        }
        showTurn(1);
    }

    /** Vuelve desde la selección de jugadores al último turno, sin perder lo elegido. */
    public void resumeLastTurn() {
        showTurn(isAgainstMachine() ? 1 : 2);
    }

    private boolean isAgainstMachine() {
        return HeadSoccer.MODALITY_PVM.equals(modality);
    }

    /** "Volver": del turno 2 al 1; del turno 1 a la selección de personaje (a su último turno). */
    private void goBack() {
        if (turn == 2) {
            showTurn(1);
        } else {
            gui.backToCharacterSelect();
        }
    }

    /** Confirma el turno: pasa al del Jugador 2 o, en el último, a la selección de jugadores. */
    private void confirmTurn() {
        if (!isAgainstMachine() && turn == 1) {
            showTurn(2);
            return;
        }
        gui.showPlayerSelect(modality, matchType, characterP1, isAgainstMachine() ? null : characterP2,
                countryP1, isAgainstMachine() ? null : countryP2);
    }

    /** Muestra el turno: texto de la barra, botón y la etiqueta "J1" en el turno del Jugador 2. */
    private void showTurn(int newTurn) {
        turn = newTurn;
        if (isAgainstMachine()) {
            lblTurn.setText("Elige tu país");
            lblTurn.setForeground(Theme.PLAYER_ONE);
            btnNext.setText("Confirmar");
        } else if (turn == 1) {
            lblTurn.setText("Jugador 1: elige tu país");
            lblTurn.setForeground(Theme.PLAYER_ONE);
            btnNext.setText("Siguiente");
        } else {
            lblTurn.setText("Jugador 2: elige tu país");
            lblTurn.setForeground(Theme.PLAYER_TWO);
            btnNext.setText("Confirmar");
        }
        for (CountryCard card : cards) {
            card.setBadge(turn == 2 && card.getCountry().equals(countryP1) ? BADGE_P1 : null);
        }
        selectCountry(turn == 1 ? countryP1 : countryP2);
    }

    /** Marca la tarjeta del país como elegida por el jugador del turno. */
    private void selectCountry(String country) {
        if (turn == 1) {
            countryP1 = country;
        } else {
            countryP2 = country;
        }
        for (CountryCard card : cards) {
            card.setSelected(card.getCountry().equals(country));
        }
    }

    /** Cuadrícula en el área verde, turno en la barra oscura y botones en las esquinas inferiores. */
    @Override
    public void doLayout() {
        int w = getWidth();
        int h = getHeight();
        int gridX = (int) Math.round(w * GRID_LEFT);
        int gridY = (int) Math.round(h * GRID_TOP);
        pnlGrid.setBounds(gridX, gridY, (int) Math.round(w * GRID_RIGHT) - gridX,
                (int) Math.round(h * GRID_BOTTOM) - gridY);

        int turnX = (int) Math.round(w * TURN_LEFT);
        int turnY = (int) Math.round(h * TURN_TOP);
        lblTurn.setBounds(turnX, turnY, (int) Math.round(w * TURN_RIGHT) - turnX,
                (int) Math.round(h * TURN_BOTTOM) - turnY);

        int margin = scaled(Theme.SPACE_16);
        int buttonHeight = scaled(BUTTON_HEIGHT);
        int nextWidth = scaled(NEXT_BUTTON_WIDTH);
        int buttonY = h - margin - buttonHeight;
        btnBack.setBounds(margin, buttonY, scaled(BACK_BUTTON_WIDTH), buttonHeight);
        btnNext.setBounds(w - margin - nextWidth, buttonY, nextWidth, buttonHeight);
        scaleButtonText(btnBack, btnNext);
    }
}
