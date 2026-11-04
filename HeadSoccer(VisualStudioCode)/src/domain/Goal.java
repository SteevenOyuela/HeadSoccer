package domain;

import java.awt.Rectangle;

/**
 * Portería del estadio. Define la zona de colisión en la que el balón cuenta como gol.
 */
public class Goal {

    /** 1 para el arco izquierdo, 2 para el arco derecho. */
    private int idDueno;
    private Rectangle coordenadasColision;

    /**
     * @param idDueno 1 = arco izquierdo, 2 = arco derecho
     * @param bounds  zona de colisión de la portería
     */
    public Goal(int idDueno, Rectangle bounds) {
        this.idDueno = idDueno;
        this.coordenadasColision = new Rectangle(bounds);
    }

    public int getIdDueno() {
        return idDueno;
    }

    /** @return copia de la zona de colisión (no expone el estado interno). */
    public Rectangle getCoordenadasColision() {
        return new Rectangle(coordenadasColision);
    }
}
