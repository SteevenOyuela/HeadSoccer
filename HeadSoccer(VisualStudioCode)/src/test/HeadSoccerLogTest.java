package test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import domain.DOPOSoccerException;
import domain.HeadSoccer;
import domain.Log;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import persistence.FileProfileRepository;

/**
 * Registro de errores para los programadores ({@link Log}): sin archivo no escribe nada; con
 * archivo deja una línea por evento con su traza, agrega sin borrar, registra un archivo de
 * perfiles dañado y no registra las excepciones de las reglas del juego.
 */
public class HeadSoccerLogTest {

    private File folder;
    private File logFile;

    @Before
    public void setUp() throws IOException {
        folder = Files.createTempDirectory("headsoccer-log").toFile();
        logFile = new File(new File(folder, "logs"), "headsoccer.log");
    }

    @After
    public void tearDown() {
        Log.close();
        deleteAll(folder);
    }

    private static void deleteAll(File file) {
        File[] children = file.listFiles();
        if (children != null) {
            for (File child : children) {
                deleteAll(child);
            }
        }
        file.delete();
    }

    private String logText() throws IOException {
        return logFile.isFile() ? new String(Files.readAllBytes(logFile.toPath()), StandardCharsets.UTF_8) : "";
    }

    private static int occurrences(String text, String part) {
        int count = 0;
        for (int i = text.indexOf(part); i >= 0; i = text.indexOf(part, i + 1)) {
            count++;
        }
        return count;
    }

    @Test
    public void shouldNotWriteAnythingWithoutLogFile() {
        Log.record("Prueba.sinArchivo", new IllegalStateException("nada"));
        Log.warning("Prueba.sinArchivo", "nada");
        assertFalse(logFile.exists());
        assertFalse(new File(folder, "logs").exists());
    }

    @Test
    public void shouldWriteOriginExceptionAndStackTrace() throws IOException {
        Log.useLogFile(logFile.getPath());
        Log.record("ProfileStore.load", new IllegalStateException("archivo raro"));
        String text = logText();
        assertTrue(text.contains("SEVERE [ProfileStore.load] java.lang.IllegalStateException: archivo raro"));
        assertTrue("Debe incluir la traza", text.contains("\tat test.HeadSoccerLogTest.shouldWriteOriginExceptionAndStackTrace"));
    }

    @Test
    public void shouldWriteWarningsWithoutException() throws IOException {
        Log.useLogFile(logFile.getPath());
        Log.warning("ImageLoader.read", "No se pudo leer la imagen rayo.jpg");
        String text = logText();
        assertTrue(text.contains("WARNING [ImageLoader.read] No se pudo leer la imagen rayo.jpg"));
        assertFalse(text.contains("\tat "));
    }

    @Test
    public void shouldAppendWithoutDeletingPreviousEntries() throws IOException {
        Log.useLogFile(logFile.getPath());
        Log.warning("Prueba", "primera");
        Log.close();
        Log.useLogFile(logFile.getPath());
        Log.warning("Prueba", "segunda");
        String text = logText();
        assertTrue(text.contains("primera"));
        assertTrue(text.contains("segunda"));
        assertTrue(text.indexOf("primera") < text.indexOf("segunda"));
    }

    @Test
    public void shouldLogDamagedProfilesFileAndKeepPlayingWithNewProfile() throws IOException, DOPOSoccerException {
        File profiles = new File(folder, "perfiles.dat");
        Files.write(profiles.toPath(), new byte[] { 1, 2, 3, 4, 5, 6, 7, 8, 9 });
        Log.useLogFile(logFile.getPath());

        HeadSoccer game = new HeadSoccer();
        game.useProfileRepository(new FileProfileRepository(profiles.getPath()));
        assertFalse(game.hasSavedProfile("Ana"));
        assertFalse(game.hasSavedProfile("Ana"));
        game.registerProfile("Ana", "Colombia");
        assertEquals(0, game.getCoins());
        assertEquals("Colombia", game.getActiveProfile().getCountry());

        String text = logText();
        assertTrue(text.contains("SEVERE [FileProfileRepository.load]"));
        assertEquals("El mismo archivo dañado se registra una sola vez", 1,
                occurrences(text, "[FileProfileRepository.load]"));
    }

    @Test
    public void shouldNotLogGameRuleExceptions() throws IOException, DOPOSoccerException {
        Log.useLogFile(logFile.getPath());
        HeadSoccer game = new HeadSoccer();
        game.createNewMatch(HeadSoccer.MODALITY_PVP, HeadSoccer.MATCH_BY_TIME, HeadSoccer.DEFAULT_STADIUM);
        try {
            game.activatePower(1);
            fail("Con la barra vacía no se puede activar el poder");
        } catch (DOPOSoccerException e) {
            assertEquals(DOPOSoccerException.POWER_NOT_READY, e.getMessage());
        }
        for (int i = 0; i < 60; i++) {
            game.updateMatchLogic(0.016f);
        }
        assertEquals("", logText());
    }
}
