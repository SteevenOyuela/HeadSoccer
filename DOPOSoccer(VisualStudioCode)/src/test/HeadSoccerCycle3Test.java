package test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import domain.Ball;
import domain.Basket;
import domain.Bomb;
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
 * Pruebas unitarias del Mini-Ciclo 3: balones polimórficos (Soccer, Basket, Bomb), patada,
 * cabeceo, goles y aturdimiento de 3 segundos.
 */
public class HeadSoccerCycle3Test {

    private static final float DT = 0.016f;
    private static final float DELTA = 0.001f;
    private static final float GROUND_FRICTION = 0.85f;

    private Stadium stadium;
    private Rectangle field;
    private float groundY;

    @Before
    public void setUp() {
        stadium = new Stadium("Prueba", GROUND_FRICTION);
        field = stadium.getLimitesCancha();
        groundY = field.y + field.height;
    }

    /** Deja caer el balón y devuelve su |velocityY| justo después del primer rebote en el suelo. */
    private float speedAfterFirstBounce(Ball ball) {
        ball.resetPosition((float) field.getCenterX(), field.y + 100);
        for (int i = 0; i < 1000; i++) {
            ball.updatePhysics(DT, Match.GRAVITY, GROUND_FRICTION);
            ball.checkCollision(field, stadium.getIzq(), stadium.getDer());
            if (ball.getVelocityY() < 0) {
                return Math.abs(ball.getVelocityY());
            }
        }
        fail("El balón nunca rebotó en el suelo");
        return 0;
    }

    private Player playerOnGround(int id, float x) throws DOPOSoccerException {
        Character character = new Character("Tester " + id, "Colombia", new PlayerStats(), null);
        Player player = new Player(id, character, x, groundY - Player.BASE_HEIGHT);
        player.updatePhysics(DT, Match.GRAVITY, groundY, field.x, field.x + field.width);
        return player;
    }

    @Test
    public void shouldBounceHigherWithBasketBallThanSoccerBall() {
        float soccerBounce = speedAfterFirstBounce(new Soccer());
        float basketBounce = speedAfterFirstBounce(new Basket());

        assertTrue("Basket debe rebotar más alto que Soccer", basketBounce > soccerBounce);
    }

    @Test
    public void shouldStunPlayerForExactlyThreeSecondsAndBlockActions() throws DOPOSoccerException {
        Player player = playerOnGround(1, 400);
        Character character = player.getCharacter();

        character.applyStun(3.0f);

        assertTrue(character.isStunned());
        assertEquals(3.0f, character.getStunTimeRemaining(), DELTA);
        try {
            player.move(1);
            fail("Un jugador aturdido no puede moverse");
        } catch (DOPOSoccerException e) {
            assertEquals(DOPOSoccerException.PLAYER_STUNNED, e.getMessage());
        }
        try {
            player.jump();
            fail("Un jugador aturdido no puede saltar");
        } catch (DOPOSoccerException e) {
            assertEquals(DOPOSoccerException.PLAYER_STUNNED, e.getMessage());
        }
        try {
            player.kick(new Soccer(), null);
            fail("Un jugador aturdido no puede patear");
        } catch (DOPOSoccerException e) {
            assertEquals(DOPOSoccerException.PLAYER_STUNNED, e.getMessage());
        }

        character.updateTimers(1.0f);
        character.updateTimers(1.0f);
        assertTrue("A los 2 s sigue aturdido", character.isStunned());
        character.updateTimers(1.0f);

        assertFalse(character.isStunned());
        assertEquals(0.0f, character.getStunTimeRemaining(), DELTA);
        player.move(1);
        assertEquals(character.getEffectiveSpeed(), player.getVelocityX(), DELTA);
    }

    @Test
    public void shouldExplodeBombBallAndStunNearbyPlayers() throws DOPOSoccerException {
        Bomb bomb = new Bomb();
        bomb.resetPosition(500, groundY - Bomb.RADIUS);
        bomb.iniciarTemporizador();
        Character near = new Character("Cerca", "Colombia", new PlayerStats(), null);
        Character far = new Character("Lejos", "Corea del Sur", new PlayerStats(), null);

        for (int i = 0; i < 9; i++) {
            bomb.updatePhysics(1.0f, Match.GRAVITY, GROUND_FRICTION);
            bomb.checkCollision(field, stadium.getIzq(), stadium.getDer());
        }
        assertFalse("Aún faltan segundos de mecha", bomb.hasExpired());
        bomb.updatePhysics(1.0f, Match.GRAVITY, GROUND_FRICTION);
        assertTrue(bomb.hasExpired());

        bomb.explotar(near, far, 500 + 60, 500 + Bomb.IMPACT_RADIUS + 50);

        assertTrue(near.isStunned());
        assertEquals(Character.STUN_DURATION, near.getStunTimeRemaining(), DELTA);
        assertFalse(far.isStunned());
        assertFalse("La mecha se apaga al explotar", bomb.hasExpired());
    }

    @Test
    public void shouldKickBallWithTheSameForceWhateverTheKickStat() throws DOPOSoccerException {
        float[] kickSpeed = new float[2];
        int[] kicks = { 1, 10 };
        for (int i = 0; i < kicks.length; i++) {
            Character character = new Character("Pateador", "Colombia", new PlayerStats(1, 1, kicks[i], 1), null);
            Player player = new Player(1, character, 400, groundY - Player.BASE_HEIGHT);
            player.updatePhysics(DT, Match.GRAVITY, groundY, field.x, field.x + field.width);
            Soccer ball = new Soccer();
            ball.resetPosition(400 + Player.BASE_WIDTH + Soccer.RADIUS, groundY - Soccer.RADIUS);

            player.kick(ball, null);

            kickSpeed[i] = ball.getVelocityX();
            assertTrue("El jugador 1 mira a la derecha y patea hacia allá", kickSpeed[i] > 0);
            assertTrue("La patada eleva el balón", ball.getVelocityY() < 0);
            assertEquals(1, ball.getLastTouchPlayerId());
        }
        // Kick solo cambia el daño al rival, no la fuerza con la que sale el balón.
        assertEquals(kickSpeed[0], kickSpeed[1], DELTA);
    }

    @Test
    public void shouldDamageButNotStunOpponentWhenKickedAtContactDistance() throws DOPOSoccerException {
        Player kicker = playerOnGround(1, 400);
        Player close = playerOnGround(2, 400 + Player.BASE_WIDTH + 4);
        Player distant = playerOnGround(2, 400 + Player.BASE_WIDTH + 200);

        kicker.kick(new Soccer(), distant);
        assertEquals(100, distant.getCharacter().getCurrentHealth());

        for (int i = 0; i < 30; i++) {
            kicker.updatePhysics(DT, Match.GRAVITY, groundY, field.x, field.x + field.width);
        }
        kicker.kick(new Soccer(), close);

        assertEquals(100 - 10, close.getCharacter().getCurrentHealth());
        assertFalse("La patada ya no aturde por sí misma", close.getCharacter().isStunned());
        assertTrue(kicker.isKicking());
    }

    @Test
    public void shouldBounceBallUpwardsWhenItLandsOnPlayersHead() throws DOPOSoccerException {
        Player player = playerOnGround(1, 400);
        Soccer ball = new Soccer();
        float headCenterX = 400 + Player.BASE_WIDTH / 2f;
        ball.resetPosition(headCenterX, player.getPosY() - Soccer.RADIUS + 2);
        ball.applyForce(0, 300);

        player.head(ball);

        assertTrue(ball.getVelocityY() <= -Player.HEADER_IMPULSE);
        assertEquals(1, ball.getLastTouchPlayerId());
    }

    @Test
    public void shouldScoreForPlayerOneWhenBallEntersRightGoal() throws DOPOSoccerException {
        HeadSoccer game = new HeadSoccer();
        game.createNewMatch(HeadSoccer.MODALITY_PVP, HeadSoccer.MATCH_BY_TIME, HeadSoccer.DEFAULT_STADIUM);
        Ball ball = game.getCurrentMatch().getBall();
        Rectangle rightGoal = game.getRightGoalBounds();
        ball.resetPosition(rightGoal.x + rightGoal.width - Soccer.RADIUS - 2, groundY - Soccer.RADIUS);

        game.updateMatchLogic(DT);

        assertEquals("1 - 0", game.getScoreText());
        assertEquals(1, game.getCelebratingScorer());
        assertEquals("Tras el gol, el balón vuelve al centro", field.getCenterX(),
                game.getBallBounds().getCenterX(), 1.0);
    }

    @Test
    public void shouldScoreForPlayerTwoWhenBallEntersLeftGoal() throws DOPOSoccerException {
        HeadSoccer game = new HeadSoccer();
        game.createNewMatch(HeadSoccer.MODALITY_PVP, HeadSoccer.MATCH_BY_TIME, HeadSoccer.DEFAULT_STADIUM);
        Ball ball = game.getCurrentMatch().getBall();
        Rectangle leftGoal = game.getLeftGoalBounds();
        ball.resetPosition(leftGoal.x + Soccer.RADIUS + 2, groundY - Soccer.RADIUS);

        game.updateMatchLogic(DT);

        assertEquals("0 - 1", game.getScoreText());
        assertEquals(2, game.getCelebratingScorer());
    }

    @Test
    public void shouldDropBallFromCenterAndRestOnGround() throws DOPOSoccerException {
        HeadSoccer game = new HeadSoccer();
        game.createNewMatch(HeadSoccer.MODALITY_PVP, null, HeadSoccer.MATCH_BY_TIME, 1,
                "A", "Colombia", "B", "Corea del Sur", HeadSoccer.DEFAULT_STADIUM, HeadSoccer.BALL_SOCCER);
        assertEquals(HeadSoccer.BALL_SOCCER, game.getBallType());
        Rectangle start = game.getBallBounds();
        assertEquals(field.getCenterX(), start.getCenterX(), 1.0);

        for (int i = 0; i < 600; i++) {
            game.updateMatchLogic(DT);
        }

        Rectangle ball = game.getBallBounds();
        assertEquals(groundY, ball.y + ball.height, 1.0);
        assertEquals("0 - 0", game.getScoreText());
    }

    @Test
    public void shouldIgnoreKickFromMachineAndRejectUnknownBall() throws DOPOSoccerException {
        HeadSoccer game = new HeadSoccer();
        game.createNewMatch(HeadSoccer.MODALITY_PVM, "Torpe", HeadSoccer.MATCH_BY_TIME, 1,
                "A", "Colombia", HeadSoccer.MACHINE_NAME, "Corea del Sur", HeadSoccer.DEFAULT_STADIUM);
        game.playerKick(2);
        assertFalse(game.isPlayerKicking(2));
        game.playerKick(1);
        assertTrue(game.isPlayerKicking(1));

        try {
            game.createNewMatch(HeadSoccer.MODALITY_PVP, null, HeadSoccer.MATCH_BY_TIME, 1,
                    "A", "Colombia", "B", "Corea del Sur", HeadSoccer.DEFAULT_STADIUM, "Tenis");
            fail("Se esperaba DOPOSoccerException por balón desconocido");
        } catch (DOPOSoccerException e) {
            assertEquals(DOPOSoccerException.INVALID_BALL_TYPE, e.getMessage());
        }
    }
}
