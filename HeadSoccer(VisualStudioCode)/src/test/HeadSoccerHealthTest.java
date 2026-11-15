package test;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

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
 * Vida, daño y estadísticas por jugador (enunciado: Estadísticas, Aturdimiento y Anexo 2).
 */
public class HeadSoccerHealthTest {

    private static final float DT = 0.016f;
    private static final float DELTA = 0.001f;

    private Rectangle field;
    private float groundY;

    @Before
    public void setUp() {
        field = new Stadium("Prueba", 0.85f).getLimitesCancha();
        groundY = field.y + field.height;
    }

    private static PlayerStats stats(int speed, int jump, int kick, int survival) throws DOPOSoccerException {
        return new PlayerStats(speed, jump, kick, survival);
    }

    private static Character character(PlayerStats stats) {
        return new Character("Tester", "Colombia", stats, null);
    }

    /** Jugador apoyado en el suelo en {@code x}; el 2 mira a la derecha y el 1 a la izquierda. */
    private Player playerOnGround(int id, float x, PlayerStats stats) {
        Player player = new Player(id, character(stats), x, groundY - Player.BASE_HEIGHT);
        player.updatePhysics(DT, Match.GRAVITY, groundY, field.x, field.x + field.width);
        return player;
    }

    /** Deja pasar el enfriamiento de la patada. */
    private void waitKickCooldown(Player player) {
        for (int i = 0; i < 30; i++) {
            player.updatePhysics(DT, Match.GRAVITY, groundY, field.x, field.x + field.width);
        }
    }

    // ---------- Tablas del Anexo 2 ----------

    @Test
    public void shouldMatchTable2MaxHealthForEverySurvivalLevel() throws DOPOSoccerException {
        int[] expected = { 100, 110, 120, 130, 140, 150, 160, 170, 180, 190 };
        for (int survival = 1; survival <= 10; survival++) {
            PlayerStats stats = stats(1, 1, 1, survival);
            assertEquals("Survival " + survival, expected[survival - 1], stats.getMaxHealth());
            assertEquals(expected[survival - 1], character(stats).getMaxHealth());
        }
    }

    @Test
    public void shouldMatchTable3KickMultiplierAndDamageForEveryKickLevel() throws DOPOSoccerException {
        float[] multipliers = { 1.0f, 1.1f, 1.2f, 1.3f, 1.4f, 1.5f, 1.6f, 1.7f, 1.8f, 1.9f };
        int[] damages = { 10, 11, 12, 13, 14, 15, 16, 17, 18, 19 };
        for (int kick = 1; kick <= 10; kick++) {
            PlayerStats stats = stats(1, 1, kick, 1);
            assertEquals("Kick " + kick, multipliers[kick - 1], stats.getKickMultiplier(), DELTA);
            assertEquals("Kick " + kick, damages[kick - 1], stats.getKickDamage());
        }
    }

    @Test
    public void shouldReproduceTheExampleOfTheStatement() throws DOPOSoccerException {
        // Jugador 1: Kick 5. Jugador 2: Survival 3.
        PlayerStats attacker = stats(1, 1, 5, 1);
        Character defender = character(stats(1, 1, 1, 3));

        assertEquals(120, defender.getMaxHealth());
        assertEquals(1.4f, attacker.getKickMultiplier(), DELTA);
        assertEquals(14, attacker.getKickDamage());

        assertEquals(14, defender.takeDamage(attacker.getKickDamage()));
        assertEquals(106, defender.getCurrentHealth());

        // Fase 3 (tiro de poder de Camerún): DañoTiro 60 × 1,4 = 84 → a 120 le quedan 36.
        int powerShotDamage = Math.round(60 * attacker.getKickMultiplier());
        assertEquals(84, powerShotDamage);
        Character fresh = character(stats(1, 1, 1, 3));
        fresh.takeDamage(powerShotDamage);
        assertEquals(36, fresh.getCurrentHealth());
    }

    // ---------- Rango de las estadísticas ----------

    @Test
    public void shouldStartEveryStatAtOne() {
        PlayerStats stats = new PlayerStats();
        assertArrayEquals(new int[] { 1, 1, 1, 1 },
                new int[] { stats.getSpeed(), stats.getJump(), stats.getKick(), stats.getSurvival() });
    }

    @Test
    public void shouldRejectStatsOutOfRange() {
        int[][] invalid = {
            { 0, 1, 1, 1 }, { 11, 1, 1, 1 }, { 1, 0, 1, 1 }, { 1, 11, 1, 1 },
            { 1, 1, 0, 1 }, { 1, 1, 11, 1 }, { 1, 1, 1, 0 }, { 1, 1, 1, 11 }
        };
        for (int[] values : invalid) {
            try {
                stats(values[0], values[1], values[2], values[3]);
                fail("Se esperaba INVALID_STAT_RANGE para " + java.util.Arrays.toString(values));
            } catch (DOPOSoccerException e) {
                assertEquals(DOPOSoccerException.INVALID_STAT_RANGE, e.getMessage());
            }
        }
    }

    @Test
    public void shouldUpgradeOnePointUpToTen() throws DOPOSoccerException {
        PlayerStats stats = stats(1, 1, 1, 9);
        assertTrue(stats.canUpgrade(PlayerStats.Stat.SURVIVAL));
        stats.upgrade(PlayerStats.Stat.SURVIVAL);
        assertEquals(10, stats.getSurvival());
        assertFalse(stats.canUpgrade(PlayerStats.Stat.SURVIVAL));
        try {
            stats.upgrade(PlayerStats.Stat.SURVIVAL);
            fail("No se puede pasar de 10");
        } catch (DOPOSoccerException e) {
            assertEquals(DOPOSoccerException.INVALID_STAT_RANGE, e.getMessage());
        }
        assertEquals(10, stats.getSurvival());
    }

    // ---------- Vida y nocaut ----------

    @Test
    public void shouldNeverDropHealthBelowZeroAndKnockOutForThreeSeconds() throws DOPOSoccerException {
        Character character = character(new PlayerStats());

        assertEquals(30, character.takeDamage(30));
        assertEquals(70, character.takeDamage(500));
        assertEquals(0, character.getCurrentHealth());
        assertTrue(character.isStunned());
        assertTrue(character.isKnockedOut());
        assertEquals(Character.STUN_DURATION, character.getStunTimeRemaining(), DELTA);

        character.updateTimers(2.9f);
        assertTrue("A los 2,9 s sigue aturdido", character.isStunned());
        assertEquals(0, character.getCurrentHealth());

        character.updateTimers(0.1f);
        assertFalse(character.isStunned());
        assertFalse(character.isKnockedOut());
        assertEquals("Tras el nocaut vuelve a su vida máxima", 100, character.getCurrentHealth());
    }

    @Test
    public void shouldRecoverFullMaxHealthWithHigherSurvival() throws DOPOSoccerException {
        Character character = character(stats(1, 1, 1, 6));
        character.takeDamage(150);
        character.updateTimers(Character.STUN_DURATION);
        assertEquals(150, character.getCurrentHealth());
    }

    @Test
    public void shouldIgnoreDamageWhileStunned() throws DOPOSoccerException {
        Character character = character(new PlayerStats());
        character.takeDamage(100);
        assertEquals(0, character.takeDamage(15));
        assertEquals(0, character.getCurrentHealth());

        Character bombed = character(new PlayerStats());
        bombed.applyStun(Character.STUN_DURATION);
        assertEquals(0, bombed.takeDamage(15));
        assertEquals(100, bombed.getCurrentHealth());
    }

    @Test
    public void shouldIgnoreZeroOrNegativeDamage() {
        Character character = character(new PlayerStats());
        assertEquals(0, character.takeDamage(0));
        assertEquals(0, character.takeDamage(-5));
        assertEquals(100, character.getCurrentHealth());
    }

    @Test
    public void shouldKeepHealthWhenStunEndsWithoutKnockout() {
        Character character = character(new PlayerStats());
        character.takeDamage(40);
        character.updateTimers(0.1f);
        // Aturdimiento que no es nocaut (por ejemplo, la explosión de la bomba).
        character.applyStun(Character.STUN_DURATION);
        character.updateTimers(Character.STUN_DURATION);
        assertFalse(character.isStunned());
        assertEquals(60, character.getCurrentHealth());
    }

    // ---------- Patada ----------

    @Test
    public void shouldNotDamageOpponentWhenTheKickHitsTheBall() throws DOPOSoccerException {
        Player kicker = playerOnGround(1, 400, new PlayerStats());
        Player opponent = playerOnGround(2, 400 + Player.BASE_WIDTH + 4, new PlayerStats());
        Soccer ball = new Soccer();
        ball.resetPosition(400 + Player.BASE_WIDTH + Soccer.RADIUS, groundY - Soccer.RADIUS);

        kicker.kick(ball, opponent);

        assertTrue("El balón sale impulsado", ball.getVelocityX() > 0);
        assertEquals(100, opponent.getCharacter().getCurrentHealth());
        assertFalse(opponent.getCharacter().isStunned());
    }

    @Test
    public void shouldDamageOpponentInContactWhenTheKickMissesTheBall() throws DOPOSoccerException {
        int[] kicks = { 1, 5, 10 };
        for (int kick : kicks) {
            PlayerStats kickerStats = stats(1, 1, kick, 1);
            Player kicker = playerOnGround(1, 400, kickerStats);
            Player opponent = playerOnGround(2, 400 + Player.BASE_WIDTH + 4, new PlayerStats());
            Soccer farBall = new Soccer();
            farBall.resetPosition(100, groundY - Soccer.RADIUS);

            kicker.kick(farBall, opponent);

            assertEquals("Kick " + kick, 100 - kickerStats.getKickDamage(), opponent.getCharacter().getCurrentHealth());
            assertFalse("Una patada no aturde por sí misma", opponent.getCharacter().isStunned());
        }
    }

    @Test
    public void shouldNotDamageOpponentOutOfReach() throws DOPOSoccerException {
        Player kicker = playerOnGround(1, 400, new PlayerStats());
        Player distant = playerOnGround(2, 400 + Player.BASE_WIDTH + 200, new PlayerStats());

        kicker.kick(null, distant);

        assertEquals(100, distant.getCharacter().getCurrentHealth());
    }

    @Test
    public void shouldKnockOutOpponentWhenKicksBringHealthToZero() throws DOPOSoccerException {
        Player kicker = playerOnGround(1, 400, stats(1, 1, 10, 1));
        Player opponent = playerOnGround(2, 400 + Player.BASE_WIDTH + 4, new PlayerStats());

        for (int i = 0; i < 5; i++) {
            kicker.kick(null, opponent);
            assertFalse("Aún le queda vida", opponent.getCharacter().isStunned());
            waitKickCooldown(kicker);
        }
        assertEquals(100 - 5 * 19, opponent.getCharacter().getCurrentHealth());

        kicker.kick(null, opponent);
        assertEquals(0, opponent.getCharacter().getCurrentHealth());
        assertTrue(opponent.getCharacter().isStunned());
        assertTrue(opponent.getCharacter().isKnockedOut());
    }

    @Test
    public void shouldKickTheBallWithTheSameForceWhateverTheKickStat() throws DOPOSoccerException {
        float[][] velocity = new float[2][];
        int[] kicks = { 1, 10 };
        for (int i = 0; i < kicks.length; i++) {
            Player kicker = playerOnGround(1, 400, stats(1, 1, kicks[i], 1));
            Soccer ball = new Soccer();
            ball.resetPosition(400 + Player.BASE_WIDTH + Soccer.RADIUS, groundY - Soccer.RADIUS);
            kicker.kick(ball, null);
            velocity[i] = new float[] { ball.getVelocityX(), ball.getVelocityY() };
        }
        assertArrayEquals(velocity[0], velocity[1], DELTA);
        // La misma fuerza que antes tenía la estadística de fuerza 3 (420 × 1,5 y 260 × 1,5).
        assertArrayEquals(new float[] { 630f, -390f }, velocity[0], DELTA);
    }

    // ---------- Velocidad y salto ----------

    @Test
    public void shouldDeriveSpeedAndJumpFromPlayerStats() throws DOPOSoccerException {
        Character base = character(new PlayerStats());
        assertEquals(260f, base.getEffectiveSpeed(), DELTA);
        assertEquals(460f, base.getEffectiveJumpForce(), DELTA);

        assertEquals(494f, character(stats(10, 1, 1, 1)).getEffectiveSpeed(), DELTA);
        assertEquals(460f * (float) Math.sqrt(1.9), character(stats(1, 10, 1, 1)).getEffectiveJumpForce(), DELTA);
    }

    @Test
    public void shouldJumpTenPercentHigherPerJumpPoint() throws DOPOSoccerException {
        float baseForce = character(new PlayerStats()).getEffectiveJumpForce();
        float upgraded = character(stats(1, 2, 1, 1)).getEffectiveJumpForce();
        // Altura = v² / (2g): con Jump 2 la altura es un 10 % mayor.
        assertEquals(1.1f, (upgraded * upgraded) / (baseForce * baseForce), DELTA);
    }

    // ---------- Fachada y perfil ----------

    @Test
    public void shouldUseProfileStatsForPlayerOneAndBaseStatsForTheRival() throws DOPOSoccerException {
        HeadSoccer game = new HeadSoccer();
        game.registerProfile("Ana", "Colombia");
        game.getActiveProfile().getStats().upgrade(PlayerStats.Stat.SURVIVAL);
        game.getActiveProfile().getStats().upgrade(PlayerStats.Stat.KICK);

        game.createNewMatch(HeadSoccer.MODALITY_PVP, HeadSoccer.MATCH_BY_TIME, HeadSoccer.DEFAULT_STADIUM);

        assertArrayEquals(new int[] { 1, 1, 2, 2 }, game.getPlayerStats(1));
        assertArrayEquals(new int[] { 1, 1, 1, 1 }, game.getPlayerStats(2));
        assertEquals(110, game.getPlayerMaxHealth(1));
        assertEquals(110, game.getPlayerHealth(1));
        assertEquals(100, game.getPlayerMaxHealth(2));
        assertFalse(game.isPlayerKnockedOut(2));

        // getPlayerStats devuelve una copia.
        game.getPlayerStats(1)[0] = 9;
        assertEquals(1, game.getPlayerStats(1)[0]);
    }

    @Test
    public void shouldGiveBaseStatsToTheMachine() throws DOPOSoccerException {
        HeadSoccer game = new HeadSoccer();
        game.getActiveProfile().getStats().upgrade(PlayerStats.Stat.SPEED);
        game.createNewMatch(HeadSoccer.MODALITY_PVM, "Experta", HeadSoccer.MATCH_BY_TIME, 1,
                "Ana", "Camerún", "PibeValderrama", null, null, null, HeadSoccer.DEFAULT_STADIUM, HeadSoccer.DEFAULT_BALL_TYPE);

        assertArrayEquals(new int[] { 2, 1, 1, 1 }, game.getPlayerStats(1));
        assertArrayEquals(new int[] { 1, 1, 1, 1 }, game.getPlayerStats(2));
    }

    @Test
    public void shouldStartEveryMatchWithFullHealth() throws DOPOSoccerException {
        HeadSoccer game = new HeadSoccer();
        game.createNewMatch(HeadSoccer.MODALITY_PVP, HeadSoccer.MATCH_BY_TIME, HeadSoccer.DEFAULT_STADIUM);
        assertEquals(game.getPlayerMaxHealth(1), game.getPlayerHealth(1));
        assertEquals(game.getPlayerMaxHealth(2), game.getPlayerHealth(2));
    }
}
