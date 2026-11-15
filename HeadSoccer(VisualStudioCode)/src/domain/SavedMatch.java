package domain;

import java.io.Serializable;

/**
 * Contenido de un archivo de partido guardado ({@link MatchStore}): la versión del formato, el
 * usuario dueño, el id del partido y el {@link Match} completo (jugadores, balón, efectos, balones
 * falsos y, contra la máquina, su cerebro con su generador aleatorio).
 */
class SavedMatch implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * Versión del formato. Si cambia la forma de guardar, se sube y los archivos anteriores se
     * rechazan con {@link DOPOSoccerException#INVALID_SAVE_FILE}.
     */
    static final int FORMAT_VERSION = 1;

    private final int formatVersion;
    private final String owner;
    private final String matchId;
    private final Match match;

    /**
     * @param owner nombre del usuario registrado que lo guarda
     * @param match partido en pausa
     */
    SavedMatch(String owner, Match match) {
        this.formatVersion = FORMAT_VERSION;
        this.owner = owner;
        this.matchId = match.getId();
        this.match = match;
    }

    int getFormatVersion() {
        return formatVersion;
    }

    String getOwner() {
        return owner;
    }

    String getMatchId() {
        return matchId;
    }

    Match getMatch() {
        return match;
    }
}
