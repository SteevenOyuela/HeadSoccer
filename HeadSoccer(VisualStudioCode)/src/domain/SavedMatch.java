package domain;

import java.io.Serializable;
import java.util.Locale;

/**
 * Contenido de un partido guardado: la versión del formato, el usuario dueño, el id del partido y
 * el {@link Match} completo (jugadores, balón, efectos, balones falsos y, contra la máquina, su
 * cerebro con su generador aleatorio). Lo escribe y lo lee un {@link MatchRepository}.
 * <p>Se queda en el paquete {@code domain} a propósito: el nombre de la clase va dentro de cada
 * archivo guardado, así que moverla haría que los partidos guardados antes dejen de abrirse.
 */
public class SavedMatch implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * Versión del formato. Si cambia la forma de guardar, se sube y los archivos anteriores se
     * rechazan con {@link DOPOSoccerException#INVALID_SAVE_FILE}.
     */
    public static final int FORMAT_VERSION = 1;

    private final int formatVersion;
    private final String owner;
    private final String matchId;
    private final Match match;

    /**
     * @param owner nombre del usuario registrado que lo guarda
     * @param match partido en pausa
     */
    public SavedMatch(String owner, Match match) {
        this.formatVersion = FORMAT_VERSION;
        this.owner = owner;
        this.matchId = match.getId();
        this.match = match;
    }

    /**
     * Revisa que lo guardado se pueda abrir y devuelve el partido.
     * @param user usuario que lo abre; debe ser el dueño (sin distinguir mayúsculas)
     * @param location dónde estaba guardado (solo para el registro de errores)
     * @throws DOPOSoccerException INVALID_SAVE_FILE si es de otra versión o está incompleto;
     *         SAVE_FILE_OTHER_PROFILE si lo guardó otro usuario
     */
    Match matchFor(String user, String location) throws DOPOSoccerException {
        if (formatVersion != FORMAT_VERSION || match == null || match.getId() == null
                || !match.getId().equals(matchId)) {
            Log.warning("SavedMatch.matchFor", "Partido guardado con versión " + formatVersion
                    + " (se espera " + FORMAT_VERSION + ") o contenido incompleto: " + location);
            throw new DOPOSoccerException(DOPOSoccerException.INVALID_SAVE_FILE);
        }
        if (owner == null || !key(owner).equals(key(user))) {
            throw new DOPOSoccerException(DOPOSoccerException.SAVE_FILE_OTHER_PROFILE);
        }
        return match;
    }

    public int getFormatVersion() {
        return formatVersion;
    }

    public String getOwner() {
        return owner;
    }

    public String getMatchId() {
        return matchId;
    }

    public Match getMatch() {
        return match;
    }

    private static String key(String username) {
        return username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
    }
}
