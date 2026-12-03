package presentation;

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
import java.awt.event.MouseListener;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.KeyStroke;
import javax.swing.Timer;

/**
 * Carrusel circular de personajes, compartido por la Tienda y el Inventario: una tarjeta destacada
 * en el centro (~40 % del ancho) y la anterior y la siguiente a los lados, más pequeñas (65 %),
 * atenuadas y por detrás. Debajo, un punto por tarjeta (del color que diga cada una) y el texto
 * "3 / 6". Qué muestra cada tarjeta lo decide su clase ({@link CarouselCard}).
 * <p>Rota con las flechas, las teclas ← y → (Key Bindings; Enter activa la tarjeta central), la
 * rueda del mouse y los clics en una tarjeta lateral o en un punto. El deslizamiento dura
 * {@value #SLIDE_MILLIS} ms con suavizado; si llega otra orden mientras se mueve, se guarda una
 * sola y se hace al terminar. La tarjeta central muestra la pose kick del personaje
 * y las laterales la idle (lo decide {@link CharacterCard} según {@code setFeatured}).
 * <p>El índice vive en {@link CarouselModel}; aquí solo se ubica y se dibuja.
 */
public class CharacterCarousel extends JComponent {

    private static final int SLIDE_MILLIS = 250;
    private static final int FRAME_MILLIS = 15;
    /** Ancho de la tarjeta central como fracción del ancho del carrusel. */
    private static final double CENTER_WIDTH = 0.40;
    /** Tamaño de las laterales respecto de la central. */
    private static final double SIDE_SCALE = 0.65;
    /** Distancia entre centros (central → lateral) como fracción del ancho de la central. */
    private static final double SIDE_SPACING = 0.74;
    /** Contador cuando la tarjeta central no cuenta (por ejemplo, "+ Tienda"). */
    private static final String COUNTER_EXTRA = "+";

    private final CarouselModel model = new CarouselModel(0);
    private final List<CarouselCard> cards = new ArrayList<>();
    /** Escucha de clic que el carrusel le puso a cada tarjeta (para quitarla si sale). */
    private final Map<CarouselCard, MouseListener> clickListeners = new HashMap<>();
    private final ArrowButton btnPrevious;
    private final ArrowButton btnNext;
    private final Timer slideTimer;
    /** Desplazamiento que falta por recorrer al empezar el deslizamiento (en tarjetas). */
    private double slideFrom;
    /** Desplazamiento actual, de {@link #slideFrom} a 0. */
    private double shift;
    private long slideStart;
    /** Una orden que llegó mientras se deslizaba; se ejecuta al terminar. */
    private Runnable pending;
    /** Zonas clicables de los puntos (se calculan en doLayout). */
    private Rectangle[] dotBounds = new Rectangle[0];
    private int counterX;
    private int counterBaseline;

    public CharacterCarousel() {
        setLayout(null);
        setOpaque(false);
        btnPrevious = new ArrowButton(-1, "Anterior (←)");
        btnNext = new ArrowButton(1, "Siguiente (→)");
        btnPrevious.addActionListener(e -> previous());
        btnNext.addActionListener(e -> next());
        add(btnPrevious);
        add(btnNext);
        slideTimer = new Timer(FRAME_MILLIS, e -> stepSlide());
        prepareKeyBindings();

        addMouseWheelListener(e -> {
            if (e.getWheelRotation() > 0) {
                next();
            } else if (e.getWheelRotation() < 0) {
                previous();
            }
        });
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                for (int i = 0; i < dotBounds.length; i++) {
                    if (dotBounds[i].contains(e.getPoint())) {
                        goTo(i);
                        return;
                    }
                }
            }
        });
        // Si la pantalla deja de verse a mitad del deslizamiento, se termina de una vez.
        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && !isShowing()) {
                finishSlide();
            }
        });
    }

    /**
     * ← → rotan y Enter activa la central, solo mientras este carrusel se ve: la acción queda
     * deshabilitada si no, así que la tecla no se consume y le llega al carrusel de otra pantalla.
     */
    private void prepareKeyBindings() {
        bindKey(KeyEvent.VK_LEFT, "carruselAnterior", this::previous);
        bindKey(KeyEvent.VK_RIGHT, "carruselSiguiente", this::next);
        bindKey(KeyEvent.VK_ENTER, "carruselActivar", () -> {
            CarouselCard current = getCurrentCard();
            if (current != null && !slideTimer.isRunning()) {
                current.activate();
            }
        });
    }

    private void bindKey(int keyCode, String name, Runnable action) {
        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(keyCode, 0), name);
        getActionMap().put(name, new AbstractAction() {
            @Override
            public boolean isEnabled() {
                return isShowing();
            }

            @Override
            public void actionPerformed(ActionEvent e) {
                action.run();
            }
        });
    }

    /**
     * Reemplaza las tarjetas (en orden). Se pueden volver a pasar las mismas tarjetas.
     * @param startIndex tarjeta que queda en el centro, sin animación
     */
    public void setCards(List<? extends CarouselCard> newCards, int startIndex) {
        for (CarouselCard card : cards) {
            JComponent component = card.component();
            component.removeMouseListener(clickListeners.remove(card));
            remove(component);
        }
        cards.clear();
        for (CarouselCard card : newCards) {
            cards.add(card);
            JComponent component = card.component();
            add(component);
            MouseListener listener = new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    int index = cards.indexOf(card);
                    if (index >= 0 && index != model.current()) {
                        goTo(index);
                    }
                }
            };
            clickListeners.put(card, listener);
            component.addMouseListener(listener);
        }
        model.setSize(cards.size());
        showIndex(startIndex);
    }

    /** Muestra la tarjeta {@code index} en el centro, sin animación. */
    public void showIndex(int index) {
        finishSlide();
        pending = null;
        if (index >= 0 && index < model.size()) {
            model.goTo(index);
        }
        doLayout();
        repaint();
    }

    public void next() {
        if (model.size() > 1) {
            requestRotation(() -> slideTo(model.indexAt(1)));
        }
    }

    public void previous() {
        if (model.size() > 1) {
            requestRotation(() -> slideTo(model.indexAt(-1)));
        }
    }

    /** Rota hasta la tarjeta {@code index}. */
    public void goTo(int index) {
        if (index >= 0 && index < model.size()) {
            requestRotation(() -> slideTo(index));
        }
    }

    /** @return índice de la tarjeta central */
    public int getCurrentIndex() {
        return model.current();
    }

    /** @return tarjeta central, o null si no hay */
    public CarouselCard getCurrentCard() {
        return cards.isEmpty() ? null : cards.get(model.current());
    }

    /** Mientras se desliza, guarda una sola orden más; las demás se ignoran. */
    private void requestRotation(Runnable rotation) {
        if (slideTimer.isRunning()) {
            if (pending == null) {
                pending = rotation;
            }
            return;
        }
        rotation.run();
    }

    private void slideTo(int index) {
        int distance = model.offsetOf(index);
        if (distance == 0) {
            return;
        }
        model.goTo(index);
        slideFrom = distance;
        shift = distance;
        slideStart = System.nanoTime();
        for (CarouselCard card : cards) {
            card.setLiveResize(true);
        }
        slideTimer.start();
        doLayout();
        repaint();
    }

    private void stepSlide() {
        double t = Math.min(1, (System.nanoTime() - slideStart) / (SLIDE_MILLIS * 1_000_000.0));
        double eased = 1 - Math.pow(1 - t, 3);
        shift = slideFrom * (1 - eased);
        if (t >= 1) {
            finishSlide();
            Runnable next = pending;
            pending = null;
            if (next != null) {
                next.run();
            }
        }
        doLayout();
        repaint();
    }

    private void finishSlide() {
        slideTimer.stop();
        shift = 0;
        for (CarouselCard card : cards) {
            card.setLiveResize(false);
        }
    }

    /** Ubica las flechas, las tarjetas según su distancia a la central y los puntos. */
    @Override
    public void doLayout() {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        int dotsHeight = CharacterCard.clamp(Math.round(h * 0.08f), 18, 32);
        int cardsHeight = h - dotsHeight;
        int arrowSize = CharacterCard.clamp(Math.round(h * 0.14f), 34, 60);
        int arrowY = (cardsHeight - arrowSize) / 2;
        btnPrevious.setBounds(0, arrowY, arrowSize, arrowSize);
        btnNext.setBounds(w - arrowSize, arrowY, arrowSize, arrowSize);
        btnPrevious.setVisible(model.size() > 1);
        btnNext.setVisible(model.size() > 1);

        int centerW = (int) Math.round(w * CENTER_WIDTH);
        int centerH = cardsHeight;
        double spacing = centerW * SIDE_SPACING;
        boolean sliding = slideTimer.isRunning();
        List<CarouselCard> byDepth = new ArrayList<>();
        for (int i = 0; i < cards.size(); i++) {
            CarouselCard card = cards.get(i);
            JComponent component = card.component();
            double distance = Math.abs(displayOffset(i));
            boolean visible = sliding ? distance < 2 : distance <= 1;
            component.setVisible(visible);
            if (!visible) {
                continue;
            }
            double scale = 1 - (1 - SIDE_SCALE) * Math.min(distance, 1);
            int cw = (int) Math.round(centerW * scale);
            int ch = (int) Math.round(centerH * scale);
            int cx = (int) Math.round(w / 2.0 + displayOffset(i) * spacing);
            component.setBounds(cx - cw / 2, (cardsHeight - ch) / 2, cw, ch);
            boolean featured = distance < 0.5;
            card.setFeatured(featured);
            card.setDimmed(!featured);
            component.setCursor(Cursor.getPredefinedCursor(featured ? Cursor.DEFAULT_CURSOR : Cursor.HAND_CURSOR));
            component.doLayout();
            byDepth.add(card);
        }
        // Más cerca del centro = más adelante. Las flechas quedan encima de todo.
        int z = 0;
        setComponentZOrder(btnPrevious, z++);
        setComponentZOrder(btnNext, z++);
        byDepth.sort((a, b) -> Double.compare(Math.abs(displayOffset(cards.indexOf(a))),
                Math.abs(displayOffset(cards.indexOf(b)))));
        for (CarouselCard card : byDepth) {
            setComponentZOrder(card.component(), z++);
        }
        layoutDots(w, cardsHeight, dotsHeight);
    }

    /** @return posición de la tarjeta {@code index} respecto del centro (fraccionaria al deslizar) */
    private double displayOffset(int index) {
        return model.offsetOf(index) + shift;
    }

    private Font counterFont() {
        return CharacterCard.font(Font.BOLD, CharacterCard.clamp(Math.round(getHeight() * 0.05f), 11, 18));
    }

    private void layoutDots(int w, int top, int height) {
        int n = cards.size();
        int dot = CharacterCard.clamp(Math.round(height * 0.42f), 8, 14);
        int gap = dot;
        FontMetrics metrics = getFontMetrics(counterFont());
        int textGap = 2 * gap;
        int total = n * dot + Math.max(0, n - 1) * gap + textGap + metrics.stringWidth(counterText());
        int x = (w - total) / 2;
        int y = top + (height - dot) / 2;
        if (dotBounds.length != n) {
            dotBounds = new Rectangle[n];
            for (int i = 0; i < n; i++) {
                dotBounds[i] = new Rectangle();
            }
        }
        for (int i = 0; i < n; i++) {
            // La zona clicable es un poco más grande que el punto.
            dotBounds[i].setBounds(x - gap / 2, y - gap / 2, dot + gap, dot + gap);
            x += dot + gap;
        }
        counterX = x - gap + textGap;
        counterBaseline = top + (height - metrics.getHeight()) / 2 + metrics.getAscent();
    }

    /** "3 / 7" sobre las tarjetas que cuentan; "+" si la central no cuenta. */
    private String counterText() {
        int counted = 0;
        int position = 0;
        for (int i = 0; i < cards.size(); i++) {
            if (cards.get(i).countsInCounter()) {
                counted++;
                if (i <= model.current()) {
                    position = counted;
                }
            }
        }
        CarouselCard current = getCurrentCard();
        if (current != null && !current.countsInCounter()) {
            return COUNTER_EXTRA + " / " + counted;
        }
        return position + " / " + counted;
    }

    /** Puntos indicadores y contador (las tarjetas y flechas se pintan como hijos). */
    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        for (int i = 0; i < dotBounds.length && i < cards.size(); i++) {
            Rectangle zone = dotBounds[i];
            boolean current = i == model.current();
            int pad = zone.width / 4;
            int size = zone.width - 2 * pad;
            int grow = current ? Math.max(2, size / 4) : 0;
            int x = zone.x + pad - grow;
            int y = zone.y + pad - grow;
            int d = size + 2 * grow;
            g2.setColor(cards.get(i).dotColor());
            g2.fillOval(x, y, d, d);
            if (current) {
                g2.setColor(Theme.POWER);
                g2.drawOval(x - 1, y - 1, d + 1, d + 1);
                g2.drawOval(x - 2, y - 2, d + 3, d + 3);
            }
        }
        g2.setFont(counterFont());
        g2.setColor(Theme.TEXT_ON_DARK);
        g2.drawString(counterText(), counterX, counterBaseline);
        g2.dispose();
    }
}
