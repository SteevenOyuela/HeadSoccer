package domain;

import java.awt.Rectangle;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Partido en curso: estado, estadio, marcador, reloj y los dos jugadores.
 */
public class Match implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final int NO_INICIADA = 0;
    public static final int EN_JUEGO = 1;
    public static final int PAUSADA = 2;
    public static final int FINALIZADA = 3;

    /** Aceleración de la gravedad en px/s². */
    public static final float GRAVITY = 1200.0f;
    /** Espacio mínimo (px) entre dos jugadores que chocan de lado: quedan nariz contra nariz. */
    public static final float MIN_PLAYER_GAP = 2.0f;
    /** Rapidez (px/s) con que un jugador apoyado en la cabeza del rival se resbala hacia su lado. */
    public static final float HEAD_SLIDE_SPEED = 240.0f;
    /** Distancia entre cada jugador y el borde interior de su portería al iniciar. */
    public static final int SPAWN_OFFSET = 120;

    /** Tipos de partido: gana quien más anote en el tiempo, o el primero en llegar a la meta de goles. */
    public static final String BY_TIME = "Por Tiempo";
    public static final String BY_GOALS = "Por Goles";

    /** Ganador de un partido empatado (o aún sin terminar). */
    public static final int NO_WINNER = 0;
    /** Tipos de golpe que registra {@link #recordHit} (para que la interfaz muestre el daño). */
    public static final String HIT_KICK = "Patada";
    public static final String HIT_POWER_SHOT = "Tiro de poder";
    public static final String HIT_BURN = "Quemadura";
    /** Altura (desde el borde superior de la cancha) desde la que cae el balón en cada saque. */
    public static final int BALL_DROP_HEIGHT = 60;
    /** Segundos que se muestran el aviso de gol y el destello de la explosión. */
    public static final float GOAL_CELEBRATION_TIME = 1.0f;
    public static final float EXPLOSION_FLASH_TIME = 0.5f;
    /** Segundos que se muestra el aviso de muerte súbita (el juego queda quieto mientras tanto). */
    public static final float SUDDEN_DEATH_ANNOUNCE_TIME = 1.5f;
    /** En Jugador vs Máquina, la máquina es el jugador 2 (juega a la derecha). */
    public static final int MACHINE_PLAYER_ID = 2;

    /**
     * Único lugar que decide el lado de cada jugador: el J1 (usuario registrado) juega a la
     * IZQUIERDA, defiende el arco izquierdo y ataca el derecho; el J2 (o la máquina), al revés.
     * Todo lo que depende del lado (saque, mirada inicial, gol, empuje, IA, teclas y HUD) lo usa;
     * para cambiar los lados basta con cambiar esta línea.
     * @param playerId 1 o 2
     * @return true si el jugador juega en la mitad izquierda
     */
    public static boolean isLeftSide(int playerId) {
        return playerId == 1;
    }

    /**
     * @param playerId 1 o 2
     * @return +1 si el jugador ataca hacia la derecha (+x, juega a la izquierda), −1 si ataca hacia
     *         la izquierda
     */
    public static int attackDirection(int playerId) {
        return isLeftSide(playerId) ? 1 : -1;
    }

    /** @return el id del rival (1 ↔ 2) */
    public static int rivalId(int playerId) {
        return playerId == 1 ? 2 : 1;
    }

    /**
     * Identificador único del partido (UUID en texto). Viaja en el archivo de guardado: el perfil
     * recuerda los ids ya pagados, así abrir dos veces el mismo partido no paga dos veces.
     */
    private final String id;
    private int estado;
    private boolean isGameOver;
    private String modality;
    private String aiProfile;
    /** Cerebro de la máquina según su perfil; null entre dos jugadores. */
    private MachineBrain machineBrain;
    private String matchType;
    /** Minutos de juego (partido por tiempo) o goles para ganar (partido por goles). */
    private int targetValue;
    private Stadium stadium;
    private ScoreBoard scoreBoard;
    private Timer timer;
    private Player player1;
    private Player player2;
    /** 1 o 2 cuando el partido termina con ganador; {@link #NO_WINNER} si empata o sigue en juego. */
    private int winnerId;
    private Ball ball;
    private float goalCelebrationRemaining;
    /**
     * Muerte súbita: un partido por tiempo que llegó a 0 empatado sigue hasta el siguiente gol,
     * que lo gana. El reloj ya no avanza.
     */
    private boolean suddenDeath;
    private float suddenDeathAnnounceRemaining;
    private int lastScorerId;
    /** Último golpe que hizo daño: contador (sube con cada golpe), golpeado, daño y tipo. */
    private int lastHitSequence;
    private int lastHitTargetId;
    private int lastHitDamage;
    private String lastHitKind;
    private float explosionFlashRemaining;
    private float explosionX;
    private float explosionY;
    /** Balones falsos de Ilusión que están en la cancha. */
    private final List<DecoyBall> decoyBalls = new ArrayList<>();

    /**
     * @param aiProfile   perfil de la máquina (solo en Jugador vs Máquina; puede ser null)
     * @param matchType   {@link #BY_TIME} o {@link #BY_GOALS}
     * @param targetValue minutos de juego o goles para ganar, según el tipo
     */
    public Match(String modality, String aiProfile, String matchType, int targetValue, Stadium stadium,
            Character character1, Character character2) {
        this(modality, aiProfile, matchType, targetValue, stadium, character1, character2, new Soccer());
    }

    /**
     * @param ball balón del partido ({@link Soccer}, {@link Basket} o {@link Bomb})
     */
    public Match(String modality, String aiProfile, String matchType, int targetValue, Stadium stadium,
            Character character1, Character character2, Ball ball) {
        this.id = UUID.randomUUID().toString();
        this.ball = ball;
        this.modality = modality;
        this.aiProfile = aiProfile;
        this.matchType = matchType;
        this.targetValue = targetValue;
        this.stadium = stadium;
        this.scoreBoard = new ScoreBoard();
        this.timer = BY_TIME.equals(matchType) ? new Timer(targetValue * 60) : new Timer();
        this.estado = NO_INICIADA;
        this.isGameOver = false;
        this.player1 = new Player(1, character1, 0, 0);
        this.player2 = new Player(2, character2, 0, 0);
    }

    /** Pone el partido en juego con marcador 0 - 0, el reloj al inicio y cada jugador en su lado. */
    public void startMatch() {
        scoreBoard.resetScore();
        timer.reset();
        kickoff();
        goalCelebrationRemaining = 0;
        suddenDeath = false;
        suddenDeathAnnounceRemaining = 0;
        explosionFlashRemaining = 0;
        isGameOver = false;
        winnerId = NO_WINNER;
        estado = EN_JUEGO;
    }

    /** Saque: jugadores en su lado y el balón quieto sobre el centro de la cancha, listo para caer. */
    public void kickoff() {
        resetPlayers();
        resetBall();
    }

    /**
     * Pone el balón sobre el centro de la cancha (cae por la gravedad), sin marca de tiro de poder.
     * Los balones falsos de Ilusión desaparecen.
     */
    public void resetBall() {
        Rectangle field = stadium.getLimitesCancha();
        ball.resetPosition((float) field.getCenterX(), field.y + BALL_DROP_HEIGHT);
        decoyBalls.clear();
    }

    /**
     * Ubica a cada jugador en su mitad ({@link #isLeftSide}), apoyado en el suelo, frente a su
     * portería y mirando hacia el centro: el jugador 1 (el usuario registrado) a la izquierda y el
     * jugador 2 a la derecha.
     */
    public void resetPlayers() {
        Rectangle field = stadium.getLimitesCancha();
        float groundY = field.y + field.height;
        for (Player player : new Player[] { player1, player2 }) {
            float x = isLeftSide(player.getPlayerId())
                    ? field.x + Stadium.GOAL_WIDTH + SPAWN_OFFSET
                    : field.x + field.width - Stadium.GOAL_WIDTH - SPAWN_OFFSET - player.getWidth();
            player.resetPosition(x, groundY - player.getHeight());
        }
    }

    /** Pausa el partido en juego: el reloj, los jugadores y el balón se congelan. */
    public void pauseMatch() {
        if (estado == EN_JUEGO) {
            estado = PAUSADA;
        }
    }

    /** Reanuda un partido en pausa justo donde quedó. */
    public void resumeMatch() {
        if (estado == PAUSADA) {
            estado = EN_JUEGO;
        }
    }

    /** Pausa el partido si está en juego o lo reanuda si está en pausa; terminado, no hace nada. */
    public void togglePause() {
        if (estado == PAUSADA) {
            resumeMatch();
        } else {
            pauseMatch();
        }
    }

    public boolean isPaused() {
        return estado == PAUSADA;
    }

    /**
     * Avanza la simulación física de ambos jugadores; no hace nada si el partido no está en juego
     * (sin iniciar, en pausa o terminado). Durante la celebración de un gol el juego queda quieto
     * (también el reloj) y, al terminar, sigue desde el saque.
     * @param dt segundos transcurridos desde el paso anterior
     */
    public void updateLogic(float dt) {
        if (estado != EN_JUEGO) {
            return;
        }
        Rectangle field = stadium.getLimitesCancha();
        float groundY = field.y + field.height;
        explosionFlashRemaining = Math.max(0, explosionFlashRemaining - dt);
        if (goalCelebrationRemaining > 0) {
            goalCelebrationRemaining = Math.max(0, goalCelebrationRemaining - dt);
            return;
        }
        if (suddenDeathAnnounceRemaining > 0) {
            suddenDeathAnnounceRemaining = Math.max(0, suddenDeathAnnounceRemaining - dt);
            return;
        }
        // La máquina decide antes de la física: sus órdenes se aplican en este mismo cuadro, como
        // las teclas que la interfaz aplica antes de avanzar la lógica.
        if (machineBrain != null) {
            machineBrain.update(this, dt);
        }
        for (Player player : new Player[] { player1, player2 }) {
            player.getCharacter().updateTimers(dt);
            player.updatePhysics(dt, GRAVITY, groundY, field.x, field.x + field.width);
            player.applyFriction(stadium.getFriccionSuelo());
            // La barra de poder carga solo en juego (no en pausa ni en la celebración del gol),
            // también si el jugador está aturdido. Los efectos avanzan en el mismo bloque.
            player.chargePower(dt);
            player.updateEffect(dt, this);
        }
        separatePlayers(dt, field);
        updateBall(dt, field, groundY);
        updateDecoyBalls(dt, field);
        if (isTimeMatch() && !suddenDeath) {
            timer.tick(dt);
            if (timer.isTimeUp()) {
                endRegularTime();
            }
        }
    }

    /**
     * Los jugadores son sólidos entre sí: nunca se atraviesan ni se enciman.
     * <ul>
     * <li>De lado: se separan en x (mitad cada uno; si uno está contra el borde, el otro se mueve
     * todo) hasta quedar a {@link #MIN_PLAYER_GAP} y se anula la velocidad con que se acercaban.
     * Así quedan "nariz contra nariz".</li>
     * <li>Desde arriba: si uno cae sobre la cabeza del otro, queda apoyado en ella (sin poder
     * saltar desde ahí) y se resbala hacia su lado a {@link #HEAD_SLIDE_SPEED}. Así, la única
     * forma de pasar al otro lado es saltándolo.</li>
     * </ul>
     */
    private void separatePlayers(float dt, Rectangle field) {
        // Con los centros iguales, queda a la izquierda el que juega a la izquierda (isLeftSide).
        float c1 = centerX(player1);
        float c2 = centerX(player2);
        Player left = c1 < c2 || (c1 == c2 && isLeftSide(1)) ? player1 : player2;
        Player right = left == player1 ? player2 : player1;
        float overlapY = Math.min(left.getPosY() + left.getHeight(), right.getPosY() + right.getHeight())
                - Math.max(left.getPosY(), right.getPosY());
        float overlapX = left.getPosX() + left.getWidth() + MIN_PLAYER_GAP - right.getPosX();
        if (overlapX <= 0 || overlapY <= 0) {
            return;
        }
        float minX = field.x;
        float maxX = field.x + field.width;
        Player upper = left.getPosY() <= right.getPosY() ? left : right;
        Player lower = upper == left ? right : left;
        float bodyOverlapX = overlapX - MIN_PLAYER_GAP;
        if (bodyOverlapX > 0 && overlapY < bodyOverlapX && upper.getVelocityY() >= 0
                && upper.getPosY() < lower.getPosY()) {
            upper.restOn(lower.getPosY());
            upper.shiftX((upper == left ? -1 : 1) * HEAD_SLIDE_SPEED * dt, minX, maxX);
            return;
        }
        float movedLeft = -left.shiftX(-overlapX / 2, minX, maxX);
        float movedRight = right.shiftX(overlapX - movedLeft, minX, maxX);
        float missing = overlapX - movedLeft - movedRight;
        if (missing > 0) {
            left.shiftX(-missing, minX, maxX);
        }
        left.stopMovingToward(1);
        right.stopMovingToward(-1);
    }

    /**
     * Se acabó el tiempo: si alguien va ganando, el partido termina; si van empatados, empieza la
     * muerte súbita con su aviso y un saque desde el centro (como después de un gol).
     */
    private void endRegularTime() {
        int leader = leaderId();
        if (leader != NO_WINNER) {
            finish(leader);
            return;
        }
        suddenDeath = true;
        suddenDeathAnnounceRemaining = SUDDEN_DEATH_ANNOUNCE_TIME;
        ball.clearPowerShot();
        kickoff();
    }

    /**
     * Física del balón, en este orden:
     * <ol>
     * <li>sale el tiro de poder pendiente de una patada (dada entre cuadros);</li>
     * <li>física normal ({@link Ball#updatePhysics});</li>
     * <li>si hay tiro: su trayectoria ({@link Skill#updateShot}) y el tiempo de la marca;</li>
     * <li>rebotes contra la cancha y los travesaños;</li>
     * <li>impacto del tiro en el rival ({@link #applyPowerShotImpact});</li>
     * <li>cabeceos, y sale el tiro pendiente de un cabeceo con aura;</li>
     * <li>la explosión de la bomba y los goles (un gol con la marca puesta cuenta sin daño).</li>
     * </ol>
     * El impacto se revisa antes de los cabeceos para que el cabezazo del rival no borre la marca
     * sin aplicarle el daño. Sin marca, el balón sigue exactamente la física normal.
     */
    private void updateBall(float dt, Rectangle field, float groundY) {
        launchPendingPowerShot();
        ball.updatePhysics(dt, GRAVITY, stadium.getFriccionSuelo());
        Skill shot = ball.getPowerShotSkill();
        if (shot != null) {
            shot.updateShot(ball, dt, field, groundY);
        }
        ball.updatePowerShot(dt);
        ball.checkCollision(field, stadium.getIzq(), stadium.getDer());
        applyPowerShotImpact();
        player1.head(ball);
        player2.head(ball);
        launchPendingPowerShot();
        // Los cabeceos pueden empujar el balón contra los bordes: se vuelve a encerrar en la cancha.
        ball.checkCollision(field, stadium.getIzq(), stadium.getDer());
        if (ball.hasExpired()) {
            explosionX = ball.getPosX();
            explosionY = ball.getPosY();
            explosionFlashRemaining = EXPLOSION_FLASH_TIME;
            ball.onTimerExpired(player1.getCharacter(), player2.getCharacter(),
                    centerX(player1), centerX(player2));
            resetBall();
            return;
        }
        checkGoal();
    }

    /**
     * Si el balón lleva una marca nueva (el aura se gastó al tocarlo), el tiro sale hacia donde
     * mira su dueño. Lo lanza el partido y no el jugador: así {@link Player} no depende de
     * {@link Match}, y el tiro reemplaza el impulso de la patada o del cabeceo que lo provocó.
     */
    private void launchPendingPowerShot() {
        if (!ball.isPowerShotLaunchPending()) {
            return;
        }
        Player shooter = getPlayer(ball.getPowerShotOwnerId());
        ball.setPowerShotLaunched();
        ball.getPowerShotSkill().launch(ball, shooter.isFacingRight() ? 1 : -1, this);
    }

    /**
     * Impacto del tiro de poder (regla 5): si el balón marcado toca el cuerpo del rival del
     * tirador, el rival recibe {@code DañoTiro × multiplicadorKick} del tirador y, si no quedó
     * aturdido (nocaut), el efecto del tiro ({@link Skill#createEffect}), que reemplaza al que
     * tuviera (regla 8). El balón rebota hacia atrás con la mitad de su velocidad horizontal y la
     * marca se borra. La fachada también lo revisa antes de que el rival patee, para que su
     * patada no borre la marca de un balón que ya le estaba pegando.
     * @return true si hubo impacto
     */
    public boolean applyPowerShotImpact() {
        Skill shot = ball.getPowerShotSkill();
        if (shot == null || !ball.hasPowerShot()) {
            return false;
        }
        Player shooter = getPlayer(ball.getPowerShotOwnerId());
        Player rival = getPlayer(rivalId(shooter.getPlayerId()));
        if (!touches(ball, rival.getBounds())) {
            return false;
        }
        int damage = rival.getCharacter().takeDamage(
                shot.computeDamage(shooter.getCharacter().getStats().getKickMultiplier()));
        recordHit(rival.getPlayerId(), damage, HIT_POWER_SHOT);
        if (!rival.getCharacter().isStunned()) {
            rival.applyEffect(shot.createEffect(), this);
        }
        ball.setVelocity(-ball.getVelocityX() / 2, ball.getVelocityY());
        ball.clearPowerShot();
        return true;
    }

    /**
     * Patada del jugador indicado, igual para el teclado (desde la fachada) y para la máquina:
     * primero se revisa el impacto de un tiro de poder que ya le estaba pegando (para que la
     * patada no borre su marca), luego patea ({@link Player#kick}) y se registra el daño al rival.
     * @param playerId 1 o 2
     * @return daño que la patada le hizo al rival (0 si no lo tocó)
     * @throws DOPOSoccerException PLAYER_STUNNED o ACTION_BLOCKED_BY_EFFECT (ver {@link Player#kick})
     */
    public int kickBy(int playerId) throws DOPOSoccerException {
        Player kicker = getPlayer(playerId);
        int rivalId = rivalId(playerId);
        applyPowerShotImpact();
        int damage = kicker.kick(ball, getPlayer(rivalId));
        recordHit(rivalId, damage, HIT_KICK);
        return damage;
    }

    /** @return true si el círculo del balón toca el rectángulo */
    private static boolean touches(Ball ball, Rectangle box) {
        float closestX = Math.max(box.x, Math.min(ball.getPosX(), box.x + box.width));
        float closestY = Math.max(box.y, Math.min(ball.getPosY(), box.y + box.height));
        float dx = ball.getPosX() - closestX;
        float dy = ball.getPosY() - closestY;
        return dx * dx + dy * dy < ball.getRadius() * ball.getRadius();
    }

    /** Los balones falsos avanzan y rebotan; los que cumplieron su tiempo desaparecen. */
    private void updateDecoyBalls(float dt, Rectangle field) {
        for (DecoyBall decoy : decoyBalls) {
            decoy.update(dt, field);
        }
        decoyBalls.removeIf(DecoyBall::hasExpired);
    }

    /** Agrega un balón falso (lo crea el tiro Ilusión). */
    void addDecoyBall(DecoyBall decoy) {
        decoyBalls.add(decoy);
    }

    /**
     * Registra un golpe que hizo daño (patada, tiro de poder o quemadura): sube el contador y guarda
     * a quién, cuánto y de qué tipo. La interfaz compara el contador para mostrar cada golpe una
     * vez. Un daño de 0 (por ejemplo, contra un aturdido) no se registra.
     * @param kind uno de {@link #HIT_KICK}, {@link #HIT_POWER_SHOT} o {@link #HIT_BURN}
     */
    public void recordHit(int targetId, int damage, String kind) {
        if (damage <= 0) {
            return;
        }
        lastHitSequence++;
        lastHitTargetId = targetId;
        lastHitDamage = damage;
        lastHitKind = kind;
    }

    /** @return cuántos golpes con daño hubo en el partido (0 si ninguno) */
    public int getLastHitSequence() {
        return lastHitSequence;
    }

    /** @return jugador (1 o 2) que recibió el último golpe, o 0 si no hubo */
    public int getLastHitTargetId() {
        return lastHitTargetId;
    }

    public int getLastHitDamage() {
        return lastHitDamage;
    }

    /** @return tipo del último golpe, o null si no hubo */
    public String getLastHitKind() {
        return lastHitKind;
    }

    /** @return los balones falsos de Ilusión que hay en la cancha (de solo lectura) */
    public List<DecoyBall> getDecoyBalls() {
        return Collections.unmodifiableList(decoyBalls);
    }

    /**
     * Los balones falsos que haya duran al menos {@code seconds} más (la Confusión los mantiene
     * mientras dura).
     */
    public void extendDecoys(float seconds) {
        for (DecoyBall decoy : decoyBalls) {
            decoy.extendLifetime(seconds);
        }
    }

    /** Quita todos los balones falsos (al terminar la Confusión). */
    public void clearDecoys() {
        decoyBalls.clear();
    }

    /**
     * Gol cuando el balón cruza por completo la línea de una portería por debajo del travesaño.
     * El gol en un arco es de quien lo ataca: el arco izquierdo lo defiende el jugador que juega a
     * la izquierda ({@link #isLeftSide}) y lo anota su rival; el derecho, al revés.
     */
    private void checkGoal() {
        Rectangle left = stadium.getIzq().getCoordenadasColision();
        Rectangle right = stadium.getDer().getCoordenadasColision();
        float r = ball.getRadius();
        boolean belowCrossbar = ball.getPosY() - r >= left.y;
        int leftSideId = isLeftSide(1) ? 1 : 2;
        if (belowCrossbar && ball.getPosX() + r <= left.x + left.width) {
            registerGoal(rivalId(leftSideId));
        } else if (belowCrossbar && ball.getPosX() - r >= right.x) {
            registerGoal(leftSideId);
        }
    }

    private static float centerX(Player player) {
        return player.getPosX() + player.getWidth() / 2;
    }

    /**
     * Suma un gol al jugador indicado; en un partido por goles, llegar a la meta lo termina.
     * En muerte súbita, el gol gana el partido.
     * Si el partido sigue, hay un nuevo saque desde el centro. El que recibió el gol suma
     * {@link Player#POWER_BONUS_ON_GOAL_CONCEDED} a su barra de poder, y el balón pierde la marca
     * de tiro de poder (el gol cuenta normal).
     * No hace nada si el partido no está en juego.
     * @param playerId 1 o 2
     */
    public void registerGoal(int playerId) {
        if (estado != EN_JUEGO) {
            return;
        }
        scoreBoard.addGoal(playerId);
        lastScorerId = playerId;
        getPlayer(rivalId(playerId)).addPowerBonus(Player.POWER_BONUS_ON_GOAL_CONCEDED);
        ball.clearPowerShot();
        goalCelebrationRemaining = GOAL_CELEBRATION_TIME;
        if (suddenDeath || (!isTimeMatch() && scoreBoard.getScore(playerId) >= targetValue)) {
            finish(playerId);
        } else {
            kickoff();
        }
    }

    /**
     * El jugador indicado abandona: el partido termina y gana el rival.
     * @throws DOPOSoccerException SURRENDER_NOT_ALLOWED si el partido ya terminó
     */
    public void surrender(int playerId) throws DOPOSoccerException {
        if (estado == FINALIZADA) {
            throw new DOPOSoccerException(DOPOSoccerException.SURRENDER_NOT_ALLOWED);
        }
        getPlayer(playerId);
        finish(rivalId(playerId));
    }

    /** @return el jugador que va ganando, o {@link #NO_WINNER} si van empatados */
    private int leaderId() {
        int difference = scoreBoard.getScorePlayer1() - scoreBoard.getScorePlayer2();
        return difference > 0 ? 1 : difference < 0 ? 2 : NO_WINNER;
    }

    /** Termina el partido; las auras que no se usaron, los efectos y los balones falsos desaparecen. */
    private void finish(int winner) {
        player1.consumeAura();
        player2.consumeAura();
        player1.clearEffect(this);
        player2.clearEffect(this);
        decoyBalls.clear();
        winnerId = winner;
        isGameOver = true;
        estado = FINALIZADA;
    }

    /**
     * @param playerId 1 o 2
     * @throws IllegalArgumentException si el id no es 1 ni 2
     */
    public Player getPlayer(int playerId) {
        if (playerId == 1) {
            return player1;
        }
        if (playerId == 2) {
            return player2;
        }
        throw new IllegalArgumentException("El id de jugador debe ser 1 o 2: " + playerId);
    }

    public Ball getBall() {
        return ball;
    }

    /** @return segundos que quedan del aviso de gol (0 si no hay aviso) */
    public float getGoalCelebrationRemaining() {
        return goalCelebrationRemaining;
    }

    /** @return true si el partido está en muerte súbita (por tiempo, terminó empatado el reloj) */
    public boolean isSuddenDeath() {
        return suddenDeath;
    }

    /** @return segundos que quedan del aviso de muerte súbita (0 si no hay aviso) */
    public float getSuddenDeathAnnounceRemaining() {
        return suddenDeathAnnounceRemaining;
    }

    public int getLastScorerId() {
        return lastScorerId;
    }

    /** @return segundos que quedan del destello de la explosión (0 si no hay destello) */
    public float getExplosionFlashRemaining() {
        return explosionFlashRemaining;
    }

    public float getExplosionX() {
        return explosionX;
    }

    public float getExplosionY() {
        return explosionY;
    }

    /** @return identificador único del partido (no cambia al guardarlo ni al abrirlo) */
    public String getId() {
        return id;
    }

    public int getEstado() {
        return estado;
    }

    public boolean isGameOver() {
        return isGameOver;
    }

    /** @return 1 o 2 si el partido terminó con ganador; {@link #NO_WINNER} si empató o sigue en juego */
    public int getWinnerId() {
        return winnerId;
    }

    public String getModality() {
        return modality;
    }

    /** @return perfil de la máquina, o null si el partido es Jugador vs Jugador */
    public String getAIProfile() {
        return aiProfile;
    }

    /** @return cerebro de la máquina, o null si el partido es Jugador vs Jugador */
    public MachineBrain getMachineBrain() {
        return machineBrain;
    }

    /** Le da a la máquina su cerebro (lo crea la fachada según el perfil). */
    void setMachineBrain(MachineBrain machineBrain) {
        this.machineBrain = machineBrain;
    }

    public String getMatchType() {
        return matchType;
    }

    public boolean isTimeMatch() {
        return BY_TIME.equals(matchType);
    }

    /** @return minutos de juego si es por tiempo; 0 si es por goles */
    public int getDurationMinutes() {
        return isTimeMatch() ? targetValue : 0;
    }

    /** @return goles para ganar si es por goles; 0 si es por tiempo */
    public int getTargetGoals() {
        return isTimeMatch() ? 0 : targetValue;
    }

    public Stadium getStadium() {
        return stadium;
    }

    public ScoreBoard getScoreBoard() {
        return scoreBoard;
    }

    public Timer getTimer() {
        return timer;
    }
}
