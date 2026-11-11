package presentation;

import domain.HeadSoccer;

/**
 * Configuración de un partido reunida a lo largo de las pantallas
 * (menú → personajes → países → jugadores → estadio → detalles del partido), antes de pedirle al
 * dominio que lo cree. Es inmutable: cada pantalla la recibe y pasa una copia con lo que eligió
 * ({@link #withStadium}, {@link #withBallType}, {@link #withMatch}).
 */
public final class MatchSetup {

    private final String modality;
    private final String aiProfile;
    private final String matchType;
    private final int targetValue;
    private final String player1Name;
    private final String player1Country;
    private final String player1CharacterId;
    private final String player2Name;
    private final String player2Country;
    private final String player2CharacterId;
    private final String stadiumName;
    private final String ballType;

    /**
     * Configuración de la selección de jugadores: sin estadio, con el balón por defecto y el
     * valor por defecto del tipo de partido del menú ({@link #defaultTargetValue}); los
     * detalles se eligen después.
     * @param aiProfile          perfil de la máquina, o null en Jugador vs Jugador
     * @param player1CharacterId id del dominio del personaje del Jugador 1
     * @param player2Country     país del Jugador 2; null contra la máquina (lo sortea el dominio)
     * @param player2CharacterId id del dominio del personaje del Jugador 2; null contra la máquina
     */
    public MatchSetup(String modality, String aiProfile, String matchType,
            String player1Name, String player1Country, String player1CharacterId,
            String player2Name, String player2Country, String player2CharacterId) {
        this(modality, aiProfile, matchType, defaultTargetValue(matchType), player1Name, player1Country,
                player1CharacterId, player2Name, player2Country, player2CharacterId, null,
                HeadSoccer.DEFAULT_BALL_TYPE);
    }

    private MatchSetup(String modality, String aiProfile, String matchType, int targetValue,
            String player1Name, String player1Country, String player1CharacterId,
            String player2Name, String player2Country, String player2CharacterId,
            String stadiumName, String ballType) {
        this.modality = modality;
        this.aiProfile = aiProfile;
        this.matchType = matchType;
        this.targetValue = targetValue;
        this.player1Name = player1Name;
        this.player1Country = player1Country;
        this.player1CharacterId = player1CharacterId;
        this.player2Name = player2Name;
        this.player2Country = player2Country;
        this.player2CharacterId = player2CharacterId;
        this.stadiumName = stadiumName;
        this.ballType = ballType;
    }

    /**
     * @return {@link HeadSoccer#DEFAULT_GOAL_LIMIT} si el partido es por goles, o
     *         {@link HeadSoccer#DEFAULT_MATCH_MINUTES} si es por tiempo
     */
    public static int defaultTargetValue(String matchType) {
        return HeadSoccer.MATCH_BY_GOALS.equals(matchType)
                ? HeadSoccer.DEFAULT_GOAL_LIMIT
                : HeadSoccer.DEFAULT_MATCH_MINUTES;
    }

    /** @return copia con el estadio elegido */
    public MatchSetup withStadium(String newStadiumName) {
        return new MatchSetup(modality, aiProfile, matchType, targetValue, player1Name, player1Country,
                player1CharacterId, player2Name, player2Country, player2CharacterId, newStadiumName, ballType);
    }

    /** @return copia con el balón elegido (uno de {@link HeadSoccer#BALL_TYPES}) */
    public MatchSetup withBallType(String newBallType) {
        return new MatchSetup(modality, aiProfile, matchType, targetValue, player1Name, player1Country,
                player1CharacterId, player2Name, player2Country, player2CharacterId, stadiumName, newBallType);
    }

    /**
     * @param newMatchType   {@link HeadSoccer#MATCH_BY_TIME} o {@link HeadSoccer#MATCH_BY_GOALS}
     * @param newTargetValue minutos de juego o goles para ganar, según el tipo
     * @return copia con el tipo de partido y su valor
     */
    public MatchSetup withMatch(String newMatchType, int newTargetValue) {
        return new MatchSetup(modality, aiProfile, newMatchType, newTargetValue, player1Name, player1Country,
                player1CharacterId, player2Name, player2Country, player2CharacterId, stadiumName, ballType);
    }

    public String getModality() {
        return modality;
    }

    public String getAIProfile() {
        return aiProfile;
    }

    public String getMatchType() {
        return matchType;
    }

    /** @return minutos de juego o goles para ganar, según el tipo de partido */
    public int getTargetValue() {
        return targetValue;
    }

    public String getPlayer1Name() {
        return player1Name;
    }

    public String getPlayer1Country() {
        return player1Country;
    }

    public String getPlayer1CharacterId() {
        return player1CharacterId;
    }

    public String getPlayer2Name() {
        return player2Name;
    }

    public String getPlayer2Country() {
        return player2Country;
    }

    public String getPlayer2CharacterId() {
        return player2CharacterId;
    }

    /** @return estadio elegido, o null antes de la selección de estadio */
    public String getStadiumName() {
        return stadiumName;
    }

    /** @return balón elegido ({@link HeadSoccer#DEFAULT_BALL_TYPE} hasta que se elija) */
    public String getBallType() {
        return ballType;
    }
}
