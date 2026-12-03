package test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import domain.Goal;
import domain.HeadSoccer;
import domain.Match;
import domain.DOPOSoccerException;
import domain.Profile;
import domain.Stadium;

import java.awt.Rectangle;
import org.junit.Before;
import org.junit.Test;

/**
 * Pruebas unitarias del Mini-Ciclo 1: arquitectura base, escenario, estado inicial del partido,
 * perfil del usuario registrado y resultado de cada partido (monedas y victorias).
 */
public class HeadSoccerCycle1Test {

    private HeadSoccer game;

    @Before
    public void setUp() {
        game = new HeadSoccer();
    }

    @Test
    public void shouldInitializeMatchWithZeroScoreAndCorrectStadiumBounds() throws DOPOSoccerException {
        game.createNewMatch(HeadSoccer.MODALITY_PVP, HeadSoccer.MATCH_BY_TIME, HeadSoccer.DEFAULT_STADIUM);
        Match match = game.getCurrentMatch();

        // Marcador en 0 - 0 y partida no finalizada
        assertEquals("0 - 0", game.getScoreText());
        assertEquals(0, match.getScoreBoard().getScorePlayer1());
        assertEquals(0, match.getScoreBoard().getScorePlayer2());
        assertFalse(match.isGameOver());

        // Arcos con su dueño correcto y dentro de los límites de la cancha
        Stadium stadium = match.getStadium();
        Rectangle field = stadium.getLimitesCancha();
        Goal left = stadium.getIzq();
        Goal right = stadium.getDer();

        assertEquals(1, left.getIdDueno());
        assertEquals(2, right.getIdDueno());
        assertTrue(field.contains(left.getCoordenadasColision()));
        assertTrue(field.contains(right.getCoordenadasColision()));

        // El arco izquierdo está a la izquierda del centro y el derecho a la derecha
        assertTrue(left.getCoordenadasColision().getCenterX() < field.getCenterX());
        assertTrue(right.getCoordenadasColision().getCenterX() > field.getCenterX());
    }

    @Test
    public void shouldRegisterProfileWithZeroCoinsAndWinsWhenUsernameIsValid() throws DOPOSoccerException {
        game.registerProfile("  Andrés  ", "Nigeria");

        Profile profile = game.getActiveProfile();
        assertEquals("Andrés", profile.getUsername());
        assertEquals("Nigeria", profile.getCountry());
        assertEquals(0, profile.getCoins());
        assertEquals(0, profile.getWins());
        assertEquals(0, profile.getWinStreak());
    }

    @Test
    public void shouldThrowExceptionWhenRegisteringBlankUsername() {
        for (String username : new String[] { null, "", "   " }) {
            try {
                game.registerProfile(username, "Colombia");
                fail("Se esperaba DOPOSoccerException por nombre de usuario vacío");
            } catch (DOPOSoccerException e) {
                assertEquals(DOPOSoccerException.INVALID_USERNAME, e.getMessage());
            }
        }
    }

    @Test
    public void shouldAddWinCoinsAndStreakWhenOpponentSurrenders() throws DOPOSoccerException {
        game.registerProfile("Andrés", "Colombia");

        for (int i = 0; i < 2; i++) {
            game.createNewMatch(HeadSoccer.MODALITY_PVP, HeadSoccer.MATCH_BY_TIME, HeadSoccer.DEFAULT_STADIUM);
            game.surrender(2);
        }

        Profile profile = game.getActiveProfile();
        assertTrue(game.isMatchOver());
        assertEquals(1, game.getWinnerId());
        assertEquals(2, profile.getWins());
        assertEquals(2, profile.getWinStreak());
        assertEquals(2 * HeadSoccer.COINS_FOR_WIN, profile.getCoins());
        assertEquals(HeadSoccer.COINS_FOR_WIN, game.getLastCoinsEarned());
    }

    @Test
    public void shouldAddLossCoinsAndResetStreakWhenRegisteredPlayerSurrenders() throws DOPOSoccerException {
        game.registerProfile("Andrés", "Colombia");
        game.createNewMatch(HeadSoccer.MODALITY_PVP, HeadSoccer.MATCH_BY_TIME, HeadSoccer.DEFAULT_STADIUM);
        game.surrender(2);

        game.createNewMatch(HeadSoccer.MODALITY_PVM, "Experta", HeadSoccer.MATCH_BY_TIME, 1,
                "Andrés", "Colombia", HeadSoccer.MACHINE_NAME, "Corea del Sur", HeadSoccer.DEFAULT_STADIUM);
        game.surrender(1);

        Profile profile = game.getActiveProfile();
        assertEquals(2, game.getWinnerId());
        assertEquals(1, profile.getWins());
        assertEquals(0, profile.getWinStreak());
        assertEquals(HeadSoccer.COINS_FOR_WIN + HeadSoccer.COINS_FOR_LOSS, profile.getCoins());
    }

    @Test
    public void shouldEnterSuddenDeathWhenTimeRunsOutWithTiedScore() throws DOPOSoccerException {
        game.createNewMatch(HeadSoccer.MODALITY_PVP, HeadSoccer.MATCH_BY_TIME, HeadSoccer.DEFAULT_STADIUM);

        for (int second = 0; second < 59; second++) {
            game.updateMatchLogic(1f);
        }
        assertFalse(game.isMatchOver());
        assertEquals("00:01", game.getFormattedTime());

        game.updateMatchLogic(1f);
        game.updateMatchLogic(1f);

        // Empate al acabarse el tiempo: no termina, entra en muerte súbita y aún no hay ganador.
        assertFalse(game.isMatchOver());
        assertTrue(game.isSuddenDeath());
        assertEquals("00:00", game.getFormattedTime());
        assertEquals(HeadSoccer.NO_WINNER, game.getWinnerId());
        assertEquals(0, game.getActiveProfile().getCoins());
    }

    @Test
    public void shouldEndGoalMatchWhenPlayerReachesTargetGoals() throws DOPOSoccerException {
        game.createNewMatch(HeadSoccer.MODALITY_PVP, null, HeadSoccer.MATCH_BY_GOALS, 3,
                "Andrés", "Colombia", "Steeven", "Corea del Sur", HeadSoccer.DEFAULT_STADIUM);
        Match match = game.getCurrentMatch();

        match.registerGoal(1);
        match.registerGoal(2);
        match.registerGoal(1);
        game.updateMatchLogic(0.016f);
        assertFalse(game.isMatchOver());

        match.registerGoal(1);
        game.updateMatchLogic(0.016f);

        assertTrue(game.isMatchOver());
        assertEquals(1, game.getWinnerId());
        assertEquals("3 - 1", game.getScoreText());
        assertEquals(1, game.getActiveProfile().getWins());
    }

    @Test
    public void shouldThrowExceptionWhenSurrenderingFinishedMatchOrAsMachine() throws DOPOSoccerException {
        game.createNewMatch(HeadSoccer.MODALITY_PVM, "Torpe", HeadSoccer.MATCH_BY_TIME, 1,
                "Andrés", "Colombia", HeadSoccer.MACHINE_NAME, "Corea del Sur", HeadSoccer.DEFAULT_STADIUM);
        try {
            game.surrender(2);
            fail("La máquina no puede rendirse");
        } catch (DOPOSoccerException e) {
            assertEquals(DOPOSoccerException.SURRENDER_NOT_ALLOWED, e.getMessage());
        }

        game.surrender(1);
        try {
            game.surrender(1);
            fail("No se puede rendir en un partido terminado");
        } catch (DOPOSoccerException e) {
            assertEquals(DOPOSoccerException.SURRENDER_NOT_ALLOWED, e.getMessage());
        }
        // El resultado se pagó una sola vez.
        assertEquals(HeadSoccer.COINS_FOR_LOSS, game.getActiveProfile().getCoins());
    }

    @Test
    public void shouldFreezeClockAndBallWhenMatchIsPaused() throws DOPOSoccerException {
        game.createNewMatch(HeadSoccer.MODALITY_PVP, HeadSoccer.MATCH_BY_TIME, HeadSoccer.DEFAULT_STADIUM);
        game.updateMatchLogic(0.1f);
        Rectangle ball = game.getBallBounds();

        game.pauseMatch();
        for (int i = 0; i < 5; i++) {
            game.updateMatchLogic(1f);
        }

        assertTrue(game.isMatchPaused());
        assertEquals("01:00", game.getFormattedTime());
        assertEquals(ball, game.getBallBounds());
    }

    @Test
    public void shouldRejectPlayerActionsWhenMatchIsPaused() throws DOPOSoccerException {
        game.createNewMatch(HeadSoccer.MODALITY_PVP, HeadSoccer.MATCH_BY_TIME, HeadSoccer.DEFAULT_STADIUM);
        game.pauseMatch();

        for (int action = 0; action < 3; action++) {
            try {
                if (action == 0) {
                    game.movePlayer(1, -1);
                } else if (action == 1) {
                    game.jumpPlayer(2);
                } else {
                    game.playerKick(1);
                }
                fail("Se esperaba DOPOSoccerException por partido en pausa");
            } catch (DOPOSoccerException e) {
                assertEquals(DOPOSoccerException.MATCH_PAUSED, e.getMessage());
            }
        }
    }

    @Test
    public void shouldResumeMatchWhenTogglingPauseTwice() throws DOPOSoccerException {
        game.createNewMatch(HeadSoccer.MODALITY_PVP, HeadSoccer.MATCH_BY_TIME, HeadSoccer.DEFAULT_STADIUM);

        game.togglePause();
        assertTrue(game.isMatchPaused());
        game.togglePause();
        assertFalse(game.isMatchPaused());

        game.updateMatchLogic(1f);
        assertEquals("00:59", game.getFormattedTime());
        game.movePlayer(1, -1);
    }

    @Test
    public void shouldIgnorePauseWhenMatchIsOverOrMissing() throws DOPOSoccerException {
        game.pauseMatch();
        assertFalse(game.isMatchPaused());

        game.createNewMatch(HeadSoccer.MODALITY_PVP, HeadSoccer.MATCH_BY_TIME, HeadSoccer.DEFAULT_STADIUM);
        game.surrender(2);
        game.togglePause();

        assertFalse(game.isMatchPaused());
        assertTrue(game.isMatchOver());
    }

    @Test
    public void shouldHoldPlayDuringGoalCelebrationAndThenContinue() throws DOPOSoccerException {
        game.createNewMatch(HeadSoccer.MODALITY_PVP, HeadSoccer.MATCH_BY_TIME, HeadSoccer.DEFAULT_STADIUM);
        game.getCurrentMatch().registerGoal(2);
        Rectangle ball = game.getBallBounds();

        game.updateMatchLogic(0.5f);
        assertTrue(game.getGoalCelebrationProgress() > 0);
        assertEquals("Durante la celebración el balón no se mueve", ball, game.getBallBounds());
        assertEquals("01:00", game.getFormattedTime());

        game.updateMatchLogic(1f);
        game.updateMatchLogic(1f);
        assertEquals(0f, game.getGoalCelebrationProgress(), 0.0001f);
        assertEquals("00:59", game.getFormattedTime());
    }

    @Test
    public void shouldThrowExceptionWhenCreatingMatchWithNullModality() {
        try {
            game.createNewMatch(null, HeadSoccer.MATCH_BY_TIME, HeadSoccer.DEFAULT_STADIUM);
            fail("Se esperaba DOPOSoccerException por modalidad nula");
        } catch (DOPOSoccerException e) {
            assertEquals(DOPOSoccerException.CHARACTER_NOT_SELECTED, e.getMessage());
            assertNull(game.getCurrentMatch());
        }
    }
}
