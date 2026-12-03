package presentation;

import domain.DOPOSoccerException;
import domain.HeadSoccer;
import java.awt.Component;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GraphicsEnvironment;
import java.awt.GridLayout;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/**
 * Detalles del partido: último paso antes de jugar (después de la selección de estadio).
 * <ul>
 * <li>Izquierda, "BALÓN": una {@link BallCard} por cada tipo de {@link HeadSoccer#BALL_TYPES}.</li>
 * <li>Derecha, "TIPO DE PARTIDO", centrado: "Por tiempo" con una lista de minutos
 * ({@value #MIN_MINUTES} a {@value #MAX_MINUTES}) y "Por goles" con una lista de
 * {@link HeadSoccer#GOAL_LIMITS}. Cada título es un interruptor ({@link ToggleChip}) que marca el
 * tipo activo; elegir un valor en una lista también activa su tipo. Empieza con el tipo del
 * menú.</li>
 * <li>Debajo, "Resolución" con una lista de las tres {@link FieldResolution} (enunciado: "Cancha
 * en tres resoluciones"). Empieza en la más parecida al tamaño actual de la ventana; si el usuario
 * la elige, al jugar la ventana se pone de ese tamaño.</li>
 * <li>Barra oscura inferior: el resumen en una línea, que se actualiza en vivo.</li>
 * </ul>
 * "¡JUGAR!" valida con el dominio y crea el partido; "Volver" regresa a la selección de estadio.
 * Lo elegido aquí se conserva al volver y avanzar de nuevo dentro de la misma configuración.
 */
public class MatchSettingsPanel extends BackgroundPanel {

    private static final String BACKGROUND_IMAGE = "Imagen_Capa_5_1";

    /*
     * Zonas medidas sobre Imagen_Capa_5_1 como fracción del ancho/alto de la imagen: el área verde
     * debajo del rótulo "SET THE RULES" (dividida en dos columnas) y el interior de la barra
     * oscura inferior.
     */
    private static final double AREA_TOP = 0.305;
    private static final double AREA_BOTTOM = 0.775;
    private static final double LEFT_COLUMN_LEFT = 0.075;
    private static final double LEFT_COLUMN_RIGHT = 0.555;
    private static final double RIGHT_COLUMN_LEFT = 0.590;
    private static final double RIGHT_COLUMN_RIGHT = 0.925;
    private static final double BAR_LEFT = 0.334;
    private static final double BAR_RIGHT = 0.665;
    private static final double BAR_TOP = 0.822;
    private static final double BAR_BOTTOM = 0.865;

    /** Minutos que se pueden elegir en un partido por tiempo. */
    private static final int MIN_MINUTES = 1;
    private static final int MAX_MINUTES = 99;

    private static final int TITLE_HEIGHT = 30;
    private static final int GAP = 12;
    /** Ancho del bloque del tipo de partido, centrado en la columna derecha. */
    private static final int TYPE_BLOCK_WIDTH = 300;
    private static final int TOGGLE_HEIGHT = 34;
    /** Espacio entre los tres bloques (tiempo, goles, resolución): se achica si no caben. */
    private static final int SECTION_GAP = 24;
    private static final int MIN_SECTION_GAP = 8;
    private static final int SUMMARY_FONT_SIZE = 15;
    private static final int MIN_SUMMARY_FONT_SIZE = 10;

    private static final String TIME_TEXT = "Por tiempo";
    private static final String GOALS_TEXT = "Por goles";
    private static final String RESOLUTION_TEXT = "Resolución";
    /** Se agrega en la lista a las resoluciones que no caben completas en la pantalla. */
    private static final String DOES_NOT_FIT_TEXT = " · se ajusta a tu pantalla";
    private static final String SEPARATOR = " · ";

    private final HeadSoccerGUI gui;
    /** Configuración que llega de la selección de estadio. */
    private MatchSetup setup;
    private String matchType = MatchSetup.DEFAULT_MATCH_TYPE;
    private String ballType = HeadSoccer.DEFAULT_BALL_TYPE;
    /** true si se volvió a la selección de estadio desde aquí: al regresar se conserva el tipo. */

    private JLabel lblBallTitle;
    private JLabel lblTypeTitle;
    private JPanel pnlBalls;
    private final List<BallCard> ballCards = new ArrayList<>();
    private ToggleChip chipTime;
    private ToggleChip chipGoals;
    private JComboBox<Integer> cmbMinutes;
    private JComboBox<Integer> cmbGoals;
    private ToggleChip chipResolution;
    private JComboBox<FieldResolution> cmbResolution;
    /** true si el usuario eligió una resolución en esta visita: solo entonces se aplica al jugar. */
    private boolean resolutionChosen;
    /** Área útil de la pantalla (sin la barra de tareas), leída al mostrar la pantalla. */
    private Rectangle screenArea = new Rectangle(0, 0, Integer.MAX_VALUE, Integer.MAX_VALUE);
    private JLabel lblSummary;
    private JButton btnBack;
    private JButton btnPlay;

    public MatchSettingsPanel(HeadSoccerGUI gui) {
        super(BACKGROUND_IMAGE);
        this.gui = gui;
        prepareElements();
        prepareActions();
    }

    public void prepareElements() {
        setLayout(null);
        lblBallTitle = new ShadowLabel("BALÓN", Theme.SECTION, Theme.TEXT_BLACK, SwingConstants.LEFT);
        lblTypeTitle = new ShadowLabel("TIPO DE PARTIDO", Theme.SECTION, Theme.TEXT_BLACK, SwingConstants.CENTER);

        pnlBalls = new JPanel(new GridLayout(1, HeadSoccer.BALL_TYPES.length, GAP, 0));
        pnlBalls.setOpaque(false);
        for (String type : HeadSoccer.BALL_TYPES) {
            BallCard card = new BallCard(type, this::selectBall);
            ballCards.add(card);
            pnlBalls.add(card);
        }

        chipTime = new ToggleChip(TIME_TEXT, () -> selectMatchType(HeadSoccer.MATCH_BY_TIME));
        chipGoals = new ToggleChip(GOALS_TEXT, () -> selectMatchType(HeadSoccer.MATCH_BY_GOALS));
        Integer[] minuteOptions = new Integer[MAX_MINUTES - MIN_MINUTES + 1];
        for (int i = 0; i < minuteOptions.length; i++) {
            minuteOptions[i] = MIN_MINUTES + i;
        }
        cmbMinutes = unitCombo(minuteOptions, "minuto", "minutos");
        cmbMinutes.setSelectedItem(HeadSoccer.DEFAULT_MATCH_MINUTES);
        Integer[] goalOptions = new Integer[HeadSoccer.GOAL_LIMITS.length];
        for (int i = 0; i < goalOptions.length; i++) {
            goalOptions[i] = HeadSoccer.GOAL_LIMITS[i];
        }
        cmbGoals = unitCombo(goalOptions, "gol", "goles");
        cmbGoals.setSelectedItem(HeadSoccer.DEFAULT_GOAL_LIMIT);

        // La resolución siempre está activa (su píldora va resaltada); el clic abre la lista.
        chipResolution = new ToggleChip(RESOLUTION_TEXT, () -> cmbResolution.showPopup());
        chipResolution.setSelected(true);
        cmbResolution = FormFields.styledCombo(new JComboBox<>(FieldResolution.values()));
        cmbResolution.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                    boolean isSelected, boolean cellHasFocus) {
                String text = "";
                if (value instanceof FieldResolution) {
                    FieldResolution resolution = (FieldResolution) value;
                    text = resolution.getLabel()
                            + (resolution.fits(screenArea.width, screenArea.height) ? "" : DOES_NOT_FIT_TEXT);
                }
                return super.getListCellRendererComponent(list, text, index, isSelected, cellHasFocus);
            }
        });

        lblSummary = new ShadowLabel("", Theme.SECTION, Theme.TEXT_ON_DARK, SwingConstants.CENTER);
        btnBack = ArcadeButton.navigation("RETURN");
        btnPlay = ArcadeButton.navigation("PLAY");

        add(lblBallTitle);
        add(lblTypeTitle);
        add(pnlBalls);
        add(chipTime);
        add(cmbMinutes);
        add(chipGoals);
        add(cmbGoals);
        add(chipResolution);
        add(cmbResolution);
        add(lblSummary);
        add(btnBack);
        add(btnPlay);

        refreshControls();
    }

    public void prepareActions() {
        // Elegir un valor en una lista activa su tipo de partido.
        cmbMinutes.addActionListener(e -> selectMatchType(HeadSoccer.MATCH_BY_TIME));
        cmbGoals.addActionListener(e -> selectMatchType(HeadSoccer.MATCH_BY_GOALS));
        cmbResolution.addActionListener(e -> {
            resolutionChosen = true;
            updateSummary();
        });
        btnBack.addActionListener(e -> goBack());
        btnPlay.addActionListener(e -> play());
    }

    /** Lista desplegable de enteros que se muestran con su unidad ("1 minuto", "5 goles"). */
    private static JComboBox<Integer> unitCombo(Integer[] options, String singular, String plural) {
        JComboBox<Integer> combo = FormFields.styledCombo(new JComboBox<>(options));
        combo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                    boolean isSelected, boolean cellHasFocus) {
                String text = value + " " + (Integer.valueOf(1).equals(value) ? singular : plural);
                return super.getListCellRendererComponent(list, text, index, isSelected, cellHasFocus);
            }
        });
        return combo;
    }

    /**
     * Recibe la configuración con el estadio elegido. El tipo de partido, el balón, los minutos y
     * los goles se conservan de la vez anterior durante la sesión (la primera vez: por tiempo,
     * {@link HeadSoccer#DEFAULT_MATCH_MINUTES} minutos y el balón por defecto).
     */
    public void prepareSettings(MatchSetup newSetup) {
        this.setup = newSetup;
        // La resolución arranca en la más parecida a la ventana actual, sin contar como elegida.
        screenArea = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        cmbResolution.setSelectedItem(FieldResolution.closestTo(gui.getWidth()));
        resolutionChosen = false;
        refreshControls();
    }

    private void goBack() {
        gui.backToStadiumSelect();
    }

    private void selectBall(String type) {
        ballType = type;
        refreshControls();
    }

    private void selectMatchType(String type) {
        matchType = type;
        refreshControls();
    }

    private boolean isByGoals() {
        return HeadSoccer.MATCH_BY_GOALS.equals(matchType);
    }

    /** @return minutos (por tiempo) o goles para ganar (por goles) elegidos */
    private int targetValue() {
        return (Integer) (isByGoals() ? cmbGoals : cmbMinutes).getSelectedItem();
    }

    /** Sincroniza las tarjetas, los interruptores y el resumen con lo elegido. */
    private void refreshControls() {
        for (BallCard card : ballCards) {
            card.setSelected(card.getBallType().equals(ballType));
        }
        chipTime.setSelected(!isByGoals());
        chipGoals.setSelected(isByGoals());
        updateSummary();
    }

    /** @return la resolución elegida en la lista */
    private FieldResolution selectedResolution() {
        Object selected = cmbResolution.getSelectedItem();
        return selected instanceof FieldResolution ? (FieldResolution) selected : FieldResolution.SMALL;
    }

    /** "Estadio Clásico · Balón Bomba · 3 min · 1280 × 800" o "… · Primero a 5 goles · …". */
    private void updateSummary() {
        String stadium = setup != null && setup.getStadiumName() != null ? setup.getStadiumName() : "";
        String match = isByGoals() ? "Primero a " + targetValue() + " goles" : targetValue() + " min";
        lblSummary.setText(stadium + SEPARATOR + "Balón " + ballType + SEPARATOR + match
                + SEPARATOR + selectedResolution().getDimensions());
        fitSummaryFont();
    }

    /** Achica la fuente del resumen hasta que quepa en la barra (fuentes en caché). */
    private void fitSummaryFont() {
        int width = lblSummary.getWidth();
        if (width <= 0) {
            return;
        }
        int size = scaled(SUMMARY_FONT_SIZE);
        Font font = CharacterCard.font(Font.BOLD, size);
        FontMetrics metrics = getFontMetrics(font);
        while (size > MIN_SUMMARY_FONT_SIZE && metrics.stringWidth(lblSummary.getText()) > width) {
            size--;
            font = CharacterCard.font(Font.BOLD, size);
            metrics = getFontMetrics(font);
        }
        if (!font.equals(lblSummary.getFont())) {
            lblSummary.setFont(font);
        }
    }

    /** Valida con el dominio, crea el partido y lo muestra; si algo falla, avisa y no avanza. */
    private void play() {
        MatchSetup finalSetup = setup.withBallType(ballType).withMatch(matchType, targetValue());
        try {
            gui.getDomain().validateMatchSettings(finalSetup.getModality(), finalSetup.getAIProfile(),
                    finalSetup.getMatchType(), finalSetup.getTargetValue());
            gui.getDomain().createNewMatch(finalSetup.getModality(), finalSetup.getAIProfile(),
                    finalSetup.getMatchType(), finalSetup.getTargetValue(),
                    finalSetup.getPlayer1Name(), finalSetup.getPlayer1Country(), finalSetup.getPlayer1CharacterId(),
                    finalSetup.getPlayer2Name(), finalSetup.getPlayer2Country(), finalSetup.getPlayer2CharacterId(),
                    finalSetup.getStadiumName(), finalSetup.getBallType());
            if (resolutionChosen) {
                gui.applyResolution(selectedResolution());
            }
            gui.showMatch();
        } catch (DOPOSoccerException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error de Configuración", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** Dos columnas en el área verde, resumen en la barra oscura y botones en las esquinas. */
    @Override
    public void doLayout() {
        int w = getWidth();
        int h = getHeight();
        int top = (int) Math.round(h * AREA_TOP);
        int bottom = (int) Math.round(h * AREA_BOTTOM);
        int gap = scaled(GAP);
        int titleH = scaled(TITLE_HEIGHT);
        Font sectionFont = CharacterCard.font(Font.BOLD, scaled(Theme.SECTION.getSize()));
        lblBallTitle.setFont(sectionFont);
        lblTypeTitle.setFont(sectionFont);

        // Columna izquierda: título y las tres tarjetas de balón.
        int leftX = (int) Math.round(w * LEFT_COLUMN_LEFT);
        int leftW = (int) Math.round(w * LEFT_COLUMN_RIGHT) - leftX;
        lblBallTitle.setBounds(leftX, top, leftW, titleH);
        ((GridLayout) pnlBalls.getLayout()).setHgap(gap);
        pnlBalls.setBounds(leftX, top + titleH + gap / 2, leftW, bottom - top - titleH - gap / 2);

        // Columna derecha: título y el bloque del tipo de partido, centrados.
        int rightX = (int) Math.round(w * RIGHT_COLUMN_LEFT);
        int rightW = (int) Math.round(w * RIGHT_COLUMN_RIGHT) - rightX;
        lblTypeTitle.setBounds(rightX, top, rightW, titleH);
        int blockW = Math.min(rightW, scaled(TYPE_BLOCK_WIDTH));
        int blockX = rightX + (rightW - blockW) / 2;
        int toggleH = scaled(TOGGLE_HEIGHT);
        int comboH = scaled(FormFields.FIELD_HEIGHT);
        int innerGap = scaled(Theme.SPACE_8);
        int unitH = toggleH + innerGap + comboH;
        int areaTop = top + titleH;
        // Tres bloques iguales (tiempo, goles y resolución); el espacio entre ellos se ajusta.
        int sectionGap = Math.max(scaled(MIN_SECTION_GAP),
                Math.min(scaled(SECTION_GAP), (bottom - areaTop - 3 * unitH) / 2));
        int blockH = 3 * unitH + 2 * sectionGap;
        int y = areaTop + Math.max(0, (bottom - areaTop - blockH) / 2);
        chipTime.setBounds(blockX, y, blockW, toggleH);
        y += toggleH + innerGap;
        cmbMinutes.setBounds(blockX, y, blockW, comboH);
        y += comboH + sectionGap;
        chipGoals.setBounds(blockX, y, blockW, toggleH);
        y += toggleH + innerGap;
        cmbGoals.setBounds(blockX, y, blockW, comboH);
        y += comboH + sectionGap;
        chipResolution.setBounds(blockX, y, blockW, toggleH);
        y += toggleH + innerGap;
        cmbResolution.setBounds(blockX, y, blockW, comboH);
        Font comboFont = CharacterCard.font(Font.PLAIN, scaled(Theme.BODY.getSize()));
        cmbMinutes.setFont(comboFont);
        cmbGoals.setFont(comboFont);
        cmbResolution.setFont(comboFont);

        int barX = (int) Math.round(w * BAR_LEFT);
        int barY = (int) Math.round(h * BAR_TOP);
        lblSummary.setBounds(barX, barY, (int) Math.round(w * BAR_RIGHT) - barX,
                (int) Math.round(h * BAR_BOTTOM) - barY);
        fitSummaryFont();

        layoutNavButtons(btnBack, btnPlay);
    }
}
