package presentation;

import domain.HeadSoccer;
import domain.Match;
import domain.ScoreBoard;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.SwingConstants;

/**
 * Pantalla de partido: HUD superior con tarjetas translúcidas y lienzo 2D de la cancha.
 */
public class MatchPanel extends JPanel {

    private static final int HUD_BUTTON_HEIGHT = 40;

    private HeadSoccerGUI gui;

    private JLabel lblScoreP1;
    private JLabel lblScoreP2;
    private JLabel lblTimer;
    private JLabel lblPlayer1Info;
    private JLabel lblPlayer2Info;
    private JProgressBar barEnergyP1;
    private JProgressBar barEnergyP2;
    private JProgressBar barPowerP1;
    private JProgressBar barPowerP2;
    private JButton btnPause;
    private JButton btnSurrender;

    public MatchPanel(HeadSoccerGUI gui) {
        this.gui = gui;
        prepareElements();
        prepareActions();
    }

    public void prepareElements() {
        setLayout(new BorderLayout());

        lblPlayer1Info = textLabel("Jugador 1", Theme.SECTION, Theme.PLAYER_ONE);
        lblPlayer2Info = textLabel("Jugador 2", Theme.SECTION, Theme.PLAYER_TWO);
        barEnergyP1 = new EnergyBar(Theme.PLAYER_ONE);
        barEnergyP2 = new EnergyBar(Theme.PLAYER_TWO);
        barPowerP1 = new EnergyBar(Theme.POWER);
        barPowerP2 = new EnergyBar(Theme.POWER);

        lblScoreP1 = textLabel("0", Theme.SCORE, Theme.TEXT_ON_DARK);
        lblScoreP2 = textLabel("0", Theme.SCORE, Theme.TEXT_ON_DARK);
        lblTimer = textLabel("01:00", Theme.SECTION, Theme.TEXT_ON_DARK);

        btnPause = new ArcadeButton("Pausa");
        btnSurrender = new ArcadeButton("Rendirse");
        for (JButton button : new JButton[] { btnPause, btnSurrender }) {
            button.setFont(Theme.HUD_BUTTON);
            button.setPreferredSize(new Dimension(0, HUD_BUTTON_HEIGHT));
        }

        JPanel pnlHud = new JPanel(new GridLayout(1, 3, Theme.SPACE_16, 0));
        pnlHud.setOpaque(false);
        pnlHud.setBorder(BorderFactory.createEmptyBorder(Theme.SPACE_8, Theme.SPACE_16, 0, Theme.SPACE_16));
        pnlHud.add(playerCard(lblPlayer1Info, barEnergyP1, barPowerP1, true));
        pnlHud.add(scoreCard());
        pnlHud.add(playerCard(lblPlayer2Info, barEnergyP2, barPowerP2, false));
        add(pnlHud, BorderLayout.NORTH);

        JPanel pnlCanvas = new JPanel();
        pnlCanvas.setOpaque(false);
        add(pnlCanvas, BorderLayout.CENTER);
    }

    private void prepareActions() {
        // Temporal hasta implementar la rendición: vuelve al menú.
        btnSurrender.addActionListener(e -> {
            int option = JOptionPane.showConfirmDialog(this, "¿Volver al menú principal?",
                    "Rendirse", JOptionPane.YES_NO_OPTION);
            if (option == JOptionPane.YES_OPTION) {
                gui.showScreen(HeadSoccerGUI.MENU);
            }
        });
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        HeadSoccer domain = gui.getDomain();
        Rectangle field = domain.getStadiumBounds();
        int groundY = field.y + field.height;

        // Cielo
        g2.setPaint(new GradientPaint(0, 0, new Color(90, 160, 230), 0, groundY, new Color(190, 225, 255)));
        g2.fillRect(0, 0, getWidth(), getHeight());

        // Gradas
        int standsTop = field.y + 40;
        int standsHeight = 140;
        g2.setColor(new Color(70, 70, 90));
        g2.fillRect(0, standsTop, getWidth(), standsHeight);
        for (int row = 0; row < 4; row++) {
            int y = standsTop + 15 + row * 32;
            for (int x = 10 + (row % 2) * 12; x < getWidth(); x += 24) {
                g2.setColor(new Color[] { new Color(220, 60, 60), new Color(240, 200, 60),
                        new Color(60, 120, 220), new Color(230, 230, 230) }[(x / 24 + row) % 4]);
                g2.fillOval(x, y, 12, 12);
            }
        }

        // Césped según los límites de la cancha
        int grassTop = standsTop + standsHeight;
        g2.setColor(new Color(60, 150, 60));
        g2.fillRect(field.x, grassTop, field.width, groundY - grassTop);
        g2.setColor(new Color(70, 165, 70));
        for (int x = field.x; x < field.x + field.width; x += 118) {
            g2.fillRect(x, grassTop, 59, groundY - grassTop);
        }
        g2.setColor(new Color(110, 80, 50));
        g2.fillRect(0, groundY, getWidth(), getHeight() - groundY);

        // Línea central y límites
        g2.setColor(Color.WHITE);
        g2.setStroke(new BasicStroke(3));
        g2.drawLine(field.x + field.width / 2, grassTop, field.x + field.width / 2, groundY);
        g2.drawLine(field.x, groundY, field.x + field.width, groundY);

        // Porterías
        drawGoal(g2, domain.getLeftGoalBounds(), true);
        drawGoal(g2, domain.getRightGoalBounds(), false);

        g2.dispose();
    }

    private void drawGoal(Graphics2D g2, Rectangle goal, boolean left) {
        // Red
        g2.setColor(new Color(255, 255, 255, 120));
        g2.setStroke(new BasicStroke(1));
        for (int x = goal.x; x <= goal.x + goal.width; x += 10) {
            g2.drawLine(x, goal.y, x, goal.y + goal.height);
        }
        for (int y = goal.y; y <= goal.y + goal.height; y += 10) {
            g2.drawLine(goal.x, y, goal.x + goal.width, y);
        }
        // Estructura: travesaño y poste frontal (hacia el centro de la cancha)
        g2.setColor(Color.WHITE);
        g2.setStroke(new BasicStroke(6));
        int postX = left ? goal.x + goal.width : goal.x;
        g2.drawLine(goal.x, goal.y, goal.x + goal.width, goal.y);
        g2.drawLine(postX, goal.y, postX, goal.y + goal.height);
    }

    /** Sincroniza los textos y barras del HUD con el estado del dominio. */
    public void updateHUD() {
        HeadSoccer domain = gui.getDomain();
        Match match = domain.getCurrentMatch();
        ScoreBoard scoreBoard = match != null ? match.getScoreBoard() : null;
        lblScoreP1.setText(String.valueOf(scoreBoard != null ? scoreBoard.getScorePlayer1() : 0));
        lblScoreP2.setText(String.valueOf(scoreBoard != null ? scoreBoard.getScorePlayer2() : 0));
        lblTimer.setText(domain.getFormattedTime());
        String modality = match != null ? match.getModality() : "PvsP";
        lblPlayer1Info.setText(modality.startsWith("M") ? "Máquina 1" : "Jugador 1");
        lblPlayer2Info.setText(modality.endsWith("M") ? "Máquina 2" : "Jugador 2");
        barEnergyP1.setValue(0);
        barEnergyP2.setValue(0);
        barPowerP1.setValue(0);
        barPowerP2.setValue(0);
    }

    /** Marcador central: goles a cada lado del tiempo y, debajo, los botones del partido. */
    private JPanel scoreCard() {
        JPanel pnlButtons = new JPanel(new GridLayout(1, 2, Theme.SPACE_16, 0));
        pnlButtons.setOpaque(false);
        pnlButtons.add(btnPause);
        pnlButtons.add(btnSurrender);

        RoundedPanel card = hudCard();
        card.add(lblScoreP1, cell(0, 0, 1, 0, GridBagConstraints.NONE));
        card.add(pill(lblTimer, Theme.SPACE_16), cell(1, 0, 1, 0, GridBagConstraints.NONE));
        card.add(lblScoreP2, cell(2, 0, 1, 0, GridBagConstraints.NONE));
        card.add(pnlButtons, cell(0, 1, 3, Theme.SPACE_8, GridBagConstraints.HORIZONTAL));
        return card;
    }

    /**
     * Tarjeta de jugador: nombre y, debajo, las barras de energía y de poder con su título.
     * La del jugador 2 se alinea a la derecha para que quede hacia el borde de la pantalla.
     */
    private static JPanel playerCard(JLabel name, JProgressBar energy, JProgressBar power, boolean leftSide) {
        int alignment = leftSide ? SwingConstants.LEFT : SwingConstants.RIGHT;
        name.setHorizontalAlignment(alignment);
        JLabel lblEnergy = textLabel("Vida", Theme.LABEL, Theme.TEXT_MUTED);
        lblEnergy.setHorizontalAlignment(alignment);
        JLabel lblPower = textLabel("Poder", Theme.LABEL, Theme.TEXT_MUTED);
        lblPower.setHorizontalAlignment(alignment);

        RoundedPanel card = hudCard();
        card.add(name, row(0, 0));
        card.add(lblEnergy, row(1, Theme.SPACE_8));
        card.add(energy, row(2, 4));
        card.add(lblPower, row(3, Theme.SPACE_8));
        card.add(power, row(4, 4));
        return card;
    }

    private static RoundedPanel hudCard() {
        RoundedPanel card = new RoundedPanel(new GridBagLayout(), Theme.HUD_CARD, Theme.HUD_CARD_BORDER, Theme.RADIUS);
        card.setBorder(BorderFactory.createEmptyBorder(Theme.SPACE_8, Theme.SPACE_16, Theme.SPACE_8, Theme.SPACE_16));
        return card;
    }

    /** Envuelve una etiqueta en una píldora translúcida con el acento del tema. */
    private static RoundedPanel pill(JLabel label, int horizontalPadding) {
        RoundedPanel pill = new RoundedPanel(new FlowLayout(FlowLayout.CENTER, 0, 0), Theme.HUD_PILL, null, Theme.RADIUS);
        pill.setBorder(BorderFactory.createEmptyBorder(2, horizontalPadding, 2, horizontalPadding));
        pill.add(label);
        return pill;
    }

    /** Fila de una sola columna que ocupa todo el ancho de la tarjeta. */
    private static GridBagConstraints row(int index, int topGap) {
        return cell(0, index, 1, topGap, GridBagConstraints.HORIZONTAL);
    }

    /** Celda de la rejilla de una tarjeta; el contenido queda centrado verticalmente. */
    private static GridBagConstraints cell(int column, int rowIndex, int columnSpan, int topGap, int fill) {
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = column;
        constraints.gridy = rowIndex;
        constraints.gridwidth = columnSpan;
        constraints.weightx = 1;
        constraints.fill = fill;
        constraints.insets = new Insets(topGap, 0, 0, 0);
        return constraints;
    }

    private static JLabel textLabel(String text, Font font, Color color) {
        JLabel label = new JLabel(text, SwingConstants.CENTER);
        label.setFont(font);
        label.setForeground(color);
        return label;
    }
}
