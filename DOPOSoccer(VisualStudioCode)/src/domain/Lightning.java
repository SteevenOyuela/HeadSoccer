package domain;

import java.awt.Rectangle;

/**
 * Camerún: Rayo. Recto, sin gravedad, con un zigzag vertical de pocos píxeles (la electricidad).
 * Efecto al golpear al rival: Electrocutado, no puede saltar y se mueve al 50 % de su velocidad.
 */
public class Lightning extends Skill {

    private static final long serialVersionUID = 1L;

    /** Rapidez horizontal del tiro (px/s). */
    public static final float SPEED = 750.0f;
    /** Zigzag: desplazamiento vertical máximo (px) a cada lado de la línea recta y su frecuencia. */
    public static final float ZIGZAG_AMPLITUDE = 6.0f;
    public static final float ZIGZAG_PER_SECOND = 6.0f;

    public Lightning() {
        super("Rayo", 60);
    }

    @Override
    public String getShotDescription() {
        return "Recto, cubierto de electricidad";
    }

    @Override
    public StatusEffect createEffect() {
        return new Electrocuted();
    }

    @Override
    public void launch(Ball ball, int direction, Match match) {
        liftOffGround(ball);
        ball.setVelocity(direction * SPEED, 0);
    }

    /** La altura sigue {@code A·sen(ωt)}: la velocidad vertical es su derivada, {@code A·ω·cos(ωt)}. */
    @Override
    public void updateShot(Ball ball, float dt, Rectangle field, float groundY) {
        double omega = 2 * Math.PI * ZIGZAG_PER_SECOND;
        float vy = (float) (-ZIGZAG_AMPLITUDE * omega * Math.cos(omega * ball.getPowerShotTime()));
        ball.redoStep(horizontalDirection(ball) * SPEED, vy, dt);
    }
}
