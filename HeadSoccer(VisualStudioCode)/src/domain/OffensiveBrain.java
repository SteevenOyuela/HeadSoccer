package domain;

import java.util.Random;

/**
 * Perfil "Ofensiva": su prioridad es anotar. Se pone detrás del balón (del lado de su arco) para
 * empujarlo hacia el arco rival, patea cuando lo tiene al alcance y salta para cabecear los balones
 * altos que le llegan. Sube a presionar aunque deje su arco solo. Activa el poder apenas se le
 * llena la barra y sigue buscando el balón para tirarlo.
 */
public class OffensiveBrain extends MachineBrain {

    private static final long serialVersionUID = 1L;

    public static final String PROFILE = "Ofensiva";

    /** Segundos entre decisiones y error de puntería (px). */
    public static final float REACTION_TIME = 0.14f;
    public static final float AIM_ERROR = 10.0f;
    /** Holgura (px) entre su cuerpo y el balón al ponerse detrás de él. */
    public static final float BEHIND_MARGIN = 6.0f;
    /** Cuánto (px) más allá del balón apunta para seguir empujándolo. */
    public static final float PUSH_THROUGH = 20.0f;
    /** Distancia horizontal (px) al balón alto desde la que salta a cabecearlo. */
    public static final float HEADER_RANGE = 60.0f;

    public OffensiveBrain(Random random) {
        this(PROFILE, REACTION_TIME, AIM_ERROR, random);
    }

    /** Para la Experta, que usa esta lógica con su propio tiempo de reacción y puntería. */
    protected OffensiveBrain(String profileName, float reactionTime, float aimError, Random random) {
        super(profileName, reactionTime, aimError, random);
    }

    @Override
    protected void decide(Player self, Player rival, Ball ball, Match match, float dt) {
        attack(self, ball, match);
    }

    /** Ofensiva pura: la barra se usa en cuanto se llena, y patea apenas alcanza el balón. */
    @Override
    protected void everyFrame(Player self, Player rival, Ball ball, Match match, float dt) {
        activatePower(self);
        reflexes(self, ball, match);
    }

    /** Reflejos de cada cuadro del modo ofensivo: patear y saltar por encima del balón. */
    protected void reflexes(Player self, Ball ball, Match match) {
        kickIfInReach(self, ball, match);
        jumpOverBallIfBehind(self, ball, match);
    }

    /**
     * Reflejo de patada (en cada cuadro, no solo al decidir: el balón pasa rápido por el pie). Solo
     * si el balón está delante, hacia el arco rival; la pausa entre patadas la pone {@link Player#kick}.
     */
    protected void kickIfInReach(Player self, Ball ball, Match match) {
        if (isBallAhead(self, ball) && isBallInKickReach(self, ball, attackDirection(self))) {
            kickTowardRivalGoal(self, match);
        }
    }

    /**
     * Va por el balón: si está detrás de él lo empuja hacia el arco rival (la patada es el reflejo
     * {@link #kickIfInReach}); si quedó del lado equivocado lo rodea (el salto por encima es el
     * reflejo {@link #jumpOverBallIfBehind}). Salta a cabecear los balones altos que vienen hacia ella.
     */
    protected void attack(Player self, Ball ball, Match match) {
        int direction = attackDirection(self);
        float ballX = ball.getPosX();
        float aimX = isAirborne(ball, match) ? predictLandingX(ball, match) : ballX;
        float distanceX = Math.abs(ballX - centerX(self));
        if (isBallAhead(self, ball)) {
            moveToward(aimed(aimX + direction * PUSH_THROUGH), DEFAULT_TOLERANCE);
        } else {
            float behind = self.getWidth() / 2 + ball.getRadius() + BEHIND_MARGIN;
            moveToward(aimed(aimX - direction * behind), DEFAULT_TOLERANCE);
        }
        boolean comingToMe = (ball.getVelocityX() * Math.signum(centerX(self) - ballX)) > BALL_APPROACH_SPEED;
        if (isBallAboveHead(self, ball) && distanceX < HEADER_RANGE && comingToMe && ball.getVelocityY() > 0) {
            jump(self);
        }
    }
}
