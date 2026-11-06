package domain;

import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;

/**
 * Fachada del dominio POOBSoccer. La capa de presentación solo se comunica con esta clase.
 */
public class HeadSoccer {

    public static final String DEFAULT_STADIUM = "Estadio Clásico";
    /** Caja de colisión de un jugador con escala 1.0, para que la vista dibuje a la misma medida. */
    public static final int PLAYER_BASE_WIDTH = Player.BASE_WIDTH;
    public static final int PLAYER_BASE_HEIGHT = Player.BASE_HEIGHT;

    /** Nombres y países por defecto cuando no se eligen en la selección de jugadores. */
    public static final String DEFAULT_PLAYER1_NAME = "Jugador 1";
    public static final String DEFAULT_PLAYER2_NAME = "Jugador 2";
    public static final String DEFAULT_PLAYER1_COUNTRY = "Colombia";
    public static final String DEFAULT_PLAYER2_COUNTRY = "Brasil";

    private Match currentMatch;
    private Profile activeProfile;
    private List<Stadium> availableStadiums;

    public HeadSoccer() {
        activeProfile = new Profile("Jugador", 0, 0);
        availableStadiums = new ArrayList<>();
        availableStadiums.add(new Stadium(DEFAULT_STADIUM, 0.85f));
        currentMatch = null;
    }

    /**
     * Crea e inicia un nuevo partido.
     * @throws POOBSoccerException si la modalidad o el estadio son nulos o vacíos, o el estadio no existe
     */
    public void createNewMatch(String modality, String matchType, String stadiumName) throws POOBSoccerException {
        createNewMatch(modality, matchType, stadiumName,
                DEFAULT_PLAYER1_NAME, DEFAULT_PLAYER1_COUNTRY, DEFAULT_PLAYER2_NAME, DEFAULT_PLAYER2_COUNTRY);
    }

    /**
     * Crea e inicia un nuevo partido con el nombre y el país elegidos por cada jugador.
     * Los personajes usan estadísticas 3/3/3 hasta que exista la selección de estadísticas.
     * @throws POOBSoccerException si la modalidad o el estadio son nulos o vacíos, o el estadio no existe
     */
    public void createNewMatch(String modality, String matchType, String stadiumName,
            String player1Name, String player1Country, String player2Name, String player2Country)
            throws POOBSoccerException {
        if (isBlank(modality) || isBlank(stadiumName)) {
            throw new POOBSoccerException(POOBSoccerException.CHARACTER_NOT_SELECTED);
        }
        Stadium stadium = findStadium(stadiumName);
        if (stadium == null) {
            throw new POOBSoccerException(POOBSoccerException.CHARACTER_NOT_SELECTED);
        }
        Character character1 = new Character(player1Name, player1Country, 3, 3, 3, null);
        Character character2 = new Character(player2Name, player2Country, 3, 3, 3, null);
        currentMatch = new Match(modality, stadium, character1, character2);
        currentMatch.startMatch();
    }

    /**
     * Desplaza horizontalmente a un jugador.
     * @param playerId  1 o 2
     * @param direction -1 izquierda, 1 derecha, 0 detenerse
     * @throws POOBSoccerException MATCH_PAUSED si el partido está en pausa, PLAYER_STUNNED si está aturdido
     */
    public void movePlayer(int playerId, int direction) throws POOBSoccerException {
        Player player = activePlayer(playerId);
        if (player != null) {
            player.move(direction);
        }
    }

    /**
     * Hace saltar a un jugador si está en el suelo.
     * @throws POOBSoccerException MATCH_PAUSED si el partido está en pausa, PLAYER_STUNNED si está aturdido
     */
    public void jumpPlayer(int playerId) throws POOBSoccerException {
        Player player = activePlayer(playerId);
        if (player != null) {
            player.jump();
        }
    }

    /** Avanza la lógica del partido en curso {@code dt} segundos. */
    public void updateMatchLogic(float dt) {
        if (currentMatch != null) {
            currentMatch.updateLogic(dt);
        }
    }

    /** @return caja de colisión del jugador, o un rectángulo vacío si no hay partido. */
    public Rectangle getPlayerBounds(int playerId) {
        return currentMatch != null ? currentMatch.getPlayer(playerId).getBounds() : new Rectangle();
    }

    public String getPlayerName(int playerId) {
        return currentMatch != null ? currentMatch.getPlayer(playerId).getCharacter().getName() : "";
    }

    public String getPlayerCountry(int playerId) {
        return currentMatch != null ? currentMatch.getPlayer(playerId).getCharacter().getCountry() : "";
    }

    public float getPlayerScale(int playerId) {
        return currentMatch != null
                ? currentMatch.getPlayer(playerId).getCharacter().getScaleFactor()
                : Character.NORMAL_SCALE;
    }

    public boolean isPlayerStunned(int playerId) {
        return currentMatch != null && currentMatch.getPlayer(playerId).getCharacter().isStunned();
    }

    public float getPlayerEnergy(int playerId) {
        return currentMatch != null ? currentMatch.getPlayer(playerId).getEnergyBar() : 0;
    }

    /** @return el jugador del partido en curso, o null si no hay partido */
    private Player activePlayer(int playerId) throws POOBSoccerException {
        if (currentMatch == null) {
            return null;
        }
        if (currentMatch.getEstado() == Match.PAUSADA) {
            throw new POOBSoccerException(POOBSoccerException.MATCH_PAUSED);
        }
        return currentMatch.getPlayer(playerId);
    }

    public Match getCurrentMatch() {
        return currentMatch;
    }

    public Profile getActiveProfile() {
        return activeProfile;
    }

    /** @return marcador con formato "x - y" */
    public String getScoreText() {
        if (currentMatch == null) {
            return "0 - 0";
        }
        ScoreBoard sb = currentMatch.getScoreBoard();
        return sb.getScorePlayer1() + " - " + sb.getScorePlayer2();
    }

    /** @return tiempo restante con formato mm:ss */
    public String getFormattedTime() {
        if (currentMatch == null) {
            return new Timer().getFormattedTime();
        }
        return currentMatch.getTimer().getFormattedTime();
    }

    public Rectangle getStadiumBounds() {
        return currentStadium().getLimitesCancha();
    }

    public Rectangle getLeftGoalBounds() {
        return currentStadium().getIzq().getCoordenadasColision();
    }

    public Rectangle getRightGoalBounds() {
        return currentStadium().getDer().getCoordenadasColision();
    }

    private Stadium currentStadium() {
        return currentMatch != null ? currentMatch.getStadium() : availableStadiums.get(0);
    }

    private Stadium findStadium(String name) {
        for (Stadium s : availableStadiums) {
            if (s.getNombre().equals(name)) {
                return s;
            }
        }
        return null;
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
