package persistence;

import domain.DOPOSoccerException;
import domain.Log;
import domain.Profile;
import domain.ProfileRepository;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Perfiles guardados en un archivo: un mapa nombre de usuario → {@link Profile} serializado con
 * {@link ObjectOutputStream}. El nombre se compara sin distinguir mayúsculas.
 * <p>Cada operación lee o escribe el archivo completo (son pocos perfiles). Un archivo que no
 * existe o que no se puede leer cuenta como vacío, para que un archivo dañado no impida jugar.
 * La ruta la elige la presentación.
 */
public class FileProfileRepository implements ProfileRepository {

    private final File file;
    /** Fecha y tamaño del archivo dañado que ya se registró, para no repetirlo en cada lectura. */
    private String loggedDamagedState;

    /** @param path ruta del archivo de perfiles (se crea la carpeta al guardar si no existe) */
    public FileProfileRepository(String path) {
        this.file = new File(path);
    }

    @Override
    public Profile find(String username) {
        return readAll().get(key(username));
    }

    @Override
    public void save(Profile profile) throws DOPOSoccerException {
        Map<String, Profile> profiles = readAll();
        profiles.put(key(profile.getUsername()), profile);
        File parent = file.getAbsoluteFile().getParentFile();
        if (parent != null) {
            parent.mkdirs();
        }
        try (FileOutputStream stream = new FileOutputStream(file);
                ObjectOutputStream out = new ObjectOutputStream(stream)) {
            out.writeObject(profiles);
        } catch (IOException e) {
            Log.record("FileProfileRepository.save", e);
            throw new DOPOSoccerException(DOPOSoccerException.IO_ACCESS_ERROR, e);
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Profile> readAll() {
        if (!file.isFile()) {
            return new HashMap<>();
        }
        // El flujo del archivo va aparte: si la cabecera es inválida, igual se cierra (y no queda bloqueado).
        try (FileInputStream stream = new FileInputStream(file);
                ObjectInputStream in = new ObjectInputStream(stream)) {
            return (Map<String, Profile>) in.readObject();
        } catch (IOException | ClassNotFoundException | ClassCastException e) {
            // Se lee en cada consulta (por ejemplo al escribir el nombre en el registro): el mismo
            // archivo dañado se registra una sola vez.
            String state = file.lastModified() + ":" + file.length();
            if (!state.equals(loggedDamagedState)) {
                loggedDamagedState = state;
                Log.record("FileProfileRepository.load", e);
            }
            return new HashMap<>();
        }
    }

    private static String key(String username) {
        return username.trim().toLowerCase(Locale.ROOT);
    }
}
