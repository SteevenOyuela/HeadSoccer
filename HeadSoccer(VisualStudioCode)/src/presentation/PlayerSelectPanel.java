package presentation;

import domain.DOPOSoccerException;
import domain.HeadSoccer;
import domain.Profile;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;

/**
 * Selección de jugadores (Jugador vs Jugador o Jugador vs Máquina), después de la selección de
 * país: dentro de cada aro aparece el personaje que eligió ese jugador y debajo su país (bandera,
 * ícono del tiro y "País — Tiro"). El jugador 1 es siempre el usuario registrado: aparece a la
 * derecha, con su nombre fijo. El jugador 2, a la izquierda, escribe su nombre; en Jugador vs
 * Máquina es la máquina y solo se elige su perfil: su personaje y su país los sortea el dominio
 * al crear el partido. Debajo del "VS" se fija la duración (minutos) o la meta de goles, según el tipo de
 * partido. "Elegir estadio" valida la configuración y pasa a la selección de estadio.
 */
public class PlayerSelectPanel extends BackgroundPanel {

    private static final String BACKGROUND_IMAGE = "Imagen_Capa_4_2";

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
    /** Ancho de la fila del país (bandera, ícono y "País — Tiro"), un poco más que el aro. */
    private static final double COUNTRY_ROW_WIDTH = 0.29;
    /** Debajo de la punta del "VS": duración o meta de goles del partido. */
    private static final double PARAM_CENTER_X = 0.500;
    private static final double PARAM_WIDTH = 0.200;
    private static final double PARAM_TOP = 0.722;
    private static final double PARAM_BOTTOM = 0.818;

    /** Caja del personaje dentro del aro (el interior del aro mide ≈0.21 × 0.31 de la imagen). */
    private static final double PORTRAIT_WIDTH = 0.150;
    private static final double PORTRAIT_HEIGHT = 0.240;
    /** Texto del país y del personaje de la máquina, que se sortean al crear el partido. */
    private static final String RANDOM_TEXT = "Aleatorio";
    private static final String RANDOM_COUNTRY_TEXT = "País aleatorio";
    private static final Font MYSTERY_FONT = new Font(Theme.FONT_FAMILY, Font.BOLD, 96);

    private static final int BUTTON_HEIGHT = 50;
    private static final int BACK_BUTTON_WIDTH = 344;
    private static final int START_BUTTON_WIDTH = 248;
    private static final int MAX_MINUTES_LENGTH = 3;

    private final HeadSoccerGUI gui;

    /** Configuración elegida en el menú; la fija {@link #prepareSelection}. */
    private String modality = HeadSoccer.MODALITY_PVP;
    private String matchType = HeadSoccer.MATCH_BY_TIME;
    /** Personajes elegidos en la selección de personaje; el de la máquina es null (se sortea). */
    private CharacterSkin characterP1;
    private CharacterSkin characterP2;
    /** Países elegidos en la selección de país; el de la máquina es null (se sortea). */
    private String countryP1;
    private String countryP2;

    private JPanel pnlNameP1;
    private JPanel pnlNameP2;
    private JPanel pnlAIProfile;
    private JPanel pnlMinutes;
    private JPanel pnlGoalLimit;
    private JTextField txtNameP1;
    private JTextField txtNameP2;
    private JTextField txtMatchParam;
    private JComboBox<String> cmbAIProfile;
    private JComboBox<Integer> cmbGoalLimit;
    private JButton btnBack;
    private JButton btnNext;

    /** Retratos ya escalados al tamaño del aro (se rehacen si cambia el personaje o el tamaño). */
    private BufferedImage imgPortraitP1;
    private BufferedImage imgPortraitP2;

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
        pnlNameP1 = FormFields.labeledField("Jugador 1 (registrado)", txtNameP1);
        pnlNameP2 = FormFields.labeledField("Nombre o usuario", txtNameP2);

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

        btnBack = new ArcadeButton("Volver a países");
        btnNext = new ArcadeButton("Elegir estadio");

        add(pnlNameP1);
        add(pnlNameP2);
        add(pnlAIProfile);
        add(pnlMinutes);
        add(pnlGoalLimit);
        add(btnBack);
        add(btnNext);
    }

    public void prepareActions() {
        txtNameP2.addActionListener(e -> goToStadiumSelect());
        txtMatchParam.addActionListener(e -> goToStadiumSelect());

        btnBack.addActionListener(e -> gui.backToCountrySelect());
        btnNext.addActionListener(e -> goToStadiumSelect());
    }

    /**
     * Prepara la pantalla con la modalidad y el tipo de partido elegidos en el menú, los
     * personajes elegidos en la selección de personaje y los países de la selección de país.
     * El jugador 1 toma el nombre del usuario registrado.
     * En Jugador vs Máquina, el nombre del jugador 2 se reemplaza por el perfil de la máquina;
     * según el tipo de partido se pide la duración en minutos o la meta de goles.
     * Conserva los demás datos de la selección anterior para no tener que reescribirlos.
     */
    public void prepareSelection(String modality, String matchType, String player1CharacterId,
            String player2CharacterId, String player1Country, String player2Country) {
        this.modality = modality;
        this.matchType = matchType;
        this.characterP1 = CharacterSkin.byId(player1CharacterId);
        this.characterP2 = CharacterSkin.byId(player2CharacterId);
        this.countryP1 = player1Country;
        this.countryP2 = player2Country;
        imgPortraitP1 = null;
        imgPortraitP2 = null;
        loadRegisteredProfile();
        boolean againstMachine = HeadSoccer.MODALITY_PVM.equals(modality);
        pnlNameP2.setVisible(!againstMachine);
        pnlAIProfile.setVisible(againstMachine);
        boolean byGoals = HeadSoccer.MATCH_BY_GOALS.equals(matchType);
        pnlMinutes.setVisible(!byGoals);
        pnlGoalLimit.setVisible(byGoals);
        resumeSelection();
    }

    /** Devuelve el foco al (re)entrar a la pantalla, sin tocar los datos elegidos. */
    public void resumeSelection() {
        repaint();
        if (pnlNameP2.isVisible()) {
            txtNameP2.requestFocusInWindow();
        }
    }

    /** Pone al usuario registrado como jugador 1. */
    private void loadRegisteredProfile() {
        Profile profile = gui.getDomain().getActiveProfile();
        txtNameP1.setText(profile.getUsername());
    }

    /**
     * Lee nombres, perfil de la máquina y parámetro del partido (los países ya vienen de la
     * selección de país); los valida con el dominio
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
                    name1, countryP1, characterP1.getCharacterId(),
                    name2, againstMachine ? null : countryP2,
                    againstMachine ? null : characterP2.getCharacterId());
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

    /**
     * Coloca el nombre sobre cada aro y los botones en las esquinas inferiores (el país debajo
     * de cada aro se dibuja en {@link #paintComponent}).
     * El jugador 1 ocupa el aro derecho y el jugador 2 (o la máquina) el izquierdo.
     */
    @Override
    public void doLayout() {
        int w = getWidth();
        int h = getHeight();
        int groupWidth = (int) Math.round(w * FIELD_GROUP_WIDTH);
        int nameY = (int) Math.round(h * NAME_TOP);
        int nameHeight = (int) Math.round(h * NAME_BOTTOM) - nameY;
        int p1X = centeredX(w, CIRCLE_CENTER_X_P1, groupWidth);
        int p2X = centeredX(w, CIRCLE_CENTER_X_P2, groupWidth);

        pnlNameP1.setBounds(p1X, nameY, groupWidth, nameHeight);
        pnlNameP2.setBounds(p2X, nameY, groupWidth, nameHeight);
        pnlAIProfile.setBounds(p2X, nameY, groupWidth, nameHeight);

        int paramWidth = (int) Math.round(w * PARAM_WIDTH);
        int paramX = centeredX(w, PARAM_CENTER_X, paramWidth);
        int paramY = (int) Math.round(h * PARAM_TOP);
        int paramHeight = (int) Math.round(h * PARAM_BOTTOM) - paramY;
        pnlMinutes.setBounds(paramX, paramY, paramWidth, paramHeight);
        pnlGoalLimit.setBounds(paramX, paramY, paramWidth, paramHeight);

        int margin = scaled(Theme.SPACE_16);
        int buttonHeight = scaled(BUTTON_HEIGHT);
        int nextWidth = scaled(START_BUTTON_WIDTH);
        int buttonY = h - margin - buttonHeight;
        btnBack.setBounds(margin, buttonY, scaled(BACK_BUTTON_WIDTH), buttonHeight);
        btnNext.setBounds(w - margin - nextWidth, buttonY, nextWidth, buttonHeight);
        scaleButtonText(btnBack, btnNext);
    }

    /**
     * Fondo y, dentro de cada aro, la imagen idle del personaje de ese jugador. El jugador 1 (aro
     * derecho) se voltea para mirar hacia el centro, como empieza en la cancha.
     */
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        imgPortraitP1 = drawPortrait(g2, characterP1, imgPortraitP1, CIRCLE_CENTER_X_P1, true);
        drawCountry(g2, countryP1, CIRCLE_CENTER_X_P1);
        if (HeadSoccer.MODALITY_PVM.equals(modality)) {
            drawMysteryCharacter(g2, CIRCLE_CENTER_X_P2);
            drawCountry(g2, null, CIRCLE_CENTER_X_P2);
        } else {
            imgPortraitP2 = drawPortrait(g2, characterP2, imgPortraitP2, CIRCLE_CENTER_X_P2, false);
            drawCountry(g2, countryP2, CIRCLE_CENTER_X_P2);
        }
        g2.dispose();
    }

    /**
     * Debajo del aro: bandera, ícono pequeño del tiro y "País — Tiro", centrados. Sin país (la
     * máquina), "País aleatorio".
     */
    private void drawCountry(Graphics2D g2, String country, double centerX) {
        int top = (int) Math.round(getHeight() * COUNTRY_TOP);
        int height = (int) Math.round(getHeight() * COUNTRY_BOTTOM) - top;
        int groupWidth = (int) Math.round(getWidth() * COUNTRY_ROW_WIDTH);
        int left = centeredX(getWidth(), centerX, groupWidth);
        int centerY = top + height / 2;
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setFont(layoutScale() > 1.2 ? Theme.SECTION : Theme.BODY_BOLD);
        FontMetrics metrics = g2.getFontMetrics();
        g2.setColor(Theme.TEXT_BLACK);
        if (country == null) {
            g2.drawString(RANDOM_COUNTRY_TEXT, left + (groupWidth - metrics.stringWidth(RANDOM_COUNTRY_TEXT)) / 2,
                    centerY + metrics.getAscent() / 2 - 2);
            return;
        }
        PowerVisual visual = PowerVisual.byCountry(country);
        int iconSize = Math.min(height, scaled(36));
        int flagH = Math.round(iconSize * 0.6f);
        int flagW = Math.round(flagH * 1.5f);
        int gap = scaled(Theme.SPACE_8) / 2;
        String text = country;
        try {
            text = country + " — " + HeadSoccer.getCountrySkillName(country);
        } catch (DOPOSoccerException e) {
            // País fuera del catálogo: solo el nombre.
        }
        int textRoom = groupWidth - flagW - iconSize - 2 * gap;
        text = CountryCard.fitText(text, metrics, textRoom);
        int total = flagW + gap + iconSize + gap + metrics.stringWidth(text);
        int x = left + (groupWidth - total) / 2;
        CountryFlag.paintFlag(g2, country, x, centerY - flagH / 2f, flagW, flagH);
        x += flagW + gap;
        if (visual != null) {
            g2.drawImage(PowerIcons.icon(visual, iconSize), x, centerY - iconSize / 2, null);
        }
        x += iconSize + gap;
        g2.drawString(text, x, centerY + metrics.getAscent() / 2 - 2);
    }

    /** Personaje de la máquina aún sin sortear: un "?" grande dentro del aro. */
    private void drawMysteryCharacter(Graphics2D g2, double centerX) {
        Rectangle box = portraitBounds(centerX);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setFont(MYSTERY_FONT);
        FontMetrics metrics = g2.getFontMetrics();
        String mark = "?";
        int x = (int) Math.round(box.getCenterX()) - metrics.stringWidth(mark) / 2;
        int y = (int) Math.round(box.getCenterY()) + metrics.getAscent() / 2 - metrics.getDescent();
        g2.setColor(Theme.TEXT_SHADOW);
        g2.drawString(mark, x + 3, y + 3);
        g2.setColor(Theme.TEXT_ON_DARK);
        g2.drawString(mark, x, y);
        g2.setFont(Theme.SECTION);
        FontMetrics small = g2.getFontMetrics();
        g2.setColor(Theme.TEXT_BLACK);
        g2.drawString(RANDOM_TEXT, (int) Math.round(box.getCenterX()) - small.stringWidth(RANDOM_TEXT) / 2,
                box.y + box.height);
    }

    /** @return el retrato escalado que se dibujó (para reutilizarlo en el siguiente repintado) */
    private BufferedImage drawPortrait(Graphics2D g2, CharacterSkin skin, BufferedImage scaled,
            double centerX, boolean mirrored) {
        BufferedImage source = skin != null ? CharacterImages.portrait(skin) : null;
        if (source == null) {
            return null;
        }
        Rectangle target = CharacterImages.fit(source.getWidth(), source.getHeight(), portraitBounds(centerX), false);
        if (scaled == null || scaled.getWidth() != target.width || scaled.getHeight() != target.height) {
            scaled = CharacterImages.scale(source, target.width, target.height);
        }
        CharacterImages.draw(g2, scaled, target, mirrored);
        return scaled;
    }

    /** Caja del retrato: centrada en el aro del jugador. */
    private Rectangle portraitBounds(double centerX) {
        int width = (int) Math.round(getWidth() * PORTRAIT_WIDTH);
        int height = (int) Math.round(getHeight() * PORTRAIT_HEIGHT);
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
