package test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import domain.Burned;
import domain.DOPOSoccerException;
import domain.HeadSoccer;
import domain.Illusion;
import domain.Match;
import domain.Player;
import domain.Profile;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectOutputStream;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import persistence.FileMatchRepository;
import persistence.FileProfileRepository;

/**
 * Salvar y abrir el estado de un partido (enunciado: "Permitir salvar y abrir el estado de un
 * partido"). Usa archivos temporales; nunca toca la carpeta savedMatches/ del juego.
 */
public class HeadSoccerSaveTest {

    private static final float DT = 0.016f;
    private static final String USER = "Ana";
    private static final String BASE_CHARACTER = "AlvaroUribe";
    private static final String OTHER_BASE_CHARACTER = "PibeValderrama";

    private File folder;
    private File saveFile;

    @Before
    public void setUp() throws IOException {
        folder = Files.createTempDirectory("headsoccer-save").toFile();
        saveFile = new File(folder, "partido.hsoccer");
    }

    @After
    public void tearDown() {
        deleteRecursively(folder);
    }

    // ---------- Ayudas ----------

    private static HeadSoccer facade(long seed, String user) throws DOPOSoccerException {
        HeadSoccer game = new HeadSoccer(new Random(seed));
        game.useMatchRepository(new FileMatchRepository());
        game.registerProfile(user, "Camerún");
        return game;
    }

    /** Partido entre dos jugadores, por tiempo, con el balón indicado. */
    private static void createPvp(HeadSoccer game, int minutes, String ballType) throws DOPOSoccerException {
        game.createNewMatch(HeadSoccer.MODALITY_PVP, null, HeadSoccer.MATCH_BY_TIME, minutes,
                "Ana", "Camerún", BASE_CHARACTER, "Beto", "Alemania", OTHER_BASE_CHARACTER,
                HeadSoccer.STADIUM_NAMES[1], ballType);
    }

    private static void createPvm(HeadSoccer game, String profile) throws DOPOSoccerException {
        game.createNewMatch(HeadSoccer.MODALITY_PVM, profile, HeadSoccer.MATCH_BY_TIME, 2,
                "Ana", "Colombia", BASE_CHARACTER, null, null, null,
                HeadSoccer.DEFAULT_STADIUM, HeadSoccer.BALL_SOCCER);
    }

    private static void run(HeadSoccer game, float seconds) {
        for (float t = 0; t < seconds; t += DT) {
            game.updateMatchLogic(DT);
        }
    }

    /** Pausa, guarda y abre el partido en otra fachada del mismo usuario (otra semilla). */
    private HeadSoccer saveAndOpenInNewFacade(HeadSoccer game) throws DOPOSoccerException {
        game.pauseMatch();
        game.saveMatch(saveFile.getPath());
        HeadSoccer other = facade(999, USER);
        other.openMatch(saveFile.getPath());
        return other;
    }

    private static void assertSamePlayer(Player expected, Player actual) {
        assertEquals(expected.getPosX(), actual.getPosX(), 0);
        assertEquals(expected.getPosY(), actual.getPosY(), 0);
        assertEquals(expected.getVelocityX(), actual.getVelocityX(), 0);
        assertEquals(expected.getVelocityY(), actual.getVelocityY(), 0);
        assertEquals(expected.getPowerBar(), actual.getPowerBar(), 0);
        assertEquals(expected.hasAura(), actual.hasAura());
        assertEquals(expected.isFacingRight(), actual.isFacingRight());
        assertEquals(expected.getCharacter().getCurrentHealth(), actual.getCharacter().getCurrentHealth());
        assertEquals(expected.getCharacter().getScaleFactor(), actual.getCharacter().getScaleFactor(), 0);
    }

    /** Mismo estado visible en las dos fachadas: marcador, reloj, jugadores, balón y falsos. */
    private static void assertSameState(HeadSoccer expected, HeadSoccer actual) {
        assertEquals(expected.getScoreText(), actual.getScoreText());
        assertEquals(expected.getFormattedTime(), actual.getFormattedTime());
        assertEquals(expected.getCurrentMatch().getTimer().getRemainingSeconds(),
                actual.getCurrentMatch().getTimer().getRemainingSeconds());
        for (int id = 1; id <= 2; id++) {
            assertSamePlayer(expected.getCurrentMatch().getPlayer(id), actual.getCurrentMatch().getPlayer(id));
            assertEquals(expected.getPlayerEffectName(id), actual.getPlayerEffectName(id));
            assertEquals(expected.getPlayerEffectRemaining(id), actual.getPlayerEffectRemaining(id), 0);
        }
        assertEquals(expected.getBallBounds(), actual.getBallBounds());
        assertEquals(expected.getCurrentMatch().getBall().getVelocityX(),
                actual.getCurrentMatch().getBall().getVelocityX(), 0);
        assertEquals(expected.getCurrentMatch().getBall().getVelocityY(),
                actual.getCurrentMatch().getBall().getVelocityY(), 0);
        assertEquals(expected.getBallFuseTime(), actual.getBallFuseTime(), 0);
        assertEquals(expected.getBallPowerShotOwner(), actual.getBallPowerShotOwner());
        assertEquals(expected.getBallPowerShotSkillName(), actual.getBallPowerShotSkillName());
        assertEquals(expected.getDecoyBallBounds(), actual.getDecoyBallBounds());
        assertEquals(expected.isSuddenDeath(), actual.isSuddenDeath());
        assertEquals(expected.isMatchOver(), actual.isMatchOver());
    }

    private static void assertFails(String expectedMessage, ThrowingAction action) {
        try {
            action.run();
            fail("Se esperaba: " + expectedMessage);
        } catch (DOPOSoccerException e) {
            assertEquals(expectedMessage, e.getMessage());
        }
    }

    private interface ThrowingAction {
        void run() throws DOPOSoccerException;
    }

    private static void deleteRecursively(File file) {
        File[] children = file.listFiles();
        if (children != null) {
            for (File child : children) {
                deleteRecursively(child);
            }
        }
        file.delete();
    }

    // ---------- Guardar y abrir: el estado completo ----------

    @Test
    public void shouldRestoreFullMatchStateAfterSaveAndOpen() throws DOPOSoccerException {
        HeadSoccer game = facade(1, USER);
        createPvp(game, 3, HeadSoccer.BALL_BOMB);
        Match match = game.getCurrentMatch();
        match.registerGoal(1);
        run(game, 1.5f);
        // Vida, barra, aura, efecto activo y un tiro de Ilusión en vuelo con sus balones falsos.
        Player p1 = match.getPlayer(1);
        Player p2 = match.getPlayer(2);
        p1.getCharacter().takeDamage(23);
        p1.addPowerBonus(100);
        game.activatePower(1);
        p2.addPowerBonus(40);
        p2.applyEffect(new Burned(), match);
        match.getBall().markPowerShot(2, new Illusion());
        run(game, 0.15f);
        assertFalse(game.getDecoyBallBounds().isEmpty());
        assertTrue(game.isBallPowerShot());
        assertTrue(game.getBallFuseTime() > 0 && game.getBallFuseTime() < 10);

        HeadSoccer opened = saveAndOpenInNewFacade(game);

        assertTrue(opened.isMatchPaused());
        assertEquals(match.getId(), opened.getCurrentMatch().getId());
        assertEquals("1 - 0", opened.getScoreText());
        assertEquals(HeadSoccer.MATCH_BY_TIME, opened.getMatchType());
        assertEquals(3, opened.getCurrentMatch().getDurationMinutes());
        assertEquals(HeadSoccer.MODALITY_PVP, opened.getModality());
        assertNull(opened.getMachineProfile());
        assertEquals(HeadSoccer.STADIUM_NAMES[1], opened.getCurrentStadiumName());
        assertEquals(HeadSoccer.BALL_BOMB, opened.getBallType());
        assertEquals(BASE_CHARACTER, opened.getPlayerCharacterId(1));
        assertEquals(OTHER_BASE_CHARACTER, opened.getPlayerCharacterId(2));
        assertEquals("Camerún", opened.getPlayerCountry(1));
        assertEquals("Alemania", opened.getPlayerCountry(2));
        assertEquals("Ana", opened.getPlayerName(1));
        assertEquals("Beto", opened.getPlayerName(2));
        assertTrue(opened.playerHasAura(1));
        assertEquals(HeadSoccer.EFFECT_BURNED, opened.getPlayerEffectName(2));
        assertEquals(HeadSoccer.getCountrySkillName("Estados Unidos"), opened.getBallPowerShotSkillName());
        assertSameState(game, opened);
    }

    @Test
    public void shouldContinueExactlyLikeTheOriginalAfterOpening() throws DOPOSoccerException {
        HeadSoccer game = facade(2, USER);
        createPvp(game, 2, HeadSoccer.BALL_BOMB);
        Match match = game.getCurrentMatch();
        match.getPlayer(1).applyEffect(new Burned(), match);
        match.getBall().markPowerShot(1, new Illusion());
        run(game, 0.5f);

        HeadSoccer opened = saveAndOpenInNewFacade(game);
        game.resumeMatch();
        opened.resumeMatch();
        // Más que la mecha (10 s): la explosión también debe ocurrir igual en los dos.
        for (int frame = 0; frame < 800; frame++) {
            game.updateMatchLogic(DT);
            opened.updateMatchLogic(DT);
            assertSameState(game, opened);
        }
    }

    @Test
    public void shouldKeepSuddenDeathAfterOpening() throws DOPOSoccerException {
        HeadSoccer game = facade(3, USER);
        createPvp(game, 1, HeadSoccer.BALL_SOCCER);
        for (int second = 0; second < 61 && !game.isSuddenDeath(); second++) {
            game.updateMatchLogic(1f);
        }
        assertTrue(game.isSuddenDeath());

        HeadSoccer opened = saveAndOpenInNewFacade(game);

        assertTrue(opened.isSuddenDeath());
        assertEquals("00:00", opened.getFormattedTime());
        assertSameState(game, opened);
    }

    @Test
    public void shouldKeepPausedStateAndReplaceCurrentMatchWhenOpening() throws DOPOSoccerException {
        HeadSoccer game = facade(4, USER);
        createPvp(game, 2, HeadSoccer.BALL_SOCCER);
        game.pauseMatch();
        game.saveMatch(saveFile.getPath());
        game.resumeMatch();
        createPvp(game, 5, HeadSoccer.BALL_BASKET);

        game.openMatch(saveFile.getPath());

        assertTrue(game.isMatchPaused());
        assertEquals(2, game.getCurrentMatch().getDurationMinutes());
        assertEquals(HeadSoccer.BALL_SOCCER, game.getBallType());
    }

    // ---------- Jugador vs Máquina ----------

    @Test
    public void shouldKeepMachineProfileAndPlayDeterministicallyAfterOpening() throws DOPOSoccerException {
        for (String profile : HeadSoccer.AI_PROFILES) {
            HeadSoccer game = facade(7, USER);
            createPvm(game, profile);
            run(game, 3f);

            HeadSoccer opened = saveAndOpenInNewFacade(game);

            assertEquals(profile, opened.getMachineProfile());
            assertEquals(HeadSoccer.MODALITY_PVM, opened.getModality());
            assertTrue(opened.isMachineControlled(2));
            assertEquals(game.getPlayerCharacterId(2), opened.getPlayerCharacterId(2));
            assertEquals(game.getPlayerCountry(2), opened.getPlayerCountry(2));
            assertNotNull(opened.getCurrentMatch().getMachineBrain());
            game.resumeMatch();
            opened.resumeMatch();
            for (int frame = 0; frame < 600; frame++) {
                game.updateMatchLogic(DT);
                opened.updateMatchLogic(DT);
                assertSameState(game, opened);
            }
            assertEquals(game.getCurrentMatch().getMachineBrain().getDecisionCount(),
                    opened.getCurrentMatch().getMachineBrain().getDecisionCount());
        }
    }

    // ---------- Errores ----------

    @Test
    public void shouldRejectSavingWithoutMatch() throws DOPOSoccerException {
        HeadSoccer game = facade(5, USER);
        assertFails(DOPOSoccerException.NO_MATCH_TO_SAVE, () -> game.saveMatch(saveFile.getPath()));
        assertFalse(saveFile.exists());
    }

    @Test
    public void shouldRejectSavingWhileMatchIsRunning() throws DOPOSoccerException {
        HeadSoccer game = facade(5, USER);
        createPvp(game, 2, HeadSoccer.BALL_SOCCER);
        assertFails(DOPOSoccerException.MATCH_NOT_PAUSED, () -> game.saveMatch(saveFile.getPath()));
        assertFalse(saveFile.exists());
    }

    @Test
    public void shouldRejectSavingFinishedMatch() throws DOPOSoccerException {
        HeadSoccer game = facade(5, USER);
        createPvp(game, 2, HeadSoccer.BALL_SOCCER);
        game.surrender(2);
        assertFails(DOPOSoccerException.NO_MATCH_TO_SAVE, () -> game.saveMatch(saveFile.getPath()));
    }

    @Test
    public void shouldRejectOpeningMissingFileAndKeepCurrentMatch() throws DOPOSoccerException {
        HeadSoccer game = facade(6, USER);
        createPvp(game, 2, HeadSoccer.BALL_SOCCER);
        Match current = game.getCurrentMatch();
        assertFails(DOPOSoccerException.INVALID_SAVE_FILE,
                () -> game.openMatch(new File(folder, "no-existe.hsoccer").getPath()));
        assertSame(current, game.getCurrentMatch());
    }

    @Test
    public void shouldRejectOpeningGarbageFile() throws DOPOSoccerException, IOException {
        Files.write(saveFile.toPath(), new byte[] { 1, 2, 3, 4, 5, 6, 7, 8, 9, 10 });
        HeadSoccer game = facade(6, USER);
        assertFails(DOPOSoccerException.INVALID_SAVE_FILE, () -> game.openMatch(saveFile.getPath()));
        assertNull(game.getCurrentMatch());
        // El archivo quedó cerrado aunque su cabecera no sea válida (en Windows, si no, no se borra).
        assertTrue(saveFile.delete());
    }

    @Test
    public void shouldRejectOpeningFileWithAnotherObject() throws DOPOSoccerException, IOException {
        try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(saveFile))) {
            out.writeObject("no soy un partido");
        }
        HeadSoccer game = facade(6, USER);
        assertFails(DOPOSoccerException.INVALID_SAVE_FILE, () -> game.openMatch(saveFile.getPath()));
    }

    @Test
    public void shouldRejectOpeningMatchSavedByAnotherProfile() throws DOPOSoccerException {
        HeadSoccer game = facade(6, USER);
        createPvp(game, 2, HeadSoccer.BALL_SOCCER);
        game.pauseMatch();
        game.saveMatch(saveFile.getPath());

        HeadSoccer other = facade(6, "Beto");
        assertFails(DOPOSoccerException.SAVE_FILE_OTHER_PROFILE, () -> other.openMatch(saveFile.getPath()));
        assertNull(other.getCurrentMatch());
        // El dueño lo abre aunque escriba su nombre con otras mayúsculas.
        HeadSoccer owner = facade(6, "ana");
        owner.openMatch(saveFile.getPath());
        assertNotNull(owner.getCurrentMatch());
    }

    // ---------- Pago único ----------

    @Test
    public void shouldPayTheResultOfTheSameSavedMatchOnlyOnce() throws DOPOSoccerException {
        HeadSoccer game = facade(8, USER);
        createPvp(game, 2, HeadSoccer.BALL_SOCCER);
        game.pauseMatch();
        game.saveMatch(saveFile.getPath());

        game.openMatch(saveFile.getPath());
        game.resumeMatch();
        game.surrender(2);
        assertEquals(HeadSoccer.COINS_FOR_WIN, game.getCoins());
        assertEquals(HeadSoccer.COINS_FOR_WIN, game.getLastCoinsEarned());
        assertFalse(game.isLastResultAlreadyPaid());

        game.openMatch(saveFile.getPath());
        game.resumeMatch();
        game.surrender(2);
        assertEquals(HeadSoccer.COINS_FOR_WIN, game.getCoins());
        assertEquals(1, game.getActiveProfile().getWins());
        assertEquals(0, game.getLastCoinsEarned());
        assertTrue(game.isLastResultAlreadyPaid());
    }

    @Test
    public void shouldRememberPaidMatchesInProfilesFile() throws DOPOSoccerException {
        String profiles = new File(folder, "perfiles.dat").getPath();
        HeadSoccer game = new HeadSoccer(new Random(9));
        game.useProfileRepository(new FileProfileRepository(profiles));
        game.useMatchRepository(new FileMatchRepository());
        game.registerProfile(USER, "Colombia");
        createPvp(game, 2, HeadSoccer.BALL_SOCCER);
        game.pauseMatch();
        game.saveMatch(saveFile.getPath());
        game.resumeMatch();
        game.surrender(2);

        HeadSoccer nextSession = new HeadSoccer(new Random(9));
        nextSession.useProfileRepository(new FileProfileRepository(profiles));
        nextSession.useMatchRepository(new FileMatchRepository());
        nextSession.registerProfile(USER, "Colombia");
        nextSession.openMatch(saveFile.getPath());
        nextSession.resumeMatch();
        nextSession.surrender(2);

        assertEquals(HeadSoccer.COINS_FOR_WIN, nextSession.getCoins());
        assertTrue(nextSession.isLastResultAlreadyPaid());
    }

    @Test
    public void shouldStillOpenProfilesSavedBeforePaidMatchIds() throws Exception {
        // Un perfil de antes de este cambio no trae paidMatchIds: se simula dejándolo en null.
        Profile old = new Profile(USER, "Colombia", 250, 3);
        Field paid = Profile.class.getDeclaredField("paidMatchIds");
        paid.setAccessible(true);
        paid.set(old, null);
        Map<String, Profile> stored = new HashMap<>();
        stored.put(USER.toLowerCase(), old);
        File profiles = new File(folder, "perfiles-viejos.dat");
        try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(profiles))) {
            out.writeObject(stored);
        }

        HeadSoccer game = new HeadSoccer(new Random(10));
        game.useProfileRepository(new FileProfileRepository(profiles.getPath()));
        assertTrue(game.hasSavedProfile(USER));
        game.registerProfile(USER, "Colombia");
        assertEquals(250, game.getCoins());
        assertEquals(3, game.getActiveProfile().getWins());

        createPvp(game, 2, HeadSoccer.BALL_SOCCER);
        game.surrender(2);
        assertEquals(250 + HeadSoccer.COINS_FOR_WIN, game.getCoins());
        assertTrue(game.getActiveProfile().isMatchPaid(game.getCurrentMatch().getId()));
    }

    // ---------- Salir sin terminar ----------

    @Test
    public void shouldLeaveMatchWithoutResultOrPayment() throws DOPOSoccerException {
        HeadSoccer game = facade(12, USER);
        createPvp(game, 2, HeadSoccer.BALL_SOCCER);
        game.getCurrentMatch().registerGoal(2);
        game.pauseMatch();

        game.leaveMatch();

        assertNull(game.getCurrentMatch());
        assertEquals(0, game.getCoins());
        assertEquals(0, game.getActiveProfile().getWins());
        assertEquals(0, game.getLastCoinsEarned());
        assertFails(DOPOSoccerException.NO_MATCH_TO_SAVE, () -> game.saveMatch(saveFile.getPath()));
    }

    @Test
    public void shouldKeepWinStreakWhenLeavingAndPayWhenSavedMatchIsFinishedLater() throws DOPOSoccerException {
        HeadSoccer game = facade(13, USER);
        createPvp(game, 2, HeadSoccer.BALL_SOCCER);
        game.surrender(2);
        assertEquals(1, game.getActiveProfile().getWinStreak());

        createPvp(game, 2, HeadSoccer.BALL_SOCCER);
        game.pauseMatch();
        game.saveMatch(saveFile.getPath());
        game.leaveMatch();
        assertEquals(1, game.getActiveProfile().getWinStreak());
        assertEquals(HeadSoccer.COINS_FOR_WIN, game.getCoins());

        // Salir no lo pagó: al abrirlo y terminarlo, sí paga.
        game.openMatch(saveFile.getPath());
        game.resumeMatch();
        game.surrender(2);
        assertEquals(2 * HeadSoccer.COINS_FOR_WIN, game.getCoins());
        assertFalse(game.isLastResultAlreadyPaid());
    }

    @Test
    public void shouldIgnoreLeavingWithoutMatchOrWhenFinished() throws DOPOSoccerException {
        HeadSoccer game = facade(14, USER);
        game.leaveMatch();
        assertNull(game.getCurrentMatch());

        createPvp(game, 2, HeadSoccer.BALL_SOCCER);
        game.surrender(2);
        Match finished = game.getCurrentMatch();
        game.leaveMatch();
        assertSame(finished, game.getCurrentMatch());
        assertEquals(HeadSoccer.COINS_FOR_WIN, game.getLastCoinsEarned());
    }

    @Test
    public void shouldGiveEachNewMatchItsOwnId() throws DOPOSoccerException {
        HeadSoccer game = facade(11, USER);
        createPvp(game, 2, HeadSoccer.BALL_SOCCER);
        String first = game.getCurrentMatch().getId();
        createPvp(game, 2, HeadSoccer.BALL_SOCCER);
        assertNotNull(first);
        assertFalse(first.equals(game.getCurrentMatch().getId()));
    }
}
