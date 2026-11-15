package domain;

import java.util.Random;

/**
 * Perfil "Defensiva": su prioridad es defender el arco. Se queda entre el balón y su arco sin pasar
 * de su zona ({@value #ZONE_FRACTION} del ancho de la cancha desde su arco). Sale a despejar con
 * una patada solo si el balón entra en su zona, y salta para tapar los balones altos que van a su
 * arco. Guarda el poder para el despeje: lo activa justo antes de patear un balón en su zona.
 */
public class DefensiveBrain extends MachineBrain {

    private static final long serialVersionUID = 1L;

    public static final String PROFILE = "Defensiva";

    /** Segundos entre decisiones y error de puntería (px). */
    public static final float REACTION_TIME = 0.18f;
    public static final float AIM_ERROR = 14.0f;
    /** Profundidad de su zona, como fracción del ancho de la cancha medida desde su arco. */
    public static final float ZONE_FRACTION = 0.40f;
    /** Fuera de su zona, se ubica a esta fracción de la distancia entre su arco y el balón. */
    public static final float GUARD_FRACTION = 0.5f;
    /** Distancia mínima (px) del centro del jugador a la línea de su arco cuando espera. */
    public static final float MIN_GUARD_DEPTH = 60.0f;
    /** Holgura (px) entre su cuerpo y el balón al ponerse entre él y el arco. */
    public static final float BEHIND_MARGIN = 6.0f;
    /** Cuánto (px) más allá del balón apunta al salir a despejar. */
    public static final float PUSH_THROUGH = 20.0f;
    /** Distancia horizontal (px) al balón alto desde la que salta a taparlo. */
    public static final float BLOCK_RANGE = 90.0f;
    /** Margen (px) que deja antes del límite de su zona para que el frenado no lo saque de ella. */
    public static final float ZONE_BRAKING_MARGIN = 30.0f;

    public DefensiveBrain(Random random) {
        this(PROFILE, REACTION_TIME, AIM_ERROR, random);
    }

    /** Para la Experta, que usa esta lógica con su propio tiempo de reacción y puntería. */
    protected DefensiveBrain(String profileName, float reactionTime, float aimError, Random random) {
        super(profileName, reactionTime, aimError, random);
    }

    @Override
    protected void decide(Player self, Player rival, Ball ball, Match match, float dt) {
        defend(self, ball, match);
    }

    @Override
    protected void everyFrame(Player self, Player rival, Ball ball, Match match, float dt) {
        reflexes(self, ball, match);
    }

    /** Reflejos de cada cuadro del modo defensivo: despejar y saltar por encima del balón. */
    protected void reflexes(Player self, Ball ball, Match match) {
        clearIfInReach(self, ball, match);
        jumpOverBallIfBehind(self, ball, match);
    }

    /**
     * Reflejo de despeje (en cada cuadro): si el balón está en su zona, delante y al alcance del
     * pie, activa el poder guardado (si lo tiene) y patea hacia el arco rival.
     */
    protected void clearIfInReach(Player self, Ball ball, Match match) {
        boolean inZone = depthFromOwnGoal(self, match, ball.getPosX()) <= zoneDepth(match);
        if (inZone && isBallAhead(self, ball) && isBallInKickReach(self, ball, attackDirection(self))
                && self.isKickReady()) {
            // El poder se activa solo si la patada va a salir: así no queda un aura sin despeje.
            activatePower(self);
            kickTowardRivalGoal(self, match);
        }
    }

    /** @return profundidad (px desde la línea del arco propio) hasta la que llega su zona */
    public static float zoneDepth(Match match) {
        return ZONE_FRACTION * field(match).width;
    }

    /**
     * Cuida el arco: espera entre el balón y su arco y, si el balón entra en su zona (o va a caer
     * en ella camino de su arco), sale a despejarlo. Nunca sale de su zona.
     */
    protected void defend(Player self, Ball ball, Match match) {
        int direction = attackDirection(self);
        float zone = zoneDepth(match);
        float ballDepth = depthFromOwnGoal(self, match, ball.getPosX());
        float landingDepth = depthFromOwnGoal(self, match, predictLandingX(ball, match));
        boolean threat = ballDepth <= zone || (landingDepth <= zone && isBallComingToOwnGoal(self, ball));
        float targetDepth;
        if (!threat) {
            targetDepth = Math.max(MIN_GUARD_DEPTH, ballDepth * GUARD_FRACTION);
        } else if (isBallAhead(self, ball)) {
            // Sale a despejar; la patada es el reflejo clearIfInReach.
            targetDepth = Math.min(ballDepth, landingDepth) + PUSH_THROUGH;
        } else {
            // El balón quedó entre la máquina y su arco: vuelve a ponerse delante de él.
            float behind = self.getWidth() / 2 + ball.getRadius() + BEHIND_MARGIN;
            targetDepth = ballDepth - behind;
        }
        float maxDepth = zone - self.getWidth() / 2 - ZONE_BRAKING_MARGIN;
        float minDepth = self.getWidth() / 2;
        targetDepth = Math.max(minDepth, Math.min(maxDepth, aimed(targetDepth)));
        moveToward(ownGoalX(self, match) + direction * targetDepth, DEFAULT_TOLERANCE);
        if (isBallAboveHead(self, ball) && isBallComingToOwnGoal(self, ball)
                && Math.abs(ball.getPosX() - centerX(self)) < BLOCK_RANGE) {
            jump(self);
        }
    }
}
