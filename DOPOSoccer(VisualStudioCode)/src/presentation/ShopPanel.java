package presentation;

import domain.DOPOSoccerException;
import domain.HeadSoccer;
import domain.Log;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JOptionPane;

/**
 * Tienda: las monedas del Jugador 1 arriba y, debajo, el carrusel compartido
 * ({@link CharacterCarousel}) con los personajes que se venden
 * ({@link HeadSoccer#getShopCharacterIds()}), cada uno en un {@link ShopCharacterCard}. Comprar
 * pide confirmación; si el dominio rechaza la compra, se muestra su mensaje. "Volver" regresa a
 * la pantalla desde la que se abrió (el menú, el inventario, o la selección de personaje
 * conservando lo elegido); "Inventario" lleva al inventario.
 */
public class ShopPanel extends CharacterGalleryPanel {

    private static final String BACKGROUND_IMAGE = "Imagen_Capa_6";
    private static final int COIN_ICON_SIZE = 18;

    private final List<ShopCharacterCard> cards = new ArrayList<>();
    private final CharacterCarousel carousel;
    /** Pantalla a la que vuelve "Volver": MENU, INVENTORY, CHARACTER_SELECT o UPGRADE. */
    private String returnScreen = HeadSoccerGUI.MENU;

    public ShopPanel(HeadSoccerGUI gui) {
        super(gui, BACKGROUND_IMAGE, "RETURN", "ITEMS");
        carousel = new CharacterCarousel();
        setContent(carousel);
    }

    /**
     * Prepara la tienda con las monedas y los personajes actuales del perfil; el carrusel arranca
     * en el primer personaje que aún no se ha comprado (o en el primero si ya se tienen todos).
     * @param returnScreen pantalla a la que vuelve "Volver"
     */
    public void prepareShop(String returnScreen) {
        this.returnScreen = returnScreen;
        if (cards.isEmpty()) {
            createCards();
        }
        refreshState();
        boolean[] owned = new boolean[cards.size()];
        for (int i = 0; i < owned.length; i++) {
            owned[i] = cards.get(i).isOwned();
        }
        carousel.setCards(cards, CarouselModel.initialIndex(owned));
    }

    private void createCards() {
        for (String id : HeadSoccer.getShopCharacterIds()) {
            CharacterSkin skin = CharacterSkin.byId(id);
            if (skin == null) {
                continue;
            }
            try {
                cards.add(new ShopCharacterCard(skin, HeadSoccer.getCharacterPrice(id), this::confirmPurchase));
            } catch (DOPOSoccerException e) {
                // El id viene del catálogo del dominio: siempre tiene precio.
                Log.record("ShopPanel (" + id + ")", e);
            }
        }
    }

    /** Actualiza las monedas, el estado de cada tarjeta (comprada, alcanza o no) y los puntos. */
    private void refreshState() {
        HeadSoccer domain = gui.getDomain();
        int coins = domain.getCoins();
        setHeader("Monedas: " + coins, new CoinIcon(scaled(COIN_ICON_SIZE)));
        for (ShopCharacterCard card : cards) {
            card.update(domain.isCharacterOwned(card.getSkin().getCharacterId()), coins);
        }
        carousel.repaint();
    }

    /**
     * Pide confirmación y compra el personaje; si el dominio lo rechaza, muestra el motivo. Si sale
     * bien, el carrusel se queda en ese personaje y su sello aparece con un rebote.
     */
    private void confirmPurchase(CharacterSkin skin) {
        int price;
        try {
            price = HeadSoccer.getCharacterPrice(skin.getCharacterId());
        } catch (DOPOSoccerException e) {
            showError(e);
            return;
        }
        int option = JOptionPane.showConfirmDialog(this,
                "¿Comprar " + skin.getDisplayName() + " por " + price + " monedas?", "Confirmar compra",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (option != JOptionPane.YES_OPTION) {
            return;
        }
        boolean bought = false;
        try {
            gui.getDomain().buyCharacter(skin.getCharacterId());
            bought = true;
        } catch (DOPOSoccerException e) {
            showError(e);
        }
        refreshState();
        gui.refresh();
        if (bought) {
            for (ShopCharacterCard card : cards) {
                if (card.getSkin() == skin) {
                    card.popStamp();
                }
            }
        }
    }

    private void showError(DOPOSoccerException e) {
        JOptionPane.showMessageDialog(this, e.getMessage(), "No se pudo comprar", JOptionPane.ERROR_MESSAGE);
    }

    @Override
    protected void onLeftButton() {
        if (HeadSoccerGUI.CHARACTER_SELECT.equals(returnScreen)) {
            gui.resumeCharacterSelect();
        } else if (HeadSoccerGUI.UPGRADE.equals(returnScreen)) {
            gui.resumeUpgrade();
        } else if (HeadSoccerGUI.INVENTORY.equals(returnScreen)) {
            gui.showInventory();
        } else {
            gui.showScreen(HeadSoccerGUI.MENU);
        }
    }

    @Override
    protected void onRightButton() {
        gui.showInventory();
    }
}
