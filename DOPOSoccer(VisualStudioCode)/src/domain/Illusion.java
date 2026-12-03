package domain;

import java.awt.Rectangle;

/**
 * Estados Unidos: Ilusión. El balón real sale recto y horizontal y, a la vez, aparecen
 * {@value #DECOY_COUNT} balones falsos idénticos en abanico ({@link DecoyBall}); desaparecen a los
 * {@value #DECOY_LIFETIME} s. El balón real no lleva halo, para que no se distinga.
 * Efecto al golpear al rival: Confusión, el rival no sabe cuál es el balón real.
 */
public class Illusion extends Skill {

    private static final long serialVersionUID = 1L;

    /** Rapidez del balón real y de los falsos (px/s). */
    public static final float SPEED = 650.0f;
    public static final int DECOY_COUNT = 7;
    /** Segundos que duran los balones falsos (lo mismo que la Confusión). */
    public static final float DECOY_LIFETIME = 2.5f;
    /**
     * Ángulos (grados, positivos hacia arriba) de los falsos respecto a la dirección del tiro; el
     * real va en 0. Mezcla subidas y bajadas para que rebotando se crucen con el real.
     */
    private static final float[] DECOY_ANGLES = { 12, -12, 25, -25, 40, -40, 55 };
    /** Rapidez de cada falso respecto al real: parecida, para que no se distingan. */
    private static final float[] DECOY_SPEED_FACTORS = { 1.0f, 0.95f, 1.05f, 0.9f, 1.0f, 1.08f, 0.95f };

    public Illusion() {
        super("Ilusión", 30);
    }

    @Override
    public String getShotDescription() {
        return "8 balones idénticos; 7 son falsos";
    }

    @Override
    public StatusEffect createEffect() {
        return new Confusion();
    }

    @Override
    public void launch(Ball ball, int direction, Match match) {
        liftOffGround(ball);
        ball.setVelocity(direction * SPEED, 0);
        if (match == null) {
            return;
        }
        for (int i = 0; i < DECOY_COUNT; i++) {
            double angle = Math.toRadians(DECOY_ANGLES[i]);
            float speed = SPEED * DECOY_SPEED_FACTORS[i];
            match.addDecoyBall(new DecoyBall(ball.getPosX(), ball.getPosY(), ball.getRadius(),
                    (float) (direction * speed * Math.cos(angle)), (float) (-speed * Math.sin(angle)),
                    DECOY_LIFETIME));
        }
    }

    @Override
    public void updateShot(Ball ball, float dt, Rectangle field, float groundY) {
        ball.redoStep(horizontalDirection(ball) * SPEED, 0, dt);
    }

    @Override
    public boolean showsPowerHalo() {
        return false;
    }
}
