package persistence;

import domain.DOPOSoccerException;
import domain.Log;
import domain.MatchRepository;
import domain.SavedMatch;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;

/**
 * Partidos guardados en archivos: un {@link SavedMatch} serializado con {@link ObjectOutputStream}
 * por archivo. La ubicación es la ruta del archivo y la elige la presentación. Los fallos técnicos
 * se registran en el {@link Log} y se convierten en {@link DOPOSoccerException}.
 */
public class FileMatchRepository implements MatchRepository {

    @Override
    public void save(SavedMatch savedMatch, String location) throws DOPOSoccerException {
        File file = new File(location);
        File parent = file.getAbsoluteFile().getParentFile();
        if (parent != null) {
            parent.mkdirs();
        }
        try (FileOutputStream stream = new FileOutputStream(file);
                ObjectOutputStream out = new ObjectOutputStream(stream)) {
            out.writeObject(savedMatch);
        } catch (IOException e) {
            Log.record("FileMatchRepository.save", e);
            throw new DOPOSoccerException(DOPOSoccerException.IO_ACCESS_ERROR, e);
        }
    }

    @Override
    public SavedMatch load(String location) throws DOPOSoccerException {
        File file = new File(location);
        if (!file.isFile()) {
            throw new DOPOSoccerException(DOPOSoccerException.INVALID_SAVE_FILE);
        }
        // El flujo del archivo va aparte: si la cabecera es inválida, igual se cierra (y no queda bloqueado).
        try (FileInputStream stream = new FileInputStream(file);
                ObjectInputStream in = new ObjectInputStream(stream)) {
            return (SavedMatch) in.readObject();
        } catch (IOException | ClassNotFoundException | ClassCastException e) {
            // Bytes basura, archivo cortado, otra clase o una versión incompatible de las clases.
            Log.record("FileMatchRepository.load", e);
            throw new DOPOSoccerException(DOPOSoccerException.INVALID_SAVE_FILE, e);
        }
    }
}
