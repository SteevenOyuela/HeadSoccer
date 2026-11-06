package test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import domain.Character;
import domain.HeadSoccer;
import domain.Match;
import domain.POOBSoccerException;
import domain.Player;
import domain.Stadium;

import java.awt.Rectangle;
import org.junit.Before;
import org.junit.Test;

/**
 * Pruebas unitarias del Mini-Ciclo 2: personajes, estadísticas (1 a 5) y físicas de movimiento.
 */
public class CharacterAndMovementTest {

    private static final float DT = 0.016f;
    private static final float DELTA = 0.001f;

    private float groundY;
    private float minX;
    private float maxX;

    @Before
    public void setUp() {
        groundY = Stadium.FIELD_Y + Stadium.FIELD_HEIGHT;
        minX = Stadium.FIELD_X;
        maxX = Stadium.FIELD_X + Stadium.FIELD_WIDTH;
    }

    private Player newPlayerOnGround(float startX) throws POOBSoccerException {
        Character character = new Character("Tester", "Colombia", 3, 3, 3, null);
        Player player = new Player(1, character, startX, groundY - Player.BASE_HEIGHT);
        // Un paso de física lo asienta en el suelo (isGrounded = true).
        player.updatePhysics(DT, Match.GRAVITY, groundY, minX, maxX);
        return player;
    }

    @Test
    public void shouldCreateCharacterWithValidStatsBetween1And5() throws POOBSoccerException {
        Character character = new Character("Falcao", "Colombia", 5, 3, 4, null);

        assertEquals(5, character.getBaseSpeed());
        assertEquals(3, character.getBaseJumpForce());
        assertEquals(4, character.getBaseStrength());
        // Velocidad 1..5 → 180..340 px/s; salto 1..5 → 380..540 px/s.
        assertEquals(340.0f, character.getEffectiveSpeed(), DELTA);
        assertEquals(460.0f, character.getEffectiveJumpForce(), DELTA);
        assertTrue(character.getEffectiveStrength() > 0);
    }

    @Test
    public void shouldThrowExceptionWhenCharacterStatIsOutOfRange() {
        int[][] invalidStats = { { 0, 3, 3 }, { 6, 3, 3 }, { 3, 0, 3 }, { 3, 3, 6 } };
        for (int[] stats : invalidStats) {
            try {
                new Character("Invalido", "Colombia", stats[0], stats[1], stats[2], null);
                fail("Se esperaba POOBSoccerException para las estadísticas fuera de rango");
            } catch (POOBSoccerException e) {
                assertEquals(POOBSoccerException.INVALID_STAT_RANGE, e.getMessage());
            }
        }
    }

    @Test
    public void shouldMovePlayerWithinStadiumBoundaries() throws POOBSoccerException {
        Player player = newPlayerOnGround(minX + 10);

        for (int i = 0; i < 120; i++) {
            player.move(-1);
            player.updatePhysics(DT, Match.GRAVITY, groundY, minX, maxX);
            assertTrue("El jugador atravesó el borde izquierdo", player.getPosX() >= minX);
        }
        assertEquals(minX, player.getPosX(), DELTA);
    }

    @Test
    public void shouldStopAtRightBorderWhenMovingRightContinuously() throws POOBSoccerException {
        Player player = newPlayerOnGround(maxX - Player.BASE_WIDTH - 10);

        for (int i = 0; i < 120; i++) {
            player.move(1);
            player.updatePhysics(DT, Match.GRAVITY, groundY, minX, maxX);
        }

        assertEquals(maxX - player.getWidth(), player.getPosX(), DELTA);
    }

    @Test
    public void shouldPreventDoubleJumpWhenPlayerIsInAir() throws POOBSoccerException {
        Player player = newPlayerOnGround(400);

        player.jump();
        player.updatePhysics(DT, Match.GRAVITY, groundY, minX, maxX);
        assertFalse(player.isGrounded());

        float velocityInAir = player.getVelocityY();
        player.jump();
        assertEquals(velocityInAir, player.getVelocityY(), DELTA);
    }

    @Test
    public void shouldJumpWithCharacterJumpForceWhenPlayerIsGrounded() throws POOBSoccerException {
        Player player = newPlayerOnGround(400);
        assertTrue(player.isGrounded());

        player.jump();

        assertEquals(-player.getCharacter().getEffectiveJumpForce(), player.getVelocityY(), DELTA);
        assertFalse(player.isGrounded());
    }

    @Test
    public void shouldInvertDirectionWhenControlsAreInverted() throws POOBSoccerException {
        Player player = newPlayerOnGround(400);
        player.setControlsInverted(true);

        player.move(1);

        assertEquals(-player.getCharacter().getEffectiveSpeed(), player.getVelocityX(), DELTA);
    }

    @Test
    public void shouldStopGraduallyByGroundFrictionWhenNoKeyIsPressed() throws POOBSoccerException {
        Player player = newPlayerOnGround(400);
        player.move(1);
        float initialSpeed = player.getVelocityX();

        player.applyFriction(0.85f);

        assertEquals(initialSpeed * 0.85f, player.getVelocityX(), DELTA);
    }

    @Test
    public void shouldPlacePlayersOnTheirOwnSideWhenMatchStarts() throws POOBSoccerException {
        HeadSoccer game = new HeadSoccer();
        game.createNewMatch("PvsP", "Por Tiempo (60s)", HeadSoccer.DEFAULT_STADIUM);

        Rectangle field = game.getStadiumBounds();
        Rectangle p1 = game.getPlayerBounds(1);
        Rectangle p2 = game.getPlayerBounds(2);

        assertTrue(p1.getCenterX() < field.getCenterX());
        assertTrue(p2.getCenterX() > field.getCenterX());
        assertEquals(field.y + field.height, p1.y + p1.height);
        assertEquals(field.y + field.height, p2.y + p2.height);
    }

    @Test
    public void shouldMoveBothPlayersSimultaneouslyThroughFacade() throws POOBSoccerException {
        HeadSoccer game = new HeadSoccer();
        game.createNewMatch("PvsP", "Por Tiempo (60s)", HeadSoccer.DEFAULT_STADIUM);
        int startP1 = game.getPlayerBounds(1).x;
        int startP2 = game.getPlayerBounds(2).x;

        for (int i = 0; i < 10; i++) {
            game.movePlayer(1, 1);
            game.movePlayer(2, -1);
            game.updateMatchLogic(DT);
        }

        assertTrue(game.getPlayerBounds(1).x > startP1);
        assertTrue(game.getPlayerBounds(2).x < startP2);
    }

    @Test
    public void shouldLiftPlayerOffTheGroundWhenJumpingThroughFacade() throws POOBSoccerException {
        HeadSoccer game = new HeadSoccer();
        game.createNewMatch("PvsP", "Por Tiempo (60s)", HeadSoccer.DEFAULT_STADIUM);
        game.updateMatchLogic(DT);
        int groundTop = game.getPlayerBounds(2).y;

        game.jumpPlayer(2);
        game.updateMatchLogic(DT);

        assertTrue(game.getPlayerBounds(2).y < groundTop);
        assertEquals(groundTop, game.getPlayerBounds(1).y);
    }

    @Test
    public void shouldCreateMatchWithSelectedNamesAndCountries() throws POOBSoccerException {
        HeadSoccer game = new HeadSoccer();

        game.createNewMatch("PvsP", "Por Tiempo (60s)", HeadSoccer.DEFAULT_STADIUM,
                "Andrés", "México", "Steeven", "Japón");

        assertEquals("Andrés", game.getPlayerName(1));
        assertEquals("México", game.getPlayerCountry(1));
        assertEquals("Steeven", game.getPlayerName(2));
        assertEquals("Japón", game.getPlayerCountry(2));
    }

    @Test
    public void shouldKeepDefaultNamesWhenMatchIsCreatedWithoutSelection() throws POOBSoccerException {
        HeadSoccer game = new HeadSoccer();

        game.createNewMatch("PvsP", "Por Tiempo (60s)", HeadSoccer.DEFAULT_STADIUM);

        assertEquals("Jugador 1", game.getPlayerName(1));
        assertEquals("Jugador 2", game.getPlayerName(2));
    }

    @Test
    public void shouldIgnorePlayerActionsWhenThereIsNoMatch() throws POOBSoccerException {
        HeadSoccer game = new HeadSoccer();

        game.movePlayer(1, 1);
        game.jumpPlayer(2);
        game.updateMatchLogic(DT);

        assertTrue(game.getPlayerBounds(1).isEmpty());
        assertEquals(0.0f, game.getPlayerEnergy(1), DELTA);
        assertFalse(game.isPlayerStunned(1));
    }
}
