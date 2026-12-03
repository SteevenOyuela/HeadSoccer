package domain;

import java.awt.Rectangle;

/**
 * Alemania: Bola de Fuego. Recta y muy rápida, con un cuarto de la gravedad y sin rozamiento.
 * Efecto al golpear al rival: Quemado, −5 de vida por segundo (fijo).
 */
public class FireBall extends Skill {

    private static final long serialVersionUID = 1L;

    /** Rapidez horizontal del tiro (px/s). */
    public static final float SPEED = 1000.0f;
    /** Fracción de la gravedad normal que la hace caer. */
    public static final float GRAVITY_FACTOR = 0.25f;

    public FireBall() {
        super("Bola de Fuego", 45);
    }

    @Override
    public String getShotDescription() {
        return "Recto y muy rápido, envuelto en fuego";
    }

    @Override
    public StatusEffect createEffect() {
        return new Burned();
    }

    @Override
    public void launch(Ball ball, int direction, Match match) {
        liftOffGround(ball);
        ball.setVelocity(direction * SPEED, 0);
    }

    @Override
    public void updateShot(Ball ball, float dt, Rectangle field, float groundY) {
        float vy = ball.getStepStartVelocityY() + Match.GRAVITY * GRAVITY_FACTOR * dt;
        ball.redoStep(horizontalDirection(ball) * SPEED, vy, dt);
    }
}
