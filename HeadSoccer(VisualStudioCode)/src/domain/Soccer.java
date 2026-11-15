package domain;

import java.awt.Rectangle;

/**
 * Balón clásico de fútbol: rebote estándar y un leve rozamiento con el aire.
 */
public class Soccer extends Ball {

    private static final long serialVersionUID = 1L;

    public static final String TYPE = "Clásico";
    public static final float RADIUS = 16.0f;

    private float reboteEstandar = 0.75f;
    private float friccionAire = 0.99f;

    public Soccer() {
        super(RADIUS);
    }

    /** El impulso se suma tal cual a la velocidad (peso de referencia). */
    @Override
    public void applyForce(float forceX, float forceY) {
        velocityX += forceX;
        velocityY += forceY;
    }

    @Override
    public void checkCollision(Rectangle stadiumBounds, Goal leftGoal, Goal rightGoal) {
        bounceInside(stadiumBounds, leftGoal, rightGoal, reboteEstandar, reboteEstandar);
    }

    @Override
    protected float airFriction() {
        return friccionAire;
    }

    @Override
    public String getType() {
        return TYPE;
    }
}
