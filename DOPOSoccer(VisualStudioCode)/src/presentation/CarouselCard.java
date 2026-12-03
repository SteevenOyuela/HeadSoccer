package presentation;

import java.awt.Color;
import javax.swing.JComponent;

/**
 * Lo que necesita {@link CharacterCarousel} de cada tarjeta. Cada pantalla define qué muestra su
 * tarjeta central con su propia clase (Tienda: {@link ShopCharacterCard}; Inventario:
 * {@link InventoryCharacterCard}; "+ Tienda": {@link ShopSlotCard}), y el carrusel se encarga de
 * ubicarlas, animarlas y navegarlas. Quien implemente esta interfaz debe ser un {@link JComponent}.
 */
public interface CarouselCard {

    /** Central (contenido completo) o lateral (resumido). */
    void setFeatured(boolean featured);

    /** Velo oscuro de las laterales. */
    void setDimmed(boolean dimmed);

    /** true mientras cambia de tamaño en cada cuadro (se escala al dibujar, sin crear imágenes). */
    default void setLiveResize(boolean liveResize) {
    }

    /** @return color de su punto indicador */
    Color dotColor();

    /** @return false si no cuenta en "3 / 7" (por ejemplo, "+ Tienda") */
    default boolean countsInCounter() {
        return true;
    }

    /** Acción de Enter cuando está en el centro (por defecto, ninguna). */
    default void activate() {
    }

    /** @return la tarjeta como componente de Swing */
    default JComponent component() {
        return (JComponent) this;
    }
}
