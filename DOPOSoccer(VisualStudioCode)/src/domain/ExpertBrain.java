package domain;

import java.util.Random;

/**
 * Perfil "Experta": decide la acción según el estado del partido. En cada decisión elige entre el
 * modo ofensivo y el defensivo y usa la lógica de {@link OffensiveBrain} y {@link DefensiveBrain}
 * (por composición, con su propio tiempo de reacción y puntería, los mejores de todos):
 * <ul>
 * <li>va perdiendo, o es muerte súbita: ofensiva;</li>
 * <li>por tiempo, va ganando y queda poco tiempo: defensiva;</li>
 * <li>por goles, no va perdiendo y al rival le falta un gol para ganar: defensiva (ir ganando y que
 * al rival le falte uno es imposible, pues la máquina ya habría llegado a la meta);</li>
 * <li>en otro caso: ofensiva si el balón está en el campo rival, defensiva si está en el suyo.</li>
 * </ul>
 * Además, sobre lo que diga el modo: con la bomba a punto de explotar se aleja de ella; con poca
 * vida evita el contacto con el rival; si le viene un tiro de poder del rival lo esquiva saltando;
 * y usa su poder cuando tiene el balón cerca y en dirección al arco rival.
 */
public class ExpertBrain extends MachineBrain {

    private static final long serialVersionUID = 1L;

    public static final String PROFILE = "Experta";

    /** Modos entre los que alterna. */
    public static final String MODE_OFFENSIVE = OffensiveBrain.PROFILE;
    public static final String MODE_DEFENSIVE = DefensiveBrain.PROFILE;

    /** Segundos entre decisiones y error de puntería (px): los menores de todos los perfiles. */
    public static final float REACTION_TIME = 0.08f;
    public static final float AIM_ERROR = 5.0f;
    /** Segundos de juego por debajo de los cuales, ganando, se encierra a defender. */
    public static final int LOW_TIME_SECONDS = 20;
    /** Fracción de vida por debajo de la cual evita el contacto con el rival. */
    public static final float LOW_HEALTH_FRACTION = 0.3f;
    /** Distancia (px) entre centros a la que, con poca vida, se aparta del rival. */
    public static final float CONTACT_AVOID_DISTANCE = 90.0f;
    /** Cuánto (px) se aparta del rival al evitarlo. */
    public static final float AVOID_STEP = 120.0f;
    /** Mecha (s) por debajo de la cual se aleja de la bomba. */
    public static final float SHORT_FUSE = 2.0f;
    /** Distancia (px) a la bomba a la que se aleja: un poco más que el radio de la explosión. */
    public static final float BOMB_SAFE_DISTANCE = Bomb.IMPACT_RADIUS + 40.0f;
    /** Distancia horizontal (px) a la que salta para esquivar un tiro de poder del rival. */
    public static final float DODGE_DISTANCE = 220.0f;
    /** Distancia (px) al balón a la que activa su poder si el balón está hacia el arco rival. */
    public static final float POWER_BALL_DISTANCE = 90.0f;

    private final OffensiveBrain offense;
    private final DefensiveBrain defense;
    private String mode = MODE_OFFENSIVE;

    public ExpertBrain(Random random) {
        super(PROFILE, REACTION_TIME, AIM_ERROR, random);
        offense = new OffensiveBrain(MODE_OFFENSIVE, REACTION_TIME, AIM_ERROR, random);
        defense = new DefensiveBrain(MODE_DEFENSIVE, REACTION_TIME, AIM_ERROR, random);
    }

    @Override
    protected void decide(Player self, Player rival, Ball ball, Match match, float dt) {
        mode = chooseMode(self, ball, match);
        MachineBrain tactic = MODE_OFFENSIVE.equals(mode) ? offense : defense;
        tactic.decide(self, rival, ball, match, dt);
        followOrdersOf(tactic);
        if (isBombAboutToExplode(ball) && Math.abs(centerX(self) - ball.getPosX()) < BOMB_SAFE_DISTANCE) {
            fleeFrom(self, ball.getPosX(), BOMB_SAFE_DISTANCE, match);
        } else if (healthFraction(self) < LOW_HEALTH_FRACTION
                && Math.abs(centerX(rival) - centerX(self)) < CONTACT_AVOID_DISTANCE
                && !isBallInKickReach(self, ball, attackDirection(self))) {
            fleeFrom(self, centerX(rival), AVOID_STEP, match);
        }
        if (isRivalShotComing(self, ball)) {
            jump(self);
        }
        if (isBallAhead(self, ball) && distanceToBall(self, ball) < POWER_BALL_DISTANCE) {
            activatePower(self);
        }
    }

    /** Reflejo de patada del modo vigente (sin la activación inmediata del poder de la Ofensiva). */
    @Override
    protected void everyFrame(Player self, Player rival, Ball ball, Match match, float dt) {
        if (MODE_OFFENSIVE.equals(mode)) {
            offense.reflexes(self, ball, match);
        } else {
            defense.reflexes(self, ball, match);
        }
    }

    /** @return {@link #MODE_OFFENSIVE} o {@link #MODE_DEFENSIVE} según el marcador, el reloj y el balón */
    protected String chooseMode(Player self, Ball ball, Match match) {
        ScoreBoard score = match.getScoreBoard();
        int own = score.getScore(self.getPlayerId());
        int other = score.getScore(rivalId(self));
        if (match.isSuddenDeath() || own < other) {
            return MODE_OFFENSIVE;
        }
        if (isClosingTime(own, other, match)) {
            return MODE_DEFENSIVE;
        }
        return isBallInRivalHalf(self, ball, match) ? MODE_OFFENSIVE : MODE_DEFENSIVE;
    }

    /**
     * @return true si toca cerrar el partido: por tiempo, va ganando y quedan
     *         {@value #LOW_TIME_SECONDS} s o menos; por goles, va empatado (no perdiendo) y al rival
     *         le falta un gol para ganar
     */
    private static boolean isClosingTime(int ownGoals, int rivalGoals, Match match) {
        if (match.isTimeMatch()) {
            return ownGoals > rivalGoals && match.getTimer().getRemainingSeconds() <= LOW_TIME_SECONDS;
        }
        return ownGoals >= rivalGoals && rivalGoals >= match.getTargetGoals() - 1;
    }

    private static boolean isBombAboutToExplode(Ball ball) {
        float fuse = ball.getFuseTimeRemaining();
        return fuse >= 0 && fuse < SHORT_FUSE;
    }

    /** @return true si un tiro de poder del rival viene hacia la máquina y está cerca */
    private static boolean isRivalShotComing(Player self, Ball ball) {
        if (!isRivalPowerShotIncoming(self, ball)) {
            return false;
        }
        float dx = centerX(self) - ball.getPosX();
        return Math.abs(dx) < DODGE_DISTANCE && Math.signum(ball.getVelocityX()) == Math.signum(dx);
    }

    /**
     * Se aleja de {@code dangerX} hasta {@code distance} px por su lado. Si contra el borde no
     * cabe, se queda pegada al borde: nunca cruza al otro lado (tendría que pasar por el rival o
     * por la bomba).
     */
    private void fleeFrom(Player self, float dangerX, float distance, Match match) {
        float side = centerX(self) >= dangerX ? 1 : -1;
        float target = dangerX + side * distance;
        float minX = field(match).x + self.getWidth() / 2;
        float maxX = field(match).x + field(match).width - self.getWidth() / 2;
        moveToward(Math.max(minX, Math.min(maxX, target)), DEFAULT_TOLERANCE);
    }

    /** @return el modo de la última decisión ({@link #MODE_OFFENSIVE} o {@link #MODE_DEFENSIVE}) */
    public String getMode() {
        return mode;
    }
}
