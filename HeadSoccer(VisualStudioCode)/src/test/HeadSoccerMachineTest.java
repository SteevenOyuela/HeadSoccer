package test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import domain.Ball;
import domain.ClumsyBrain;
import domain.DOPOSoccerException;
import domain.DefensiveBrain;
import domain.ExpertBrain;
import domain.HeadSoccer;
import domain.MachineBrain;
import domain.Match;
import domain.OffensiveBrain;
import domain.Player;
import domain.Stadium;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.Test;

/**
 * Máquina en Jugador vs Máquina: un cerebro por perfil (Torpe, Ofensiva, Defensiva y Experta),
 * que solo actúa con el partido en juego y solo hace lo que haría un jugador con teclado.
 */
public class HeadSoccerMachineTest {

    private static final float DT = 1f / 60f;
    private static final long SEED = 42L;
    /**
     * Distancia desde el borde izquierdo de la cancha a la que se deja el balón dentro del campo
     * del J1 (entre el J1 y su arco, el izquierdo). Es x = 144, el espejo del x = 880 que se usaba con los lados al revés.
     */
    private static final float BALL_IN_PLAYER1_FIELD_OFFSET = 104f;
    private static final float BALL_DROP_Y = 400f;

    private static HeadSoccer machineGame(String profile, long seed) throws DOPOSoccerException {
        HeadSoccer game = new HeadSoccer(new Random(seed));
        game.createNewMatch(HeadSoccer.MODALITY_PVM, profile, HeadSoccer.MATCH_BY_TIME, 1,
                "Ana", "Colombia", "PibeValderrama", null, null, null,
                HeadSoccer.DEFAULT_STADIUM, HeadSoccer.DEFAULT_BALL_TYPE);
        return game;
    }

    private static void advance(HeadSoccer game, float seconds) {
        for (float t = 0; t < seconds; t += DT) {
            game.updateMatchLogic(DT);
        }
    }

    private static Player machine(HeadSoccer game) {
        return game.getCurrentMatch().getPlayer(Match.MACHINE_PLAYER_ID);
    }

    private static float centerX(Player player) {
        return player.getPosX() + player.getWidth() / 2;
    }

    private static float distanceToBall(HeadSoccer game) {
        return Math.abs(game.getCurrentMatch().getBall().getPosX() - centerX(machine(game)));
    }

    /** x de la línea del arco derecho (el que defiende la máquina). */
    private static float machineGoalX(HeadSoccer game) {
        Rectangle field = game.getCurrentMatch().getStadium().getLimitesCancha();
        return field.x + field.width - Stadium.GOAL_WIDTH;
    }

    /** @return distancia en x desde el arco de la máquina hasta su centro (positiva hacia el campo) */
    private static float machineDepth(HeadSoccer game) {
        return machineGoalX(game) - centerX(machine(game));
    }

    /** x del balón dentro del campo del J1 (ver {@link #BALL_IN_PLAYER1_FIELD_OFFSET}). */
    private static float ballInPlayer1FieldX(HeadSoccer game) {
        return game.getCurrentMatch().getStadium().getLimitesCancha().x + BALL_IN_PLAYER1_FIELD_OFFSET;
    }

    // ---------- Fábrica y modalidades ----------

    @Test
    public void shouldCreateTheBrainOfEachProfile() throws DOPOSoccerException {
        Class<?>[] expected = { ClumsyBrain.class, OffensiveBrain.class, DefensiveBrain.class, ExpertBrain.class };
        assertEquals(HeadSoccer.AI_PROFILES.length, expected.length);
        for (int i = 0; i < HeadSoccer.AI_PROFILES.length; i++) {
            HeadSoccer game = machineGame(HeadSoccer.AI_PROFILES[i], SEED);
            MachineBrain brain = game.getCurrentMatch().getMachineBrain();
            assertEquals(expected[i], brain.getClass());
            assertEquals(HeadSoccer.AI_PROFILES[i], brain.getProfileName());
            assertEquals(HeadSoccer.AI_PROFILES[i], game.getMachineProfile());
        }
    }

    @Test
    public void shouldRejectUnknownProfiles() throws DOPOSoccerException {
        try {
            machineGame("Suicida", SEED);
            fail("Se esperaba INVALID_AI_PROFILE");
        } catch (DOPOSoccerException e) {
            assertEquals(DOPOSoccerException.INVALID_AI_PROFILE, e.getMessage());
        }
        try {
            HeadSoccer.createMachineBrain("Suicida", new Random(SEED));
            fail("Se esperaba INVALID_AI_PROFILE");
        } catch (DOPOSoccerException e) {
            assertEquals(DOPOSoccerException.INVALID_AI_PROFILE, e.getMessage());
        }
    }

    @Test
    public void shouldGiveTheExpertTheFastestReactionAndBestAim() {
        float[] reactions = { ClumsyBrain.MIN_REACTION_TIME, OffensiveBrain.REACTION_TIME, DefensiveBrain.REACTION_TIME };
        float[] errors = { OffensiveBrain.AIM_ERROR, DefensiveBrain.AIM_ERROR };
        for (float reaction : reactions) {
            assertTrue(ExpertBrain.REACTION_TIME < reaction);
        }
        for (float error : errors) {
            assertTrue(ExpertBrain.AIM_ERROR < error);
        }
    }

    @Test
    public void shouldHaveNoBrainNorMoveAloneBetweenTwoPlayers() throws DOPOSoccerException {
        HeadSoccer game = new HeadSoccer(new Random(SEED));
        game.createNewMatch(HeadSoccer.MODALITY_PVP, HeadSoccer.MATCH_BY_TIME, HeadSoccer.DEFAULT_STADIUM);
        game.updateMatchLogic(DT);
        Rectangle start = game.getPlayerBounds(2);

        advance(game, 2f);

        assertNull(game.getCurrentMatch().getMachineBrain());
        assertNull(game.getMachineProfile());
        assertEquals(start, game.getPlayerBounds(2));
    }

    @Test
    public void shouldHaveNoProfileWithoutAMatch() {
        assertNull(new HeadSoccer().getMachineProfile());
    }

    // ---------- Cuándo actúa ----------

    @Test
    public void shouldNotActWhilePaused() throws DOPOSoccerException {
        HeadSoccer game = machineGame(OffensiveBrain.PROFILE, SEED);
        advance(game, 0.5f);
        game.pauseMatch();
        MachineBrain brain = game.getCurrentMatch().getMachineBrain();
        int decisions = brain.getDecisionCount();
        Rectangle bounds = game.getPlayerBounds(2);

        advance(game, 1f);

        assertEquals(decisions, brain.getDecisionCount());
        assertEquals(bounds, game.getPlayerBounds(2));
    }

    @Test
    public void shouldNotActDuringTheGoalCelebration() throws DOPOSoccerException {
        HeadSoccer game = machineGame(OffensiveBrain.PROFILE, SEED);
        advance(game, 0.5f);
        game.getCurrentMatch().registerGoal(1);
        MachineBrain brain = game.getCurrentMatch().getMachineBrain();
        int decisions = brain.getDecisionCount();
        Rectangle bounds = game.getPlayerBounds(2);

        advance(game, Match.GOAL_CELEBRATION_TIME * 0.8f);

        assertEquals(decisions, brain.getDecisionCount());
        assertEquals(bounds, game.getPlayerBounds(2));
        advance(game, 0.5f);
        assertTrue("Después de la celebración vuelve a decidir", brain.getDecisionCount() > decisions);
    }

    @Test
    public void shouldNotActAfterTheMatchEnds() throws DOPOSoccerException {
        HeadSoccer game = machineGame(OffensiveBrain.PROFILE, SEED);
        advance(game, 0.5f);
        game.surrender(1);
        MachineBrain brain = game.getCurrentMatch().getMachineBrain();
        int decisions = brain.getDecisionCount();

        advance(game, 1f);

        assertEquals(decisions, brain.getDecisionCount());
    }

    // ---------- Ofensiva ----------

    @Test
    public void shouldMakeTheOffensiveGoForTheBall() throws DOPOSoccerException {
        HeadSoccer game = machineGame(OffensiveBrain.PROFILE, SEED);
        game.updateMatchLogic(DT);
        float start = distanceToBall(game);

        advance(game, 1.5f);

        assertTrue("Se acercó al balón: " + start + " → " + distanceToBall(game), distanceToBall(game) < start / 2);
    }

    @Test
    public void shouldMakeTheOffensiveKickTowardTheRivalGoal() throws DOPOSoccerException {
        HeadSoccer game = machineGame(OffensiveBrain.PROFILE, SEED);
        Player machine = machine(game);
        Ball ball = game.getCurrentMatch().getBall();
        boolean kickedLeft = false;
        for (float t = 0; t < 5f && !kickedLeft; t += DT) {
            boolean wasKicking = machine.isKicking();
            game.updateMatchLogic(DT);
            if (!wasKicking && machine.isKicking() && ball.getLastTouchPlayerId() == Match.MACHINE_PLAYER_ID) {
                kickedLeft = ball.getVelocityX() < 0;
            }
        }
        assertTrue("La Ofensiva patea el balón hacia la izquierda (arco del J1)", kickedLeft);
    }

    @Test
    public void shouldMakeTheOffensiveActivateItsPowerAsSoonAsItIsFull() throws DOPOSoccerException {
        // No depende de cuándo se llena (los goles recibidos suman +25): en el cuadro siguiente a
        // llenarse, la barra ya volvió a 0.
        HeadSoccer game = machineGame(OffensiveBrain.PROFILE, SEED);
        boolean activated = false;
        for (float t = 0; t < 20f && !activated; t += DT) {
            boolean wasFull = game.isPlayerPowerReady(2);
            game.updateMatchLogic(DT);
            if (wasFull) {
                assertTrue("La barra se vació al activar el poder", game.getPlayerPower(2) < 10f);
                activated = true;
            }
        }
        assertTrue(activated);
    }

    // ---------- Defensiva ----------

    @Test
    public void shouldKeepTheDefensiveInsideItsZoneWhenTheBallIsInTheRivalField() throws DOPOSoccerException {
        HeadSoccer game = machineGame(DefensiveBrain.PROFILE, SEED);
        game.getCurrentMatch().getBall().resetPosition(ballInPlayer1FieldX(game), BALL_DROP_Y);
        float limit = DefensiveBrain.zoneDepth(game.getCurrentMatch());

        for (float t = 0; t < 4f; t += DT) {
            game.updateMatchLogic(DT);
            assertTrue("La Defensiva no sale de su zona", machineDepth(game) <= limit);
        }
    }

    @Test
    public void shouldMakeTheDefensiveSaveItsPowerWhileTheBallIsFar() throws DOPOSoccerException {
        HeadSoccer game = machineGame(DefensiveBrain.PROFILE, SEED);
        advance(game, 9.5f);
        game.getCurrentMatch().getBall().resetPosition(ballInPlayer1FieldX(game), BALL_DROP_Y);

        advance(game, 1f);

        assertTrue("Guarda el poder para el despeje", game.isPlayerPowerReady(2));
        assertFalse(game.playerHasAura(2));
    }

    // ---------- Experta ----------

    @Test
    public void shouldMakeTheExpertAttackWhenLosing() throws DOPOSoccerException {
        HeadSoccer game = machineGame(ExpertBrain.PROFILE, SEED);
        Match match = game.getCurrentMatch();
        match.getScoreBoard().addGoal(1);
        match.getBall().resetPosition(ballInPlayer1FieldX(game), BALL_DROP_Y);
        float limit = DefensiveBrain.zoneDepth(match);

        advance(game, 1.5f);

        ExpertBrain brain = (ExpertBrain) match.getMachineBrain();
        assertEquals(ExpertBrain.MODE_OFFENSIVE, brain.getMode());
        assertTrue("Perdiendo, sube a buscar el balón", machineDepth(game) > limit);
    }

    @Test
    public void shouldMakeTheExpertDefendWhenWinningWithLittleTime() throws DOPOSoccerException {
        HeadSoccer game = machineGame(ExpertBrain.PROFILE, SEED);
        Match match = game.getCurrentMatch();
        match.getScoreBoard().addGoal(2);
        match.getTimer().tick(match.getTimer().getDuration() - ExpertBrain.LOW_TIME_SECONDS / 2f);
        match.getBall().resetPosition(ballInPlayer1FieldX(game), BALL_DROP_Y);
        float limit = DefensiveBrain.zoneDepth(match);

        for (float t = 0; t < 3f; t += DT) {
            game.updateMatchLogic(DT);
            assertTrue("Ganando al final, se queda en su zona", machineDepth(game) <= limit);
        }
        assertEquals(ExpertBrain.MODE_DEFENSIVE, ((ExpertBrain) match.getMachineBrain()).getMode());
    }

    @Test
    public void shouldMakeTheExpertDefendWhenTheRivalIsOneGoalAway() throws DOPOSoccerException {
        HeadSoccer game = new HeadSoccer(new Random(SEED));
        game.createNewMatch(HeadSoccer.MODALITY_PVM, ExpertBrain.PROFILE, HeadSoccer.MATCH_BY_GOALS, 3,
                "Ana", "Colombia", "PibeValderrama", null, null, null,
                HeadSoccer.DEFAULT_STADIUM, HeadSoccer.DEFAULT_BALL_TYPE);
        Match match = game.getCurrentMatch();
        // 2 - 2 a 3 goles: al J1 le falta uno para ganar (ir ganando así es imposible).
        match.getScoreBoard().addGoal(2);
        match.getScoreBoard().addGoal(2);
        match.getScoreBoard().addGoal(1);
        match.getScoreBoard().addGoal(1);
        match.getBall().resetPosition(ballInPlayer1FieldX(game), BALL_DROP_Y);

        advance(game, 0.5f);

        assertEquals(ExpertBrain.MODE_DEFENSIVE, ((ExpertBrain) match.getMachineBrain()).getMode());
    }

    @Test
    public void shouldMakeTheExpertAttackWhenTiedAndTheBallIsInTheRivalHalf() throws DOPOSoccerException {
        HeadSoccer game = machineGame(ExpertBrain.PROFILE, SEED);
        Match match = game.getCurrentMatch();
        match.getBall().resetPosition(ballInPlayer1FieldX(game), BALL_DROP_Y);

        advance(game, 0.3f);

        assertEquals(ExpertBrain.MODE_OFFENSIVE, ((ExpertBrain) match.getMachineBrain()).getMode());
    }

    // ---------- Torpe ----------

    private static List<Float> clumsyTrace(long seed) throws DOPOSoccerException {
        HeadSoccer game = machineGame(ClumsyBrain.PROFILE, seed);
        List<Float> trace = new ArrayList<>();
        for (float t = 0; t < 5f; t += DT) {
            game.updateMatchLogic(DT);
            trace.add(machine(game).getPosX());
            trace.add(machine(game).getPosY());
        }
        return trace;
    }

    @Test
    public void shouldRepeatTheClumsySequenceWithTheSameSeed() throws DOPOSoccerException {
        assertEquals(clumsyTrace(SEED), clumsyTrace(SEED));
    }

    @Test
    public void shouldChangeTheClumsySequenceWithAnotherSeed() throws DOPOSoccerException {
        assertNotEquals(clumsyTrace(SEED), clumsyTrace(SEED + 1));
    }

    @Test
    public void shouldMakeTheClumsyMove() throws DOPOSoccerException {
        HeadSoccer game = machineGame(ClumsyBrain.PROFILE, SEED);
        game.updateMatchLogic(DT);
        float startX = machine(game).getPosX();
        float maxShift = 0;
        for (float t = 0; t < 5f; t += DT) {
            game.updateMatchLogic(DT);
            maxShift = Math.max(maxShift, Math.abs(machine(game).getPosX() - startX));
        }
        assertTrue("La Torpe se mueve por su cuenta", maxShift > 0);
    }

    // ---------- Patada compartida ----------

    @Test
    public void shouldKickTheSameWayFromTheMatchAndFromTheFacade() throws DOPOSoccerException {
        HeadSoccer game = new HeadSoccer(new Random(SEED));
        game.createNewMatch(HeadSoccer.MODALITY_PVP, HeadSoccer.MATCH_BY_TIME, HeadSoccer.DEFAULT_STADIUM);
        Match match = game.getCurrentMatch();
        Player kicker = match.getPlayer(1);
        Player rival = match.getPlayer(2);
        // El rival pegado delante del J1 (que mira a la derecha): la patada le hace daño.
        rival.resetPosition(kicker.getPosX() + kicker.getWidth() + 4, kicker.getPosY());
        int health = rival.getCharacter().getCurrentHealth();
        int sequence = match.getLastHitSequence();

        int damage = match.kickBy(1);

        assertTrue(damage > 0);
        assertEquals(health - damage, rival.getCharacter().getCurrentHealth());
        assertEquals(sequence + 1, match.getLastHitSequence());
        assertEquals(Match.HIT_KICK, match.getLastHitKind());
    }
}
