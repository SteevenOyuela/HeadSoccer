package test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import domain.Ball;
import domain.Character;
import domain.DOPOSoccerException;
import domain.HeadSoccer;
import domain.Match;
import domain.Player;
import domain.PlayerStats;
import domain.Soccer;
import domain.Stadium;
import java.awt.Rectangle;
import org.junit.Before;
import org.junit.Test;

/**
 * Barra de poder, activación y aura (enunciado: Personajes y poderes, reglas 1 a 4 y 7).
 */
public class HeadSoccerPowerTest {

    private static final float STEP = 0.05f;
    private static final float DT = 0.016f;
    private static final float DELTA = 0.01f;

    private HeadSoccer game;
    private Rectangle field;
    private float groundY;

    @Before
    public void setUp() throws DOPOSoccerException {
        game = new HeadSoccer();
        game.createNewMatch(HeadSoccer.MODALITY_PVP, HeadSoccer.MATCH_BY_TIME, HeadSoccer.DEFAULT_STADIUM);
        field = new Stadium("Prueba", 0.85f).getLimitesCancha();
        groundY = field.y + field.height;
    }

    /** Avanza el partido {@code seconds} segundos en pasos pequeños. */
    private void advance(HeadSoccer target, float seconds) {
        int steps = Math.round(seconds / STEP);
        for (int i = 0; i < steps; i++) {
            target.updateMatchLogic(STEP);
        }
    }

    private Player player(int id) {
        return game.getCurrentMatch().getPlayer(id);
    }

    /** Jugador suelto, apoyado en el suelo; el 2 mira a la derecha y el 1 a la izquierda. */
    private Player playerOnGround(int id, float x) {
        Player player = new Player(id, new Character("Tester", "Colombia", new PlayerStats(), null), x,
                groundY - Player.BASE_HEIGHT);
        player.updatePhysics(DT, Match.GRAVITY, groundY, field.x, field.x + field.width);
        return player;
    }

    /** Jugador con la barra llena y el poder activado (con aura). */
    private Player playerWithAura(int id, float x) throws DOPOSoccerException {
        Player player = playerOnGround(id, x);
        player.addPowerBonus(Player.MAX_POWER);
        player.activatePower();
        return player;
    }

    /** Balón quieto delante del pie del jugador 2 (que mira a la derecha) en {@code x}. */
    private static Soccer ballAtFootOf(float playerX, float groundY) {
        Soccer ball = new Soccer();
        ball.resetPosition(playerX + Player.BASE_WIDTH + Soccer.RADIUS, groundY - Soccer.RADIUS);
        return ball;
    }

    // ---------- R1: carga ----------

    @Test
    public void shouldStartTheMatchWithEmptyPowerBars() {
        assertEquals(0f, game.getPlayerPower(1), DELTA);
        assertEquals(0f, game.getPlayerPower(2), DELTA);
        assertFalse(game.isPlayerPowerReady(1));
        assertFalse(game.playerHasAura(1));
    }

    @Test
    public void shouldFillThePowerBarInTenSecondsAndStopAtTheTop() {
        advance(game, 5f);
        assertEquals(50f, game.getPlayerPower(1), DELTA);
        assertEquals(50f, game.getPlayerPower(2), DELTA);

        advance(game, 5f);
        assertEquals(100f, game.getPlayerPower(1), DELTA);
        assertTrue(game.isPlayerPowerReady(1));
        assertTrue(game.isPlayerPowerReady(2));

        advance(game, 5f);
        assertEquals(100f, game.getPlayerPower(1), DELTA);
    }

    @Test
    public void shouldNotChargeWhilePaused() {
        game.pauseMatch();
        advance(game, 5f);
        assertEquals(0f, game.getPlayerPower(1), DELTA);
    }

    @Test
    public void shouldNotChargeDuringTheGoalCelebration() {
        game.getCurrentMatch().registerGoal(1);
        float conceded = game.getPlayerPower(2);
        advance(game, Match.GOAL_CELEBRATION_TIME * 0.9f);

        assertEquals(0f, game.getPlayerPower(1), DELTA);
        assertEquals(conceded, game.getPlayerPower(2), DELTA);
    }

    @Test
    public void shouldKeepChargingWhileStunned() {
        player(1).getCharacter().applyStun(Character.STUN_DURATION);
        advance(game, 2f);
        assertTrue(player(1).getCharacter().isStunned());
        assertEquals(20f, game.getPlayerPower(1), DELTA);
    }

    // ---------- R2: bono al recibir un gol ----------

    @Test
    public void shouldGiveAQuarterOfTheBarToThePlayerWhoConcedesAGoal() {
        game.getCurrentMatch().registerGoal(1);

        assertEquals("El que recibió el gol", 25f, game.getPlayerPower(2), DELTA);
        assertEquals("El que anotó no recibe bono", 0f, game.getPlayerPower(1), DELTA);
    }

    @Test
    public void shouldCapTheGoalBonusAtOneHundred() {
        advance(game, 9f);
        game.getCurrentMatch().registerGoal(2);

        assertEquals(100f, game.getPlayerPower(1), DELTA);
        assertTrue(game.isPlayerPowerReady(1));
    }

    // ---------- R3, R5 y R7: activación ----------

    @Test
    public void shouldRejectActivationWhenTheBarIsNotFull() {
        advance(game, 5f);
        try {
            game.activatePower(1);
            fail("Con la barra a medias no se puede activar el poder");
        } catch (DOPOSoccerException e) {
            assertEquals(DOPOSoccerException.POWER_NOT_READY, e.getMessage());
        }
        assertFalse(game.playerHasAura(1));
    }

    @Test
    public void shouldEmptyTheBarGiveAuraAndKeepRecharging() throws DOPOSoccerException {
        advance(game, 10f);
        game.activatePower(1);

        assertEquals(0f, game.getPlayerPower(1), DELTA);
        assertTrue(game.playerHasAura(1));
        assertFalse(game.playerHasAura(2));

        advance(game, 3f);
        assertEquals(30f, game.getPlayerPower(1), DELTA);
        assertTrue("El aura no tiene límite de tiempo", game.playerHasAura(1));
    }

    @Test
    public void shouldRejectASecondPowerWhileTheAuraIsActive() throws DOPOSoccerException {
        advance(game, 10f);
        game.activatePower(1);
        advance(game, 10f);
        assertTrue(game.isPlayerPowerReady(1));

        try {
            game.activatePower(1);
            fail("Con aura no se puede activar otro poder");
        } catch (DOPOSoccerException e) {
            assertEquals(DOPOSoccerException.POWER_ALREADY_ACTIVE, e.getMessage());
        }
        assertEquals("La barra sigue llena", 100f, game.getPlayerPower(1), DELTA);
    }

    @Test
    public void shouldRejectActivationWhileStunned() {
        advance(game, 10f);
        player(1).getCharacter().applyStun(Character.STUN_DURATION);
        try {
            game.activatePower(1);
            fail("Aturdido no puede activar el poder");
        } catch (DOPOSoccerException e) {
            assertEquals(DOPOSoccerException.PLAYER_STUNNED, e.getMessage());
        }
        assertFalse(game.playerHasAura(1));
    }

    @Test
    public void shouldRejectActivationWhilePaused() {
        advance(game, 10f);
        game.pauseMatch();
        try {
            game.activatePower(1);
            fail("En pausa no se puede activar el poder");
        } catch (DOPOSoccerException e) {
            assertEquals(DOPOSoccerException.MATCH_PAUSED, e.getMessage());
        }
    }

    // ---------- R4: el aura dura ----------

    @Test
    public void shouldKeepTheAuraAfterAGoalAndTheKickoff() throws DOPOSoccerException {
        advance(game, 10f);
        game.activatePower(1);
        game.activatePower(2);

        game.getCurrentMatch().registerGoal(1);
        game.getCurrentMatch().resetPlayers();
        game.getCurrentMatch().kickoff();

        assertTrue(game.playerHasAura(1));
        assertTrue(game.playerHasAura(2));
        assertEquals("El saque no vacía la barra", 25f, game.getPlayerPower(2), DELTA);
    }

    @Test
    public void shouldRemoveTheAuraWhenTheMatchEnds() throws DOPOSoccerException {
        advance(game, 10f);
        game.activatePower(1);
        game.activatePower(2);
        game.surrender(2);

        assertFalse(game.playerHasAura(1));
        assertFalse(game.playerHasAura(2));
    }

    // ---------- R6: tiro de poder ----------

    @Test
    public void shouldConsumeTheAuraAndMarkTheBallWhenKickingIt() throws DOPOSoccerException {
        Player kicker = playerWithAura(2, 400);
        Soccer ball = ballAtFootOf(400, groundY);

        kicker.kick(ball, null);

        assertFalse(kicker.hasAura());
        assertTrue(ball.hasPowerShot());
        assertEquals(2, ball.getPowerShotOwnerId());
        assertTrue("El balón sale impulsado como siempre", ball.getVelocityX() > 0);
    }

    @Test
    public void shouldConsumeTheAuraAndMarkTheBallWithAHeader() throws DOPOSoccerException {
        Player header = playerWithAura(1, 400);
        Soccer ball = new Soccer();
        float headCenterX = 400 + header.getWidth() / 2;
        ball.resetPosition(headCenterX, header.getPosY() - Soccer.RADIUS + 2);

        header.head(ball);

        assertFalse(header.hasAura());
        assertEquals(1, ball.getPowerShotOwnerId());
    }

    @Test
    public void shouldNotMarkTheBallWithoutAura() throws DOPOSoccerException {
        Player kicker = playerOnGround(2, 400);
        Soccer ball = ballAtFootOf(400, groundY);

        kicker.kick(ball, null);

        assertFalse(ball.hasPowerShot());
        assertEquals(0, ball.getPowerShotOwnerId());
    }

    @Test
    public void shouldKeepTheAuraWhenTheKickMissesTheBall() throws DOPOSoccerException {
        Player kicker = playerWithAura(2, 400);
        Soccer farBall = new Soccer();
        farBall.resetPosition(100, groundY - Soccer.RADIUS);

        kicker.kick(farBall, null);

        assertTrue(kicker.hasAura());
        assertFalse(farBall.hasPowerShot());
    }

    @Test
    public void shouldClearTheMarkWhenTheOtherPlayerTouchesTheBall() throws DOPOSoccerException {
        Player owner = playerWithAura(2, 400);
        Soccer ball = ballAtFootOf(400, groundY);
        owner.kick(ball, null);

        // El mismo dueño la vuelve a tocar: la marca sigue.
        ball.resetPosition(400 + owner.getWidth() / 2, owner.getPosY() - Soccer.RADIUS + 2);
        ball.markPowerShot(2, null);
        owner.head(ball);
        assertEquals(2, ball.getPowerShotOwnerId());

        // El rival la toca: la marca se borra.
        Player rival = playerOnGround(1, 600);
        ball.resetPosition(600 + rival.getWidth() / 2, rival.getPosY() - Soccer.RADIUS + 2);
        ball.markPowerShot(2, null);
        rival.head(ball);
        assertFalse(ball.hasPowerShot());
    }

    @Test
    public void shouldClearTheMarkAfterThreeSeconds() {
        Soccer ball = new Soccer();
        ball.markPowerShot(1, null);

        ball.updatePowerShot(Ball.POWER_SHOT_MAX_TIME - 0.1f);
        assertTrue(ball.hasPowerShot());
        ball.updatePowerShot(0.1f);
        assertFalse(ball.hasPowerShot());
    }

    @Test
    public void shouldClearTheMarkOnKickoff() {
        Soccer ball = new Soccer();
        ball.markPowerShot(1, null);
        ball.resetPosition(500, 200);
        assertFalse(ball.hasPowerShot());
    }

    @Test
    public void shouldClearTheMarkWhenAGoalIsScoredAndCountTheGoal() {
        game.getCurrentMatch().getBall().markPowerShot(1, null);
        assertTrue(game.isBallPowerShot());
        assertEquals(1, game.getBallPowerShotOwner());

        game.getCurrentMatch().registerGoal(1);

        assertFalse(game.isBallPowerShot());
        assertEquals(0, game.getBallPowerShotOwner());
        assertEquals(1, game.getCurrentMatch().getScoreBoard().getScorePlayer1());
    }

    @Test
    public void shouldExpireTheMarkDuringTheMatch() {
        game.getCurrentMatch().getBall().markPowerShot(2, null);
        advance(game, Ball.POWER_SHOT_MAX_TIME + 0.1f);
        assertFalse(game.isBallPowerShot());
    }

    // ---------- Máquina y fachada ----------

    @Test
    public void shouldLetTheMachineActivateItsPowerByItself() throws DOPOSoccerException {
        // La Ofensiva lo activa apenas se llena la barra (los demás perfiles lo usan cuando les conviene).
        HeadSoccer machineGame = new HeadSoccer(new java.util.Random(7));
        machineGame.createNewMatch(HeadSoccer.MODALITY_PVM, "Ofensiva", HeadSoccer.MATCH_BY_TIME, 1,
                "Ana", "Camerún", "PibeValderrama", null, null, null, HeadSoccer.DEFAULT_STADIUM, HeadSoccer.DEFAULT_BALL_TYPE);

        // La barra pasa de llena a 0 en cuanto se llena (los goles congelan la carga: se da margen).
        boolean activated = false;
        for (int i = 0; i < Math.round(20f / STEP) && !activated; i++) {
            boolean wasFull = machineGame.isPlayerPowerReady(2);
            machineGame.updateMatchLogic(STEP);
            activated |= wasFull && machineGame.getPlayerPower(2) < 10f;
        }

        assertTrue("La máquina activa sola su poder", activated);
        assertFalse("El jugador 1 lo activa con su tecla", machineGame.playerHasAura(1));
        assertTrue(machineGame.isPlayerPowerReady(1));
    }

    @Test
    public void shouldIgnoreKeyboardActivationForTheMachine() throws DOPOSoccerException {
        HeadSoccer machineGame = new HeadSoccer();
        machineGame.createNewMatch(HeadSoccer.MODALITY_PVM, "Torpe", HeadSoccer.MATCH_BY_TIME, 1,
                "Ana", "Camerún", "PibeValderrama", null, null, null, HeadSoccer.DEFAULT_STADIUM, HeadSoccer.DEFAULT_BALL_TYPE);
        machineGame.activatePower(2);
        assertFalse(machineGame.playerHasAura(2));
    }

    @Test
    public void shouldIgnoreActivationWithoutAMatch() throws DOPOSoccerException {
        HeadSoccer empty = new HeadSoccer();
        empty.activatePower(1);
        assertEquals(0f, empty.getPlayerPower(1), DELTA);
        assertFalse(empty.playerHasAura(1));
        assertFalse(empty.isBallPowerShot());
    }

    @Test
    public void shouldIncludeThePowerKeyInTheControls() {
        assertEquals("Ctrl derecho", player(1).getControls()[4]);
        assertEquals("Q", player(2).getControls()[4]);
    }
}
