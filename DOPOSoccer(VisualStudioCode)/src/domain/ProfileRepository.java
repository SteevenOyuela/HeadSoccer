package domain;

/**
 * Dónde se guardan los perfiles de forma permanente. El dominio solo conoce esta interfaz; la
 * implementación (por ejemplo, un archivo) vive en el paquete {@code persistence} y la elige la
 * presentación con {@link HeadSoccer#useProfileRepository}. Así el dominio no depende de cómo ni
 * dónde se guardan los datos.
 * <p>El nombre de usuario se compara sin distinguir mayúsculas ("Ana" y "ana" son el mismo).
 */
public interface ProfileRepository {

    /**
     * @return el perfil guardado con ese nombre, o null si no hay ninguno (o si lo guardado no se
     *         puede leer: un medio dañado cuenta como vacío para que no impida jugar)
     */
    Profile find(String username);

    /**
     * Guarda (o reemplaza) el perfil.
     * @throws DOPOSoccerException IO_ACCESS_ERROR si no se pudo escribir
     */
    void save(Profile profile) throws DOPOSoccerException;
}
