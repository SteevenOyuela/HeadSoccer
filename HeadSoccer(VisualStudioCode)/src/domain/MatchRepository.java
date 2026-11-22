package domain;

/**
 * Dónde se guardan los partidos para seguirlos después. El dominio solo conoce esta interfaz; la
 * implementación (por ejemplo, un archivo por partido) vive en el paquete {@code persistence} y
 * la elige la presentación con {@link HeadSoccer#useMatchRepository}.
 * <p>El repositorio solo escribe y lee el {@link SavedMatch}. Las reglas (versión del formato, id
 * del partido y usuario dueño) las revisa el dominio con {@link SavedMatch#matchFor}.
 */
public interface MatchRepository {

    /**
     * Guarda el partido en la ubicación indicada (la crea si hace falta).
     * @param location dónde guardarlo (por ejemplo, la ruta de un archivo); la elige la presentación
     * @throws DOPOSoccerException IO_ACCESS_ERROR si no se pudo escribir
     */
    void save(SavedMatch savedMatch, String location) throws DOPOSoccerException;

    /**
     * Lee un partido guardado.
     * @throws DOPOSoccerException INVALID_SAVE_FILE si no existe, está dañado o no es un partido
     */
    SavedMatch load(String location) throws DOPOSoccerException;
}
