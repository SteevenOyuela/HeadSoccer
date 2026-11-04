package domain;

import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;

/**
 * Fachada del dominio POOBSoccer. La capa de presentación solo se comunica con esta clase.
 */
public class HeadSoccer {

    public static final String DEFAULT_STADIUM = "Estadio Clásico";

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
        if (isBlank(modality) || isBlank(stadiumName)) {
            throw new POOBSoccerException(POOBSoccerException.CHARACTER_NOT_SELECTED);
        }
        Stadium stadium = findStadium(stadiumName);
        if (stadium == null) {
            throw new POOBSoccerException(POOBSoccerException.CHARACTER_NOT_SELECTED);
        }
        currentMatch = new Match(modality, stadium);
        currentMatch.startMatch();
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
