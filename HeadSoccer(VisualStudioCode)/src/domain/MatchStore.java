package domain;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.Locale;

/**
 * Archivo de un partido guardado: un {@link SavedMatch} serializado con
 * {@link ObjectOutputStream}. Como {@link ProfileStore}, no conoce carpetas: la ruta la elige la
 * presentación. Los fallos técnicos se registran en el {@link Log} y se convierten en
 * {@link DOPOSoccerException}.
 */
final class MatchStore {

    private MatchStore() {
    }

    /**
     * Guarda el partido (crea la carpeta si no existe).
     * @param owner usuario dueño del partido
     * @throws DOPOSoccerException IO_ACCESS_ERROR si no se pudo escribir el archivo
     */
    static void save(Match match, String owner, File file) throws DOPOSoccerException {
        File parent = file.getAbsoluteFile().getParentFile();
        if (parent != null) {
            parent.mkdirs();
        }
        try (FileOutputStream stream = new FileOutputStream(file);
                ObjectOutputStream out = new ObjectOutputStream(stream)) {
            out.writeObject(new SavedMatch(owner, match));
        } catch (IOException e) {
            Log.record("MatchStore.save", e);
            throw new DOPOSoccerException(DOPOSoccerException.IO_ACCESS_ERROR, e);
        }
    }

    /**
     * Lee un partido guardado.
     * @param owner usuario que lo abre; debe ser el dueño (sin distinguir mayúsculas)
     * @return el partido tal como se guardó
     * @throws DOPOSoccerException INVALID_SAVE_FILE si el archivo no existe, está dañado, no es un
     *         partido o es de otra versión; SAVE_FILE_OTHER_PROFILE si es de otro usuario
     */
    static Match load(File file, String owner) throws DOPOSoccerException {
        if (!file.isFile()) {
            throw new DOPOSoccerException(DOPOSoccerException.INVALID_SAVE_FILE);
        }
        SavedMatch saved;
        // El flujo del archivo va aparte: si la cabecera es inválida, igual se cierra (y no queda bloqueado).
        try (FileInputStream stream = new FileInputStream(file);
                ObjectInputStream in = new ObjectInputStream(stream)) {
            saved = (SavedMatch) in.readObject();
        } catch (IOException | ClassNotFoundException | ClassCastException e) {
            // Bytes basura, archivo cortado, otra clase o una versión incompatible de las clases.
            Log.record("MatchStore.load", e);
            throw new DOPOSoccerException(DOPOSoccerException.INVALID_SAVE_FILE, e);
        }
        Match match = saved.getMatch();
        if (saved.getFormatVersion() != SavedMatch.FORMAT_VERSION || match == null
                || match.getId() == null || !match.getId().equals(saved.getMatchId())) {
            Log.warning("MatchStore.load", "Archivo de partido con versión " + saved.getFormatVersion()
                    + " (se espera " + SavedMatch.FORMAT_VERSION + ") o contenido incompleto: " + file);
            throw new DOPOSoccerException(DOPOSoccerException.INVALID_SAVE_FILE);
        }
        if (saved.getOwner() == null || !key(saved.getOwner()).equals(key(owner))) {
            throw new DOPOSoccerException(DOPOSoccerException.SAVE_FILE_OTHER_PROFILE);
        }
        return match;
    }

    private static String key(String username) {
        return username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
    }
}
