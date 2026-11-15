package domain;

import java.awt.Rectangle;
import java.io.Serializable;

/**
 * Escenario de juego: cancha en vista lateral 2D con sus dos porterías.
 */
public class Stadium implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final int FIELD_X = 40;
    public static final int FIELD_Y = 120;
    public static final int FIELD_WIDTH = 944;
    public static final int FIELD_HEIGHT = 420;
    public static final int GOAL_WIDTH = 60;
    public static final int GOAL_HEIGHT = 160;

    private String nombre;
    private Goal izq;
    private Goal der;
    private float friccionSuelo;
    private Rectangle limitesCancha;

    public Stadium(String nombre, float friccionSuelo) {
        this.nombre = nombre;
        this.friccionSuelo = friccionSuelo;
        this.limitesCancha = new Rectangle(FIELD_X, FIELD_Y, FIELD_WIDTH, FIELD_HEIGHT);

        int groundY = FIELD_Y + FIELD_HEIGHT;
        int goalY = groundY - GOAL_HEIGHT;
        this.izq = new Goal(1, new Rectangle(FIELD_X, goalY, GOAL_WIDTH, GOAL_HEIGHT));
        this.der = new Goal(2, new Rectangle(FIELD_X + FIELD_WIDTH - GOAL_WIDTH, goalY, GOAL_WIDTH, GOAL_HEIGHT));
    }

    public String getNombre() {
        return nombre;
    }

    /** @return copia de los límites de la cancha. */
    public Rectangle getLimitesCancha() {
        return new Rectangle(limitesCancha);
    }

    public Goal getIzq() {
        return izq;
    }

    public Goal getDer() {
        return der;
    }

    public float getFriccionSuelo() {
        return friccionSuelo;
    }
}
