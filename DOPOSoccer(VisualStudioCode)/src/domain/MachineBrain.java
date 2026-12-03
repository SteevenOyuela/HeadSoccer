package domain;

import java.awt.Rectangle;
import java.io.Serializable;
import java.util.Random;

/**
 * Cerebro de la máquina en Jugador vs Máquina (patrón Estrategia, como {@link Skill} y
 * {@link StatusEffect}): cada perfil es una subclase que decide qué hacer en {@link #decide}.
 * <p>La máquina solo puede hacer lo que haría un jugador con teclado: moverse, saltar, patear y
 * activar su poder. No decide en cada cuadro sino cada {@link #nextReactionTime()} segundos; entre
 * decisiones repite la última orden de movimiento. Cada perfil tiene su tiempo de reacción y su
 * error de puntería, para que se le pueda ganar.
 * <p>Las acciones rechazadas por el dominio (aturdida o con un efecto que la bloquea) se ignoran,
 * igual que hace la interfaz con el teclado.
 */
public abstract class MachineBrain implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Sin orden de ir a una x. */
    private static final float NO_TARGET = Float.NaN;
    /** Tiempo máximo (s) que se mira hacia adelante al predecir dónde cae el balón. */
    protected static final float PREDICTION_MAX_TIME = 1.5f;
    /** Rapidez horizontal (px/s) desde la que se considera que el balón "viene" hacia un lado. */
    protected static final float BALL_APPROACH_SPEED = 40.0f;
    /** Holgura (px) con la que se da por alcanzada una x. */
    protected static final float DEFAULT_TOLERANCE = 8.0f;
    /** Distancia horizontal (px) al balón a la que salta por encima si quedó del lado equivocado. */
    protected static final float JUMP_OVER_DISTANCE = 70.0f;
    /** Altura (px) sobre el reposo desde la que el balón se considera en el aire. */
    protected static final float AIRBORNE_MARGIN = 10.0f;

    private final String profileName;
    private final float reactionTime;
    private final float aimError;
    protected final Random random;

    /** Segundos que faltan para la siguiente decisión. */
    private float decisionTimer;
    private int decisionCount;
    /** Orden de movimiento vigente: ir a una x (si no es NaN) o avanzar en una dirección fija. */
    private float targetX = NO_TARGET;
    private float targetTolerance = DEFAULT_TOLERANCE;
    private int fixedDirection;

    /**
     * @param profileName  nombre del perfil (uno de {@link HeadSoccer#AI_PROFILES})
     * @param reactionTime segundos entre decisiones
     * @param aimError     desviación típica (px) del error al apuntar a una x
     * @param random       generador compartido con la fachada (con semilla, todo es reproducible)
     */
    protected MachineBrain(String profileName, float reactionTime, float aimError, Random random) {
        this.profileName = profileName;
        this.reactionTime = reactionTime;
        this.aimError = aimError;
        this.random = random;
    }

    /**
     * Un paso de la máquina: si ya pasó su tiempo de reacción, decide de nuevo; en cualquier caso
     * aplica la orden de movimiento vigente y los reflejos del perfil ({@link #everyFrame}).
     * Lo llama {@link Match} solo con el partido en juego, antes de la física de los jugadores.
     */
    void update(Match match, float dt) {
        Player self = match.getPlayer(Match.MACHINE_PLAYER_ID);
        Player rival = match.getPlayer(rivalId(self));
        Ball ball = match.getBall();
        decisionTimer -= dt;
        if (decisionTimer <= 0) {
            decisionTimer = nextReactionTime();
            decisionCount++;
            decide(self, rival, ball, match, dt);
        }
        applyMovement(self);
        everyFrame(self, rival, ball, match, dt);
    }

    /**
     * Decide qué hacer: fija la orden de movimiento ({@link #moveToward}, {@link #moveInDirection},
     * {@link #standStill}) y, si hace falta, salta, patea o activa el poder.
     */
    protected abstract void decide(Player self, Player rival, Ball ball, Match match, float dt);

    /** Reflejos que se revisan en cada cuadro, entre decisiones. Por defecto, ninguno. */
    protected void everyFrame(Player self, Player rival, Ball ball, Match match, float dt) {
    }

    /** @return segundos hasta la siguiente decisión (el Torpe la sortea) */
    protected float nextReactionTime() {
        return reactionTime;
    }

    // ---------------------------------------------------------------- percepción

    protected static int rivalId(Player self) {
        return Match.rivalId(self.getPlayerId());
    }

    /**
     * @return +1 si ataca hacia la derecha (juega a la izquierda), −1 si ataca hacia la izquierda;
     *         el lado lo decide {@link Match#attackDirection}
     */
    protected static int attackDirection(Player self) {
        return Match.attackDirection(self.getPlayerId());
    }

    protected static float centerX(Player player) {
        return player.getPosX() + player.getWidth() / 2;
    }

    protected static Rectangle field(Match match) {
        return match.getStadium().getLimitesCancha();
    }

    protected static float groundY(Match match) {
        Rectangle field = field(match);
        return field.y + field.height;
    }

    /** @return x de la línea del arco propio (el borde interior de la portería que defiende) */
    protected static float ownGoalX(Player self, Match match) {
        Rectangle field = field(match);
        return attackDirection(self) > 0 ? field.x + Stadium.GOAL_WIDTH
                : field.x + field.width - Stadium.GOAL_WIDTH;
    }

    /** @return x de la línea del arco rival */
    protected static float rivalGoalX(Player self, Match match) {
        Rectangle field = field(match);
        return attackDirection(self) > 0 ? field.x + field.width - Stadium.GOAL_WIDTH
                : field.x + Stadium.GOAL_WIDTH;
    }

    /** @return distancia en x desde el arco propio hasta {@code x} (positiva hacia el campo) */
    protected static float depthFromOwnGoal(Player self, Match match, float x) {
        return (x - ownGoalX(self, match)) * attackDirection(self);
    }

    /** @return distancia entre el centro del jugador y el centro del balón */
    protected static float distanceToBall(Player self, Ball ball) {
        float dx = ball.getPosX() - centerX(self);
        float dy = ball.getPosY() - (self.getPosY() + self.getHeight() / 2);
        return (float) Math.sqrt(dx * dx + dy * dy);
    }

    /** @return true si el balón va hacia el arco propio con rapidez apreciable */
    protected static boolean isBallComingToOwnGoal(Player self, Ball ball) {
        return ball.getVelocityX() * attackDirection(self) < -BALL_APPROACH_SPEED;
    }

    /** @return true si el balón está más cerca del arco rival que el jugador (está "delante") */
    protected static boolean isBallAhead(Player self, Ball ball) {
        return (ball.getPosX() - centerX(self)) * attackDirection(self) > 0;
    }

    /** @return true si el balón está en la mitad rival de la cancha */
    protected static boolean isBallInRivalHalf(Player self, Ball ball, Match match) {
        return depthFromOwnGoal(self, match, ball.getPosX()) > field(match).width / 2f;
    }

    /**
     * Predicción simple de la x donde el balón llega al suelo: tiro parabólico con su velocidad y
     * {@link Match#GRAVITY}, sin rozamiento ni rebotes en la cancha (se refleja una vez en las
     * paredes) y sin la trayectoria propia de un tiro de poder. Si ya está en el suelo da su x
     * actual; si tardaría más de {@link #PREDICTION_MAX_TIME}, la x que tendría en ese tiempo.
     */
    protected static float predictLandingX(Ball ball, Match match) {
        float restY = groundY(match) - ball.getRadius();
        float height = restY - ball.getPosY();
        float vy = ball.getVelocityY();
        float time;
        if (ball.isOnGround() || height <= 0) {
            time = 0;
        } else {
            // y(t) = y0 + vy t + g t² / 2 = restY  →  t = (−vy + √(vy² + 2 g h)) / g
            float g = Match.GRAVITY;
            time = (float) ((-vy + Math.sqrt(vy * vy + 2 * g * height)) / g);
        }
        time = Math.min(time, PREDICTION_MAX_TIME);
        Rectangle field = field(match);
        float minX = field.x + ball.getRadius();
        float maxX = field.x + field.width - ball.getRadius();
        float x = ball.getPosX() + ball.getVelocityX() * time;
        // Rebote simple contra las paredes laterales.
        if (x < minX) {
            x = minX + (minX - x);
        } else if (x > maxX) {
            x = maxX - (x - maxX);
        }
        return Math.max(minX, Math.min(maxX, x));
    }

    /**
     * @return true si el balón está al alcance del pie mirando hacia {@code direction}, con la
     *         misma regla que {@link Player#kick}
     */
    protected static boolean isBallInKickReach(Player self, Ball ball, int direction) {
        return self.canReachBall(ball, direction);
    }

    /** @return true si el balón va por el aire (no rodando por el suelo) */
    protected static boolean isAirborne(Ball ball, Match match) {
        return !ball.isOnGround() && ball.getPosY() < groundY(match) - ball.getRadius() - AIRBORNE_MARGIN;
    }

    /** @return true si el balón está por encima de la cabeza del jugador */
    protected static boolean isBallAboveHead(Player self, Ball ball) {
        return ball.getPosY() + ball.getRadius() < self.getPosY();
    }

    /** @return true si el balón lleva un tiro de poder del rival */
    protected static boolean isRivalPowerShotIncoming(Player self, Ball ball) {
        return ball.hasPowerShot() && ball.getPowerShotOwnerId() != self.getPlayerId();
    }

    /** @return fracción (0 → 1) de vida que le queda */
    protected static float healthFraction(Player self) {
        Character character = self.getCharacter();
        return character.getMaxHealth() > 0
                ? (float) character.getCurrentHealth() / character.getMaxHealth() : 0;
    }

    /** @return x a la que apuntar con el error de puntería del perfil (sigue una normal) */
    protected float aimed(float x) {
        return x + (float) random.nextGaussian() * aimError;
    }

    // ---------------------------------------------------------------- acciones

    /** Orden: ir hasta {@code x} (centro del jugador); al llegar a {@code tolerance} px se detiene. */
    protected void moveToward(float x, float tolerance) {
        targetX = x;
        targetTolerance = tolerance;
        fixedDirection = 0;
    }

    /** Orden: avanzar siempre en una dirección (−1, 0 o 1). */
    protected void moveInDirection(int direction) {
        targetX = NO_TARGET;
        fixedDirection = Integer.signum(direction);
    }

    /** Orden: quedarse quieto (el rozamiento lo frena). */
    protected void standStill() {
        moveInDirection(0);
    }

    /** Copia la orden de movimiento de otro cerebro (la usa la Experta con sus modos). */
    protected void followOrdersOf(MachineBrain other) {
        targetX = other.targetX;
        targetTolerance = other.targetTolerance;
        fixedDirection = other.fixedDirection;
    }

    /** Repite la orden de movimiento vigente, como quien deja una flecha presionada. */
    private void applyMovement(Player self) {
        int direction = fixedDirection;
        if (!Float.isNaN(targetX)) {
            float diff = targetX - centerX(self);
            direction = Math.abs(diff) <= targetTolerance ? 0 : (int) Math.signum(diff);
        }
        if (direction != 0) {
            move(self, direction);
        }
    }

    /** Se mueve un cuadro en la dirección dada (también lo deja mirando hacia allá). */
    protected static void move(Player self, int direction) {
        try {
            self.move(direction);
        } catch (DOPOSoccerException e) {
            // Aturdida o con un efecto que no la deja moverse.
        }
    }

    protected static void jump(Player self) {
        try {
            self.jump();
        } catch (DOPOSoccerException e) {
            // Aturdida o con un efecto que no la deja saltar.
        }
    }

    /** Patea como lo haría el teclado ({@link Match#kickBy}). */
    protected static void kick(Player self, Match match) {
        try {
            match.kickBy(self.getPlayerId());
        } catch (DOPOSoccerException e) {
            // Aturdida o con un efecto que no la deja patear.
        }
    }

    /**
     * Reflejo (en cada cuadro): si va hacia un balón que quedó entre él y su arco y no le pasa por
     * encima de la cabeza (en el suelo o a la altura de la cabeza), salta por encima para no
     * empujarlo con la cabeza hacia su propio arco.
     */
    protected static void jumpOverBallIfBehind(Player self, Ball ball, Match match) {
        float dx = ball.getPosX() - centerX(self);
        boolean goingToBall = self.getVelocityX() * dx > 0;
        if (!isBallAhead(self, ball) && !isBallAboveHead(self, ball) && goingToBall
                && Math.abs(dx) < JUMP_OVER_DISTANCE) {
            jump(self);
        }
    }

    /**
     * Se voltea hacia el arco rival (moviéndose un cuadro hacia allá) y patea. Mientras dura la
     * pausa entre patadas no hace nada (ni se voltea), para no desviar su orden de movimiento.
     */
    protected static void kickTowardRivalGoal(Player self, Match match) {
        if (!self.isKickReady()) {
            return;
        }
        int direction = attackDirection(self);
        if (self.isFacingRight() != direction > 0) {
            move(self, direction);
        }
        kick(self, match);
    }

    /** Activa el poder si la barra está llena y no tiene aura. */
    protected static void activatePower(Player self) {
        if (!self.isPowerReady() || self.hasAura()) {
            return;
        }
        try {
            self.activatePower();
        } catch (DOPOSoccerException e) {
            // Aturdida: lo intentará en otra decisión.
        }
    }

    // ---------------------------------------------------------------- consulta

    /** @return nombre del perfil (uno de {@link HeadSoccer#AI_PROFILES}) */
    public String getProfileName() {
        return profileName;
    }

    /** @return segundos entre decisiones (el valor base del perfil) */
    public float getReactionTime() {
        return reactionTime;
    }

    /** @return desviación típica (px) del error de puntería */
    public float getAimError() {
        return aimError;
    }

    /** @return cuántas decisiones ha tomado en el partido */
    public int getDecisionCount() {
        return decisionCount;
    }
}
