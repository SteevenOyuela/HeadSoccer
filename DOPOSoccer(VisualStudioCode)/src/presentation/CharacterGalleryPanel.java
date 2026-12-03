package presentation;

import java.awt.FlowLayout;
import java.awt.Font;
import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.SwingConstants;

/**
 * Base de la Tienda y el Inventario: sobre el recuadro translúcido del fondo, una píldora con un
 * dato del perfil (monedas o cantidad de personajes) y, debajo, el contenido que pone cada
 * subclase con {@link #setContent} (la cuadrícula del Inventario o el carrusel de la Tienda); dos
 * botones en las esquinas inferiores. Las subclases eligen el fondo y los textos de los botones.
 */
public abstract class CharacterGalleryPanel extends BackgroundPanel {

    /*
     * Recuadro translúcido medido sobre Imagen_Capa_6 e Imagen_Capa_7 (es el mismo en ambas),
     * como fracción del ancho/alto de la imagen, debajo de los rótulos "BUY ITEMS" y "CLOSET".
     */
    private static final double BOX_LEFT = 0.156;
    private static final double BOX_TOP = 0.307;
    private static final double BOX_RIGHT = 0.844;
    private static final double BOX_BOTTOM = 0.893;

    private static final int BOX_PADDING = 12;
    private static final int HEADER_HEIGHT = 34;
    private static final int HEADER_FONT_SIZE = 16;

    protected final HeadSoccerGUI gui;
    private final String leftButtonText;
    private final String rightButtonText;

    private RoundedPanel pnlHeader;
    private JLabel lblHeader;
    /** Lo que va debajo de la píldora; lo pone la subclase. */
    private JComponent content;
    protected JButton btnLeft;
    protected JButton btnRight;

    protected CharacterGalleryPanel(HeadSoccerGUI gui, String backgroundImage, String leftButtonText,
            String rightButtonText) {
        super(backgroundImage);
        this.gui = gui;
        this.leftButtonText = leftButtonText;
        this.rightButtonText = rightButtonText;
        prepareElements();
        prepareActions();
    }

    public void prepareElements() {
        setLayout(null);
        pnlHeader = new RoundedPanel(new FlowLayout(FlowLayout.CENTER, 0, 0), Theme.HUD_CARD,
                Theme.HUD_CARD_BORDER, Theme.RADIUS);
        lblHeader = new JLabel("", SwingConstants.CENTER);
        lblHeader.setForeground(Theme.TEXT_ON_DARK);
        lblHeader.setIconTextGap(Theme.SPACE_8);
        pnlHeader.add(lblHeader);

        btnLeft = ArcadeButton.navigation(leftButtonText);
        btnRight = ArcadeButton.navigation(rightButtonText);
        add(pnlHeader);
        add(btnLeft);
        add(btnRight);

        // Las imágenes idle se cargan en segundo plano; las tarjetas se repintan al terminar.
        CharacterImages.preloadPortraits(this::repaint);
    }

    public void prepareActions() {
        btnLeft.addActionListener(e -> onLeftButton());
        btnRight.addActionListener(e -> onRightButton());
    }

    protected abstract void onLeftButton();

    protected abstract void onRightButton();

    /** Cambia el texto de la píldora superior y su ícono (null: sin ícono). */
    protected void setHeader(String text, Icon icon) {
        lblHeader.setText(text);
        lblHeader.setIcon(icon);
        revalidate();
        repaint();
    }

    /** Pone el contenido debajo de la píldora (se llama una vez, desde el constructor de la subclase). */
    protected void setContent(JComponent content) {
        if (this.content != null) {
            remove(this.content);
        }
        this.content = content;
        add(content);
        revalidate();
    }

    /** Píldora y contenido dentro del recuadro translúcido; botones en las esquinas inferiores. */
    @Override
    public void doLayout() {
        int w = getWidth();
        int h = getHeight();
        int boxX = (int) Math.round(w * BOX_LEFT);
        int boxY = (int) Math.round(h * BOX_TOP);
        int boxW = (int) Math.round(w * BOX_RIGHT) - boxX;
        int boxH = (int) Math.round(h * BOX_BOTTOM) - boxY;
        int padding = scaled(BOX_PADDING);

        int fontSize = scaled(HEADER_FONT_SIZE);
        if (lblHeader.getFont() == null || lblHeader.getFont().getSize() != fontSize) {
            lblHeader.setFont(new Font(Theme.FONT_FAMILY, Font.BOLD, fontSize));
            pnlHeader.setBorder(BorderFactory.createEmptyBorder(0, scaled(Theme.SPACE_16), 0, scaled(Theme.SPACE_16)));
        }
        int headerH = scaled(HEADER_HEIGHT);
        int headerW = Math.min(boxW - 2 * padding, pnlHeader.getPreferredSize().width);
        pnlHeader.setBounds(boxX + (boxW - headerW) / 2, boxY + padding, headerW, headerH);
        // Centra verticalmente la etiqueta en la píldora.
        ((FlowLayout) pnlHeader.getLayout()).setVgap(Math.max(0, (headerH - lblHeader.getPreferredSize().height) / 2));

        int contentY = boxY + padding + headerH + padding;
        if (content != null) {
            content.setBounds(boxX + padding, contentY, boxW - 2 * padding, boxY + boxH - padding - contentY);
        }

        layoutNavButtons(btnLeft, btnRight);
    }
}
