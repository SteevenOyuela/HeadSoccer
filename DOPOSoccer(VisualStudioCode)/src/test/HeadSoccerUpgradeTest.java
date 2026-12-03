package test;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import domain.DOPOSoccerException;
import domain.HeadSoccer;
import domain.PlayerStats;
import domain.Profile;
import org.junit.Before;
import org.junit.Test;
import presentation.StatVisual;

/**
 * Fase 6: mejora de estadísticas con monedas (enunciado: Estadísticas y Puntos). El precio es por
 * estadística: del nivel N al N+1 cuesta 500 × 2^(N−1).
 */
public class HeadSoccerUpgradeTest {

    private HeadSoccer game;
    private Profile profile;

    @Before
    public void setUp() {
        game = new HeadSoccer();
        profile = game.getActiveProfile();
    }

    /** Da monedas al perfil (como si hubiera ganado partidos). */
    private void giveCoins(int coins) {
        profile.recordWin(coins);
    }

    @Test
    public void shouldStartAtLevelOneWithBasePrice() throws DOPOSoccerException {
        for (String stat : HeadSoccer.STAT_IDS) {
            assertEquals(1, game.getStatLevel(stat));
            assertEquals(PlayerStats.UPGRADE_BASE_PRICE, game.getUpgradePrice(stat));
        }
        assertEquals(500, PlayerStats.UPGRADE_BASE_PRICE);
    }

    @Test
    public void shouldDoublePricePerLevelOfTheSameStat() throws DOPOSoccerException {
        giveCoins(500 + 1000 + 2000);
        assertEquals(500, game.getUpgradePrice(HeadSoccer.STAT_SPEED));
        game.upgradeStat(HeadSoccer.STAT_SPEED);
        assertEquals(1000, game.getUpgradePrice(HeadSoccer.STAT_SPEED));
        game.upgradeStat(HeadSoccer.STAT_SPEED);
        assertEquals(2000, game.getUpgradePrice(HeadSoccer.STAT_SPEED));
        game.upgradeStat(HeadSoccer.STAT_SPEED);
        assertEquals(4000, game.getUpgradePrice(HeadSoccer.STAT_SPEED));
        assertEquals(0, game.getCoins());
    }

    @Test
    public void shouldKeepAnIndependentPriceForEachStat() throws DOPOSoccerException {
        giveCoins(1500);
        game.upgradeStat(HeadSoccer.STAT_KICK);
        game.upgradeStat(HeadSoccer.STAT_KICK);
        assertEquals(3, game.getStatLevel(HeadSoccer.STAT_KICK));
        assertEquals(2000, game.getUpgradePrice(HeadSoccer.STAT_KICK));
        assertEquals(500, game.getUpgradePrice(HeadSoccer.STAT_JUMP));
        assertEquals(500, game.getUpgradePrice(HeadSoccer.STAT_SURVIVAL));
        assertEquals(500, game.getUpgradePrice(HeadSoccer.STAT_SPEED));
    }

    @Test
    public void shouldChargeAndRaiseTheLevel() throws DOPOSoccerException {
        giveCoins(700);
        assertTrue(game.canUpgradeStat(HeadSoccer.STAT_JUMP));
        game.upgradeStat(HeadSoccer.STAT_JUMP);
        assertEquals(2, game.getStatLevel(HeadSoccer.STAT_JUMP));
        assertEquals(2, profile.getStats().getJump());
        assertEquals(200, game.getCoins());
    }

    @Test
    public void shouldRejectWithoutEnoughCoinsAndChangeNothing() throws DOPOSoccerException {
        giveCoins(300);
        assertFalse(game.canUpgradeStat(HeadSoccer.STAT_SPEED));
        try {
            game.upgradeStat(HeadSoccer.STAT_SPEED);
            fail("Se esperaba NOT_ENOUGH_COINS");
        } catch (DOPOSoccerException e) {
            assertTrue(e.getMessage().startsWith(DOPOSoccerException.NOT_ENOUGH_COINS));
            assertTrue(e.getMessage().contains("200"));
        }
        assertEquals(1, game.getStatLevel(HeadSoccer.STAT_SPEED));
        assertEquals(300, game.getCoins());
    }

    @Test
    public void shouldRejectStatAtMaxBeforeCheckingCoins() throws DOPOSoccerException {
        for (int level = 1; level < PlayerStats.MAX_STAT; level++) {
            profile.getStats().upgrade(PlayerStats.Stat.SURVIVAL);
        }
        assertEquals(HeadSoccer.STAT_MAX_LEVEL, game.getStatLevel(HeadSoccer.STAT_SURVIVAL));
        assertEquals(HeadSoccer.UPGRADE_PRICE_MAXED, game.getUpgradePrice(HeadSoccer.STAT_SURVIVAL));
        assertFalse(game.canUpgradeStat(HeadSoccer.STAT_SURVIVAL));
        try {
            game.upgradeStat(HeadSoccer.STAT_SURVIVAL);
            fail("Se esperaba STAT_AT_MAX");
        } catch (DOPOSoccerException e) {
            assertEquals(DOPOSoccerException.STAT_AT_MAX, e.getMessage());
        }
        assertEquals(0, game.getCoins());
    }

    @Test
    public void shouldRejectUnknownStat() {
        try {
            game.upgradeStat("SUERTE");
            fail("Se esperaba INVALID_STAT");
        } catch (DOPOSoccerException e) {
            assertEquals(DOPOSoccerException.INVALID_STAT, e.getMessage());
        }
    }

    @Test
    public void shouldPreviewCurrentAndNextValues() throws DOPOSoccerException {
        assertArrayEquals(new int[] { 260, 286 }, game.getStatPreview(HeadSoccer.STAT_SPEED));
        assertArrayEquals(new int[] { 460, Math.round(460 * (float) Math.sqrt(1.1)) },
                game.getStatPreview(HeadSoccer.STAT_JUMP));
        assertArrayEquals(new int[] { 10, 11 }, game.getStatPreview(HeadSoccer.STAT_KICK));
        assertArrayEquals(new int[] { 100, 110 }, game.getStatPreview(HeadSoccer.STAT_SURVIVAL));
    }

    @Test
    public void shouldPreviewTheSameValueAtMax() throws DOPOSoccerException {
        for (int level = 1; level < PlayerStats.MAX_STAT; level++) {
            profile.getStats().upgrade(PlayerStats.Stat.SURVIVAL);
        }
        assertArrayEquals(new int[] { 190, 190 }, game.getStatPreview(HeadSoccer.STAT_SURVIVAL));
    }

    @Test
    public void shouldStartNewMatchWithTheUpgradedMaxHealth() throws DOPOSoccerException {
        game.createNewMatch(HeadSoccer.MODALITY_PVP, HeadSoccer.MATCH_BY_GOALS, HeadSoccer.DEFAULT_STADIUM);
        assertEquals(100, game.getPlayerMaxHealth(1));

        giveCoins(500);
        game.upgradeStat(HeadSoccer.STAT_SURVIVAL);
        // El partido en curso no cambia.
        assertEquals(100, game.getPlayerMaxHealth(1));

        game.createNewMatch(HeadSoccer.MODALITY_PVP, HeadSoccer.MATCH_BY_GOALS, HeadSoccer.DEFAULT_STADIUM);
        assertEquals(110, game.getPlayerMaxHealth(1));
        assertEquals(110, game.getPlayerHealth(1));
        // El J2 sigue con las estadísticas iniciales.
        assertEquals(100, game.getPlayerMaxHealth(2));
    }

    @Test
    public void shouldPayTwentyFiveCoinsToTheLoser() throws DOPOSoccerException {
        assertEquals(25, HeadSoccer.COINS_FOR_LOSS);
        game.createNewMatch(HeadSoccer.MODALITY_PVP, HeadSoccer.MATCH_BY_GOALS, HeadSoccer.DEFAULT_STADIUM);
        game.surrender(1);
        assertEquals(25, game.getCoins());
        assertEquals(25, game.getLastCoinsEarned());
    }

    @Test
    public void statVisualsShouldFollowTheDomainOrder() {
        assertEquals(HeadSoccer.STAT_IDS.length, StatVisual.values().length);
        for (int i = 0; i < HeadSoccer.STAT_IDS.length; i++) {
            assertEquals(HeadSoccer.STAT_IDS[i], StatVisual.values()[i].getStatId());
        }
    }
}
