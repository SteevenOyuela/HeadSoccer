package domain;

/**
 * Marcador del partido.
 */
public class ScoreBoard {

    private int scorePlayer1;
    private int scorePlayer2;

    /** Crea el marcador en 0 - 0. */
    public ScoreBoard() {
        resetScore();
    }

    public int getScorePlayer1() {
        return scorePlayer1;
    }

    public int getScorePlayer2() {
        return scorePlayer2;
    }

    /** @return {goles jugador 1, goles jugador 2} */
    public int[] getScore() {
        return new int[] { scorePlayer1, scorePlayer2 };
    }

    public void resetScore() {
        scorePlayer1 = 0;
        scorePlayer2 = 0;
    }
}
