package presentation;

import domain.HeadSoccer;
import domain.Match;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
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
 * Pantalla de partido: HUD superior transparente y lienzo 2D de la cancha.
 */
public class MatchPanel extends JPanel {

    private HeadSoccerGUI gui;

    private JLabel lblScoreBoard;
    private JLabel lblTimer;
    private JLabel lblPlayer1Info;
    private JLabel lblPlayer2Info;
    private JProgressBar barEnergyP1;
    private JProgressBar barEnergyP2;
    private JLabel lblActiveSkillP1;
    private JLabel lblActiveSkillP2;
    private JButton btnPause;
    private JButton btnSurrender;

    public MatchPanel(HeadSoccerGUI gui) {
        this.gui = gui;
        prepareElements();
        prepareActions();
    }

    public void prepareElements() {
        setLayout(new BorderLayout());

        lblScoreBoard = hudLabel("0 - 0", 30);
        lblTimer = hudLabel("01:00", 20);
        lblPlayer1Info = hudLabel("Jugador 1", 14);
        lblPlayer2Info = hudLabel("Jugador 2", 14);
        lblActiveSkillP1 = hudLabel("Poder: -", 12);
        lblActiveSkillP2 = hudLabel("Poder: -", 12);
        barEnergyP1 = energyBar(new Color(0, 160, 255));
        barEnergyP2 = energyBar(new Color(255, 90, 60));
        btnPause = new JButton("Pausa");
        btnSurrender = new JButton("Rendirse");

        JPanel left = column(lblPlayer1Info, barEnergyP1, lblActiveSkillP1);
        JPanel right = column(lblPlayer2Info, barEnergyP2, lblActiveSkillP2);

        JPanel center = new JPanel(new GridLayout(3, 1));
        center.setOpaque(false);
        JPanel buttons = new JPanel(new GridLayout(1, 2, 6, 0));
        buttons.setOpaque(false);
        buttons.add(btnPause);
        buttons.add(btnSurrender);
        center.add(lblScoreBoard);
        center.add(lblTimer);
        center.add(buttons);

        JPanel hud = new JPanel(new GridLayout(1, 3, 40, 0));
        hud.setOpaque(false);
        hud.setBorder(BorderFactory.createEmptyBorder(8, 40, 0, 40));
        hud.add(left);
        hud.add(center);
        hud.add(right);
        add(hud, BorderLayout.NORTH);

        JPanel canvas = new JPanel();
        canvas.setOpaque(false);
        add(canvas, BorderLayout.CENTER);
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
        lblScoreBoard.setText(domain.getScoreText());
        lblTimer.setText(domain.getFormattedTime());
        Match match = domain.getCurrentMatch();
        String modality = match != null ? match.getModality() : "PvsP";
        lblPlayer1Info.setText(modality.startsWith("M") ? "Máquina 1" : "Jugador 1");
        lblPlayer2Info.setText(modality.endsWith("M") ? "Máquina 2" : "Jugador 2");
        barEnergyP1.setValue(0);
        barEnergyP2.setValue(0);
        lblActiveSkillP1.setText("Poder: -");
        lblActiveSkillP2.setText("Poder: -");
    }

    private static JLabel hudLabel(String text, int size) {
        JLabel label = new JLabel(text, SwingConstants.CENTER);
        label.setFont(new Font("SansSerif", Font.BOLD, size));
        label.setForeground(Color.WHITE);
        return label;
    }

    private static JProgressBar energyBar(Color color) {
        JProgressBar bar = new JProgressBar(0, 100);
        bar.setValue(0);
        bar.setStringPainted(true);
        bar.setForeground(color);
        return bar;
    }

    private static JPanel column(JLabel info, JProgressBar bar, JLabel skill) {
        JPanel panel = new JPanel(new GridLayout(3, 1, 0, 4));
        panel.setOpaque(false);
        panel.add(info);
        panel.add(bar);
        panel.add(skill);
        return panel;
    }
}
