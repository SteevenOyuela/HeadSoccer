package presentation;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Qué muestra el carrusel del inventario, sin Swing (se prueba aparte): los personajes del
 * Jugador 1 en orden de catálogo y, si aún faltan por comprar, el elemento "+ Tienda" al final.
 * También decide en cuál arranca: en el primero, o en el recién comprado si la lista creció.
 */
public final class InventoryCarouselItems {

    /** Marca del elemento "+ Tienda" en la lista (no es un id del catálogo). */
    public static final String SHOP_SLOT = "+Tienda";

    private InventoryCarouselItems() {
    }

    /**
     * @param ownedIds    ids que tiene el Jugador 1, en orden de catálogo
     * @param catalogSize cantidad de personajes del catálogo
     * @return los ids y, si {@code ownedIds} no tiene todo el catálogo, {@link #SHOP_SLOT} al final
     */
    public static List<String> build(String[] ownedIds, int catalogSize) {
        List<String> items = new ArrayList<>(Arrays.asList(ownedIds));
        if (ownedIds.length < catalogSize) {
            items.add(SHOP_SLOT);
        }
        return items;
    }

    /**
     * @param previousOwned ids que tenía la vez anterior que se mostró el inventario (null si es la
     *                      primera vez)
     * @param ownedIds      ids que tiene ahora, en orden de catálogo
     * @return posición del primer personaje que no estaba antes (el recién comprado); 0 si es la
     *         primera vez o no hay nada nuevo
     */
    public static int initialIndex(String[] previousOwned, String[] ownedIds) {
        if (previousOwned == null) {
            return 0;
        }
        List<String> before = Arrays.asList(previousOwned);
        for (int i = 0; i < ownedIds.length; i++) {
            if (!before.contains(ownedIds[i])) {
                return i;
            }
        }
        return 0;
    }
}
