package presentation;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.Iterator;
import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

/**
 * Carga imágenes de fondo buscándolas en el classpath y en el sistema de archivos, sin importar
 * la extensión. Las imágenes del juego viven en la carpeta {@value #IMAGE_FOLDER}, dentro de
 * {@code HeadSoccer(VisualStudioCode)/}, junto a {@code src/} y {@code lib/}; también se aceptan
 * sueltas junto al directorio de trabajo.
 * Las imágenes muy grandes se leen submuestreadas para no agotar la memoria.
 */
public final class ImageLoader {

    /** Carpeta donde están las imágenes de las capas (fondos de cada pantalla y estadios). */
    public static final String IMAGE_FOLDER = "Imagenes_Capas/";

    /** Ancho máximo con el que se conserva una imagen en memoria. */
    private static final int MAX_WIDTH = 2048;
    private static final String[] EXTENSIONS = { ".jpg", ".png", ".jpeg" };
    private static final String[] CLASSPATH_FOLDERS = {
        "/" + IMAGE_FOLDER, "/", "/images/", "/presentation/images/"
    };
    /** Carpeta del proyecto dentro del repositorio; la de imágenes vive dentro de ella. */
    private static final String PROJECT_FOLDER = "HeadSoccer(VisualStudioCode)/";
    /**
     * Rutas relativas al directorio de trabajo, en orden:
     * desde {@code HeadSoccer(VisualStudioCode)/} (como se ejecuta normalmente),
     * desde la raíz del repositorio (el botón Ejecutar de VS Code con la raíz abierta),
     * desde una subcarpeta del proyecto ({@code src/}, {@code out/}) y, por último, sueltas.
     */
    private static final String[] FILE_FOLDERS = {
        IMAGE_FOLDER, PROJECT_FOLDER + IMAGE_FOLDER, "../" + IMAGE_FOLDER, "", "images/"
    };

    private ImageLoader() {
    }

    /**
     * Busca la imagen por nombre base (sin extensión).
     *
     * @return la imagen, o {@code null} si no se encuentra o no se puede leer.
     */
    public static BufferedImage load(String baseName) {
        for (String extension : EXTENSIONS) {
            String fileName = baseName + extension;
            for (String folder : CLASSPATH_FOLDERS) {
                URL url = ImageLoader.class.getResource(folder + fileName);
                if (url != null) {
                    BufferedImage image = readFromUrl(url);
                    if (image != null) {
                        return image;
                    }
                }
            }
            for (String folder : FILE_FOLDERS) {
                File file = new File(folder + fileName);
                if (file.isFile()) {
                    BufferedImage image = read(file);
                    if (image != null) {
                        return image;
                    }
                }
            }
        }
        return null;
    }

    private static BufferedImage readFromUrl(URL url) {
        try (InputStream in = url.openStream()) {
            return read(in);
        } catch (IOException e) {
            return null;
        }
    }

    private static BufferedImage read(Object source) {
        try (ImageInputStream in = ImageIO.createImageInputStream(source)) {
            if (in == null) {
                return null;
            }
            Iterator<ImageReader> readers = ImageIO.getImageReaders(in);
            if (!readers.hasNext()) {
                return null;
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(in, true, true);
                int step = Math.max(1, (int) Math.ceil(reader.getWidth(0) / (double) MAX_WIDTH));
                ImageReadParam param = reader.getDefaultReadParam();
                param.setSourceSubsampling(step, step, 0, 0);
                return reader.read(0, param);
            } finally {
                reader.dispose();
            }
        } catch (IOException e) {
            return null;
        }
    }
}
