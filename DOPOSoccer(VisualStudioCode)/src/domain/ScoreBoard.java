package domain;

import java.io.Serializable;

/**
 * Marcador del partido.
 */
public class ScoreBoard implements Serializable {

    private static final long serialVersionUID = 1L;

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

    /**
     * Suma un gol al jugador indicado.
     * @param playerId 1 o 2
     */
    public void addGoal(int playerId) {
        if (playerId == 1) {
            scorePlayer1++;
        } else {
            scorePlayer2++;
        }
    }

    /** @return goles del jugador indicado (1 o 2) */
    public int getScore(int playerId) {
        return playerId == 1 ? scorePlayer1 : scorePlayer2;
    }

    public void resetScore() {
        scorePlayer1 = 0;
        scorePlayer2 = 0;
    }
}
