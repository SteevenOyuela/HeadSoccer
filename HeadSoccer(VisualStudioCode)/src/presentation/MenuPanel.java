package presentation;

import domain.HeadSoccer;
import javax.swing.JButton;

/**
 * Menú principal, dentro del panel de vidrio de la imagen de fondo: arriba, la barra del perfil
 * (nombre, monedas, victorias y racha); debajo, centrados, los dos modos de juego ("Jugador vs
 * Jugador" y "Jugador vs Máquina", que llevan a la selección de personaje) y, en una segunda
 * fila, Tienda, Inventario y Mejoras. El tipo de partido se elige al final, en los detalles del
 * partido. "Exit" va fuera del panel, en la esquina inferior derecha, y "Abrir partido" (seguir
 * un partido guardado) en la esquina inferior izquierda, sobre el césped de la imagen.
 */
public class MenuPanel extends BackgroundPanel {

    private static final String BACKGROUND_IMAGE = "Imagen_Capa_2";

    /*
     * Panel de vidrio translúcido medido sobre Imagen_Capa_2, como fracción del ancho/alto de la
     * imagen (la imagen se escala al panel, por lo que las fracciones se conservan): va de
     * 0.220 a 0.826 de ancho y de 0.179 a 0.874 de alto, pero el título "MAIN MENU" lo tapa
     * arriba hasta 0.287; el contenido empieza en CONTENT_TOP, debajo del título.
     */
    private static final double BOX_LEFT = 0.220;
    private static final double BOX_RIGHT = 0.826;
    private static final double CONTENT_TOP = 0.300;
    private static final double BOX_BOTTOM = 0.874;

    /*
     * Reparto del alto del contenido (de CONTENT_TOP a BOX_BOTTOM, menos el margen inferior), en
     * fracciones: la barra del perfil, la fila de los modos (la acción principal, la más alta) y
     * la de Tienda/Inventario/Mejoras. Lo que sobra se reparte en 4 espacios iguales (arriba,
     * entre las filas y abajo), así el panel queda lleno y proporcionado a cualquier tamaño.
     */
    private static final double HEADER_SHARE = 0.20;
    private static final double MODE_SHARE = 0.21;
    private static final double STORE_SHARE = 0.17;

    /** Medidas de diseño (en el tamaño base de la ventana); crecen con {@link #scaled}. */
    private static final int BOX_PADDING_X = Theme.SPACE_32;
    private static final int BOX_PADDING_BOTTOM = Theme.SPACE_16;
    private static final int BUTTON_GAP = Theme.SPACE_16;
    private static final int EXIT_BUTTON_WIDTH = 136;
    private static final int EXIT_BUTTON_HEIGHT = 50;
    /** "Abrir partido", fuera del panel, simétrico a "Exit" pero más ancho por su texto. */
    private static final int OPEN_MATCH_BUTTON_WIDTH = 200;

    private final HeadSoccerGUI gui;

    private ProfileHeaderPanel pnlProfileInfo;
    private JButton btnPlayerVsPlayer;
    private JButton btnPlayerVsMachine;
    private JButton btnShop;
    private JButton btnInventory;
    private JButton btnUpgrade;
    private JButton btnExit;
    private JButton btnOpenMatch;

    public MenuPanel(HeadSoccerGUI gui) {
        super(BACKGROUND_IMAGE);
        this.gui = gui;
        prepareElements();
        prepareActions();
    }

    public void prepareElements() {
        setLayout(null);
        pnlProfileInfo = new ProfileHeaderPanel();
        btnPlayerVsPlayer = new ArcadeButton("Jugador vs Jugador");
        btnPlayerVsMachine = new ArcadeButton("Jugador vs Máquina");
        btnShop = new ArcadeButton("Tienda");
        btnInventory = new ArcadeButton("Inventario");
        btnUpgrade = new ArcadeButton("Mejoras");
        // Fuera del recuadro azul, anclado a la esquina inferior derecha (ver doLayout).
        btnExit = new ArcadeButton("Exit");
        btnOpenMatch = new ArcadeButton("Abrir partido");
        btnOpenMatch.setToolTipText("Seguir un partido guardado (" + MatchFileChooser.EXTENSION + ")");

        add(pnlProfileInfo);
        add(btnPlayerVsPlayer);
        add(btnPlayerVsMachine);
        add(btnShop);
        add(btnInventory);
        add(btnUpgrade);
        add(btnExit);
        add(btnOpenMatch);
    }

    public void prepareActions() {
        btnPlayerVsPlayer.addActionListener(e -> gui.showCharacterSelect(HeadSoccer.MODALITY_PVP));
        btnPlayerVsMachine.addActionListener(e -> gui.showCharacterSelect(HeadSoccer.MODALITY_PVM));
        btnShop.addActionListener(e -> gui.showShop(HeadSoccerGUI.MENU));
        btnInventory.addActionListener(e -> gui.showInventory());
        btnUpgrade.addActionListener(e -> gui.showUpgrade(HeadSoccerGUI.MENU));
        btnExit.addActionListener(e -> gui.requestExit());
        btnOpenMatch.addActionListener(e -> gui.openSavedMatch(this));
    }

    /**
     * Dentro del panel de vidrio, debajo del título: la barra del perfil y las dos filas de
     * botones, con alturas proporcionales al panel y espacios iguales entre ellas (ver
     * {@link #HEADER_SHARE}). Todo crece con la ventana.
     */
    @Override
    public void doLayout() {
        int boxX = (int) Math.round(getWidth() * BOX_LEFT);
        int boxW = (int) Math.round(getWidth() * BOX_RIGHT) - boxX;
        int top = (int) Math.round(getHeight() * CONTENT_TOP);
        int bottom = (int) Math.round(getHeight() * BOX_BOTTOM) - scaled(BOX_PADDING_BOTTOM);
        int padX = scaled(BOX_PADDING_X);
        int innerX = boxX + padX;
        int innerW = boxW - 2 * padX;

        int areaH = bottom - top;
        int headerH = (int) Math.round(areaH * HEADER_SHARE);
        int modeH = (int) Math.round(areaH * MODE_SHARE);
        int storeH = (int) Math.round(areaH * STORE_SHARE);
        int space = Math.max(0, (areaH - headerH - modeH - storeH) / 4);
        int gap = scaled(BUTTON_GAP);

        int y = top + space;
        pnlProfileInfo.setBounds(innerX, y, innerW, headerH);
        y += headerH + space;
        placeRow(y, modeH, innerX, innerW, gap, btnPlayerVsPlayer, btnPlayerVsMachine);
        y += modeH + space;
        placeRow(y, storeH, innerX, innerW, gap, btnShop, btnInventory, btnUpgrade);

        // Fuera del panel, en la esquina inferior derecha.
        int margin = scaled(Theme.SPACE_8);
        int exitWidth = scaled(EXIT_BUTTON_WIDTH);
        int exitHeight = scaled(EXIT_BUTTON_HEIGHT);
        btnExit.setBounds(getWidth() - margin - exitWidth, getHeight() - margin - exitHeight, exitWidth, exitHeight);
        // Fuera del panel, en la esquina inferior izquierda (césped libre de la imagen).
        btnOpenMatch.setBounds(margin, getHeight() - margin - exitHeight, scaled(OPEN_MATCH_BUTTON_WIDTH), exitHeight);
        scaleButtonText(btnPlayerVsPlayer, btnPlayerVsMachine, btnShop, btnInventory, btnUpgrade, btnExit,
                btnOpenMatch);
    }

    /** Reparte el ancho entre los botones de una fila, con {@code gap} entre ellos. */
    private static void placeRow(int y, int height, int x, int width, int gap, JButton... buttons) {
        int buttonW = (width - gap * (buttons.length - 1)) / buttons.length;
        for (int i = 0; i < buttons.length; i++) {
            buttons[i].setBounds(x + i * (buttonW + gap), y, buttonW, height);
        }
    }

    /** Muestra el perfil del usuario registrado: nombre, monedas, victorias totales y racha. */
    public void updateProfileHeader(String username, int coins, int wins, int winStreak) {
        pnlProfileInfo.updateData(username, coins, wins, winStreak);
    }
}
