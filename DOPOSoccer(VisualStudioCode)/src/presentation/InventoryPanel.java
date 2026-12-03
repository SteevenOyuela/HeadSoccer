package presentation;

import domain.DOPOSoccerException;
import domain.HeadSoccer;
import domain.Log;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Inventario: arriba "Personajes: N / total" y, debajo, el mismo carrusel de la tienda
 * ({@link CharacterCarousel}) con los personajes que tiene el Jugador 1
 * ({@link HeadSoccer#getOwnedCharacterIds()}), en orden de catálogo. Cada tarjeta
 * ({@link InventoryCharacterCard}) lleva "Base" o "Comprado" y cómo se obtuvo. Si faltan
 * personajes por comprar, el último elemento es "+ Tienda" ({@link ShopSlotCard}).
 * <p>Arranca en el primer personaje, o en el recién comprado al volver de la tienda.
 * "Volver" regresa al menú e "Ir a la tienda" abre la tienda (que vuelve aquí).
 */
public class InventoryPanel extends CharacterGalleryPanel {

    private static final String BACKGROUND_IMAGE = "Imagen_Capa_7";

    /** Una tarjeta por personaje, creada la primera vez que se muestra. */
    private final Map<String, InventoryCharacterCard> cards = new HashMap<>();
    private final ShopSlotCard shopSlot;
    private final CharacterCarousel carousel;
    /** Personajes que había la vez anterior, para arrancar en el recién comprado. */
    private String[] previousOwned;
    /** Usuario de {@link #previousOwned}: con otro usuario se arranca en el primero. */
    private String previousUser;

    public InventoryPanel(HeadSoccerGUI gui) {
        super(gui, BACKGROUND_IMAGE, "RETURN", "SHOP");
        shopSlot = new ShopSlotCard(ShopSlotCard.LONG_TEXT, this::openShop);
        carousel = new CharacterCarousel();
        setContent(carousel);
    }

    /** Muestra los personajes que tiene el perfil en este momento. */
    public void prepareInventory() {
        String[] owned = gui.getDomain().getOwnedCharacterIds();
        String user = gui.getDomain().getActiveProfile().getUsername();
        if (!user.equals(previousUser)) {
            previousOwned = null;
            previousUser = user;
        }
        int total = HeadSoccer.CHARACTER_IDS.length;
        setHeader("Personajes: " + owned.length + " / " + total, null);
        List<CarouselCard> items = new ArrayList<>();
        for (String id : InventoryCarouselItems.build(owned, total)) {
            if (InventoryCarouselItems.SHOP_SLOT.equals(id)) {
                items.add(shopSlot);
                continue;
            }
            CharacterSkin skin = CharacterSkin.byId(id);
            if (skin != null) {
                items.add(cards.computeIfAbsent(id, k -> new InventoryCharacterCard(skin, priceOf(k))));
            }
        }
        carousel.setCards(items, InventoryCarouselItems.initialIndex(previousOwned, owned));
        previousOwned = owned;
    }

    private static int priceOf(String characterId) {
        try {
            return HeadSoccer.getCharacterPrice(characterId);
        } catch (DOPOSoccerException e) {
            Log.record("InventoryPanel.priceOf (" + characterId + ")", e);
            return 0;
        }
    }

    private void openShop() {
        gui.showShop(HeadSoccerGUI.INVENTORY);
    }

    @Override
    protected void onLeftButton() {
        gui.showScreen(HeadSoccerGUI.MENU);
    }

    @Override
    protected void onRightButton() {
        openShop();
    }
}
