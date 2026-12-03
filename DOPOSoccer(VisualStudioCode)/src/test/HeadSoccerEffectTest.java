package test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import domain.BlueAura;
import domain.Burned;
import domain.Character;
import domain.Confusion;
import domain.DOPOSoccerException;
import domain.Electrocuted;
import domain.FireBall;
import domain.HeadSoccer;
import domain.Illusion;
import domain.Lightning;
import domain.Match;
import domain.Player;
import domain.PlayerStats;
import domain.Push;
import domain.Shrink;
import domain.Shrunk;
import domain.Skill;
import domain.Soccer;
import domain.Stadium;
import domain.StatusEffect;
import domain.Tornado;
import domain.Unconscious;
import java.awt.Rectangle;
import java.util.Arrays;
import org.junit.Before;
import org.junit.Test;

/**
 * Efectos de los tiros de poder sobre el rival (enunciado: Personajes y poderes, reglas 5, 6 y 8;
 * Aturdimiento; Anexo 1, columna "Efecto si golpea al rival").
 */
public class HeadSoccerEffectTest {

    private static final float DT = 0.016f;
    private static final float DELTA = 0.01f;

    private Stadium stadium;
    private Rectangle field;
    private float groundY;

    @Before
    public void setUp() {
        stadium = new Stadium("Prueba", 0.85f);
        field = stadium.getLimitesCancha();
        groundY = field.y + field.height;
    }

    // ---------- Ayudas ----------

    private Match match(String country1, PlayerStats stats1, String country2, PlayerStats stats2)
            throws DOPOSoccerException {
        Character c1 = new Character("Uno", country1, stats1, skillOf(country1));
        Character c2 = new Character("Dos", country2, stats2, skillOf(country2));
        Match match = new Match(HeadSoccer.MODALITY_PVP, null, Match.BY_TIME, 3, stadium, c1, c2);
        match.startMatch();
        match.updateLogic(DT);
        return match;
    }

    private Match match(String country1, String country2) throws DOPOSoccerException {
        return match(country1, new PlayerStats(), country2, new PlayerStats());
    }

    private static Skill skillOf(String country) {
        return HeadSoccer.COUNTRY_SKILLS[Arrays.asList(HeadSoccer.COUNTRIES).indexOf(country)];
    }

    /**
     * El tiro de poder de {@code shooterId} golpea al rival por el lado por el que llega; después
     * el balón queda quieto sobre el centro, para que no haga goles mientras corre el efecto.
     * @return el rival golpeado
     */
    private Player hit(Match match, int shooterId) {
        Player rival = match.getPlayer(shooterId == 1 ? 2 : 1);
        Rectangle body = rival.getBounds();
        // El J1 tira hacia la derecha (llega por la izquierda del rival); el J2, al revés.
        float x = shooterId == 1 ? body.x + 8 : body.x + body.width - 8;
        match.getBall().resetPosition(x, (float) body.getCenterY());
        match.getBall().markPowerShot(shooterId, match.getPlayer(shooterId).getCharacter().getSkill());
        match.updateLogic(DT);
        match.getBall().resetPosition((float) field.getCenterX(), field.y + 60);
        return rival;
    }

    private static void advance(Match match, float seconds) {
        int steps = Math.round(seconds / DT);
        for (int i = 0; i < steps; i++) {
            match.updateLogic(DT);
        }
    }

    private static void assertBlocked(Runnable action) {
        try {
            action.run();
            fail("La acción debía estar bloqueada por el efecto");
        } catch (BlockedCheck e) {
            assertEquals(DOPOSoccerException.ACTION_BLOCKED_BY_EFFECT, e.getCause().getMessage());
        }
    }

    /** Envuelve la excepción comprobada para usar lambdas. */
    private static final class BlockedCheck extends RuntimeException {
        private static final long serialVersionUID = 1L;

        BlockedCheck(Throwable cause) {
            super(cause);
        }
    }

    private interface Action {
        void run() throws DOPOSoccerException;
    }

    private static Runnable action(Action action) {
        return () -> {
            try {
                action.run();
            } catch (DOPOSoccerException e) {
                throw new BlockedCheck(e);
            }
        };
    }

    private void assertMoveJumpKickBlocked(Player player) {
        assertBlocked(action(() -> player.move(1)));
        assertBlocked(action(() -> player.jump()));
        assertBlocked(action(() -> player.kick(new Soccer(), null)));
    }

    private float feetY(Player player) {
        Rectangle bounds = player.getBounds();
        return bounds.y + bounds.height;
    }

    // ---------- Fábrica de efectos ----------

    @Test
    public void shouldCreateANewEffectOfTheRightKindForEachShot() {
        assertTrue(new Shrink().createEffect() instanceof Shrunk);
        assertTrue(new BlueAura().createEffect() instanceof Push);
        assertTrue(new Lightning().createEffect() instanceof Electrocuted);
        assertTrue(new Tornado().createEffect() instanceof Unconscious);
        assertTrue(new Illusion().createEffect() instanceof Confusion);
        assertTrue(new FireBall().createEffect() instanceof Burned);
        Skill skill = new Lightning();
        assertNotSame("Una instancia nueva por impacto", skill.createEffect(), skill.createEffect());
        StatusEffect effect = skill.createEffect();
        assertEquals("Electrocutado", effect.getName());
        assertEquals(3f, effect.getRemaining(), DELTA);
        assertFalse(effect.isFinished());
    }

    // ---------- Ejemplo del enunciado ----------

    @Test
    public void shouldReproduceTheExampleOfTheStatementWithTheElectrocution() throws DOPOSoccerException {
        // Camerún (J2) con Kick 5 golpea a un rival (J1) con Survival 3: vida 36 y Electrocutado 3 s.
        Match match = match("Colombia", new PlayerStats(1, 1, 1, 3), "Camerún", new PlayerStats(1, 1, 5, 1));
        Player rival = hit(match, 2);

        assertEquals(36, rival.getCharacter().getCurrentHealth());
        assertNotNull(rival.getActiveEffect());
        assertEquals("Electrocutado", rival.getActiveEffect().getName());
        assertEquals(3f, rival.getActiveEffect().getRemaining(), DELTA);

        assertBlocked(action(rival::jump));
        rival.move(-1);
        assertEquals("Mitad de la velocidad", -Character.BASE_SPEED * 0.5f, rival.getVelocityX(), DELTA);
        rival.kick(new Soccer(), null);

        advance(match, 3.05f);
        assertNull("A los 3 s vuelve a la normalidad", rival.getActiveEffect());
        rival.move(-1);
        assertEquals(-Character.BASE_SPEED, rival.getVelocityX(), DELTA);
        rival.jump();
    }

    // ---------- Cada efecto ----------

    @Test
    public void shouldPushPlayerOneTowardsItsOwnGoalOnTheLeft() throws DOPOSoccerException {
        Match match = match("Colombia", "Corea del Sur");
        Player rival = match.getPlayer(1);
        float startX = rival.getPosX();
        hit(match, 2);

        assertEquals("Empuje", rival.getActiveEffect().getName());
        advance(match, 0.4f);
        assertTrue("El J1 defiende el arco izquierdo: va hacia −x", rival.getPosX() < startX - 60);
        assertMoveJumpKickBlocked(rival);

        advance(match, 1.15f);
        assertNull(rival.getActiveEffect());
        rival.move(-1);
        rival.kick(new Soccer(), null);
    }

    @Test
    public void shouldPushPlayerTwoTowardsItsOwnGoalOnTheRight() throws DOPOSoccerException {
        Match match = match("Corea del Sur", "Colombia");
        Player rival = match.getPlayer(2);
        float startX = rival.getPosX();
        hit(match, 1);

        advance(match, 0.4f);
        assertTrue("El J2 defiende el arco derecho: va hacia +x", rival.getPosX() > startX + 60);
        assertMoveJumpKickBlocked(rival);
    }

    @Test
    public void shouldPushSmoothlyInsteadOfStoppingDead() throws DOPOSoccerException {
        // El J2 empujado hacia su arco (el derecho): velocidad positiva.
        Match match = match("Corea del Sur", "Colombia");
        Player rival = hit(match, 1);
        advance(match, 0.3f);
        float early = rival.getVelocityX();
        advance(match, 0.6f);
        float later = rival.getVelocityX();
        assertTrue("Sigue empujado en el suelo: " + early, early > 200);
        assertTrue("Desacelera poco a poco", later > 0 && later < early);
    }

    @Test
    public void shouldThrowTheUnconsciousRivalIntoTheAirAndBlockEverythingForThreeSeconds()
            throws DOPOSoccerException {
        Match match = match("Colombia", "Nigeria");
        Player rival = hit(match, 2);

        assertEquals("Inconsciente", rival.getActiveEffect().getName());
        assertTrue("Lanzado al aire", rival.getVelocityY() < 0);
        assertMoveJumpKickBlocked(rival);
        advance(match, 2.9f);
        assertMoveJumpKickBlocked(rival);
        advance(match, 0.15f);
        assertNull(rival.getActiveEffect());
        rival.move(1);
    }

    @Test
    public void shouldShrinkTheRivalKeepingItsFeetOnTheGroundAndGrowBackAfterFourSeconds()
            throws DOPOSoccerException {
        Match match = match("Colombia", "Colombia");
        Player rival = hit(match, 2);

        assertEquals("Encogido", rival.getActiveEffect().getName());
        assertEquals(Shrunk.SCALE, rival.getCharacter().getScaleFactor(), DELTA);
        assertEquals(Math.round(Player.BASE_HEIGHT * Shrunk.SCALE), rival.getBounds().height);
        assertEquals("No se hunde: los pies siguen en el suelo", groundY, feetY(rival), 1f);
        advance(match, 0.5f);
        assertEquals(groundY, feetY(rival), 1f);

        advance(match, 3.55f);
        assertNull(rival.getActiveEffect());
        assertEquals(Character.NORMAL_SCALE, rival.getCharacter().getScaleFactor(), DELTA);
        assertEquals(Player.BASE_HEIGHT, rival.getBounds().height);
        assertTrue("No queda dentro del piso", feetY(rival) <= groundY + 1);
    }

    @Test
    public void shouldBurnFivePointsEachSecondForThreeSeconds() throws DOPOSoccerException {
        Match match = match("Colombia", "Alemania");
        Player rival = hit(match, 2);
        int afterShot = rival.getCharacter().getCurrentHealth();
        assertEquals(100 - 45, afterShot);
        assertEquals("Quemado", rival.getActiveEffect().getName());

        advance(match, 0.95f);
        assertEquals(afterShot, rival.getCharacter().getCurrentHealth());
        advance(match, 0.1f);
        assertEquals(afterShot - 5, rival.getCharacter().getCurrentHealth());
        advance(match, 1.0f);
        assertEquals(afterShot - 10, rival.getCharacter().getCurrentHealth());
        advance(match, 1.0f);
        assertEquals("15 en total, sin multiplicador", afterShot - 15, rival.getCharacter().getCurrentHealth());
        assertNull(rival.getActiveEffect());
        advance(match, 2f);
        assertEquals("Nada más después", afterShot - 15, rival.getCharacter().getCurrentHealth());
    }

    @Test
    public void shouldBurnWithAFixedDamageWhateverTheKickStat() throws DOPOSoccerException {
        Match match = match("Colombia", new PlayerStats(), "Alemania", new PlayerStats(1, 1, 10, 1));
        Player rival = match.getPlayer(1);
        rival.applyEffect(new Burned(), match);
        advance(match, 3.05f);
        assertEquals(100 - 15, rival.getCharacter().getCurrentHealth());
    }

    @Test
    public void shouldKeepTheDecoysWhileTheConfusionLastsAndRemoveThemWhenItEnds()
            throws DOPOSoccerException {
        Match match = match("Colombia", "Estados Unidos");
        // Ilusión lanzada lejos del rival: los falsos nacen y corren 1 s.
        match.getBall().resetPosition((float) field.getCenterX(), field.y + 60);
        match.getBall().markPowerShot(2, match.getPlayer(2).getCharacter().getSkill());
        advance(match, 1.0f);
        assertEquals(Illusion.DECOY_COUNT, match.getDecoyBalls().size());

        Player rival = match.getPlayer(1);
        rival.applyEffect(new Confusion(), match);
        assertEquals("No cambia el control del rival", true, rival.getActiveEffect().canMove());
        advance(match, Confusion.DURATION - 0.1f);
        assertEquals("Los falsos duran lo que dura la Confusión", Illusion.DECOY_COUNT, match.getDecoyBalls().size());
        advance(match, 0.15f);
        assertNull(rival.getActiveEffect());
        assertTrue(match.getDecoyBalls().isEmpty());
    }

    @Test
    public void shouldApplyTheConfusionWhenTheIllusionHitsTheRival() throws DOPOSoccerException {
        Match match = match("Colombia", "Estados Unidos");
        Player rival = hit(match, 2);
        assertEquals("Confusión", rival.getActiveEffect().getName());
        assertEquals(Illusion.DECOY_COUNT, match.getDecoyBalls().size());
        rival.move(1);
        rival.jump();
    }

    // ---------- Regla 8, nocaut y reglas generales ----------

    @Test
    public void shouldReplaceTheActiveEffectEndingTheOldOne() throws DOPOSoccerException {
        Match match = match("Colombia", "Camerún");
        Player rival = match.getPlayer(1);
        rival.applyEffect(new Shrunk(), match);
        assertEquals(Shrunk.SCALE, rival.getCharacter().getScaleFactor(), DELTA);

        rival.applyEffect(new Electrocuted(), match);

        assertEquals("Electrocutado", rival.getActiveEffect().getName());
        assertEquals("El onEnd del Encogido devuelve la escala", Character.NORMAL_SCALE,
                rival.getCharacter().getScaleFactor(), DELTA);
        assertEquals(groundY, feetY(rival), 1f);
    }

    @Test
    public void shouldNotApplyTheEffectWhenTheShotKnocksTheRivalOut() throws DOPOSoccerException {
        Match match = match("Colombia", "Camerún");
        Player rival = match.getPlayer(1);
        rival.getCharacter().takeDamage(70);
        hit(match, 2);

        assertEquals(0, rival.getCharacter().getCurrentHealth());
        assertTrue(rival.getCharacter().isKnockedOut());
        assertNull("Nocaut sin efecto", rival.getActiveEffect());
    }

    @Test
    public void shouldRemoveTheBurnAndKnockOutWhenItBringsHealthToZero() throws DOPOSoccerException {
        Match match = match("Colombia", "Alemania");
        Player rival = match.getPlayer(1);
        rival.getCharacter().takeDamage(95);
        rival.applyEffect(new Burned(), match);

        advance(match, 1.05f);

        assertEquals(0, rival.getCharacter().getCurrentHealth());
        assertTrue(rival.getCharacter().isKnockedOut());
        assertNull("El efecto se quita al entrar el nocaut", rival.getActiveEffect());
    }

    @Test
    public void shouldRemoveTheEffectWhenAKickKnocksOutTheAffectedRival() throws DOPOSoccerException {
        Match match = match("Colombia", "Camerún");
        Player rival = match.getPlayer(1);
        rival.applyEffect(new Shrunk(), match);
        rival.getCharacter().takeDamage(rival.getCharacter().getCurrentHealth());
        match.updateLogic(DT);

        assertNull(rival.getActiveEffect());
        assertEquals(Character.NORMAL_SCALE, rival.getCharacter().getScaleFactor(), DELTA);
    }

    @Test
    public void shouldNotGiveEffectsToAStunnedPlayer() throws DOPOSoccerException {
        Match match = match("Colombia", "Corea del Sur");
        Player rival = match.getPlayer(1);
        rival.getCharacter().applyStun(Character.STUN_DURATION);
        rival.applyEffect(new Push(), match);
        assertNull(rival.getActiveEffect());
    }

    @Test
    public void shouldNotApplyAnEffectWhenThePowerShotScoresWithoutTouchingTheRival()
            throws DOPOSoccerException {
        Match match = match("Corea del Sur", "Colombia");
        Player rival = match.getPlayer(2);
        rival.resetPosition(300, groundY - rival.getHeight());
        Rectangle rightGoal = stadium.getDer().getCoordenadasColision();
        match.getBall().resetPosition(rightGoal.x - Soccer.RADIUS - 4, groundY - 40);
        match.getBall().markPowerShot(1, match.getPlayer(1).getCharacter().getSkill());
        for (int i = 0; i < 10 && match.getScoreBoard().getScorePlayer1() == 0; i++) {
            match.updateLogic(DT);
        }
        assertEquals(1, match.getScoreBoard().getScorePlayer1());
        assertNull(rival.getActiveEffect());
    }

    @Test
    public void shouldFreezeTheEffectWhilePausedAndDuringTheGoalCelebration() throws DOPOSoccerException {
        Match match = match("Colombia", "Camerún");
        Player rival = match.getPlayer(1);
        rival.applyEffect(new Electrocuted(), match);

        match.pauseMatch();
        advance(match, 2f);
        assertEquals(3f, rival.getActiveEffect().getRemaining(), DELTA);
        match.resumeMatch();

        match.registerGoal(2);
        advance(match, Match.GOAL_CELEBRATION_TIME * 0.9f);
        assertEquals(3f, rival.getActiveEffect().getRemaining(), DELTA);
    }

    @Test
    public void shouldKeepTheEffectAfterTheKickoffOfAGoal() throws DOPOSoccerException {
        Match match = match("Colombia", "Colombia");
        Player rival = match.getPlayer(1);
        rival.applyEffect(new Shrunk(), match);
        match.registerGoal(2);
        advance(match, Match.GOAL_CELEBRATION_TIME + 0.1f);

        assertEquals("Encogido", rival.getActiveEffect().getName());
        assertEquals(Shrunk.SCALE, rival.getCharacter().getScaleFactor(), DELTA);
        assertEquals("Tras el saque sigue apoyado en el suelo", groundY, feetY(rival), 1f);
    }

    @Test
    public void shouldRemoveTheEffectsWhenTheMatchEnds() throws DOPOSoccerException {
        Match match = match("Colombia", "Colombia");
        Player rival = match.getPlayer(1);
        rival.applyEffect(new Shrunk(), match);
        match.surrender(2);
        assertNull(rival.getActiveEffect());
        assertEquals(Character.NORMAL_SCALE, rival.getCharacter().getScaleFactor(), DELTA);
    }

    @Test
    public void shouldLetAnElectrocutedPlayerActivateItsPower() throws DOPOSoccerException {
        Match match = match("Colombia", "Camerún");
        Player rival = match.getPlayer(1);
        rival.applyEffect(new Electrocuted(), match);
        rival.addPowerBonus(Player.MAX_POWER);
        rival.activatePower();
        assertTrue(rival.hasAura());
    }

    // ---------- Fachada ----------

    @Test
    public void shouldExposeTheEffectThroughTheFacade() throws DOPOSoccerException {
        HeadSoccer game = new HeadSoccer();
        assertNull(game.getPlayerEffectName(1));
        assertFalse(game.isPlayerUnderEffect(1));
        assertEquals(0f, game.getPlayerEffectRemaining(1), DELTA);

        game.createNewMatch(HeadSoccer.MODALITY_PVP, HeadSoccer.MATCH_BY_TIME, HeadSoccer.DEFAULT_STADIUM);
        Match match = game.getCurrentMatch();
        match.getPlayer(1).applyEffect(new Electrocuted(), match);
        game.updateMatchLogic(0.5f);

        assertTrue(game.isPlayerUnderEffect(1));
        assertEquals(HeadSoccer.EFFECT_ELECTROCUTED, game.getPlayerEffectName(1));
        assertEquals(2.5f, game.getPlayerEffectRemaining(1), DELTA);
        assertFalse(game.isPlayerUnderEffect(2));
        try {
            game.jumpPlayer(1);
            fail("Electrocutado no puede saltar");
        } catch (DOPOSoccerException e) {
            assertEquals(DOPOSoccerException.ACTION_BLOCKED_BY_EFFECT, e.getMessage());
        }
    }
}
