package presentation;

import domain.DOPOSoccerException;
import domain.HeadSoccer;
import domain.Log;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/**
 * Registro del usuario ("Enter data"): segunda pantalla, después de la portada. El usuario
 * escribe su nombre y elige su país favorito; queda registrado como el Jugador 1 de todas las
 * partidas y su perfil (monedas y victorias) se muestra en el menú principal.
 * <p>Directo sobre el panel de vidrio translúcido de la imagen (sin recuadro propio; los textos
 * llevan sombra para leerse sobre el fondo): el título, el nombre con su contador de letras, el país favorito con
 * una vista previa de su tiro de poder (bandera, ícono, daño y efecto) y una línea de estado que
 * avisa si el nombre ya tiene un perfil guardado ("¡Hola de nuevo!"). Todo se mide en fracciones
 * del panel, así que crece con la ventana.
 */
public class RegisterPanel extends BackgroundPanel {

    private static final String BACKGROUND_IMAGE = "Imagen_Capa_1_1";

    /*
     * Panel de vidrio medido sobre Imagen_Capa_1_1, como fracción del ancho/alto de la imagen:
     * 0.246–0.756 × 0.203–0.827; el rótulo "ENTER DATA" lo tapa arriba hasta 0.308, así que el
     * contenido empieza en CONTENT_TOP.
     */
    private static final double BOX_LEFT = 0.246;
    private static final double BOX_RIGHT = 0.756;
    private static final double CONTENT_TOP = 0.322;
    private static final double BOX_BOTTOM = 0.827;

    /** Márgenes de diseño (crecen con {@link #scaled}). */
    private static final int CARD_MARGIN_X = 18;
    private static final int CARD_MARGIN_BOTTOM = 14;
    private static final int CARD_PADDING_X = 22;
    private static final int CARD_PADDING_Y = 10;

    /*
     * Reparto del alto del contenido (fracciones). Lo que sobra se reparte en 4 espacios
     * grandes (entre bloques) y 2 pequeños (entre cada etiqueta y su campo).
     */
    private static final double TITLE_SHARE = 0.16;
    private static final double LABEL_SHARE = 0.08;
    private static final double FIELD_SHARE = 0.13;
    private static final double PREVIEW_SHARE = 0.18;
    private static final double STATUS_SHARE = 0.08;
    private static final double TIGHT_GAP_SHARE = 0.015;

    private static final String TITLE_TEXT = "REGISTRA TU PERFIL";
    private static final String HINT_TEXT = "Serás el Jugador 1 en todas las partidas.";
    private static final String WELCOME_BACK_TEXT = "¡Hola de nuevo! Recuperarás tus monedas y personajes.";
    private static final String NEW_PROFILE_TEXT = "Perfil nuevo: empiezas con los 3 personajes base.";

    /** Fuente de los títulos arcade, en caché por tamaño. */
    private static final Map<Integer, Font> TITLE_FONTS = new HashMap<>();

    private final HeadSoccerGUI gui;

    private ShadowLabel lblTitle;
    private JLabel lblName;
    private JLabel lblCounter;
    private JTextField txtUsername;
    private JLabel lblCountry;
    private JComboBox<String> cmbCountry;
    private CountryPreview pnlPreview;
    private JLabel lblStatus;
    private JButton btnBack;
    private JButton btnContinue;
    /** Zona del formulario dentro del vidrio (se calcula en doLayout). */
    private final Rectangle card = new Rectangle();

    public RegisterPanel(HeadSoccerGUI gui) {
        super(BACKGROUND_IMAGE);
        this.gui = gui;
        prepareElements();
        prepareActions();
    }

    public void prepareElements() {
        setLayout(null);

        lblTitle = new ShadowLabel(TITLE_TEXT, Theme.SUBTITLE, Theme.POWER, SwingConstants.CENTER);
        lblName = formLabel("Nombre de usuario", SwingConstants.LEFT, Theme.TEXT_ON_DARK);
        lblCounter = formLabel("0/" + FormFields.MAX_NAME_LENGTH, SwingConstants.RIGHT, Theme.TEXT_ON_DARK);
        txtUsername = FormFields.textField("", FormFields.MAX_NAME_LENGTH, "Tu nombre en el menú y en el HUD");
        lblCountry = formLabel("País favorito", SwingConstants.LEFT, Theme.TEXT_ON_DARK);
        cmbCountry = FormFields.countryCombo(HeadSoccer.DEFAULT_PLAYER1_COUNTRY);
        cmbCountry.setToolTipText("Empiezas cada partida con este país (lo puedes cambiar al elegir país)");
        pnlPreview = new CountryPreview();
        lblStatus = formLabel(HINT_TEXT, SwingConstants.CENTER, Theme.TEXT_MUTED);

        btnBack = ArcadeButton.navigation("RETURN");
        btnContinue = ArcadeButton.navigation("NEXT");

        for (JComponent component : new JComponent[] { lblTitle, lblName, lblCounter, txtUsername, lblCountry,
                cmbCountry, pnlPreview, lblStatus, btnBack, btnContinue }) {
            add(component);
        }
        updateCountryPreview();
    }

    public void prepareActions() {
        txtUsername.addActionListener(e -> register());
        txtUsername.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                updateNameStatus();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                updateNameStatus();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                updateNameStatus();
            }
        });
        cmbCountry.addActionListener(e -> updateCountryPreview());
        btnContinue.addActionListener(e -> register());
        btnBack.addActionListener(e -> gui.showScreen(HeadSoccerGUI.START));
    }

    /** Al entrar a la pantalla, el cursor queda listo en el nombre. */
    public void prepareRegistration() {
        updateNameStatus();
        txtUsername.requestFocusInWindow();
    }

    /** Registra el perfil en el dominio y pasa al menú principal con el encabezado actualizado. */
    private void register() {
        try {
            gui.getDomain().registerProfile(txtUsername.getText(), (String) cmbCountry.getSelectedItem());
            gui.refresh();
            gui.showScreen(HeadSoccerGUI.MENU);
        } catch (DOPOSoccerException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error de Registro", JOptionPane.ERROR_MESSAGE);
            txtUsername.requestFocusInWindow();
        }
    }

    /** Contador de letras y aviso de perfil guardado o nuevo, mientras se escribe. */
    private void updateNameStatus() {
        String name = txtUsername.getText();
        int length = name.length();
        lblCounter.setText(length + "/" + FormFields.MAX_NAME_LENGTH);
        lblCounter.setForeground(length >= FormFields.MAX_NAME_LENGTH ? Theme.POWER : Theme.TEXT_ON_DARK);
        if (name.trim().isEmpty()) {
            lblStatus.setText(HINT_TEXT);
            lblStatus.setForeground(Theme.TEXT_MUTED);
        } else if (gui.getDomain().hasSavedProfile(name)) {
            lblStatus.setText(WELCOME_BACK_TEXT);
            lblStatus.setForeground(Theme.OWNED);
        } else {
            lblStatus.setText(NEW_PROFILE_TEXT);
            lblStatus.setForeground(Theme.ACCENT);
        }
    }

    private void updateCountryPreview() {
        pnlPreview.setCountry((String) cmbCountry.getSelectedItem());
    }

    /** Formulario dentro del vidrio (debajo del rótulo), con filas de alturas proporcionales. */
    @Override
    public void doLayout() {
        int w = getWidth();
        int h = getHeight();
        int boxX = (int) Math.round(w * BOX_LEFT);
        int boxW = (int) Math.round(w * BOX_RIGHT) - boxX;
        int top = (int) Math.round(h * CONTENT_TOP);
        int bottom = (int) Math.round(h * BOX_BOTTOM) - scaled(CARD_MARGIN_BOTTOM);
        int marginX = scaled(CARD_MARGIN_X);
        card.setBounds(boxX + marginX, top, boxW - 2 * marginX, bottom - top);

        int padX = scaled(CARD_PADDING_X);
        int padY = scaled(CARD_PADDING_Y);
        int x = card.x + padX;
        int width = card.width - 2 * padX;
        int innerH = card.height - 2 * padY;
        int titleH = share(innerH, TITLE_SHARE);
        int labelH = share(innerH, LABEL_SHARE);
        int fieldH = share(innerH, FIELD_SHARE);
        int previewH = share(innerH, PREVIEW_SHARE);
        int statusH = share(innerH, STATUS_SHARE);
        int tight = share(innerH, TIGHT_GAP_SHARE);
        int used = titleH + 2 * (labelH + tight + fieldH) + previewH + statusH;
        int big = Math.max(0, (innerH - used) / 4);

        int y = card.y + padY;
        lblTitle.setBounds(x, y, width, titleH);
        y += titleH + big;
        lblName.setBounds(x, y, width, labelH);
        lblCounter.setBounds(x, y, width, labelH);
        y += labelH + tight;
        txtUsername.setBounds(x, y, width, fieldH);
        y += fieldH + big;
        lblCountry.setBounds(x, y, width, labelH);
        y += labelH + tight;
        cmbCountry.setBounds(x, y, width, fieldH);
        y += fieldH + big;
        pnlPreview.setBounds(x, y, width, previewH);
        y += previewH + big;
        lblStatus.setBounds(x, y, width, statusH);

        updateFonts(titleH, labelH, fieldH, statusH);
        layoutNavButtons(btnBack, btnContinue);
    }

    /** Fuentes según la altura de cada fila (en caché; solo se cambian si cambia el tamaño). */
    private void updateFonts(int titleH, int labelH, int fieldH, int statusH) {
        setFontIfChanged(lblTitle, titleFont(Math.round(titleH * 0.78f)));
        Font labelFont = CharacterCard.font(Font.BOLD, Math.round(labelH * 0.78f));
        setFontIfChanged(lblName, labelFont);
        setFontIfChanged(lblCountry, labelFont);
        setFontIfChanged(lblCounter, CharacterCard.font(Font.BOLD, Math.round(labelH * 0.68f)));
        Font fieldFont = CharacterCard.font(Font.PLAIN, Math.round(fieldH * 0.48f));
        setFontIfChanged(txtUsername, fieldFont);
        setFontIfChanged(cmbCountry, fieldFont);
        setFontIfChanged(lblStatus, fitFont(lblStatus, Font.BOLD, Math.round(statusH * 0.72f), lblStatus.getWidth()));
    }

    /** La fuente más grande (hasta {@code size}) con la que cabe el texto más largo de la línea de estado. */
    private Font fitFont(JComponent component, int style, int size, int width) {
        int current = Math.max(8, size);
        Font font = CharacterCard.font(style, current);
        while (current > 8 && widest(component, font) > width) {
            current--;
            font = CharacterCard.font(style, current);
        }
        return font;
    }

    private static int widest(JComponent component, Font font) {
        FontMetrics metrics = component.getFontMetrics(font);
        return Math.max(metrics.stringWidth(WELCOME_BACK_TEXT),
                Math.max(metrics.stringWidth(NEW_PROFILE_TEXT), metrics.stringWidth(HINT_TEXT)));
    }

    private static void setFontIfChanged(JComponent component, Font font) {
        if (!font.equals(component.getFont())) {
            component.setFont(font);
        }
    }

    private static Font titleFont(int size) {
        return TITLE_FONTS.computeIfAbsent(Math.max(10, size), s -> new Font("Impact", Font.ITALIC, s));
    }

    private static int share(int total, double fraction) {
        return (int) Math.round(total * fraction);
    }

    /** Etiqueta con sombra, para leerse sobre el vidrio translúcido del fondo. */
    private static JLabel formLabel(String text, int alignment, Color color) {
        return new ShadowLabel(text, Theme.SECTION, color, alignment);
    }

    /**
     * Vista previa del país favorito: bandera, ícono del tiro y dos líneas ("Rayo · Daño 60" y
     * "Efecto: Electrocutado 3 s"), con un borde del color del país. Se pinta en código y escala
     * con su alto; la descripción completa del efecto queda en el tooltip.
     */
    private static final class CountryPreview extends JComponent {

        private static final long serialVersionUID = 1L;

        private String country;
        private String shotLine = "";
        private String effectLine = "";
        private Color accent = Theme.HUD_CARD_BORDER;
        private Color fill = Theme.HUD_PILL;

        CountryPreview() {
            setOpaque(false);
        }

        void setCountry(String newCountry) {
            country = newCountry;
            PowerVisual visual = PowerVisual.byCountry(newCountry);
            accent = visual != null ? visual.getPrimary() : Theme.HUD_CARD_BORDER;
            fill = visual != null ? FxPalette.alpha(visual.getPrimary(), 40) : Theme.HUD_PILL;
            try {
                shotLine = HeadSoccer.getCountrySkillName(newCountry) + " · Daño "
                        + HeadSoccer.getCountryShotDamage(newCountry);
                effectLine = "Efecto: " + HeadSoccer.getCountryEffectName(newCountry) + " "
                        + seconds(HeadSoccer.getCountryEffectDuration(newCountry));
                setToolTipText(HeadSoccer.getCountryEffectDescription(newCountry));
            } catch (DOPOSoccerException e) {
                Log.record("RegisterPanel.CountryPreview (" + newCountry + ")", e);
                shotLine = newCountry;
                effectLine = "";
                setToolTipText(null);
            }
            repaint();
        }

        /** "3 s" o "1.5 s". */
        private static String seconds(float value) {
            return (value == Math.rint(value) ? String.valueOf((int) value) : String.valueOf(value)) + " s";
        }

        @Override
        protected void paintComponent(Graphics g) {
            if (country == null) {
                return;
            }
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            int w = getWidth();
            int h = getHeight();
            int arc = Math.max(8, h / 3);
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, w - 1, h - 1, arc, arc);
            g2.setColor(accent);
            g2.setStroke(new BasicStroke(Math.max(1.5f, h / 30f)));
            g2.drawRoundRect(1, 1, w - 3, h - 3, arc, arc);

            int pad = Math.max(4, h / 6);
            int flagH = Math.round(h * 0.52f);
            int flagW = Math.round(flagH * 1.5f);
            int iconSize = h - 2 * pad;
            Font shotFont = CharacterCard.font(Font.BOLD, Math.max(9, Math.round(h * 0.32f)));
            Font effectFont = CharacterCard.font(Font.BOLD, Math.max(8, Math.round(h * 0.27f)));
            FontMetrics shotMetrics = g2.getFontMetrics(shotFont);
            FontMetrics effectMetrics = g2.getFontMetrics(effectFont);
            int textW = Math.max(shotMetrics.stringWidth(shotLine), effectMetrics.stringWidth(effectLine));
            int gap = pad;
            int total = flagW + gap + iconSize + gap + textW;
            int x = Math.max(pad, (w - total) / 2);

            CountryFlag.paintFlag(g2, country, x, (h - flagH) / 2f, flagW, flagH);
            x += flagW + gap;
            PowerVisual visual = PowerVisual.byCountry(country);
            if (visual != null) {
                BufferedImage icon = PowerIcons.icon(visual, iconSize);
                g2.drawImage(icon, x, pad, null);
            }
            x += iconSize + gap;

            int textH = shotMetrics.getHeight() + effectMetrics.getHeight();
            int baseline = (h - textH) / 2 + shotMetrics.getAscent();
            g2.setFont(shotFont);
            drawShadowed(g2, shotLine, Theme.POWER, x, baseline);
            g2.setFont(effectFont);
            drawShadowed(g2, effectLine, Theme.EFFECT_ALERT, x,
                    baseline + shotMetrics.getDescent() + effectMetrics.getAscent());
            g2.dispose();
        }

        /** Texto con sombra (como {@link ShadowLabel}), para leerse sobre el vidrio del fondo. */
        private static void drawShadowed(Graphics2D g2, String text, Color color, int x, int baseline) {
            g2.setColor(Theme.TEXT_SHADOW);
            g2.drawString(text, x + 1, baseline + 1);
            g2.setColor(color);
            g2.drawString(text, x, baseline);
        }
    }
}
