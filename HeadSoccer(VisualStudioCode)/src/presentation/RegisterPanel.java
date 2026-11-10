package presentation;

import domain.DOPOSoccerException;
import domain.HeadSoccer;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

/**
 * Registro del usuario ("Enter data"): segunda pantalla, después de la portada. El usuario
 * escribe su nombre y elige su país favorito; queda registrado como el Jugador 1 de todas las
 * partidas y su perfil (monedas y victorias) se muestra en el menú principal.
 */
public class RegisterPanel extends BackgroundPanel {

    private static final String BACKGROUND_IMAGE = "Imagen_Capa_1_1";

    /*
     * Recuadro azul medido sobre Imagen_Capa_1_1 (debajo del rótulo "Enter data"), como fracción
     * del ancho/alto de la imagen; la imagen se escala al panel, así que las fracciones se conservan.
     */
    private static final double BOX_LEFT = 0.300;
    private static final double BOX_TOP = 0.365;
    private static final double BOX_RIGHT = 0.708;
    private static final double BOX_BOTTOM = 0.765;

    private static final int BUTTON_HEIGHT = 50;
    private static final int BACK_BUTTON_WIDTH = 184;
    private static final int CONTINUE_BUTTON_WIDTH = 248;

    private final HeadSoccerGUI gui;

    private JPanel pnlForm;
    private JTextField txtUsername;
    private JComboBox<String> cmbCountry;
    private JButton btnBack;
    private JButton btnContinue;

    public RegisterPanel(HeadSoccerGUI gui) {
        super(BACKGROUND_IMAGE);
        this.gui = gui;
        prepareElements();
        prepareActions();
    }

    public void prepareElements() {
        setLayout(null);

        JLabel lblTitle = new JLabel("Registra tu perfil", SwingConstants.CENTER);
        lblTitle.setFont(Theme.SUBTITLE);
        lblTitle.setForeground(Theme.TEXT_ON_LIGHT);

        txtUsername = FormFields.textField("", FormFields.MAX_NAME_LENGTH, "Tu nombre en el menú y en el HUD");
        cmbCountry = FormFields.countryCombo(HeadSoccer.DEFAULT_PLAYER1_COUNTRY);

        JLabel lblHint = new JLabel("Serás el Jugador 1 en todas las partidas.", SwingConstants.CENTER);
        lblHint.setFont(Theme.LABEL);
        lblHint.setForeground(Theme.TEXT_SUBTLE);

        pnlForm = new JPanel(new GridBagLayout());
        pnlForm.setOpaque(false);
        pnlForm.add(lblTitle, row(0, 0));
        pnlForm.add(FormFields.labeledField("Nombre de usuario", txtUsername), row(1, Theme.SPACE_16));
        pnlForm.add(FormFields.labeledField("País favorito", cmbCountry), row(2, Theme.SPACE_8));
        pnlForm.add(lblHint, row(3, Theme.SPACE_16));

        btnBack = new ArcadeButton("Volver");
        btnContinue = new ArcadeButton("Continuar");

        add(pnlForm);
        add(btnBack);
        add(btnContinue);
    }

    public void prepareActions() {
        txtUsername.addActionListener(e -> register());
        btnContinue.addActionListener(e -> register());
        btnBack.addActionListener(e -> gui.showScreen(HeadSoccerGUI.START));
    }

    /** Al entrar a la pantalla, el cursor queda listo en el nombre. */
    public void prepareRegistration() {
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

    /** Formulario dentro del recuadro azul; botones en las esquinas inferiores. */
    @Override
    public void doLayout() {
        int w = getWidth();
        int h = getHeight();
        int boxX = (int) Math.round(w * BOX_LEFT);
        int boxY = (int) Math.round(h * BOX_TOP);
        int boxWidth = (int) Math.round(w * BOX_RIGHT) - boxX;
        int boxHeight = (int) Math.round(h * BOX_BOTTOM) - boxY;
        pnlForm.setBounds(boxX + Theme.SPACE_32, boxY, boxWidth - 2 * Theme.SPACE_32, boxHeight);

        int margin = scaled(Theme.SPACE_16);
        int buttonHeight = scaled(BUTTON_HEIGHT);
        int continueWidth = scaled(CONTINUE_BUTTON_WIDTH);
        int buttonY = h - margin - buttonHeight;
        btnBack.setBounds(margin, buttonY, scaled(BACK_BUTTON_WIDTH), buttonHeight);
        btnContinue.setBounds(w - margin - continueWidth, buttonY, continueWidth, buttonHeight);
        scaleButtonText(btnBack, btnContinue);
    }

    /** Fila del formulario a todo el ancho; GridBagLayout centra el bloque en el recuadro. */
    private static GridBagConstraints row(int index, int topGap) {
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.gridy = index;
        constraints.weightx = 1;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.insets = new Insets(topGap, 0, 0, 0);
        return constraints;
    }
}
