package domain;

import java.awt.Rectangle;

public class Basket extends Ball {

    private static final long serialVersionUID = 1L;

    public static final String TYPE = "Baloncesto";
    public static final float RADIUS = 18.0f;
    /** Rebote contra las paredes laterales, igual que el vertical. */
    private static final float WALL_BOUNCE = 0.75f;

    private float multiplicadorRebote = 0.75f;
    private float pesoExtra = 1.25f;

    public Basket() {
        super(RADIUS);
    }

    @Override
    public void applyForce(float forceX, float forceY) {
        velocityX += forceX / pesoExtra;
        velocityY += forceY / pesoExtra;
    }

    @Override
    public void checkCollision(Rectangle stadiumBounds, Goal leftGoal, Goal rightGoal) {
        bounceInside(stadiumBounds, leftGoal, rightGoal, multiplicadorRebote, WALL_BOUNCE);
    }

    @Override
    public String getType() {
        return TYPE;
    }
}