package presentation;

import domain.HeadSoccer;
import domain.POOBSoccerException;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/**
 * Menú principal: perfil, selección de modalidad/tipo de partido y accesos.
 */
public class MenuPanel extends JPanel {

    private HeadSoccerGUI gui;

    private JLabel lblTitle;
    private JLabel lblProfileInfo;
    private JComboBox<String> cmbModality;
    private JComboBox<String> cmbMatchType;
    private JButton btnCasual;
    private JButton btnSurvival;
    private JButton btnTournament;
    private JButton btnShop;
    private JButton btnInventory;

    public MenuPanel(HeadSoccerGUI gui) {
        this.gui = gui;
        prepareElements();
        prepareActions();
    }

    public void prepareElements() {
        setLayout(new BorderLayout(10, 10));
        setBackground(new Color(20, 60, 30));
        setBorder(BorderFactory.createEmptyBorder(30, 250, 30, 250));

        JPanel header = new JPanel(new GridLayout(2, 1));
        header.setOpaque(false);
        lblTitle = new JLabel("POOBSoccer", SwingConstants.CENTER);
        lblTitle.setFont(new Font("SansSerif", Font.BOLD, 48));
        lblTitle.setForeground(Color.WHITE);
        lblProfileInfo = new JLabel("", SwingConstants.CENTER);
        lblProfileInfo.setFont(new Font("SansSerif", Font.PLAIN, 16));
        lblProfileInfo.setForeground(new Color(230, 230, 230));
        header.add(lblTitle);
        header.add(lblProfileInfo);
        add(header, BorderLayout.NORTH);

        JPanel options = new JPanel(new GridLayout(9, 1, 0, 8));
        options.setOpaque(false);
        cmbModality = new JComboBox<>(new String[] { "PvsP", "PvsM", "MvsM" });
        cmbMatchType = new JComboBox<>(new String[] { "Por Tiempo (60s)", "Por Goles", "Supervivencia" });
        btnCasual = new JButton("Partida Casual");
        btnSurvival = new JButton("Supervivencia");
        btnTournament = new JButton("Torneo");
        btnShop = new JButton("Tienda");
        btnInventory = new JButton("Inventario");

        options.add(whiteLabel("Modalidad:"));
        options.add(cmbModality);
        options.add(whiteLabel("Tipo de partido:"));
        options.add(cmbMatchType);
        options.add(btnCasual);
        options.add(btnSurvival);
        options.add(btnTournament);
        options.add(btnShop);
        options.add(btnInventory);
        add(options, BorderLayout.CENTER);
    }

    public void prepareActions() {
        btnCasual.addActionListener(e -> startCasualMatch());
    }

    private void startCasualMatch() {
        try {
            gui.getDomain().createNewMatch((String) cmbModality.getSelectedItem(),
                    (String) cmbMatchType.getSelectedItem(), HeadSoccer.DEFAULT_STADIUM);
            gui.refresh();
            gui.showScreen(HeadSoccerGUI.MATCH);
        } catch (POOBSoccerException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "POOBSoccer", JOptionPane.ERROR_MESSAGE);
        }
    }

    public void updateProfileHeader(String username, int coins, int wins) {
        lblProfileInfo.setText("Perfil: " + username + "   |   Monedas: " + coins + "   |   Victorias: " + wins);
    }

    private static JLabel whiteLabel(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(Color.WHITE);
        return label;
    }
}
