package presentation;

import java.awt.Color;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/**
 * Encabezado del menú con el perfil del usuario registrado: nombre, monedas, victorias totales
 * y racha de victorias consecutivas. Cada dato lleva una leyenda pequeña encima de su valor; el
 * nombre tiene el doble de ancho porque es el dato más largo. Usa el mismo fondo oscuro
 * translúcido que las tarjetas de personajes, países y balones ({@link Theme#HUD_CARD}).
 */
public class ProfileHeaderPanel extends RoundedPanel {

    /** Moneda junto al número de monedas (del alto de la fuente del valor). */
    private static final int COIN_ICON_SIZE = 16;

    private JLabel lblUsername;
    private JLabel lblCoins;
    private JLabel lblWins;
    private JLabel lblWinStreak;

    public ProfileHeaderPanel() {
        super(new GridBagLayout(), Theme.HUD_CARD, Theme.HUD_CARD_BORDER, Theme.RADIUS);
        prepareElements();
    }

    public void prepareElements() {
        setBorder(BorderFactory.createEmptyBorder(Theme.SPACE_8, Theme.SPACE_16, Theme.SPACE_8, Theme.SPACE_16));

        lblUsername = valueLabel("Jugador", Theme.TEXT_ON_DARK);
        lblCoins = valueLabel("0", Theme.POWER);
        lblCoins.setIcon(new CoinIcon(COIN_ICON_SIZE));
        lblCoins.setIconTextGap(Theme.SPACE_8 / 2);
        lblWins = valueLabel("0", Theme.OWNED);
        lblWinStreak = valueLabel("0", Theme.OWNED);

        add(stat("Jugador", lblUsername), column(0, 2));
        add(stat("Monedas", lblCoins), column(1, 1));
        add(stat("Victorias", lblWins), column(2, 1));
        add(stat("Racha", lblWinStreak), column(3, 1));
    }

    /**
     * @param wins      victorias totales del perfil
     * @param winStreak victorias consecutivas hasta el último partido
     */
    public void updateData(String username, int coins, int wins, int winStreak) {
        lblUsername.setText(username);
        lblCoins.setText(String.valueOf(coins));
        lblWins.setText(String.valueOf(wins));
        lblWinStreak.setText(String.valueOf(winStreak));
        lblWinStreak.setToolTipText(winStreak == 1 ? "1 victoria seguida" : winStreak + " victorias seguidas");
    }

    /** Leyenda pequeña y atenuada encima del valor. */
    private static JPanel stat(String caption, JLabel value) {
        JLabel lblCaption = new JLabel(caption, SwingConstants.CENTER);
        lblCaption.setFont(Theme.LABEL);
        lblCaption.setForeground(Theme.TEXT_MUTED);

        JPanel group = new JPanel(new GridLayout(2, 1, 0, 0));
        group.setOpaque(false);
        group.add(lblCaption);
        group.add(value);
        return group;
    }

    private static JLabel valueLabel(String text, Color color) {
        JLabel label = new JLabel(text, SwingConstants.CENTER);
        label.setFont(Theme.SECTION);
        label.setForeground(color);
        return label;
    }

    private static GridBagConstraints column(int index, double weight) {
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = index;
        constraints.weightx = weight;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.insets = new Insets(0, index == 0 ? 0 : Theme.SPACE_8, 0, 0);
        return constraints;
    }
}
