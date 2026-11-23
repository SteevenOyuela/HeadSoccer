package presentation;

import domain.HeadSoccer;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/**
 * Selección de personaje, por turnos en la misma pantalla: primero el Jugador 1 y luego el
 * Jugador 2. En el turno del Jugador 2 la tarjeta que eligió el Jugador 1 queda marcada "J1" y no
 * se puede elegir, para que ambos no se vean iguales en la cancha. Al confirmar el segundo turno
 * se pasa a la selección de país. Contra la máquina solo hay un turno (el del Jugador 1):
 * el dominio sortea el personaje de la máquina.
 * <p>Solo se muestran los personajes del Jugador 1 ({@link HeadSoccer#getSelectableCharacterIds()}),
 * que también son los que puede usar el Jugador 2. Si quedan personajes por comprar, al final hay
 * un espacio "+ Tienda" que abre la tienda; al volver se conserva lo elegido.
 */
public class CharacterSelectPanel extends BackgroundPanel {

    private static final String BACKGROUND_IMAGE = "Imagen_Capa_4";

    /*
     * Zonas medidas sobre Imagen_Capa_4 como fracción del ancho/alto de la imagen (la imagen se
     * escala al panel, así que las fracciones se conservan): la cuadrícula va en el área verde,
     * debajo del rótulo "CHOOSE YOUR PLAYER", y el turno en la barra oscura inferior.
     */
    private static final double GRID_LEFT = 0.07;
    private static final double GRID_RIGHT = 0.93;
    private static final double GRID_TOP = 0.31;
    private static final double GRID_BOTTOM = 0.77;
    private static final int GRID_COLUMNS = 5;
    private static final int GRID_ROWS = 2;
    private static final int GRID_GAP = 12;
    private static final double TURN_LEFT = 0.345;
    private static final double TURN_RIGHT = 0.66;
    private static final double TURN_TOP = 0.81;
    private static final double TURN_BOTTOM = 0.865;

    private static final String LOCK_LABEL_P1 = "J1";

    private final HeadSoccerGUI gui;
    /** Configuración elegida en el menú; se pasa tal cual a la selección de jugadores. */
    private String modality = HeadSoccer.MODALITY_PVP;
    /** 1 o 2: jugador que está eligiendo. */
    private int turn = 1;
    private CharacterSkin characterP1;
    private CharacterSkin characterP2;

    private JPanel pnlGrid;
    /** Tarjeta de cada personaje del catálogo (se muestran solo las del Jugador 1). */
    private final Map<CharacterSkin, CharacterCard> allCards = new LinkedHashMap<>();
    /** Tarjetas que están en la cuadrícula ahora, en orden de catálogo. */
    private final List<CharacterCard> cards = new ArrayList<>();
    private ShopSlotCard shopSlot;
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

        pnlGrid = new JPanel(new GridLayout(GRID_ROWS, GRID_COLUMNS, GRID_GAP, GRID_GAP));
        pnlGrid.setOpaque(false);
        for (CharacterSkin skin : CharacterSkin.values()) {
            allCards.put(skin, new CharacterCard(skin, this::chooseCharacter));
        }
        shopSlot = new ShopSlotCard(() -> gui.showShop(HeadSoccerGUI.CHARACTER_SELECT));

        lblTurn = new ShadowLabel("", Theme.SECTION, Theme.TEXT_ON_DARK, SwingConstants.CENTER);
        btnBack = ArcadeButton.navigation("RETURN");
        btnNext = ArcadeButton.navigation("NEXT");

        add(pnlGrid);
        add(lblTurn);
        add(btnBack);
        add(btnNext);

        // Las imágenes idle se cargan en segundo plano; las tarjetas se repintan al terminar.
        CharacterImages.preloadPortraits(pnlGrid::repaint);
    }

    public void prepareActions() {
        btnBack.addActionListener(e -> goBack());
        btnNext.addActionListener(e -> confirmTurn());
    }

    /**
     * Empieza la selección en el turno del Jugador 1 con la modalidad del menú. Conserva los
     * personajes elegidos la vez anterior.
     */
    public void prepareSelection(String modality) {
        this.modality = modality;
        rebuildGrid();
        showTurn(1);
    }

    /** Vuelve de la tienda al mismo turno, con lo elegido y los personajes recién comprados. */
    public void resumeCurrentTurn() {
        rebuildGrid();
        showTurn(turn);
    }

    /**
     * Pone en la cuadrícula los personajes del Jugador 1 en orden de catálogo y, si aún quedan
     * por comprar, el espacio "+ Tienda" al final; el resto de los espacios queda vacío.
     */
    private void rebuildGrid() {
        pnlGrid.removeAll();
        cards.clear();
        String[] selectable = gui.getDomain().getSelectableCharacterIds();
        for (String id : selectable) {
            CharacterCard card = allCards.get(CharacterSkin.byId(id));
            if (card != null) {
                cards.add(card);
                pnlGrid.add(card);
            }
        }
        int used = cards.size();
        if (selectable.length < HeadSoccer.CHARACTER_IDS.length) {
            pnlGrid.add(shopSlot);
            used++;
        }
        for (int i = used; i < GRID_ROWS * GRID_COLUMNS; i++) {
            JPanel empty = new JPanel();
            empty.setOpaque(false);
            pnlGrid.add(empty);
        }
        pnlGrid.revalidate();
        pnlGrid.repaint();
    }

    /**
     * Vuelve desde la selección de jugadores al último turno (el del Jugador 2, o el único turno
     * contra la máquina), sin perder lo elegido.
     */
    public void resumeLastTurn() {
        rebuildGrid();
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
            gui.showCountrySelect(modality, characterP1.getCharacterId(), null);
            return;
        }
        if (turn == 1) {
            showTurn(2);
            return;
        }
        CharacterImages.preloadFrames(characterP1, characterP2);
        gui.showCountrySelect(modality, characterP1.getCharacterId(), characterP2.getCharacterId());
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
            btnNext.setText("NEXT");
            btnNext.setToolTipText(isAgainstMachine() ? "Confirmar y continuar" : "Siguiente turno");
        } else {
            lblTurn.setText("Jugador 2: elige tu personaje");
            lblTurn.setForeground(Theme.PLAYER_TWO);
            btnNext.setText("NEXT");
            btnNext.setToolTipText("Confirmar y continuar");
        }
        for (CharacterCard card : cards) {
            card.setLocked(turn == 2 && card.getSkin() == characterP1 ? LOCK_LABEL_P1 : null);
        }
        CharacterSkin current = turn == 1 ? characterP1 : characterP2;
        if (current == null || !isShown(current) || (turn == 2 && current == characterP1)) {
            current = firstAvailable();
        }
        selectCharacter(current);
    }

    private boolean isShown(CharacterSkin skin) {
        for (CharacterCard card : cards) {
            if (card.getSkin() == skin) {
                return true;
            }
        }
        return false;
    }

    private CharacterSkin firstAvailable() {
        for (CharacterCard card : cards) {
            if (!card.isLocked()) {
                return card.getSkin();
            }
        }
        return cards.get(0).getSkin();
    }

    /** Clic en una tarjeta: la elige y suena la canción de ese personaje una sola vez. */
    private void chooseCharacter(CharacterSkin skin) {
        selectCharacter(skin);
        MusicPlayer.playSong(skin.getSong());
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
        GridLayout grid = (GridLayout) pnlGrid.getLayout();
        grid.setHgap(scaled(GRID_GAP));
        grid.setVgap(scaled(GRID_GAP));
        pnlGrid.setBounds(gridX, gridY, (int) Math.round(w * GRID_RIGHT) - gridX,
                (int) Math.round(h * GRID_BOTTOM) - gridY);

        int turnX = (int) Math.round(w * TURN_LEFT);
        int turnY = (int) Math.round(h * TURN_TOP);
        lblTurn.setBounds(turnX, turnY, (int) Math.round(w * TURN_RIGHT) - turnX,
                (int) Math.round(h * TURN_BOTTOM) - turnY);

        layoutNavButtons(btnBack, btnNext);
    }
}
