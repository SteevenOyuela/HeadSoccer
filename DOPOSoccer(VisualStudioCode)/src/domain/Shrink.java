package domain;

import java.awt.Rectangle;

/**
 * Colombia: Encogimiento. Globo: sube alto y, en cuanto empieza a bajar, cae en picada con el
 * doble de la gravedad. Sin rozamiento del aire.
 * Efecto al golpear al rival: Encogido.
 */
public class Shrink extends Skill {

    private static final long serialVersionUID = 1L;

    /** Velocidad de salida (px/s): hacia adelante y hacia arriba. */
    public static final float LAUNCH_SPEED_X = 380.0f;
    public static final float LAUNCH_SPEED_Y = -700.0f;
    /** Gravedad al bajar, en veces la normal. */
    public static final float DIVE_GRAVITY_FACTOR = 2.0f;

    public Shrink() {
        super("Encogimiento", 35);
    }

    @Override
    public String getShotDescription() {
        return "Sube alto y cae en picada";
    }

    @Override
    public StatusEffect createEffect() {
        return new Shrunk();
    }

    @Override
    public void launch(Ball ball, int direction, Match match) {
        ball.setVelocity(direction * LAUNCH_SPEED_X, LAUNCH_SPEED_Y);
    }

    @Override
    public void updateShot(Ball ball, float dt, Rectangle field, float groundY) {
        float startVy = ball.getStepStartVelocityY();
        float gravity = startVy >= 0 ? Match.GRAVITY * DIVE_GRAVITY_FACTOR : Match.GRAVITY;
        ball.redoStep(horizontalDirection(ball) * LAUNCH_SPEED_X, startVy + gravity * dt, dt);
    }
}
