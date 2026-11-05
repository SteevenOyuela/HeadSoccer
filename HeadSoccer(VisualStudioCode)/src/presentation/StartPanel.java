package presentation;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;

/**
 * Portada: primera pantalla de la aplicación, con la imagen de presentación
 * y el botón arcade para pasar al menú principal.
 */
public class StartPanel extends BackgroundPanel {

    private static final String BACKGROUND_IMAGE = "Imagen_Capa_1";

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
        btnStart.setPreferredSize(new Dimension(300, 64));

        pnlActions = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        pnlActions.setOpaque(false);
        // Margen inferior para que descanse limpio sobre el césped de la portada
        pnlActions.setBorder(BorderFactory.createEmptyBorder(0, 0, 40, 0));
        pnlActions.add(btnStart);

        add(pnlActions, BorderLayout.SOUTH);
    }

    public void prepareActions() {
        btnStart.addActionListener(e -> gui.showScreen(HeadSoccerGUI.MENU));
    }
}