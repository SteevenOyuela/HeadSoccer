package presentation;

import domain.HeadSoccer;
import domain.POOBSoccerException;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;

/**
 * Selección de jugadores de la "Partida Casual": cada jugador escribe su nombre y elige su país
 * dentro de su círculo del fondo, y ve una vista previa de su personaje junto al "VS".
 * "Iniciar Partida" crea el partido con esos datos; "Volver al menú principal" regresa al menú.
 */
public class PlayerSelectPanel extends BackgroundPanel {

    private static final String BACKGROUND_IMAGE = "Imagen_Capa_4";

    /*
     * Zonas medidas sobre Imagen_Capa_4, como fracción del ancho/alto de la imagen (la imagen se
     * escala al panel, así que las fracciones se conservan). Por jugador, de arriba hacia abajo:
     * nombre (entre el borde del recuadro verde y el aro), personaje (dentro del aro) y país
     * (entre el aro y el borde inferior del recuadro).
     */
    private static final double CIRCLE_CENTER_X_P1 = 0.191;
    private static final double CIRCLE_CENTER_X_P2 = 0.810;
    private static final double CIRCLE_CENTER_Y = 0.490;
    private static final double FIELD_GROUP_WIDTH = 0.230;
    private static final double NAME_TOP = 0.160;
    private static final double NAME_BOTTOM = 0.282;
    private static final double COUNTRY_TOP = 0.692;
    private static final double COUNTRY_BOTTOM = 0.814;

    /** Escala del personaje dentro del aro (cabe holgado en el círculo interior). */
    private static final float PREVIEW_SCALE = 2.0f;
    /** Repintado de la vista previa (≈30 FPS) para que los personajes parpadeen. */
    private static final int PREVIEW_DELAY_MS = 33;

    private static final int BUTTON_HEIGHT = 50;
    private static final int BACK_BUTTON_WIDTH = 344;
    private static final int START_BUTTON_WIDTH = 248;
    private static final int FIELD_HEIGHT = 28;
    private static final int MAX_NAME_LENGTH = 14;

    private final HeadSoccerGUI gui;

    /** Configuración elegida en el menú; la fija {@link #prepareSelection(String, String)}. */
    private String modality = MenuPanel.MODALITY_PVP;
    private String matchType = "";

    private JPanel pnlNameP1;
    private JPanel pnlNameP2;
    private JPanel pnlCountryP1;
    private JPanel pnlCountryP2;
    private JTextField txtNameP1;
    private JTextField txtNameP2;
    private JComboBox<String> cmbCountryP1;
    private JComboBox<String> cmbCountryP2;
    private JButton btnBack;
    private JButton btnStart;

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

        txtNameP1 = nameField();
        txtNameP2 = nameField();
        cmbCountryP1 = countryCombo(HeadSoccer.DEFAULT_PLAYER1_COUNTRY);
        cmbCountryP2 = countryCombo(HeadSoccer.DEFAULT_PLAYER2_COUNTRY);
        pnlNameP1 = labeledField("Nombre o usuario", txtNameP1);
        pnlNameP2 = labeledField("Nombre o usuario", txtNameP2);
        pnlCountryP1 = labeledField("Seleccionar el país", cmbCountryP1);
        pnlCountryP2 = labeledField("Seleccionar el país", cmbCountryP2);

        btnBack = new ArcadeButton("Volver al menú principal");
        btnStart = new ArcadeButton("Iniciar Partida");

        spriteP1 = new CharacterSprite(1);
        spriteP2 = new CharacterSprite(2);

        add(pnlNameP1);
        add(pnlNameP2);
        add(pnlCountryP1);
        add(pnlCountryP2);
        add(btnBack);
        add(btnStart);
    }

    public void prepareActions() {
        // La vista previa cambia de bandera en cuanto se elige otro país.
        cmbCountryP1.addActionListener(e -> repaint());
        cmbCountryP2.addActionListener(e -> repaint());
        txtNameP1.addActionListener(e -> txtNameP2.requestFocusInWindow());
        txtNameP2.addActionListener(e -> startCasualMatch());

        btnBack.addActionListener(e -> backToMenu());
        btnStart.addActionListener(e -> startCasualMatch());

        previewTimer = new Timer(PREVIEW_DELAY_MS, e -> repaint());
    }

    /**
     * Prepara la pantalla con la configuración elegida en el menú y arranca la vista previa.
     * Conserva los nombres y países de la selección anterior para no tener que reescribirlos.
     */
    public void prepareSelection(String modality, String matchType) {
        this.modality = modality;
        this.matchType = matchType;
        spriteP1.resetFacing();
        spriteP2.resetFacing();
        previewTimer.start();
        txtNameP1.requestFocusInWindow();
    }

    /**
     * Lee los nombres y países, crea el partido en el dominio y pasa a la pantalla de juego.
     * Un nombre en blanco se reemplaza por "Jugador 1" o "Jugador 2".
     */
    public void startCasualMatch() {
        String name1 = nameOrDefault(txtNameP1, HeadSoccer.DEFAULT_PLAYER1_NAME);
        String name2 = nameOrDefault(txtNameP2, HeadSoccer.DEFAULT_PLAYER2_NAME);
        String country1 = (String) cmbCountryP1.getSelectedItem();
        String country2 = (String) cmbCountryP2.getSelectedItem();
        try {
            gui.getDomain().createNewMatch(modality, matchType, HeadSoccer.DEFAULT_STADIUM,
                    name1, country1, name2, country2);
            previewTimer.stop();
            gui.showMatch();
        } catch (POOBSoccerException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "POOBSoccer", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** Detiene la vista previa (y el partido, si quedó activo) y regresa al menú principal. */
    private void backToMenu() {
        previewTimer.stop();
        gui.stopMatchLoop();
        gui.showScreen(HeadSoccerGUI.MENU);
    }

    /** Coloca el nombre sobre cada aro, el país debajo y los botones en las esquinas inferiores. */
    @Override
    public void doLayout() {
        int w = getWidth();
        int h = getHeight();
        int groupWidth = (int) Math.round(w * FIELD_GROUP_WIDTH);
        int nameY = (int) Math.round(h * NAME_TOP);
        int nameHeight = (int) Math.round(h * NAME_BOTTOM) - nameY;
        int countryY = (int) Math.round(h * COUNTRY_TOP);
        int countryHeight = (int) Math.round(h * COUNTRY_BOTTOM) - countryY;
        int leftX = centeredX(w, CIRCLE_CENTER_X_P1, groupWidth);
        int rightX = centeredX(w, CIRCLE_CENTER_X_P2, groupWidth);

        pnlNameP1.setBounds(leftX, nameY, groupWidth, nameHeight);
        pnlNameP2.setBounds(rightX, nameY, groupWidth, nameHeight);
        pnlCountryP1.setBounds(leftX, countryY, groupWidth, countryHeight);
        pnlCountryP2.setBounds(rightX, countryY, groupWidth, countryHeight);

        int buttonY = h - Theme.SPACE_16 - BUTTON_HEIGHT;
        btnBack.setBounds(Theme.SPACE_16, buttonY, BACK_BUTTON_WIDTH, BUTTON_HEIGHT);
        btnStart.setBounds(w - Theme.SPACE_16 - START_BUTTON_WIDTH, buttonY, START_BUTTON_WIDTH, BUTTON_HEIGHT);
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

    /** Etiqueta en negro encima de su campo (nombre o país), en una columna de dos filas. */
    private static JPanel labeledField(String text, JComponent field) {
        JLabel label = new JLabel(text, SwingConstants.CENTER);
        label.setFont(Theme.SECTION);
        label.setForeground(Theme.TEXT_BLACK);

        JPanel group = new JPanel(new GridLayout(2, 1, 0, 4));
        group.setOpaque(false);
        group.add(label);
        group.add(field);
        return group;
    }

    private static JTextField nameField() {
        JTextField field = new JTextField();
        field.setFont(Theme.BODY);
        field.setForeground(Theme.TEXT_ON_LIGHT);
        field.setBackground(Theme.SURFACE);
        field.setCaretColor(Theme.TEXT_ON_LIGHT);
        field.setHorizontalAlignment(SwingConstants.CENTER);
        field.setPreferredSize(new Dimension(0, FIELD_HEIGHT));
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER, 1),
                BorderFactory.createEmptyBorder(2, Theme.SPACE_8, 2, Theme.SPACE_8)));
        field.setToolTipText("Si lo dejas en blanco se usará el nombre por defecto");
        ((AbstractDocument) field.getDocument()).setDocumentFilter(new MaxLengthFilter(MAX_NAME_LENGTH));
        return field;
    }

    private static JComboBox<String> countryCombo(String selected) {
        JComboBox<String> combo = new JComboBox<>(CharacterSprite.COUNTRIES);
        combo.setSelectedItem(selected);
        combo.setFont(Theme.BODY);
        combo.setBackground(Theme.SURFACE);
        combo.setForeground(Theme.TEXT_ON_LIGHT);
        combo.setMaximumRowCount(8);
        combo.setPreferredSize(new Dimension(0, FIELD_HEIGHT));
        return combo;
    }

    private static String nameOrDefault(JTextField field, String defaultName) {
        String name = field.getText().trim();
        return name.isEmpty() ? defaultName : name;
    }

    /** Limita la longitud del nombre para que quepa en las tarjetas del HUD. */
    private static final class MaxLengthFilter extends DocumentFilter {
        private final int maxLength;

        MaxLengthFilter(int maxLength) {
            this.maxLength = maxLength;
        }

        @Override
        public void insertString(FilterBypass fb, int offset, String text, AttributeSet attrs)
                throws BadLocationException {
            replace(fb, offset, 0, text, attrs);
        }

        @Override
        public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attrs)
                throws BadLocationException {
            if (text == null) {
                super.replace(fb, offset, length, null, attrs);
                return;
            }
            int room = maxLength - (fb.getDocument().getLength() - length);
            if (room > 0) {
                super.replace(fb, offset, length, text.length() > room ? text.substring(0, room) : text, attrs);
            }
        }
    }
}
