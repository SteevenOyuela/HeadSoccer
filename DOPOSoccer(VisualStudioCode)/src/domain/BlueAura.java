package domain;

import java.awt.Rectangle;

/**
 * Corea del Sur: Aura Azul. Recto y horizontal, a alta velocidad: sin gravedad ni rozamiento.
 * Efecto al golpear al rival: Empuje, el rival es lanzado hacia su propio arco.
 */
public class BlueAura extends Skill {

    private static final long serialVersionUID = 1L;

    /** Rapidez horizontal del tiro (px/s). */
    public static final float SPEED = 900.0f;

    public BlueAura() {
        super("Aura Azul", 40);
    }

    @Override
    public String getShotDescription() {
        return "Recto y horizontal, a alta velocidad";
    }

    @Override
    public StatusEffect createEffect() {
        return new Push();
    }

    @Override
    public void launch(Ball ball, int direction, Match match) {
        liftOffGround(ball);
        ball.setVelocity(direction * SPEED, 0);
    }

    @Override
    public void updateShot(Ball ball, float dt, Rectangle field, float groundY) {
        ball.redoStep(horizontalDirection(ball) * SPEED, 0, dt);
    }
}
