package test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import domain.DOPOSoccerException;
import domain.DefensiveBrain;
import domain.HeadSoccer;
import domain.Match;
import domain.OffensiveBrain;
import domain.Player;
import domain.Stadium;
import java.awt.Rectangle;
import java.util.Random;
import org.junit.Test;

/**
 * Lados de la cancha: el J1 (usuario) juega a la IZQUIERDA, defiende el arco izquierdo y ataca el
 * derecho; el J2 (o la máquina) juega a la derecha. Todo sale de {@link Match#isLeftSide}.
 * Los goles de cada arco están en {@code HeadSoccerCycle3Test} y el Empuje en
 * {@code HeadSoccerEffectTest}.
 */
public class HeadSoccerSideTest {

    private static final float DT = 1f / 60f;
    private static final long SEED = 42L;

    private static HeadSoccer pvpGame() throws DOPOSoccerException {
        HeadSoccer game = new HeadSoccer();
        game.createNewMatch(HeadSoccer.MODALITY_PVP, HeadSoccer.MATCH_BY_TIME, HeadSoccer.DEFAULT_STADIUM);
        return game;
    }

    private static HeadSoccer machineGame(String profile) throws DOPOSoccerException {
        HeadSoccer game = new HeadSoccer(new Random(SEED));
        game.createNewMatch(HeadSoccer.MODALITY_PVM, profile, HeadSoccer.MATCH_BY_TIME, 1,
                "Ana", "Colombia", "PibeValderrama", null, null, null,
                HeadSoccer.DEFAULT_STADIUM, HeadSoccer.DEFAULT_BALL_TYPE);
        return game;
    }

    private static float centerX(Player player) {
        return player.getPosX() + player.getWidth() / 2;
    }

    /** El J1 a la izquierda mirando a la derecha; el J2 a la derecha mirando a la izquierda. */
    private static void assertPlayersOnTheirSides(HeadSoccer game) {
        Rectangle field = game.getStadiumBounds();
        assertTrue("El J1 está a la izquierda", game.getPlayerBounds(1).getCenterX() < field.getCenterX());
        assertTrue("El J2 está a la derecha", game.getPlayerBounds(2).getCenterX() > field.getCenterX());
        assertTrue("El J1 mira hacia el centro (derecha)", game.isPlayerFacingRight(1));
        assertFalse("El J2 mira hacia el centro (izquierda)", game.isPlayerFacingRight(2));
    }

    /** Pone a cada jugador en el lado del otro, mirando hacia afuera. */
    private static void swapPlayers(Match match) throws DOPOSoccerException {
        Rectangle field = match.getStadium().getLimitesCancha();
        Player p1 = match.getPlayer(1);
        Player p2 = match.getPlayer(2);
        p1.resetPosition(field.x + field.width - 200, p1.getPosY());
        p2.resetPosition(field.x + 200, p2.getPosY());
        p1.move(1);
        p2.move(-1);
        assertTrue(p1.isFacingRight());
        assertFalse(p2.isFacingRight());
    }

    @Test
    public void shouldDecideTheSidesInASinglePlace() {
        assertTrue(Match.isLeftSide(1));
        assertFalse(Match.isLeftSide(2));
        assertEquals(1, Match.attackDirection(1));
        assertEquals(-1, Match.attackDirection(2));
        assertEquals(Match.isLeftSide(1), HeadSoccer.isLeftSide(1));
        assertEquals(Match.isLeftSide(2), HeadSoccer.isLeftSide(2));
        assertEquals(2, Match.rivalId(1));
        assertEquals(1, Match.rivalId(2));
    }

    @Test
    public void shouldStartPlayerOneOnTheLeftAndPlayerTwoOnTheRightFacingTheCenter() throws DOPOSoccerException {
        assertPlayersOnTheirSides(pvpGame());
        assertPlayersOnTheirSides(machineGame(OffensiveBrain.PROFILE));
    }

    @Test
    public void shouldPutEachPlayerBackOnItsSideAfterAGoal() throws DOPOSoccerException {
        HeadSoccer game = pvpGame();
        Match match = game.getCurrentMatch();
        swapPlayers(match);

        match.registerGoal(1);

        assertPlayersOnTheirSides(game);
    }

    @Test
    public void shouldKickOffFromEachSideWhenSuddenDeathStarts() throws DOPOSoccerException {
        HeadSoccer game = pvpGame();
        Match match = game.getCurrentMatch();
        for (int second = 0; second < 59; second++) {
            game.updateMatchLogic(1f);
        }
        swapPlayers(match);

        game.updateMatchLogic(1f);

        assertTrue(game.isSuddenDeath());
        assertPlayersOnTheirSides(game);
    }

    @Test
    public void shouldMakeTheOffensiveMachineAdvanceToTheLeft() throws DOPOSoccerException {
        HeadSoccer game = machineGame(OffensiveBrain.PROFILE);
        Player machine = game.getCurrentMatch().getPlayer(Match.MACHINE_PLAYER_ID);
        game.updateMatchLogic(DT);
        float startX = centerX(machine);
        float minX = startX;

        for (float t = 0; t < 1.5f; t += DT) {
            game.updateMatchLogic(DT);
            minX = Math.min(minX, centerX(machine));
        }

        assertTrue("La Ofensiva sale a buscar el balón hacia la izquierda: " + startX + " → " + minX,
                minX < startX - 100);
    }

    @Test
    public void shouldKeepTheDefensiveMachineNearTheRightGoal() throws DOPOSoccerException {
        HeadSoccer game = machineGame(DefensiveBrain.PROFILE);
        Match match = game.getCurrentMatch();
        Player machine = match.getPlayer(Match.MACHINE_PLAYER_ID);
        Rectangle field = match.getStadium().getLimitesCancha();
        float rightGoalX = field.x + field.width - Stadium.GOAL_WIDTH;
        float zone = DefensiveBrain.zoneDepth(match);

        for (float t = 0; t < 5f; t += DT) {
            game.updateMatchLogic(DT);
            assertTrue("La Defensiva se queda en la mitad derecha", centerX(machine) > field.getCenterX());
            assertTrue("Y dentro de su zona, junto al arco derecho", rightGoalX - centerX(machine) <= zone);
        }
    }
}
