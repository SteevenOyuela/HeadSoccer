package test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import domain.HeadSoccer;
import org.junit.Test;
import presentation.MatchSetup;

/**
 * Pruebas de la lógica sin Swing de los detalles del partido: las copias inmutables de
 * {@link MatchSetup} y que la configuración elegida crea un partido válido.
 */
public class HeadSoccerMatchSettingsTest {

    private static MatchSetup baseSetup(String matchType) {
        return new MatchSetup(HeadSoccer.MODALITY_PVP, null, matchType,
                "Ana", "Colombia", "PibeValderrama", "Beto", "Alemania", "RigobertoUran");
    }

    // ---------- MatchSetup ----------

    @Test
    public void setupShouldStartWithTheDefaultsOfTheMenuType() {
        MatchSetup byTime = baseSetup(HeadSoccer.MATCH_BY_TIME);
        assertEquals(HeadSoccer.DEFAULT_MATCH_MINUTES, byTime.getTargetValue());
        assertEquals(HeadSoccer.DEFAULT_BALL_TYPE, byTime.getBallType());
        assertNull(byTime.getStadiumName());
        assertEquals(HeadSoccer.DEFAULT_GOAL_LIMIT, baseSetup(HeadSoccer.MATCH_BY_GOALS).getTargetValue());
    }

    @Test
    public void setupCopiesShouldNotChangeTheOriginal() {
        MatchSetup original = baseSetup(HeadSoccer.MATCH_BY_TIME);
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
        MatchSetup setup = baseSetup(HeadSoccer.MATCH_BY_TIME).withStadium(HeadSoccer.DEFAULT_STADIUM)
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
}
