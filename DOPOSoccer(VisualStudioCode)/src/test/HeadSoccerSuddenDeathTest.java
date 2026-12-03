package test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import domain.DOPOSoccerException;
import domain.HeadSoccer;
import domain.Match;
import org.junit.Before;
import org.junit.Test;

/**
 * Muerte súbita: un partido por tiempo que llega a 0 empatado no termina; el siguiente gol lo gana.
 */
public class HeadSoccerSuddenDeathTest {

    private static final float EPSILON = 0.0001f;

    private HeadSoccer game;

    @Before
    public void setUp() {
        game = new HeadSoccer();
    }

    /** Partido por tiempo de 1 minuto (Jugador vs Jugador). */
    private Match createTimeMatch() throws DOPOSoccerException {
        game.createNewMatch(HeadSoccer.MODALITY_PVP, HeadSoccer.MATCH_BY_TIME, HeadSoccer.DEFAULT_STADIUM);
        return game.getCurrentMatch();
    }

    /** Agota el minuto de juego en pasos de un segundo. */
    private void runOutTheClock() {
        for (int second = 0; second < 60; second++) {
            game.updateMatchLogic(1f);
        }
    }

    /** Lleva el partido a muerte súbita y deja pasar el anuncio. */
    private Match enterSuddenDeath() throws DOPOSoccerException {
        Match match = createTimeMatch();
        runOutTheClock();
        assertTrue(game.isSuddenDeath());
        game.updateMatchLogic(Match.SUDDEN_DEATH_ANNOUNCE_TIME);
        assertEquals(0f, game.getSuddenDeathAnnounceProgress(), EPSILON);
        return match;
    }

    @Test
    public void shouldNotBeInSuddenDeathWithoutMatchOrAtStart() throws DOPOSoccerException {
        assertFalse(game.isSuddenDeath());
        assertEquals(0f, game.getSuddenDeathAnnounceProgress(), EPSILON);
        createTimeMatch();
        assertFalse(game.isSuddenDeath());
    }

    @Test
    public void shouldEndWithTheScorerAsWinnerWhenPlayer1ScoresInSuddenDeath() throws DOPOSoccerException {
        Match match = enterSuddenDeath();
        match.registerGoal(1);
        game.updateMatchLogic(0f);

        assertTrue(game.isMatchOver());
        assertEquals(1, game.getWinnerId());
        assertEquals(HeadSoccer.COINS_FOR_WIN, game.getActiveProfile().getCoins());
        assertEquals(1, match.getScoreBoard().getScorePlayer1());
    }

    @Test
    public void shouldEndWithTheScorerAsWinnerWhenPlayer2ScoresInSuddenDeath() throws DOPOSoccerException {
        Match match = enterSuddenDeath();
        match.registerGoal(2);
        game.updateMatchLogic(0f);

        assertTrue(game.isMatchOver());
        assertEquals(2, game.getWinnerId());
        assertEquals(HeadSoccer.COINS_FOR_LOSS, game.getActiveProfile().getCoins());
    }

    @Test
    public void shouldEndNormallyWhenSomeoneIsWinningAtTimeUp() throws DOPOSoccerException {
        Match match = createTimeMatch();
        match.registerGoal(2);
        // La celebración del gol congela el reloj; después se agota el minuto.
        game.updateMatchLogic(Match.GOAL_CELEBRATION_TIME);
        runOutTheClock();

        assertTrue(game.isMatchOver());
        assertFalse(game.isSuddenDeath());
        assertEquals(2, game.getWinnerId());
        assertEquals(HeadSoccer.COINS_FOR_LOSS, game.getActiveProfile().getCoins());
    }

    @Test
    public void shouldNeverEnterSuddenDeathInGoalMatches() throws DOPOSoccerException {
        game.createNewMatch(HeadSoccer.MODALITY_PVP, null, HeadSoccer.MATCH_BY_GOALS, 3,
                "Andrés", "Colombia", "Steeven", "Corea del Sur", HeadSoccer.DEFAULT_STADIUM);
        for (int second = 0; second < 200; second++) {
            game.updateMatchLogic(1f);
        }
        assertFalse(game.isSuddenDeath());
        assertFalse(game.isMatchOver());

        Match match = game.getCurrentMatch();
        match.registerGoal(1);
        match.registerGoal(2);
        assertFalse(game.isSuddenDeath());
        assertFalse(game.isMatchOver());
    }

    @Test
    public void shouldFreezeTheGameDuringTheAnnouncement() throws DOPOSoccerException {
        Match match = createTimeMatch();
        runOutTheClock();
        assertTrue(game.isSuddenDeath());
        assertEquals("Empieza el anuncio", 0f, game.getSuddenDeathAnnounceProgress(), EPSILON);
        assertEquals(Match.SUDDEN_DEATH_ANNOUNCE_TIME, match.getSuddenDeathAnnounceRemaining(), EPSILON);

        float ballY = match.getBall().getPosY();
        float power = game.getPlayerPower(1);
        float half = Match.SUDDEN_DEATH_ANNOUNCE_TIME / 2;
        game.updateMatchLogic(half);
        assertEquals(0.5f, game.getSuddenDeathAnnounceProgress(), EPSILON);
        assertEquals("El balón no cae durante el anuncio", ballY, match.getBall().getPosY(), EPSILON);
        assertEquals("La barra no carga durante el anuncio", power, game.getPlayerPower(1), EPSILON);

        game.updateMatchLogic(half - 0.01f);
        assertTrue(game.getSuddenDeathAnnounceProgress() > 0.99f);
        game.updateMatchLogic(0.01f);
        assertEquals(0f, game.getSuddenDeathAnnounceProgress(), EPSILON);

        // Terminado el anuncio, el partido sigue en juego: el balón vuelve a caer.
        game.updateMatchLogic(0.1f);
        assertFalse(game.isMatchOver());
        assertTrue(game.isSuddenDeath());
        assertTrue("El balón cae", match.getBall().getPosY() > ballY);
    }

    @Test
    public void shouldNotAdvanceTheAnnouncementWhilePaused() throws DOPOSoccerException {
        createTimeMatch();
        runOutTheClock();
        game.pauseMatch();
        game.updateMatchLogic(1f);
        assertEquals(0f, game.getSuddenDeathAnnounceProgress(), EPSILON);
        assertEquals(Match.SUDDEN_DEATH_ANNOUNCE_TIME,
                game.getCurrentMatch().getSuddenDeathAnnounceRemaining(), EPSILON);
    }

    @Test
    public void shouldAllowSurrenderDuringSuddenDeath() throws DOPOSoccerException {
        enterSuddenDeath();
        game.surrender(1);

        assertTrue(game.isMatchOver());
        assertEquals(2, game.getWinnerId());
        assertEquals(HeadSoccer.COINS_FOR_LOSS, game.getActiveProfile().getCoins());
    }

    @Test
    public void shouldNotLetTheClockEndTheMatchDuringSuddenDeath() throws DOPOSoccerException {
        enterSuddenDeath();
        for (int second = 0; second < 120; second++) {
            game.updateMatchLogic(1f);
        }
        assertFalse(game.isMatchOver());
        assertTrue(game.isSuddenDeath());
        assertEquals(HeadSoccer.NO_WINNER, game.getWinnerId());
        assertEquals("00:00", game.getFormattedTime());
    }
}
