package presentation;

import domain.HeadSoccer;
import domain.DOPOSoccerException;
import domain.Profile;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.Timer;

/**
 * Selección de jugadores (Jugador vs Jugador o Jugador vs Máquina). El jugador 1 es siempre el
 * usuario registrado: aparece a la derecha, con su nombre fijo, y solo elige su país. El jugador 2,
 * a la izquierda, escribe su nombre y elige su país; en Jugador vs Máquina es la máquina y se
 * elige su perfil. Debajo del "VS" se fija la duración (minutos) o la meta de goles, según el
 * tipo de partido. "Elegir estadio" valida la configuración y pasa a la selección de estadio.
 */
public class PlayerSelectPanel extends BackgroundPanel {

    private static final String BACKGROUND_IMAGE = "Imagen_Capa_4";

    /*
     * Zonas medidas sobre Imagen_Capa_4, como fracción del ancho/alto de la imagen (la imagen se
     * escala al panel, así que las fracciones se conservan). Por aro, de arriba hacia abajo:
     * nombre (entre el borde del recuadro verde y el aro), personaje (dentro del aro) y país
     * (entre el aro y el borde inferior del recuadro). El jugador 1 usa el aro derecho.
     */
    private static final double CIRCLE_CENTER_X_LEFT = 0.191;
    private static final double CIRCLE_CENTER_X_RIGHT = 0.810;
    private static final double CIRCLE_CENTER_X_P1 = CIRCLE_CENTER_X_RIGHT;
    private static final double CIRCLE_CENTER_X_P2 = CIRCLE_CENTER_X_LEFT;
    private static final double CIRCLE_CENTER_Y = 0.490;
    private static final double FIELD_GROUP_WIDTH = 0.230;
    private static final double NAME_TOP = 0.160;
    private static final double NAME_BOTTOM = 0.282;
    private static final double COUNTRY_TOP = 0.692;
    private static final double COUNTRY_BOTTOM = 0.814;
    /** Debajo de la punta del "VS": duración o meta de goles del partido. */
    private static final double PARAM_CENTER_X = 0.500;
    private static final double PARAM_WIDTH = 0.200;
    private static final double PARAM_TOP = 0.722;
    private static final double PARAM_BOTTOM = 0.818;

    /** Escala del personaje dentro del aro (cabe holgado en el círculo interior). */
    private static final float PREVIEW_SCALE = 2.0f;
    /** Repintado de la vista previa (≈30 FPS) para que los personajes parpadeen. */
    private static final int PREVIEW_DELAY_MS = 33;

    private static final int BUTTON_HEIGHT = 50;
    private static final int BACK_BUTTON_WIDTH = 344;
    private static final int START_BUTTON_WIDTH = 248;
    private static final int MAX_MINUTES_LENGTH = 3;

    private final HeadSoccerGUI gui;

    /** Configuración elegida en el menú; la fija {@link #prepareSelection(String, String)}. */
    private String modality = HeadSoccer.MODALITY_PVP;
    private String matchType = HeadSoccer.MATCH_BY_TIME;
    /** Usuario cuyo nombre y país ya se cargaron en el jugador 1 (para no pisar su país elegido). */
    private String loadedProfileName;

    private JPanel pnlNameP1;
    private JPanel pnlNameP2;
    private JPanel pnlAIProfile;
    private JPanel pnlCountryP1;
    private JPanel pnlCountryP2;
    private JPanel pnlMinutes;
    private JPanel pnlGoalLimit;
    private JTextField txtNameP1;
    private JTextField txtNameP2;
    private JTextField txtMatchParam;
    private JComboBox<String> cmbCountryP1;
    private JComboBox<String> cmbCountryP2;
    private JComboBox<String> cmbAIProfile;
    private JComboBox<Integer> cmbGoalLimit;
    private JButton btnBack;
    private JButton btnNext;

    private CharacterSprite spriteP1;
    private CharacterSprite spriteP2;
    private Timer previewTimer;

    public PlayerSelectPanel(HeadSoccerGUI gui) {
        super(BACKGROUND_IMAGE);
        this.gui = gui;
        prepareElements();
        prepareActions();
    }

    public void prepareElements() {
        setLayout(null);

        txtNameP1 = FormFields.textField("", FormFields.MAX_NAME_LENGTH, null);
        FormFields.makeReadOnly(txtNameP1, "El usuario registrado es siempre el Jugador 1");
        txtNameP2 = FormFields.textField("", FormFields.MAX_NAME_LENGTH,
                "Si lo dejas en blanco se usará el nombre por defecto");
        cmbCountryP1 = FormFields.countryCombo(HeadSoccer.DEFAULT_PLAYER1_COUNTRY);
        cmbCountryP2 = FormFields.countryCombo(HeadSoccer.DEFAULT_PLAYER2_COUNTRY);
        pnlNameP1 = FormFields.labeledField("Jugador 1 (registrado)", txtNameP1);
        pnlNameP2 = FormFields.labeledField("Nombre o usuario", txtNameP2);
        pnlCountryP1 = FormFields.labeledField("Seleccionar el país", cmbCountryP1);
        pnlCountryP2 = FormFields.labeledField("Seleccionar el país", cmbCountryP2);

        cmbAIProfile = FormFields.styledCombo(new JComboBox<>(HeadSoccer.AI_PROFILES));
        pnlAIProfile = FormFields.labeledField("Perfil de la máquina", cmbAIProfile);

        txtMatchParam = FormFields.textField(String.valueOf(HeadSoccer.DEFAULT_MATCH_MINUTES), MAX_MINUTES_LENGTH,
                "Minutos de juego: un entero mayor a cero");
        pnlMinutes = FormFields.labeledField("Duración (minutos)", txtMatchParam);
        Integer[] goalLimits = new Integer[HeadSoccer.GOAL_LIMITS.length];
        for (int i = 0; i < goalLimits.length; i++) {
            goalLimits[i] = HeadSoccer.GOAL_LIMITS[i];
        }
        cmbGoalLimit = FormFields.styledCombo(new JComboBox<>(goalLimits));
        cmbGoalLimit.setSelectedItem(HeadSoccer.DEFAULT_GOAL_LIMIT);
        pnlGoalLimit = FormFields.labeledField("Goles para ganar", cmbGoalLimit);

        btnBack = new ArcadeButton("Volver al menú principal");
        btnNext = new ArcadeButton("Elegir estadio");

        spriteP1 = new CharacterSprite(1);
        spriteP2 = new CharacterSprite(2);

        add(pnlNameP1);
        add(pnlNameP2);
        add(pnlAIProfile);
        add(pnlCountryP1);
        add(pnlCountryP2);
        add(pnlMinutes);
        add(pnlGoalLimit);
        add(btnBack);
        add(btnNext);
    }

    public void prepareActions() {
        // La vista previa cambia de bandera en cuanto se elige otro país.
        cmbCountryP1.addActionListener(e -> repaint());
        cmbCountryP2.addActionListener(e -> repaint());
        txtNameP2.addActionListener(e -> goToStadiumSelect());
        txtMatchParam.addActionListener(e -> goToStadiumSelect());

        btnBack.addActionListener(e -> backToMenu());
        btnNext.addActionListener(e -> goToStadiumSelect());

        previewTimer = new Timer(PREVIEW_DELAY_MS, e -> repaint());
    }

    /**
     * Prepara la pantalla con la modalidad y el tipo de partido elegidos en el menú.
     * El jugador 1 toma el nombre del usuario registrado (y su país favorito la primera vez).
     * En Jugador vs Máquina, el nombre del jugador 2 se reemplaza por el perfil de la máquina;
     * según el tipo de partido se pide la duración en minutos o la meta de goles.
     * Conserva los demás datos de la selección anterior para no tener que reescribirlos.
     */
    public void prepareSelection(String modality, String matchType) {
        this.modality = modality;
        this.matchType = matchType;
        loadRegisteredProfile();
        boolean againstMachine = HeadSoccer.MODALITY_PVM.equals(modality);
        pnlNameP2.setVisible(!againstMachine);
        pnlAIProfile.setVisible(againstMachine);
        boolean byGoals = HeadSoccer.MATCH_BY_GOALS.equals(matchType);
        pnlMinutes.setVisible(!byGoals);
        pnlGoalLimit.setVisible(byGoals);
        resumeSelection();
    }

    /** Reanuda la vista previa y el foco al (re)entrar a la pantalla, sin tocar los datos elegidos. */
    public void resumeSelection() {
        spriteP1.resetFacing();
        spriteP2.resetFacing();
        previewTimer.start();
        if (pnlNameP2.isVisible()) {
            txtNameP2.requestFocusInWindow();
        }
    }

    /** Pone al usuario registrado como jugador 1; su país favorito se carga solo una vez por usuario. */
    private void loadRegisteredProfile() {
        Profile profile = gui.getDomain().getActiveProfile();
        txtNameP1.setText(profile.getUsername());
        if (!profile.getUsername().equals(loadedProfileName)) {
            cmbCountryP1.setSelectedItem(profile.getCountry());
            loadedProfileName = profile.getUsername();
        }
    }

    /**
     * Lee nombres, países, perfil de la máquina y parámetro del partido; los valida con el dominio
     * y pasa a la selección de estadio. El jugador 1 es el usuario registrado; un nombre en blanco
     * del jugador 2 se reemplaza por "Jugador 2".
     */
    public void goToStadiumSelect() {
        boolean againstMachine = HeadSoccer.MODALITY_PVM.equals(modality);
        String aiProfile = againstMachine ? (String) cmbAIProfile.getSelectedItem() : null;
        String name1 = gui.getDomain().getActiveProfile().getUsername();
        String name2 = againstMachine ? HeadSoccer.MACHINE_NAME
                : nameOrDefault(txtNameP2, HeadSoccer.DEFAULT_PLAYER2_NAME);
        try {
            int targetValue = readTargetValue();
            gui.getDomain().validateMatchSettings(modality, aiProfile, matchType, targetValue);
            MatchSetup setup = new MatchSetup(modality, aiProfile, matchType, targetValue,
                    name1, (String) cmbCountryP1.getSelectedItem(), name2, (String) cmbCountryP2.getSelectedItem());
            previewTimer.stop();
            gui.showStadiumSelect(setup);
        } catch (DOPOSoccerException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error de Configuración", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * @return la meta de goles elegida, o los minutos escritos en {@code txtMatchParam}
     * @throws DOPOSoccerException INVALID_MATCH_PARAMETER si los minutos no son un número entero
     */
    private int readTargetValue() throws DOPOSoccerException {
        if (HeadSoccer.MATCH_BY_GOALS.equals(matchType)) {
            return (Integer) cmbGoalLimit.getSelectedItem();
        }
        try {
            return Integer.parseInt(txtMatchParam.getText().trim());
        } catch (NumberFormatException e) {
            throw new DOPOSoccerException(DOPOSoccerException.INVALID_MATCH_PARAMETER, e);
        }
    }

    /** Detiene la vista previa (y el partido, si quedó activo) y regresa al menú principal. */
    private void backToMenu() {
        previewTimer.stop();
        gui.stopMatchLoop();
        gui.showScreen(HeadSoccerGUI.MENU);
    }

    /**
     * Coloca el nombre sobre cada aro, el país debajo y los botones en las esquinas inferiores.
     * El jugador 1 ocupa el aro derecho y el jugador 2 (o la máquina) el izquierdo.
     */
    @Override
    public void doLayout() {
        int w = getWidth();
        int h = getHeight();
        int groupWidth = (int) Math.round(w * FIELD_GROUP_WIDTH);
        int nameY = (int) Math.round(h * NAME_TOP);
        int nameHeight = (int) Math.round(h * NAME_BOTTOM) - nameY;
        int countryY = (int) Math.round(h * COUNTRY_TOP);
        int countryHeight = (int) Math.round(h * COUNTRY_BOTTOM) - countryY;
        int p1X = centeredX(w, CIRCLE_CENTER_X_P1, groupWidth);
        int p2X = centeredX(w, CIRCLE_CENTER_X_P2, groupWidth);

        pnlNameP1.setBounds(p1X, nameY, groupWidth, nameHeight);
        pnlNameP2.setBounds(p2X, nameY, groupWidth, nameHeight);
        pnlAIProfile.setBounds(p2X, nameY, groupWidth, nameHeight);
        pnlCountryP1.setBounds(p1X, countryY, groupWidth, countryHeight);
        pnlCountryP2.setBounds(p2X, countryY, groupWidth, countryHeight);

        int paramWidth = (int) Math.round(w * PARAM_WIDTH);
        int paramX = centeredX(w, PARAM_CENTER_X, paramWidth);
        int paramY = (int) Math.round(h * PARAM_TOP);
        int paramHeight = (int) Math.round(h * PARAM_BOTTOM) - paramY;
        pnlMinutes.setBounds(paramX, paramY, paramWidth, paramHeight);
        pnlGoalLimit.setBounds(paramX, paramY, paramWidth, paramHeight);

        int buttonY = h - Theme.SPACE_16 - BUTTON_HEIGHT;
        btnBack.setBounds(Theme.SPACE_16, buttonY, BACK_BUTTON_WIDTH, BUTTON_HEIGHT);
        btnNext.setBounds(w - Theme.SPACE_16 - START_BUTTON_WIDTH, buttonY, START_BUTTON_WIDTH, BUTTON_HEIGHT);
    }

    /** Fondo y, dentro de cada aro, el personaje con la bandera de su país en la frente. */
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        drawPreview(g2, spriteP1, CIRCLE_CENTER_X_P1, (String) cmbCountryP1.getSelectedItem());
        drawPreview(g2, spriteP2, CIRCLE_CENTER_X_P2, (String) cmbCountryP2.getSelectedItem());
        g2.dispose();
    }

    private void drawPreview(Graphics2D g2, CharacterSprite sprite, double centerX, String country) {
        Rectangle box = previewBounds(centerX);
        sprite.draw(g2, box.x, box.y, country, PREVIEW_SCALE, false, false);
    }

    /** Caja del personaje de vista previa: centrada en el aro del jugador. */
    private Rectangle previewBounds(double centerX) {
        int width = Math.round(HeadSoccer.PLAYER_BASE_WIDTH * PREVIEW_SCALE);
        int height = Math.round(HeadSoccer.PLAYER_BASE_HEIGHT * PREVIEW_SCALE);
        int x = centeredX(getWidth(), centerX, width);
        int y = (int) Math.round(getHeight() * CIRCLE_CENTER_Y) - height / 2;
        return new Rectangle(x, y, width, height);
    }

    private static int centeredX(int panelWidth, double centerFraction, int width) {
        return (int) Math.round(panelWidth * centerFraction) - width / 2;
    }

    private static String nameOrDefault(JTextField field, String defaultName) {
        String name = field.getText().trim();
        return name.isEmpty() ? defaultName : name;
    }
}
