package presentation;

import java.awt.Component;
import java.io.File;
import java.util.Locale;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.filechooser.FileNameExtensionFilter;

/**
 * Diálogos para elegir el archivo de un partido guardado ({@value #EXTENSION}). Empiezan en la
 * carpeta {@link HeadSoccerGUI#SAVED_MATCHES_DIR} del proyecto ({@link ImageLoader#projectFile}),
 * que se crea si no existe. El dominio solo recibe la ruta.
 */
final class MatchFileChooser {

    /** Extensión de los archivos de partido. */
    static final String EXTENSION = ".hsoccer";
    private static final String FILTER_TEXT = "Partidos de DOPOSoccer (*" + EXTENSION + ")";

    private MatchFileChooser() {
    }

    /**
     * Pide dónde guardar el partido. Sin extensión, se le agrega {@value #EXTENSION}; si el archivo
     * ya existe, pide confirmación para reemplazarlo.
     * @return el archivo elegido, o null si se canceló
     */
    static File chooseSaveFile(Component parent) {
        JFileChooser chooser = newChooser("Guardar partido");
        if (chooser.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) {
            return null;
        }
        File file = withExtension(chooser.getSelectedFile());
        if (file.exists()) {
            int option = JOptionPane.showConfirmDialog(parent,
                    "Ya existe \"" + file.getName() + "\". ¿Reemplazarlo?", "Guardar partido",
                    JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (option != JOptionPane.YES_OPTION) {
                return null;
            }
        }
        return file;
    }

    /** @return el archivo elegido para abrir, o null si se canceló */
    static File chooseOpenFile(Component parent) {
        JFileChooser chooser = newChooser("Abrir partido");
        return chooser.showOpenDialog(parent) == JFileChooser.APPROVE_OPTION ? chooser.getSelectedFile() : null;
    }

    private static JFileChooser newChooser(String title) {
        File folder = ImageLoader.projectFile(HeadSoccerGUI.SAVED_MATCHES_DIR);
        folder.mkdirs();
        JFileChooser chooser = new JFileChooser(folder);
        chooser.setDialogTitle(title);
        chooser.setAcceptAllFileFilterUsed(false);
        chooser.setFileFilter(new FileNameExtensionFilter(FILTER_TEXT, EXTENSION.substring(1)));
        return chooser;
    }

    private static File withExtension(File file) {
        return file.getName().toLowerCase(Locale.ROOT).endsWith(EXTENSION)
                ? file
                : new File(file.getParentFile(), file.getName() + EXTENSION);
    }
}
