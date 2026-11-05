package presentation;

import java.awt.Color;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.SwingConstants;

/**
 * Panel estilizado para mostrar el perfil del jugador, sus monedas y victorias.
 * Las tres secciones comparten un mismo recuadro claro y la misma tipografía.
 */
public class ProfileHeaderPanel extends RoundedPanel {

    private JLabel lblUsername;
    private JLabel lblCoins;
    private JLabel lblWins;

    public ProfileHeaderPanel() {
        super(new GridLayout(1, 3, Theme.SPACE_16, 0), Theme.CARD_SURFACE, Theme.CARD_BORDER, Theme.RADIUS);
        prepareElements();
    }

    public void prepareElements() {
        setBorder(BorderFactory.createEmptyBorder(Theme.SPACE_8, Theme.SPACE_16, Theme.SPACE_8, Theme.SPACE_16));

        lblUsername = createSectionLabel("Jugador", Theme.TEXT_ON_LIGHT);
        lblCoins = createSectionLabel("Monedas: 0", Theme.COINS);
        lblWins = createSectionLabel("Victorias: 0", Theme.WINS);

        add(lblUsername);
        add(lblCoins);
        add(lblWins);
    }

    private static JLabel createSectionLabel(String text, Color color) {
        JLabel label = new JLabel(text, SwingConstants.CENTER);
        label.setFont(Theme.SECTION);
        label.setForeground(color);
        return label;
    }

    public void updateData(String username, int coins, int wins) {
        lblUsername.setText(username);
        lblCoins.setText("Monedas: " + coins);
        lblWins.setText("Victorias: " + wins);
    }
}
