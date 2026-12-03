package test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import domain.DOPOSoccerException;
import domain.HeadSoccer;
import java.awt.Dimension;
import java.util.Random;
import org.junit.Test;
import presentation.FieldResolution;
import presentation.HeadSoccerGUI;
import presentation.MatchSetup;

/**
 * Pruebas de la lógica sin Swing de los detalles del partido: las copias inmutables de
 * {@link MatchSetup}, que la configuración elegida crea un partido válido, las tres resoluciones de
 * la cancha ({@link FieldResolution}) y la revancha ({@link HeadSoccer#createRematch}).
 */
public class HeadSoccerMatchSettingsTest {

    private static MatchSetup baseSetup() {
        return new MatchSetup(HeadSoccer.MODALITY_PVP, null,
                "Ana", "Colombia", "PibeValderrama", "Beto", "Alemania", "RigobertoUran");
    }

    // ---------- MatchSetup ----------

    @Test
    public void setupShouldStartByTimeWithTheDefaultMinutesAndBall() {
        MatchSetup setup = baseSetup();
        assertEquals(MatchSetup.DEFAULT_MATCH_TYPE, setup.getMatchType());
        assertEquals(HeadSoccer.MATCH_BY_TIME, setup.getMatchType());
        assertEquals(HeadSoccer.DEFAULT_MATCH_MINUTES, setup.getTargetValue());
        assertEquals(HeadSoccer.DEFAULT_BALL_TYPE, setup.getBallType());
        assertNull(setup.getStadiumName());
    }

    @Test
    public void setupCopiesShouldNotChangeTheOriginal() {
        MatchSetup original = baseSetup();
        MatchSetup chosen = original.withStadium(HeadSoccer.DEFAULT_STADIUM)
                .withBallType(HeadSoccer.BALL_BOMB)
                .withMatch(HeadSoccer.MATCH_BY_GOALS, 5);

        assertEquals(HeadSoccer.DEFAULT_STADIUM, chosen.getStadiumName());
        assertEquals(HeadSoccer.BALL_BOMB, chosen.getBallType());
        assertEquals(HeadSoccer.MATCH_BY_GOALS, chosen.getMatchType());
        assertEquals(5, chosen.getTargetValue());
        assertEquals("PibeValderrama", chosen.getPlayer1CharacterId());
        assertEquals("RigobertoUran", chosen.getPlayer2CharacterId());

        assertNull(original.getStadiumName());
        assertEquals(HeadSoccer.DEFAULT_BALL_TYPE, original.getBallType());
        assertEquals(HeadSoccer.MATCH_BY_TIME, original.getMatchType());
        assertEquals(HeadSoccer.DEFAULT_MATCH_MINUTES, original.getTargetValue());
    }

    @Test
    public void chosenSetupShouldCreateAValidMatch() throws Exception {
        HeadSoccer game = new HeadSoccer();
        MatchSetup setup = baseSetup().withStadium(HeadSoccer.DEFAULT_STADIUM)
                .withBallType(HeadSoccer.BALL_BASKET).withMatch(HeadSoccer.MATCH_BY_TIME, 7);
        game.validateMatchSettings(setup.getModality(), setup.getAIProfile(), setup.getMatchType(),
                setup.getTargetValue());
        game.createNewMatch(setup.getModality(), setup.getAIProfile(), setup.getMatchType(), setup.getTargetValue(),
                setup.getPlayer1Name(), setup.getPlayer1Country(), setup.getPlayer1CharacterId(),
                setup.getPlayer2Name(), setup.getPlayer2Country(), setup.getPlayer2CharacterId(),
                setup.getStadiumName(), setup.getBallType());
        assertEquals("07:00", game.getFormattedTime());
        assertEquals(HeadSoccer.DEFAULT_STADIUM, game.getCurrentStadiumName());
    }

    // ---------- Resoluciones de la cancha ----------

    @Test
    public void shouldOfferThreeGrowingResolutionsStartingAtTheBaseSize() {
        FieldResolution[] resolutions = FieldResolution.values();
        assertEquals(3, resolutions.length);
        assertEquals(HeadSoccerGUI.BASE_WIDTH, resolutions[0].getWidth());
        assertEquals(HeadSoccerGUI.BASE_HEIGHT, resolutions[0].getHeight());
        for (int i = 1; i < resolutions.length; i++) {
            assertTrue(resolutions[i].getWidth() > resolutions[i - 1].getWidth());
            assertTrue(resolutions[i].getHeight() > resolutions[i - 1].getHeight());
        }
    }

    @Test
    public void everyResolutionShouldKeepTheBaseProportionSoTheFieldIsNotDistorted() {
        for (FieldResolution resolution : FieldResolution.values()) {
            assertEquals(HeadSoccerGUI.BASE_WIDTH * resolution.getHeight(),
                    HeadSoccerGUI.BASE_HEIGHT * resolution.getWidth());
        }
    }

    @Test
    public void resolutionShouldShowItsDimensions() {
        assertEquals("1280 × 800", FieldResolution.MEDIUM.getDimensions());
        assertTrue(FieldResolution.MEDIUM.getLabel().startsWith("1280 × 800"));
    }

    @Test
    public void resolutionShouldShrinkWithTheSameProportionToFitTheScreen() {
        assertTrue(FieldResolution.LARGE.fits(1920, 1040));
        assertEquals(new Dimension(1536, 960), FieldResolution.LARGE.fittedTo(1920, 1040));
        // Pantalla de 1366 × 768 (área útil 1366 × 728): no cabe y se reduce en 16:10.
        assertFalse(FieldResolution.MEDIUM.fits(1366, 728));
        assertEquals(new Dimension(1165, 728), FieldResolution.MEDIUM.fittedTo(1366, 728));
        // Nunca por debajo del tamaño base (el mínimo de la ventana).
        assertEquals(new Dimension(1024, 640), FieldResolution.SMALL.fittedTo(800, 600));
    }

    @Test
    public void shouldPickTheResolutionClosestToTheWindow() {
        assertEquals(FieldResolution.SMALL, FieldResolution.closestTo(1024));
        assertEquals(FieldResolution.MEDIUM, FieldResolution.closestTo(1300));
        assertEquals(FieldResolution.LARGE, FieldResolution.closestTo(1920));
    }

    // ---------- Revancha ----------

    private static HeadSoccer finishedGoalsMatch() throws DOPOSoccerException {
        HeadSoccer game = new HeadSoccer();
        game.createNewMatch(HeadSoccer.MODALITY_PVP, null, HeadSoccer.MATCH_BY_GOALS, 5,
                "Ana", "Camerún", "PibeValderrama", "Beto", "Alemania", "RigobertoUran",
                HeadSoccer.DEFAULT_STADIUM, HeadSoccer.BALL_BOMB);
        game.surrender(2);
        return game;
    }

    @Test
    public void rematchShouldRepeatTheWholeConfiguration() throws DOPOSoccerException {
        HeadSoccer game = finishedGoalsMatch();
        game.createRematch();
        assertEquals(HeadSoccer.MODALITY_PVP, game.getModality());
        assertEquals(HeadSoccer.MATCH_BY_GOALS, game.getMatchType());
        assertEquals(5, game.getTargetGoals());
        assertEquals(HeadSoccer.DEFAULT_STADIUM, game.getCurrentStadiumName());
        assertEquals(HeadSoccer.BALL_BOMB, game.getBallType());
        assertEquals("Ana", game.getPlayerName(1));
        assertEquals("Camerún", game.getPlayerCountry(1));
        assertEquals("PibeValderrama", game.getPlayerCharacterId(1));
        assertEquals("Beto", game.getPlayerName(2));
        assertEquals("Alemania", game.getPlayerCountry(2));
        assertEquals("RigobertoUran", game.getPlayerCharacterId(2));
    }

    @Test
    public void rematchShouldBeANewMatchFromZero() throws DOPOSoccerException {
        HeadSoccer game = finishedGoalsMatch();
        String previousId = game.getCurrentMatch().getId();
        game.createRematch();
        assertNotEquals(previousId, game.getCurrentMatch().getId());
        assertFalse(game.isMatchOver());
        assertEquals("0 - 0", game.getScoreText());
        assertEquals(0, game.getPlayerScore(1));
        assertEquals(0, game.getLastCoinsEarned());
    }

    @Test
    public void rematchShouldKeepTheTimeMatchMinutes() throws DOPOSoccerException {
        HeadSoccer game = new HeadSoccer();
        game.createNewMatch(HeadSoccer.MODALITY_PVP, null, HeadSoccer.MATCH_BY_TIME, 7,
                "Ana", "Colombia", "PibeValderrama", "Beto", "Alemania", "RigobertoUran",
                HeadSoccer.DEFAULT_STADIUM, HeadSoccer.DEFAULT_BALL_TYPE);
        game.surrender(1);
        game.createRematch();
        assertEquals(HeadSoccer.MATCH_BY_TIME, game.getMatchType());
        assertEquals("07:00", game.getFormattedTime());
    }

    @Test
    public void rematchAgainstTheMachineShouldKeepItsProfileCharacterAndCountry() throws DOPOSoccerException {
        HeadSoccer game = new HeadSoccer(new Random(7));
        game.createNewMatch(HeadSoccer.MODALITY_PVM, HeadSoccer.AI_PROFILES[3], HeadSoccer.MATCH_BY_TIME, 1,
                "Ana", "Colombia", "PibeValderrama", null, null, null,
                HeadSoccer.DEFAULT_STADIUM, HeadSoccer.DEFAULT_BALL_TYPE);
        String machineCharacter = game.getPlayerCharacterId(2);
        String machineCountry = game.getPlayerCountry(2);
        game.surrender(1);
        game.createRematch();
        assertEquals(HeadSoccer.MODALITY_PVM, game.getModality());
        assertEquals(HeadSoccer.AI_PROFILES[3], game.getMachineProfile());
        assertTrue(game.isMachineControlled(2));
        assertEquals(machineCharacter, game.getPlayerCharacterId(2));
        assertEquals(machineCountry, game.getPlayerCountry(2));
    }

    @Test
    public void rematchShouldPayItsOwnResult() throws DOPOSoccerException {
        HeadSoccer game = finishedGoalsMatch();
        int coinsAfterFirst = game.getCoins();
        game.createRematch();
        game.surrender(2);
        assertEquals(HeadSoccer.COINS_FOR_WIN, game.getLastCoinsEarned());
        assertFalse(game.isLastResultAlreadyPaid());
        assertEquals(coinsAfterFirst + HeadSoccer.COINS_FOR_WIN, game.getCoins());
        assertEquals(2, game.getWins());
        assertEquals(2, game.getWinStreak());
    }

    @Test
    public void rematchShouldNeedAFinishedMatch() throws DOPOSoccerException {
        HeadSoccer game = new HeadSoccer();
        try {
            game.createRematch();
            fail("Se esperaba DOPOSoccerException: no hay partido");
        } catch (DOPOSoccerException e) {
            assertEquals(DOPOSoccerException.NO_MATCH_TO_REPLAY, e.getMessage());
        }
        game.createNewMatch(HeadSoccer.MODALITY_PVP, HeadSoccer.MATCH_BY_GOALS, HeadSoccer.DEFAULT_STADIUM);
        String id = game.getCurrentMatch().getId();
        try {
            game.createRematch();
            fail("Se esperaba DOPOSoccerException: el partido sigue en juego");
        } catch (DOPOSoccerException e) {
            assertEquals(DOPOSoccerException.NO_MATCH_TO_REPLAY, e.getMessage());
        }
        assertEquals(id, game.getCurrentMatch().getId());
    }
}
