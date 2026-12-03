package domain;

import java.awt.Rectangle;
import java.io.Serializable;

/**
 * Portería del estadio. Define la zona de colisión en la que el balón cuenta como gol.
 */
public class Goal implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Grosor del travesaño, centrado en el borde superior de la portería. */
    public static final int CROSSBAR_THICKNESS = 6;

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

    /** @return travesaño: barra sólida sobre la boca de la portería, en la que rebota el balón */
    public Rectangle getCrossbar() {
        return new Rectangle(coordenadasColision.x, coordenadasColision.y - CROSSBAR_THICKNESS / 2,
                coordenadasColision.width, CROSSBAR_THICKNESS);
    }

    /** @return copia de la zona de colisión (no expone el estado interno). */
    public Rectangle getCoordenadasColision() {
        return new Rectangle(coordenadasColision);
    }
}
