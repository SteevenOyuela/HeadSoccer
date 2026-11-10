package domain;

import java.awt.Rectangle;

/**
 * Nigeria: Tornado. Remolino a ras de suelo: baja en picada y avanza rebotando bajo y rápido
 * (cada vez que toca el suelo sale con {@link #BOUNCE_SPEED} hacia arriba).
 * Efecto al golpear al rival: Inconsciente, es lanzado al aire y no puede moverse, saltar ni patear.
 */
public class Tornado extends Skill {

    private static final long serialVersionUID = 1L;

    /** Rapidez horizontal del tiro (px/s). */
    public static final float SPEED = 650.0f;
    /** Velocidad hacia abajo con la que sale para llegar pronto al suelo (px/s). */
    public static final float DIVE_SPEED = 500.0f;
    /** Rebote en el suelo: velocidad vertical con la que sale (sube unos 20 px). */
    public static final float BOUNCE_SPEED = 220.0f;

    public Tornado() {
        super("Tornado", 40);
    }

    @Override
    public String getShotDescription() {
        return "Remolino que rebota rápidamente";
    }

    @Override
    public StatusEffect createEffect() {
        return new Unconscious();
    }

    @Override
    public void launch(Ball ball, int direction, Match match) {
        ball.setVelocity(direction * SPEED, DIVE_SPEED);
    }

    @Override
    public void updateShot(Ball ball, float dt, Rectangle field, float groundY) {
        float vy = ball.getStepStartVelocityY() + Match.GRAVITY * dt;
        ball.redoStep(horizontalDirection(ball) * SPEED, vy, dt);
        if (ball.getPosY() + ball.getRadius() >= groundY) {
            ball.setPosition(ball.getPosX(), groundY - ball.getRadius());
            ball.setVelocity(ball.getVelocityX(), -BOUNCE_SPEED);
        }
    }
}
