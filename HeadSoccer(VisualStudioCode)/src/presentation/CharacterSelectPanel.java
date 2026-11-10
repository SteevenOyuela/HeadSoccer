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
 * Selección de personaje, por turnos en la misma pantalla: primero el Jugador 1 y luego el
 * Jugador 2. En el turno del Jugador 2 la tarjeta que eligió el Jugador 1 queda marcada "J1" y no
 * se puede elegir, para que ambos no se vean iguales en la cancha. Al confirmar el segundo turno
 * se pasa a la selección de jugadores. Contra la máquina solo hay un turno (el del Jugador 1):
 * el dominio sortea el personaje de la máquina.
 */
public class CharacterSelectPanel extends BackgroundPanel {

    private static final String BACKGROUND_IMAGE = "Imagen_Capa_4";

    /*
     * Zonas medidas sobre Imagen_Capa_4_1 como fracción del ancho/alto de la imagen (la imagen se
     * escala al panel, así que las fracciones se conservan): la cuadrícula va en el área verde,
     * debajo del rótulo "CHOOSE YOUR PLAYER", y el turno en la barra oscura inferior.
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
    private static final String LOCK_LABEL_P1 = "J1";

    private final HeadSoccerGUI gui;
    /** Configuración elegida en el menú; se pasa tal cual a la selección de jugadores. */
    private String modality = HeadSoccer.MODALITY_PVP;
    private String matchType = HeadSoccer.MATCH_BY_TIME;
    /** 1 o 2: jugador que está eligiendo. */
    private int turn = 1;
    private CharacterSkin characterP1;
    private CharacterSkin characterP2;

    private JPanel pnlGrid;
    private final List<CharacterCard> cards = new ArrayList<>();
    private JLabel lblTurn;
    private JButton btnBack;
    private JButton btnNext;

    public CharacterSelectPanel(HeadSoccerGUI gui) {
        super(BACKGROUND_IMAGE);
        this.gui = gui;
        prepareElements();
        prepareActions();
    }

    public void prepareElements() {
        setLayout(null);

        CharacterSkin[] skins = CharacterSkin.values();
        int rows = (skins.length + GRID_COLUMNS - 1) / GRID_COLUMNS;
        pnlGrid = new JPanel(new GridLayout(rows, GRID_COLUMNS, Theme.SPACE_16, Theme.SPACE_16));
        pnlGrid.setOpaque(false);
        for (CharacterSkin skin : skins) {
            CharacterCard card = new CharacterCard(skin, this::selectCharacter);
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

        // Las seis imágenes idle se cargan en segundo plano; las tarjetas se repintan al terminar.
        CharacterImages.preloadPortraits(pnlGrid::repaint);
    }

    public void prepareActions() {
        btnBack.addActionListener(e -> goBack());
        btnNext.addActionListener(e -> confirmTurn());
    }

    /**
     * Empieza la selección en el turno del Jugador 1 con la modalidad y el tipo de partido del
     * menú. Conserva los personajes elegidos la vez anterior.
     */
    public void prepareSelection(String modality, String matchType) {
        this.modality = modality;
        this.matchType = matchType;
        showTurn(1);
    }

    /**
     * Vuelve desde la selección de jugadores al último turno (el del Jugador 2, o el único turno
     * contra la máquina), sin perder lo elegido.
     */
    public void resumeLastTurn() {
        showTurn(isAgainstMachine() ? 1 : 2);
    }

    private boolean isAgainstMachine() {
        return HeadSoccer.MODALITY_PVM.equals(modality);
    }

    /** "Volver": del turno 2 al turno 1; del turno 1 al menú (deteniendo el partido si quedó activo). */
    private void goBack() {
        if (turn == 2) {
            showTurn(1);
        } else {
            gui.stopMatchLoop();
            gui.showScreen(HeadSoccerGUI.MENU);
        }
    }

    /**
     * Confirma el turno: entre dos jugadores, el Jugador 1 pasa el turno y el Jugador 2 pasa a la
     * selección de jugadores; contra la máquina, el Jugador 1 pasa directamente (sin personaje
     * para la máquina, que lo sortea el dominio).
     */
    private void confirmTurn() {
        if (isAgainstMachine()) {
            CharacterImages.preloadFrames(characterP1);
            gui.showPlayerSelect(modality, matchType, characterP1.getCharacterId(), null);
            return;
        }
        if (turn == 1) {
            showTurn(2);
            return;
        }
        CharacterImages.preloadFrames(characterP1, characterP2);
        gui.showPlayerSelect(modality, matchType, characterP1.getCharacterId(), characterP2.getCharacterId());
    }

    /**
     * Muestra el turno: texto de la barra, botón Siguiente/Confirmar, tarjeta bloqueada "J1" en el
     * segundo turno y la tarjeta elegida (si no hay una válida, la primera disponible).
     */
    private void showTurn(int newTurn) {
        turn = newTurn;
        if (turn == 1) {
            lblTurn.setText("Jugador 1: elige tu personaje");
            lblTurn.setForeground(Theme.PLAYER_ONE);
            btnNext.setText(isAgainstMachine() ? "Confirmar" : "Siguiente");
        } else {
            lblTurn.setText("Jugador 2: elige tu personaje");
            lblTurn.setForeground(Theme.PLAYER_TWO);
            btnNext.setText("Confirmar");
        }
        for (CharacterCard card : cards) {
            card.setLocked(turn == 2 && card.getSkin() == characterP1 ? LOCK_LABEL_P1 : null);
        }
        CharacterSkin current = turn == 1 ? characterP1 : characterP2;
        if (current == null || (turn == 2 && current == characterP1)) {
            current = firstAvailable();
        }
        selectCharacter(current);
    }

    private CharacterSkin firstAvailable() {
        for (CharacterCard card : cards) {
            if (!card.isLocked()) {
                return card.getSkin();
            }
        }
        return cards.get(0).getSkin();
    }

    /** Marca la tarjeta del personaje como elegida por el jugador del turno. */
    private void selectCharacter(CharacterSkin skin) {
        if (turn == 1) {
            characterP1 = skin;
        } else {
            characterP2 = skin;
        }
        for (CharacterCard card : cards) {
            card.setSelected(card.getSkin() == skin);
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
