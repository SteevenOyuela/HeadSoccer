package presentation;

import domain.Log;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;
import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

/**
 * Carga imágenes buscándolas en el classpath y en el sistema de archivos, sin importar la
 * extensión. Los fondos viven en {@value #IMAGE_FOLDER} y los personajes en
 * {@value #CHARACTER_FOLDER}{@code <Carpeta>/}, ambas dentro de {@code DOPOSoccer(VisualStudioCode)/},
 * junto a {@code src/} y {@code lib/}; los fondos también se aceptan sueltos junto al directorio
 * de trabajo. Las imágenes muy grandes se leen submuestreadas para no agotar la memoria.
 */
public final class ImageLoader {

    /** Carpeta que agrupa todos los recursos gráficos del juego. */
    public static final String RESOURCES_FOLDER = "resources/";

    /** Carpeta donde están las imágenes de las capas (fondos de cada pantalla y estadios). */
    public static final String IMAGE_FOLDER = RESOURCES_FOLDER + "layerResources/";
    /** Carpeta con una subcarpeta de imágenes por personaje. */
    public static final String CHARACTER_FOLDER = RESOURCES_FOLDER + "characterResources/";
    /** Carpeta con los íconos de los tiros de poder (uno por país). */
    public static final String ICON_FOLDER = RESOURCES_FOLDER + "iconsResources/";
    /** Carpeta con las banderas de los países (una por país, "bandera<País>.jpg"). */
    public static final String FLAG_FOLDER = RESOURCES_FOLDER + "flagResources/";

    /** Ancho máximo con el que se conserva un fondo en memoria. */
    private static final int MAX_WIDTH = 2048;
    /** Ancho máximo de las imágenes de personaje (se dibujan pequeñas). */
    private static final int CHARACTER_MAX_WIDTH = 512;
    /** Ancho máximo de los íconos (vienen de 2048 px y se dibujan como mucho a ~150 px). */
    private static final int ICON_MAX_WIDTH = 256;
    /** Ancho máximo de las banderas (se dibujan como mucho a unos 60 px de ancho). */
    public static final int FLAG_MAX_WIDTH = 256;
    private static final String[] EXTENSIONS = { ".jpg", ".png", ".jpeg" };
    /** Carpeta del proyecto dentro del repositorio; las de imágenes viven dentro de ella. */
    private static final String PROJECT_FOLDER = "DOPOSoccer(VisualStudioCode)/";

    /** Imágenes ilegibles que ya se registraron (la carga puede repetirse desde varios hilos). */
    private static final Set<String> WARNED_IMAGES = Collections.synchronizedSet(new HashSet<>());

    private ImageLoader() {
    }

    /**
     * @param relativePath ruta dentro de la carpeta del proyecto (por ejemplo
     *                     "profilesData/perfiles.dat")
     * @return el archivo dentro de {@code DOPOSoccer(VisualStudioCode)/}, sin importar desde dónde
     *         se lance el juego: la raíz del repositorio (como VS Code), la carpeta del proyecto o
     *         una subcarpeta suya ({@code src/}, {@code out/}). Se reconoce la carpeta del proyecto
     *         porque tiene {@value #IMAGE_FOLDER}, con la misma regla que las imágenes.
     */
    public static File projectFile(String relativePath) {
        String base = "";
        if (new File(PROJECT_FOLDER + IMAGE_FOLDER).isDirectory()) {
            base = PROJECT_FOLDER;
        } else if (!new File(IMAGE_FOLDER).isDirectory() && new File("../" + IMAGE_FOLDER).isDirectory()) {
            base = "../";
        }
        return new File(base + relativePath).getAbsoluteFile().toPath().normalize().toFile();
    }

    /**
     * Busca un fondo por nombre base (sin extensión).
     *
     * @return la imagen, o {@code null} si no se encuentra o no se puede leer.
     */
    public static BufferedImage load(String baseName) {
        return find(baseName, MAX_WIDTH,
                new String[] { "/" + IMAGE_FOLDER, "/", "/images/", "/presentation/images/" },
                fileFolders(IMAGE_FOLDER, "", "images/"));
    }

    /**
     * Busca una imagen de personaje en {@value #CHARACTER_FOLDER}{@code folder/}, reducida a
     * unos {@value #CHARACTER_MAX_WIDTH} px de ancho.
     *
     * @param folder   carpeta del personaje (su id en el dominio)
     * @param baseName nombre del archivo sin extensión (idle, run_1, ...)
     * @return la imagen, o {@code null} si no se encuentra o no se puede leer.
     */
    public static BufferedImage loadCharacter(String folder, String baseName) {
        String relative = CHARACTER_FOLDER + folder + "/";
        return find(baseName, CHARACTER_MAX_WIDTH, new String[] { "/" + relative }, fileFolders(relative));
    }

    /**
     * Busca un ícono de poder en {@value #ICON_FOLDER}, reducido a unos {@value #ICON_MAX_WIDTH} px.
     *
     * @param baseName nombre del archivo sin extensión (rayo, tornado, ...)
     * @return la imagen, o {@code null} si no se encuentra o no se puede leer.
     */
    public static BufferedImage loadIcon(String baseName) {
        return loadIcon(baseName, ICON_MAX_WIDTH);
    }

    /**
     * Igual que {@link #loadIcon(String)}, pero reducida a unos {@code maxWidth} px: para imágenes de
     * {@value #ICON_FOLDER} que se ven más grandes que un ícono (por ejemplo, el sello "ADQUIRIDO").
     */
    public static BufferedImage loadIcon(String baseName, int maxWidth) {
        return find(baseName, maxWidth, new String[] { "/" + ICON_FOLDER }, fileFolders(ICON_FOLDER));
    }

    /**
     * Busca la bandera de un país en {@value #FLAG_FOLDER}, reducida a unos {@value #FLAG_MAX_WIDTH} px.
     *
     * @param baseName nombre del archivo sin extensión (banderaCamerun, ...)
     * @return la imagen, o {@code null} si no se encuentra o no se puede leer.
     */
    public static BufferedImage loadFlag(String baseName) {
        return find(baseName, FLAG_MAX_WIDTH, new String[] { "/" + FLAG_FOLDER }, fileFolders(FLAG_FOLDER));
    }

    /**
     * Rutas relativas al directorio de trabajo, en orden: desde {@code DOPOSoccer(VisualStudioCode)/}
     * (como se ejecuta normalmente), desde la raíz del repositorio (el botón Ejecutar de VS Code con
     * la raíz abierta), desde una subcarpeta del proyecto ({@code src/}, {@code out/}) y, por
     * último, las carpetas extra.
     */
    private static String[] fileFolders(String folder, String... extra) {
        String[] folders = new String[3 + extra.length];
        folders[0] = folder;
        folders[1] = PROJECT_FOLDER + folder;
        folders[2] = "../" + folder;
        System.arraycopy(extra, 0, folders, 3, extra.length);
        return folders;
    }

    private static BufferedImage find(String baseName, int maxWidth, String[] classpathFolders,
            String[] fileFolders) {
        for (String extension : EXTENSIONS) {
            String fileName = baseName + extension;
            for (String folder : classpathFolders) {
                URL url = ImageLoader.class.getResource(folder + fileName);
                if (url != null) {
                    BufferedImage image = readFromUrl(url, maxWidth);
                    if (image != null) {
                        return image;
                    }
                }
            }
            for (String folder : fileFolders) {
                File file = new File(folder + fileName);
                if (file.isFile()) {
                    BufferedImage image = read(file, file.getPath(), maxWidth);
                    if (image != null) {
                        return image;
                    }
                }
            }
        }
        return null;
    }

    private static BufferedImage readFromUrl(URL url, int maxWidth) {
        try (InputStream in = url.openStream()) {
            return read(in, url.toString(), maxWidth);
        } catch (IOException e) {
            warnUnreadable(url.toString(), e);
            return null;
        }
    }

    private static BufferedImage read(Object source, String name, int maxWidth) {
        try (ImageInputStream in = ImageIO.createImageInputStream(source)) {
            if (in == null) {
                warnUnreadable(name, null);
                return null;
            }
            Iterator<ImageReader> readers = ImageIO.getImageReaders(in);
            if (!readers.hasNext()) {
                warnUnreadable(name, null);
                return null;
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(in, true, true);
                int step = Math.max(1, (int) Math.ceil(reader.getWidth(0) / (double) maxWidth));
                ImageReadParam param = reader.getDefaultReadParam();
                param.setSourceSubsampling(step, step, 0, 0);
                return reader.read(0, param);
            } finally {
                reader.dispose();
            }
        } catch (IOException e) {
            warnUnreadable(name, e);
            return null;
        }
    }

    /**
     * Deja en el registro de errores una imagen que existe pero no se pudo leer (dañada o con un
     * formato desconocido), una sola vez por archivo. Es un aviso, no un error del programa: el
     * juego usa su respaldo. Que una imagen no exista no se registra (muchas son opcionales).
     */
    private static void warnUnreadable(String name, IOException cause) {
        if (WARNED_IMAGES.add(name)) {
            Log.warning("ImageLoader.read", "No se pudo leer la imagen " + name
                    + (cause == null ? " (formato desconocido o archivo dañado)" : ": " + cause));
        }
    }
}
