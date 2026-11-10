package presentation;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;

/**
 * Portada: primera pantalla de la aplicación, con la imagen de presentación
 * y el botón arcade para pasar al registro del usuario.
 */
public class StartPanel extends BackgroundPanel {

    private static final String BACKGROUND_IMAGE = "Imagen_Capa_1";
    private static final int START_BUTTON_WIDTH = 300;
    private static final int START_BUTTON_HEIGHT = 64;
    /** Margen inferior para que el botón descanse limpio sobre el césped de la portada. */
    private static final int START_BUTTON_BOTTOM_MARGIN = 40;

    private final HeadSoccerGUI gui;

    private JPanel pnlActions;
    private JButton btnStart;

    public StartPanel(HeadSoccerGUI gui) {
        super(BACKGROUND_IMAGE);
        this.gui = gui;
        prepareElements();
        prepareActions();
    }

    public void prepareElements() {
        setLayout(new BorderLayout());

        // Botón arcade con estilo llamativo e inmersivo
        btnStart = new ArcadeButton("¡Comenzar Juego!");
        btnStart.setPreferredSize(new Dimension(START_BUTTON_WIDTH, START_BUTTON_HEIGHT));

        pnlActions = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        pnlActions.setOpaque(false);
        // Margen inferior para que descanse limpio sobre el césped de la portada
        pnlActions.setBorder(BorderFactory.createEmptyBorder(0, 0, START_BUTTON_BOTTOM_MARGIN, 0));
        pnlActions.add(btnStart);

        add(pnlActions, BorderLayout.SOUTH);
    }

    /** El botón y su margen inferior crecen con la ventana (con tope) antes de acomodarse. */
    @Override
    public void doLayout() {
        Dimension size = new Dimension(scaled(START_BUTTON_WIDTH), scaled(START_BUTTON_HEIGHT));
        if (!size.equals(btnStart.getPreferredSize())) {
            btnStart.setPreferredSize(size);
            pnlActions.setBorder(BorderFactory.createEmptyBorder(0, 0, scaled(START_BUTTON_BOTTOM_MARGIN), 0));
            btnStart.invalidate();
        }
        scaleButtonText(btnStart);
        super.doLayout();
    }

    public void prepareActions() {
        btnStart.addActionListener(e -> gui.showRegister());
    }
}