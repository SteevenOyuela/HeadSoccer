package domain;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.logging.Formatter;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

/**
 * Registro de errores para los programadores (java.util.logging). El usuario solo ve mensajes en
 * español; aquí queda el detalle técnico: fecha y hora, nivel, origen, mensaje y traza.
 * <p>Sin {@link #useLogFile} no se escribe nada (las pruebas no tocan el disco), y nunca se
 * imprime en la consola. Solo se registran errores reales: las {@link DOPOSoccerException} de las
 * reglas del juego (aturdido, poder no listo, pausa…) no pasan por aquí.
 * <p>El dominio no conoce rutas: la ruta del archivo la elige la presentación.
 */
public final class Log {

    /** Tamaño máximo del archivo antes de rotarlo (1 MB). */
    public static final long MAX_FILE_BYTES = 1024 * 1024;
    /** Cuántos archivos se conservan en total: el actual más los rotados (".1", ".2"). */
    public static final int MAX_FILES = 3;

    private static final Logger LOGGER = Logger.getLogger("domain.HeadSoccer.log");

    static {
        LOGGER.setUseParentHandlers(false);
        LOGGER.setLevel(Level.ALL);
    }

    private static Handler handler;

    private Log() {
    }

    /**
     * Activa el archivo de log en modo agregar; crea la carpeta si no existe. Si ya había uno
     * abierto, lo cierra antes. Si no se puede abrir, el juego sigue sin registro.
     * @param path ruta del archivo; la elige la presentación
     */
    public static synchronized void useLogFile(String path) {
        close();
        try {
            handler = new RotatingFileHandler(new File(path));
            handler.setFormatter(new LineFormatter());
            LOGGER.addHandler(handler);
        } catch (IOException | RuntimeException e) {
            handler = null;
        }
    }

    /**
     * Registra un error real (nivel SEVERE) con su traza.
     * @param origin dónde ocurrió, por ejemplo "FileProfileRepository.load"
     * @param error la excepción atrapada
     */
    public static void record(String origin, Throwable error) {
        log(Level.SEVERE, origin, error == null ? "" : String.valueOf(error.getMessage()), error);
    }

    /**
     * Registra un aviso (nivel WARNING) sin excepción, por ejemplo un recurso que falta.
     * @param origin dónde ocurrió
     * @param message qué pasó
     */
    public static void warning(String origin, String message) {
        log(Level.WARNING, origin, message, null);
    }

    /** Cierra el archivo de log (lo usan las pruebas y el cierre de la aplicación). */
    public static synchronized void close() {
        if (handler != null) {
            LOGGER.removeHandler(handler);
            handler.close();
            handler = null;
        }
    }

    private static synchronized void log(Level level, String origin, String message, Throwable error) {
        if (handler == null) {
            return;
        }
        LogRecord record = new LogRecord(level, message);
        record.setSourceClassName(origin);
        record.setThrown(error);
        record.setLoggerName(LOGGER.getName());
        LOGGER.log(record);
    }

    /** Una línea por evento ("fecha hora NIVEL [origen] Clase: mensaje") y luego la traza. */
    private static final class LineFormatter extends Formatter {

        private static final String NEW_LINE = System.lineSeparator();

        @Override
        public String format(LogRecord record) {
            StringBuilder line = new StringBuilder();
            line.append(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS").format(new Date(record.getMillis())))
                    .append(' ').append(record.getLevel().getName())
                    .append(" [").append(record.getSourceClassName()).append("] ");
            Throwable error = record.getThrown();
            if (error != null) {
                line.append(error.getClass().getName()).append(": ");
            }
            line.append(record.getMessage()).append(NEW_LINE);
            if (error != null) {
                StringWriter trace = new StringWriter();
                error.printStackTrace(new PrintWriter(trace));
                line.append(trace);
            }
            return line.toString();
        }
    }

    /**
     * Escribe al final del archivo y, al pasar de {@link #MAX_FILE_BYTES}, lo rota: el actual pasa
     * a ".1", el ".1" a ".2", y el más viejo se borra. El archivo actual conserva su nombre.
     */
    private static final class RotatingFileHandler extends Handler {

        private final File file;
        private Writer writer;
        private long size;

        RotatingFileHandler(File file) throws IOException {
            this.file = file.getAbsoluteFile();
            File parent = this.file.getParentFile();
            if (parent != null) {
                parent.mkdirs();
            }
            open();
        }

        private void open() throws IOException {
            size = file.isFile() ? file.length() : 0;
            writer = new OutputStreamWriter(new FileOutputStream(file, true), StandardCharsets.UTF_8);
        }

        @Override
        public synchronized void publish(LogRecord record) {
            if (writer == null || !isLoggable(record)) {
                return;
            }
            try {
                String text = getFormatter().format(record);
                writer.write(text);
                writer.flush();
                size += text.getBytes(StandardCharsets.UTF_8).length;
                if (size >= MAX_FILE_BYTES) {
                    rotate();
                }
            } catch (IOException | RuntimeException e) {
                // Sin disco disponible el juego sigue sin registro.
            }
        }

        private void rotate() throws IOException {
            writer.close();
            writer = null;
            new File(file.getPath() + "." + (MAX_FILES - 1)).delete();
            for (int i = MAX_FILES - 2; i >= 1; i--) {
                new File(file.getPath() + "." + i).renameTo(new File(file.getPath() + "." + (i + 1)));
            }
            file.renameTo(new File(file.getPath() + ".1"));
            open();
        }

        @Override
        public synchronized void flush() {
            try {
                if (writer != null) {
                    writer.flush();
                }
            } catch (IOException e) {
                // Nada que hacer.
            }
        }

        @Override
        public synchronized void close() {
            try {
                if (writer != null) {
                    writer.close();
                }
            } catch (IOException e) {
                // Nada que hacer.
            } finally {
                writer = null;
            }
        }
    }
}
