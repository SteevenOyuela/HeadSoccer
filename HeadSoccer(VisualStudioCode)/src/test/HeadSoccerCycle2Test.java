package test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import domain.Character;
import domain.HeadSoccer;
import domain.Match;
import domain.DOPOSoccerException;
import domain.Player;
import domain.PlayerStats;
import domain.Stadium;

import java.awt.Rectangle;
import org.junit.Before;
import org.junit.Test;

/**
 * Pruebas unitarias del Mini-Ciclo 2: personajes, estadísticas (1 a 5) y físicas de movimiento.
 */
public class HeadSoccerCycle2Test {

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

    private Player newPlayerOnGround(float startX) throws DOPOSoccerException {
        Character character = new Character("Tester", "Colombia", new PlayerStats(), null);
        Player player = new Player(1, character, startX, groundY - Player.BASE_HEIGHT);
        // Un paso de física lo asienta en el suelo (isGrounded = true).
        player.updatePhysics(DT, Match.GRAVITY, groundY, minX, maxX);
        return player;
    }

    @Test
    public void shouldCreateCharacterWithThePlayerStats() throws DOPOSoccerException {
        PlayerStats stats = new PlayerStats(5, 3, 4, 2);
        Character character = new Character("Falcao", "Colombia", stats, null);

        assertEquals(5, character.getStats().getSpeed());
        assertEquals(3, character.getStats().getJump());
        assertEquals(4, character.getStats().getKick());
        assertEquals(2, character.getStats().getSurvival());
        // Speed 5 → 260 × 1,4; Jump 3 → 460 × √1,2; Survival 2 → 110 de vida.
        assertEquals(364.0f, character.getEffectiveSpeed(), DELTA);
        assertEquals(460.0f * (float) Math.sqrt(1.2), character.getEffectiveJumpForce(), DELTA);
        assertEquals(110, character.getMaxHealth());
    }

    @Test
    public void shouldThrowExceptionWhenPlayerStatIsOutOfRange() {
        int[][] invalidStats = { { 0, 1, 1, 1 }, { 11, 1, 1, 1 }, { 1, 0, 1, 1 }, { 1, 1, 1, 11 } };
        for (int[] stats : invalidStats) {
            try {
                new PlayerStats(stats[0], stats[1], stats[2], stats[3]);
                fail("Se esperaba DOPOSoccerException para las estadísticas fuera de rango");
            } catch (DOPOSoccerException e) {
                assertEquals(DOPOSoccerException.INVALID_STAT_RANGE, e.getMessage());
            }
        }
    }

    @Test
    public void shouldMovePlayerWithinStadiumBoundaries() throws DOPOSoccerException {
        Player player = newPlayerOnGround(minX + 10);

        for (int i = 0; i < 120; i++) {
            player.move(-1);
            player.updatePhysics(DT, Match.GRAVITY, groundY, minX, maxX);
            assertTrue("El jugador atravesó el borde izquierdo", player.getPosX() >= minX);
        }
        assertEquals(minX, player.getPosX(), DELTA);
    }

    @Test
    public void shouldStopAtRightBorderWhenMovingRightContinuously() throws DOPOSoccerException {
        Player player = newPlayerOnGround(maxX - Player.BASE_WIDTH - 10);

        for (int i = 0; i < 120; i++) {
            player.move(1);
            player.updatePhysics(DT, Match.GRAVITY, groundY, minX, maxX);
        }

        assertEquals(maxX - player.getWidth(), player.getPosX(), DELTA);
    }

    @Test
    public void shouldPreventDoubleJumpWhenPlayerIsInAir() throws DOPOSoccerException {
        Player player = newPlayerOnGround(400);

        player.jump();
        player.updatePhysics(DT, Match.GRAVITY, groundY, minX, maxX);
        assertFalse(player.isGrounded());

        float velocityInAir = player.getVelocityY();
        player.jump();
        assertEquals(velocityInAir, player.getVelocityY(), DELTA);
    }

    @Test
    public void shouldJumpWithCharacterJumpForceWhenPlayerIsGrounded() throws DOPOSoccerException {
        Player player = newPlayerOnGround(400);
        assertTrue(player.isGrounded());

        player.jump();

        assertEquals(-player.getCharacter().getEffectiveJumpForce(), player.getVelocityY(), DELTA);
        assertFalse(player.isGrounded());
    }

    @Test
    public void shouldInvertDirectionWhenControlsAreInverted() throws DOPOSoccerException {
        Player player = newPlayerOnGround(400);
        player.setControlsInverted(true);

        player.move(1);

        assertEquals(-player.getCharacter().getEffectiveSpeed(), player.getVelocityX(), DELTA);
    }

    @Test
    public void shouldStopGraduallyByGroundFrictionWhenNoKeyIsPressed() throws DOPOSoccerException {
        Player player = newPlayerOnGround(400);
        player.move(1);
        float initialSpeed = player.getVelocityX();

        player.applyFriction(0.85f);

        assertEquals(initialSpeed * 0.85f, player.getVelocityX(), DELTA);
    }

    @Test
    public void shouldPlacePlayersOnTheirOwnSideWhenMatchStarts() throws DOPOSoccerException {
        HeadSoccer game = new HeadSoccer();
        game.createNewMatch(HeadSoccer.MODALITY_PVP, HeadSoccer.MATCH_BY_TIME, HeadSoccer.DEFAULT_STADIUM);

        Rectangle field = game.getStadiumBounds();
        Rectangle p1 = game.getPlayerBounds(1);
        Rectangle p2 = game.getPlayerBounds(2);

        // El jugador 1 (usuario registrado, A / D / W) juega a la izquierda; el 2, a la derecha.
        assertTrue(p1.getCenterX() < field.getCenterX());
        assertTrue(p2.getCenterX() > field.getCenterX());
        assertEquals(field.y + field.height, p1.y + p1.height);
        assertEquals(field.y + field.height, p2.y + p2.height);
    }

    @Test
    public void shouldMoveBothPlayersSimultaneouslyThroughFacade() throws DOPOSoccerException {
        HeadSoccer game = new HeadSoccer();
        game.createNewMatch(HeadSoccer.MODALITY_PVP, HeadSoccer.MATCH_BY_TIME, HeadSoccer.DEFAULT_STADIUM);
        int startP1 = game.getPlayerBounds(1).x;
        int startP2 = game.getPlayerBounds(2).x;

        for (int i = 0; i < 10; i++) {
            game.movePlayer(1, -1);
            game.movePlayer(2, 1);
            game.updateMatchLogic(DT);
        }

        assertTrue(game.getPlayerBounds(1).x < startP1);
        assertTrue(game.getPlayerBounds(2).x > startP2);
    }

    @Test
    public void shouldLiftPlayerOffTheGroundWhenJumpingThroughFacade() throws DOPOSoccerException {
        HeadSoccer game = new HeadSoccer();
        game.createNewMatch(HeadSoccer.MODALITY_PVP, HeadSoccer.MATCH_BY_TIME, HeadSoccer.DEFAULT_STADIUM);
        game.updateMatchLogic(DT);
        int groundTop = game.getPlayerBounds(2).y;

        game.jumpPlayer(2);
        game.updateMatchLogic(DT);

        assertTrue(game.getPlayerBounds(2).y < groundTop);
        assertEquals(groundTop, game.getPlayerBounds(1).y);
    }

    @Test
    public void shouldCreateMatchWithSelectedNamesAndCountries() throws DOPOSoccerException {
        HeadSoccer game = new HeadSoccer();

        game.createNewMatch(HeadSoccer.MODALITY_PVP, null, HeadSoccer.MATCH_BY_TIME, 2,
                "Andrés", "Nigeria", "Steeven", "Camerún", HeadSoccer.DEFAULT_STADIUM);

        assertEquals("Andrés", game.getPlayerName(1));
        assertEquals("Nigeria", game.getPlayerCountry(1));
        assertEquals("Steeven", game.getPlayerName(2));
        assertEquals("Camerún", game.getPlayerCountry(2));
    }

    @Test
    public void shouldKeepDefaultNamesWhenMatchIsCreatedWithoutSelection() throws DOPOSoccerException {
        HeadSoccer game = new HeadSoccer();

        game.createNewMatch(HeadSoccer.MODALITY_PVP, HeadSoccer.MATCH_BY_TIME, HeadSoccer.DEFAULT_STADIUM);

        assertEquals("Jugador 1", game.getPlayerName(1));
        assertEquals("Jugador 2", game.getPlayerName(2));
    }

    @Test
    public void shouldAssignLettersToPlayerOneAndArrowKeysToPlayerTwo() throws DOPOSoccerException {
        Character character = new Character("Tester", "Colombia", new PlayerStats(), null);

        assertEquals("A", new Player(1, character, 0, 0).getControls()[0]);
        assertEquals("Izquierda", new Player(2, character, 0, 0).getControls()[0]);
    }

    @Test
    public void shouldIgnoreKeyboardInputForMachinePlayerWhenPlayingAgainstMachine() throws DOPOSoccerException {
        // La máquina se mueve sola (según su perfil): se compara con un partido gemelo, con la misma
        // semilla, en el que nadie toca las teclas de la máquina.
        HeadSoccer game = new HeadSoccer(new java.util.Random(11));
        HeadSoccer twin = new HeadSoccer(new java.util.Random(11));
        for (HeadSoccer g : new HeadSoccer[] { game, twin }) {
            g.createNewMatch(HeadSoccer.MODALITY_PVM, "Torpe", HeadSoccer.MATCH_BY_TIME, 1,
                    "Andrés", "Colombia", HeadSoccer.MACHINE_NAME, "Corea del Sur", HeadSoccer.DEFAULT_STADIUM);
            g.updateMatchLogic(DT);
        }
        int humanStart = game.getPlayerBounds(1).x;

        for (int i = 0; i < 10; i++) {
            game.movePlayer(2, 1);
            game.jumpPlayer(2);
            game.movePlayer(1, -1);
            game.updateMatchLogic(DT);
            twin.movePlayer(1, -1);
            twin.updateMatchLogic(DT);
        }

        assertTrue(game.isMachineControlled(2));
        assertFalse(game.isMachineControlled(1));
        assertEquals(twin.getPlayerBounds(2), game.getPlayerBounds(2));
        assertTrue(game.getPlayerBounds(1).x < humanStart);
    }

    @Test
    public void shouldLetBothPlayersUseKeyboardWhenPlayingPlayerVsPlayer() throws DOPOSoccerException {
        HeadSoccer game = new HeadSoccer();
        game.createNewMatch(HeadSoccer.MODALITY_PVP, HeadSoccer.MATCH_BY_TIME, HeadSoccer.DEFAULT_STADIUM);

        assertFalse(game.isMachineControlled(1));
        assertFalse(game.isMachineControlled(2));
    }

    @Test
    public void shouldIgnorePlayerActionsWhenThereIsNoMatch() throws DOPOSoccerException {
        HeadSoccer game = new HeadSoccer();

        game.movePlayer(1, 1);
        game.jumpPlayer(2);
        game.updateMatchLogic(DT);

        assertTrue(game.getPlayerBounds(1).isEmpty());
        assertEquals(0.0f, game.getPlayerPower(1), DELTA);
        assertFalse(game.isPlayerStunned(1));
    }
}
