package presentation;

import java.awt.AlphaComposite;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.HierarchyEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.HashMap;
import java.util.Map;
import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/**
 * Portada: primera pantalla de la aplicación, con la imagen de presentación. No tiene botón: un
 * clic en cualquier parte, Espacio o Enter llevan al registro del usuario. Abajo al centro, el
 * texto {@value #HINT_TEXT} (Arial 13, blanco con sombra, sin recuadro) parpadea suavemente para
 * indicarlo.
 * <p>Las teclas son Key Bindings {@code WHEN_IN_FOCUSED_WINDOW} que solo responden mientras la
 * portada se ve ({@code isShowing}), porque Espacio también sirve en el registro (escribir el nombre)
 * y en el partido (poder del J2). Se disparan al SOLTAR la tecla, para que la repetición de una
 * tecla mantenida no escriba espacios en el campo del nombre.
 */
public class StartPanel extends BackgroundPanel {

    private static final String BACKGROUND_IMAGE = "Imagen_Capa_1";
    static final String HINT_TEXT = "Haz clic o presiona ESPACIO para comenzar";

    /** Fuente del texto (Arial normal). */
    private static final String HINT_FONT_FAMILY = "Arial";
    /** Tamaño de la fuente del texto en el tamaño base de la ventana (crece con {@link #scaled}). */
    private static final int HINT_FONT_SIZE = 13;
    /** Margen inferior del texto (el mismo que tenía el botón "START GAME"). */
    private static final int HINT_BOTTOM_MARGIN = 40;
    /** Desplazamiento de la sombra del texto (para leerse sobre la imagen sin recuadro). */
    private static final int HINT_SHADOW_OFFSET = 1;

    /** Un ciclo completo del parpadeo (de visible a tenue y de vuelta). */
    private static final double PULSE_PERIOD_SECONDS = 1.6;
    /** Opacidad mínima del parpadeo (nunca desaparece del todo). */
    private static final float PULSE_MIN_ALPHA = 0.35f;
    /** Cada cuánto se repinta el texto mientras la portada se ve (~30 FPS). */
    private static final int PULSE_TICK_MILLIS = 33;

    /** Fuentes por tamaño, para no crear una en cada repintado. */
    private static final Map<Integer, Font> HINT_FONTS = new HashMap<>();

    private final HeadSoccerGUI gui;
    private final Timer pulseTimer;
    /** Momento en que la portada empezó a verse: el parpadeo arranca visible. */
    private long pulseStartNanos;
    /** Píldora del texto en coordenadas del panel (se calcula en doLayout). */
    private Rectangle hintBounds = new Rectangle();
    private Font hintFont;

    public StartPanel(HeadSoccerGUI gui) {
        super(BACKGROUND_IMAGE);
        this.gui = gui;
        this.pulseTimer = new Timer(PULSE_TICK_MILLIS, e -> repaint(hintBounds));
        prepareElements();
        prepareActions();
    }

    public void prepareElements() {
        setLayout(null);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    public void prepareActions() {
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e)) {
                    start();
                }
            }
        });
        bindStartKey(KeyEvent.VK_SPACE, "comenzarEspacio");
        bindStartKey(KeyEvent.VK_ENTER, "comenzarEnter");
        // El parpadeo solo corre mientras la portada se ve.
        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0) {
                updatePulse();
            }
        });
    }

    /** Asocia la tecla (al soltarla) con pasar al registro, solo mientras la portada se ve. */
    private void bindStartKey(int keyCode, String name) {
        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(keyCode, 0, true), name);
        getActionMap().put(name, new AbstractAction() {
            @Override
            public boolean isEnabled() {
                return isShowing();
            }

            @Override
            public void actionPerformed(ActionEvent e) {
                start();
            }
        });
    }

    private void start() {
        if (isShowing()) {
            gui.showRegister();
        }
    }

    private void updatePulse() {
        if (isShowing()) {
            pulseStartNanos = System.nanoTime();
            pulseTimer.start();
        } else {
            pulseTimer.stop();
        }
    }

    /** El texto va centrado abajo; su fuente y su margen crecen con la ventana (con tope). */
    @Override
    public void doLayout() {
        super.doLayout();
        hintFont = HINT_FONTS.computeIfAbsent(scaled(HINT_FONT_SIZE), size -> new Font(HINT_FONT_FAMILY, Font.PLAIN, size));
        FontMetrics metrics = getFontMetrics(hintFont);
        // Incluye la sombra, para que el repintado del parpadeo la cubra.
        int shadow = scaled(HINT_SHADOW_OFFSET);
        int width = metrics.stringWidth(HINT_TEXT) + shadow;
        int height = metrics.getHeight() + shadow;
        int x = (getWidth() - width) / 2;
        int y = getHeight() - scaled(HINT_BOTTOM_MARGIN) - height;
        hintBounds = new Rectangle(x, y, width, height);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (hintFont == null || hintBounds.isEmpty()) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, pulseAlpha()));

        g2.setFont(hintFont);
        FontMetrics metrics = g2.getFontMetrics();
        int textX = hintBounds.x;
        int textY = hintBounds.y + metrics.getAscent();
        int shadow = scaled(HINT_SHADOW_OFFSET);
        g2.setColor(Theme.TEXT_SHADOW);
        g2.drawString(HINT_TEXT, textX + shadow, textY + shadow);
        g2.setColor(Theme.TEXT_ON_DARK);
        g2.drawString(HINT_TEXT, textX, textY);
        g2.dispose();
    }

    /** @return opacidad del parpadeo: sube y baja suavemente entre {@value #PULSE_MIN_ALPHA} y 1 */
    private float pulseAlpha() {
        double seconds = (System.nanoTime() - pulseStartNanos) / 1e9;
        double wave = (Math.cos(2 * Math.PI * seconds / PULSE_PERIOD_SECONDS) + 1) / 2;
        return (float) (PULSE_MIN_ALPHA + (1 - PULSE_MIN_ALPHA) * wave);
    }
}
