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
 * Carga imágenes de fondo buscándolas en el classpath y en el sistema de archivos
 * (directorio de trabajo y sus padres), sin importar la extensión.
 * Las imágenes muy grandes se leen submuestreadas para no agotar la memoria.
 */
public final class ImageLoader {

    /** Ancho máximo con el que se conserva una imagen en memoria. */
    private static final int MAX_WIDTH = 2048;
    private static final String[] EXTENSIONS = { ".jpg", ".png", ".jpeg" };
    private static final String[] CLASSPATH_FOLDERS = { "/", "/images/", "/presentation/images/" };
    private static final String[] FILE_FOLDERS = { "", "../", "../../", "images/" };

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
