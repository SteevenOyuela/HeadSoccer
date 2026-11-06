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

    private int estado;
    private boolean isGameOver;
    private String modality;
    private Stadium stadium;
    private ScoreBoard scoreBoard;
    private Timer timer;
    private Player player1;
    private Player player2;

    public Match(String modality, Stadium stadium, Character character1, Character character2) {
        this.modality = modality;
        this.stadium = stadium;
        this.scoreBoard = new ScoreBoard();
        this.timer = new Timer();
        this.estado = NO_INICIADA;
        this.isGameOver = false;
        this.player1 = new Player(1, character1, 0, 0);
        this.player2 = new Player(2, character2, 0, 0);
    }

    /** Pone el partido en juego con marcador 0 - 0, reloj en 01:00 y cada jugador en su lado. */
    public void startMatch() {
        scoreBoard.resetScore();
        timer.reset();
        resetPlayers();
        isGameOver = false;
        estado = EN_JUEGO;
    }

    /** Ubica a cada jugador en su mitad, apoyado en el suelo, frente a su portería. */
    public void resetPlayers() {
        Rectangle field = stadium.getLimitesCancha();
        float groundY = field.y + field.height;
        float leftX = field.x + Stadium.GOAL_WIDTH + SPAWN_OFFSET;
        float rightX = field.x + field.width - Stadium.GOAL_WIDTH - SPAWN_OFFSET - player2.getWidth();
        player1.resetPosition(leftX, groundY - player1.getHeight());
        player2.resetPosition(rightX, groundY - player2.getHeight());
    }

    /**
     * Avanza la simulación física de ambos jugadores; no hace nada si el partido no está en juego.
     * @param dt segundos transcurridos desde el paso anterior
     */
    public void updateLogic(float dt) {
        if (estado != EN_JUEGO) {
            return;
        }
        Rectangle field = stadium.getLimitesCancha();
        float groundY = field.y + field.height;
        for (Player player : new Player[] { player1, player2 }) {
            player.updatePhysics(dt, GRAVITY, groundY, field.x, field.x + field.width);
            player.applyFriction(stadium.getFriccionSuelo());
        }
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

    public int getEstado() {
        return estado;
    }

    public boolean isGameOver() {
        return isGameOver;
    }

    public String getModality() {
        return modality;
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
