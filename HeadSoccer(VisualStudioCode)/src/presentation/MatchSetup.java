package presentation;

/**
 * Configuración de un partido reunida a lo largo de las pantallas (menú → jugadores → estadio),
 * antes de pedirle al dominio que lo cree. Es inmutable: cada pantalla la recibe y la pasa.
 */
public final class MatchSetup {

    private final String modality;
    private final String aiProfile;
    private final String matchType;
    private final int targetValue;
    private final String player1Name;
    private final String player1Country;
    private final String player2Name;
    private final String player2Country;

    /**
     * @param aiProfile   perfil de la máquina, o null en Jugador vs Jugador
     * @param targetValue minutos de juego o goles para ganar, según el tipo de partido
     */
    public MatchSetup(String modality, String aiProfile, String matchType, int targetValue,
            String player1Name, String player1Country, String player2Name, String player2Country) {
        this.modality = modality;
        this.aiProfile = aiProfile;
        this.matchType = matchType;
        this.targetValue = targetValue;
        this.player1Name = player1Name;
        this.player1Country = player1Country;
        this.player2Name = player2Name;
        this.player2Country = player2Country;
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

    public int getTargetValue() {
        return targetValue;
    }

    public String getPlayer1Name() {
        return player1Name;
    }

    public String getPlayer1Country() {
        return player1Country;
    }

    public String getPlayer2Name() {
        return player2Name;
    }

    public String getPlayer2Country() {
        return player2Country;
    }
}
