package domain;

import java.awt.Rectangle;

/**
 * Partido en curso: estado, estadio, marcador, reloj y los dos jugadores.
 */
public class Match {

    public static final int NO_INICIADA = 0;
    public static final int EN_JUEGO = 1;
    public static final int PAUSADA = 2;
    public static final int FINALIZADA = 3;

    /** Aceleración de la gravedad en px/s². */
    public static final float GRAVITY = 1200.0f;
    /** Distancia entre cada jugador y el borde interior de su portería al iniciar. */
    public static final int SPAWN_OFFSET = 120;

    /** Tipos de partido: gana quien más anote en el tiempo, o el primero en llegar a la meta de goles. */
    public static final String BY_TIME = "Por Tiempo";
    public static final String BY_GOALS = "Por Goles";

    /** Ganador de un partido empatado (o aún sin terminar). */
    public static final int NO_WINNER = 0;
    /** Altura (desde el borde superior de la cancha) desde la que cae el balón en cada saque. */
    public static final int BALL_DROP_HEIGHT = 60;
    /** Segundos que se muestran el aviso de gol y el destello de la explosión. */
    public static final float GOAL_CELEBRATION_TIME = 1.0f;
    public static final float EXPLOSION_FLASH_TIME = 0.5f;

    private int estado;
    private boolean isGameOver;
    private String modality;
    private String aiProfile;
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
    private int lastScorerId;
    private float explosionFlashRemaining;
    private float explosionX;
    private float explosionY;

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

    /** Pone el balón sobre el centro de la cancha; cae por la gravedad. */
    public void resetBall() {
        Rectangle field = stadium.getLimitesCancha();
        ball.resetPosition((float) field.getCenterX(), field.y + BALL_DROP_HEIGHT);
    }

    /**
     * Ubica a cada jugador en su mitad, apoyado en el suelo, frente a su portería: el jugador 1
     * (el usuario registrado, con las flechas) a la derecha y el jugador 2 a la izquierda.
     */
    public void resetPlayers() {
        Rectangle field = stadium.getLimitesCancha();
        float groundY = field.y + field.height;
        float leftX = field.x + Stadium.GOAL_WIDTH + SPAWN_OFFSET;
        float rightX = field.x + field.width - Stadium.GOAL_WIDTH - SPAWN_OFFSET - player1.getWidth();
        player1.resetPosition(rightX, groundY - player1.getHeight());
        player2.resetPosition(leftX, groundY - player2.getHeight());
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
        for (Player player : new Player[] { player1, player2 }) {
            player.getCharacter().updateTimers(dt);
            player.updatePhysics(dt, GRAVITY, groundY, field.x, field.x + field.width);
            player.applyFriction(stadium.getFriccionSuelo());
            // La barra de poder carga solo en juego (no en pausa ni en la celebración del gol),
            // también si el jugador está aturdido.
            player.chargePower(dt);
        }
        activateMachinePower();
        ball.updatePowerShot(dt);
        updateBall(dt, field);
        if (isTimeMatch()) {
            timer.tick(dt);
            if (timer.isTimeUp()) {
                finish(leaderId());
            }
        }
    }

    /**
     * La máquina (jugador 2 en Jugador vs Máquina) activa su poder en cuanto su barra se llena.
     * Provisional: el ciclo de IA decidirá cuándo hacerlo según el perfil de la máquina.
     */
    private void activateMachinePower() {
        if (!HeadSoccer.MODALITY_PVM.equals(modality) || !player2.isPowerReady() || player2.hasAura()) {
            return;
        }
        try {
            player2.activatePower();
        } catch (DOPOSoccerException e) {
            // Aturdida: lo intenta de nuevo en el siguiente paso.
        }
    }

    /**
     * Física del balón: movimiento, rebotes, cabeceos, la explosión de la bomba y los goles.
     */
    private void updateBall(float dt, Rectangle field) {
        ball.updatePhysics(dt, GRAVITY, stadium.getFriccionSuelo());
        ball.checkCollision(field, stadium.getIzq(), stadium.getDer());
        player1.head(ball);
        player2.head(ball);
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
     * Gol cuando el balón cruza por completo la línea de una portería por debajo del travesaño.
     * El jugador 2 defiende la portería izquierda y el 1 la derecha.
     */
    private void checkGoal() {
        Rectangle left = stadium.getIzq().getCoordenadasColision();
        Rectangle right = stadium.getDer().getCoordenadasColision();
        float r = ball.getRadius();
        boolean belowCrossbar = ball.getPosY() - r >= left.y;
        if (belowCrossbar && ball.getPosX() + r <= left.x + left.width) {
            registerGoal(1);
        } else if (belowCrossbar && ball.getPosX() - r >= right.x) {
            registerGoal(2);
        }
    }

    private static float centerX(Player player) {
        return player.getPosX() + player.getWidth() / 2;
    }

    /**
     * Suma un gol al jugador indicado; en un partido por goles, llegar a la meta lo termina.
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
        getPlayer(playerId == 1 ? 2 : 1).addPowerBonus(Player.POWER_BONUS_ON_GOAL_CONCEDED);
        ball.clearPowerShot();
        goalCelebrationRemaining = GOAL_CELEBRATION_TIME;
        if (!isTimeMatch() && scoreBoard.getScore(playerId) >= targetValue) {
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
        finish(playerId == 1 ? 2 : 1);
    }

    /** @return el jugador que va ganando, o {@link #NO_WINNER} si van empatados */
    private int leaderId() {
        int difference = scoreBoard.getScorePlayer1() - scoreBoard.getScorePlayer2();
        return difference > 0 ? 1 : difference < 0 ? 2 : NO_WINNER;
    }

    /** Termina el partido; las auras que no se usaron desaparecen. */
    private void finish(int winner) {
        player1.consumeAura();
        player2.consumeAura();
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
