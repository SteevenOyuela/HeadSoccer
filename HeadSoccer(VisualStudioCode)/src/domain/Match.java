package domain;

/**
 * Partido en curso: estado, estadio, marcador y reloj.
 */
public class Match {

    public static final int NO_INICIADA = 0;
    public static final int EN_JUEGO = 1;
    public static final int PAUSADA = 2;
    public static final int FINALIZADA = 3;

    private int estado;
    private boolean isGameOver;
    private String modality;
    private Stadium stadium;
    private ScoreBoard scoreBoard;
    private Timer timer;

    public Match(String modality, Stadium stadium) {
        this.modality = modality;
        this.stadium = stadium;
        this.scoreBoard = new ScoreBoard();
        this.timer = new Timer();
        this.estado = NO_INICIADA;
        this.isGameOver = false;
    }

    /** Pone el partido en juego con marcador 0 - 0 y reloj en 01:00. */
    public void startMatch() {
        scoreBoard.resetScore();
        timer.reset();
        isGameOver = false;
        estado = EN_JUEGO;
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
