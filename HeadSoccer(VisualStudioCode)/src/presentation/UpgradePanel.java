package presentation;

import domain.DOPOSoccerException;
import domain.HeadSoccer;
import domain.Log;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.SwingConstants;

/**
 * Mejora de estadísticas (Fase 6): el Jugador 1 sube Speed, Jump, Kick y Survival con sus monedas.
 * Arriba, la píldora "Monedas: N"; en el área verde, una {@link UpgradeCard} por estadística (en
 * el orden de {@link HeadSoccer#STAT_IDS}); en la barra oscura, cómo funcionan los precios.
 * Mejorar pide confirmación; si el dominio lo rechaza, se muestra su mensaje. RETURN vuelve a la
 * pantalla que la abrió (el menú o la selección de jugadores, conservando lo elegido) y SHOP lleva
 * a la tienda.
 */
public class UpgradePanel extends BackgroundPanel {

    private static final String BACKGROUND_IMAGE = "Imagen_Capa_4_3";

    /*
     * Zonas medidas sobre Imagen_Capa_4_3, como fracción del ancho/alto de la imagen: el área
     * verde (0.054–0.946 × 0.148–0.829), sin la placa "IMPROVE YOUR STATS" de arriba
     * (0.295–0.705, hasta 0.287) ni la barra inferior; y el interior de la barra oscura.
     */
    /** Píldora de monedas: a la izquierda de la placa, arriba del área verde. */
    private static final double HEADER_LEFT = 0.054;
    private static final double HEADER_RIGHT = 0.295;
    private static final double HEADER_TOP = 0.165;
    private static final double HEADER_BOTTOM = 0.270;
    /** Tarjetas: debajo de la placa y encima de la barra inferior. */
    private static final double CARDS_LEFT = 0.080;
    private static final double CARDS_RIGHT = 0.920;
    private static final double CARDS_TOP = 0.305;
    private static final double CARDS_BOTTOM = 0.780;
    private static final double BAR_LEFT = 0.340;
    private static final double BAR_RIGHT = 0.660;
    private static final double BAR_TOP = 0.817;
    private static final double BAR_BOTTOM = 0.867;

    private static final int CARD_GAP = 14;
    private static final int HEADER_HEIGHT = 34;
    private static final int HEADER_FONT_SIZE = 16;
    private static final int COIN_ICON_SIZE = 18;
    private static final int FOOTER_FONT_SIZE = 14;
    private static final int MIN_FOOTER_FONT_SIZE = 9;
    private static final String FOOTER_TEXT = "Cada mejora: +10 % · El precio se duplica en cada nivel";

    private final HeadSoccerGUI gui;
    private final List<UpgradeCard> cards = new ArrayList<>();
    /** Pantalla a la que vuelve RETURN: MENU o PLAYER_SELECT. */
    private String returnScreen = HeadSoccerGUI.MENU;

    private RoundedPanel pnlHeader;
    private JLabel lblHeader;
    private JLabel lblFooter;
    private JButton btnBack;
    private JButton btnShop;

    public UpgradePanel(HeadSoccerGUI gui) {
        super(BACKGROUND_IMAGE);
        this.gui = gui;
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
        add(pnlHeader);

        for (int i = 0; i < HeadSoccer.STAT_IDS.length && i < StatVisual.values().length; i++) {
            UpgradeCard card = new UpgradeCard(StatVisual.values()[i], HeadSoccer.STAT_NAMES[i], this::confirmUpgrade);
            cards.add(card);
            add(card);
        }

        lblFooter = new ShadowLabel(FOOTER_TEXT, Theme.SECTION, Theme.TEXT_ON_DARK, SwingConstants.CENTER);
        add(lblFooter);

        btnBack = ArcadeButton.navigation("RETURN");
        btnBack.setToolTipText("Volver");
        btnShop = ArcadeButton.navigation("SHOP");
        btnShop.setToolTipText("Ir a la tienda");
        add(btnBack);
        add(btnShop);

        // Los íconos se cargan en segundo plano; las tarjetas se repintan al terminar.
        StatIcons.preload(this::repaint);
    }

    public void prepareActions() {
        btnBack.addActionListener(e -> goBack());
        btnShop.addActionListener(e -> gui.showShop(HeadSoccerGUI.UPGRADE));
    }

    /**
     * Prepara la pantalla con las monedas y los niveles actuales del perfil.
     * @param returnScreen pantalla a la que vuelve RETURN ({@link HeadSoccerGUI#MENU} o
     *        {@link HeadSoccerGUI#PLAYER_SELECT})
     */
    public void prepareUpgrades(String returnScreen) {
        this.returnScreen = returnScreen;
        refreshState();
    }

    /** Vuelve a mostrar los datos actuales sin cambiar a dónde regresa RETURN (al volver de la tienda). */
    public void refreshState() {
        HeadSoccer domain = gui.getDomain();
        int coins = domain.getCoins();
        lblHeader.setText("Monedas: " + coins);
        lblHeader.setIcon(new CoinIcon(scaled(COIN_ICON_SIZE)));
        for (UpgradeCard card : cards) {
            String stat = card.getVisual().getStatId();
            try {
                int[] preview = domain.getStatPreview(stat);
                card.update(domain.getStatLevel(stat), HeadSoccer.STAT_MAX_LEVEL, domain.getUpgradePrice(stat),
                        coins, preview[0], preview[1]);
            } catch (DOPOSoccerException e) {
                // Los ids vienen del catálogo del dominio: siempre son válidos.
                Log.record("UpgradePanel (" + stat + ")", e);
            }
        }
        revalidate();
        repaint();
    }

    /** Pide confirmación y mejora; si el dominio lo rechaza, muestra el motivo. */
    private void confirmUpgrade(StatVisual visual) {
        HeadSoccer domain = gui.getDomain();
        String stat = visual.getStatId();
        int level;
        int price;
        try {
            level = domain.getStatLevel(stat);
            price = domain.getUpgradePrice(stat);
        } catch (DOPOSoccerException e) {
            showError(e);
            return;
        }
        String name = statName(visual);
        int option = JOptionPane.showConfirmDialog(this,
                "¿Subir " + name + " al nivel " + (level + 1) + " por " + price + " monedas?", "Confirmar mejora",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (option != JOptionPane.YES_OPTION) {
            return;
        }
        boolean upgraded = false;
        try {
            domain.upgradeStat(stat);
            upgraded = true;
        } catch (DOPOSoccerException e) {
            showError(e);
        }
        refreshState();
        gui.refresh();
        if (upgraded) {
            for (UpgradeCard card : cards) {
                if (card.getVisual() == visual) {
                    card.popNewSegment();
                }
            }
        }
    }

    private static String statName(StatVisual visual) {
        return HeadSoccer.STAT_NAMES[visual.ordinal()];
    }

    private void showError(DOPOSoccerException e) {
        JOptionPane.showMessageDialog(this, e.getMessage(), "No se pudo mejorar", JOptionPane.ERROR_MESSAGE);
    }

    private void goBack() {
        if (HeadSoccerGUI.PLAYER_SELECT.equals(returnScreen)) {
            gui.backToPlayerSelect();
        } else {
            gui.showScreen(HeadSoccerGUI.MENU);
        }
    }

    /** Píldora arriba a la izquierda, 4 tarjetas en fila, texto en la barra y botones abajo. */
    @Override
    public void doLayout() {
        int w = getWidth();
        int h = getHeight();

        int fontSize = scaled(HEADER_FONT_SIZE);
        if (lblHeader.getFont() == null || lblHeader.getFont().getSize() != fontSize) {
            lblHeader.setFont(CharacterCard.font(Font.BOLD, fontSize));
            pnlHeader.setBorder(BorderFactory.createEmptyBorder(0, scaled(Theme.SPACE_16), 0, scaled(Theme.SPACE_16)));
        }
        int areaX = (int) Math.round(w * HEADER_LEFT);
        int areaW = (int) Math.round(w * HEADER_RIGHT) - areaX;
        int areaY = (int) Math.round(h * HEADER_TOP);
        int areaH = (int) Math.round(h * HEADER_BOTTOM) - areaY;
        int headerH = Math.min(areaH, scaled(HEADER_HEIGHT));
        int headerW = Math.min(areaW - 2 * scaled(Theme.SPACE_8), pnlHeader.getPreferredSize().width);
        pnlHeader.setBounds(areaX + (areaW - headerW) / 2, areaY + (areaH - headerH) / 2, headerW, headerH);
        ((FlowLayout) pnlHeader.getLayout()).setVgap(Math.max(0, (headerH - lblHeader.getPreferredSize().height) / 2));

        int cardsX = (int) Math.round(w * CARDS_LEFT);
        int cardsW = (int) Math.round(w * CARDS_RIGHT) - cardsX;
        int cardsY = (int) Math.round(h * CARDS_TOP);
        int cardsH = (int) Math.round(h * CARDS_BOTTOM) - cardsY;
        int gap = scaled(CARD_GAP);
        int count = Math.max(1, cards.size());
        int cardW = (cardsW - gap * (count - 1)) / count;
        for (int i = 0; i < cards.size(); i++) {
            cards.get(i).setBounds(cardsX + i * (cardW + gap), cardsY, cardW, cardsH);
        }

        int barX = (int) Math.round(w * BAR_LEFT);
        int barY = (int) Math.round(h * BAR_TOP);
        lblFooter.setBounds(barX, barY, (int) Math.round(w * BAR_RIGHT) - barX, (int) Math.round(h * BAR_BOTTOM) - barY);
        fitFooterFont();

        layoutNavButtons(btnBack, btnShop);
    }

    /** Achica la fuente del texto de la barra hasta que quepa (fuentes en caché). */
    private void fitFooterFont() {
        int width = lblFooter.getWidth();
        if (width <= 0) {
            return;
        }
        int size = scaled(FOOTER_FONT_SIZE);
        Font font = CharacterCard.font(Font.BOLD, size);
        while (size > MIN_FOOTER_FONT_SIZE && lblFooter.getFontMetrics(font).stringWidth(FOOTER_TEXT) > width) {
            size--;
            font = CharacterCard.font(Font.BOLD, size);
        }
        if (!font.equals(lblFooter.getFont())) {
            lblFooter.setFont(font);
        }
    }
}
