package test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import domain.Ball;
import domain.BlueAura;
import domain.Bomb;
import domain.Character;
import domain.DOPOSoccerException;
import domain.FireBall;
import domain.HeadSoccer;
import domain.Illusion;
import domain.Lightning;
import domain.Match;
import domain.Player;
import domain.PlayerStats;
import domain.Shrink;
import domain.Skill;
import domain.Soccer;
import domain.Stadium;
import domain.Basket;
import domain.Tornado;
import java.awt.Rectangle;
import java.util.Arrays;
import org.junit.Before;
import org.junit.Test;

/**
 * Tiros de poder polimórficos por país (enunciado: Personajes y poderes, reglas 4 a 6, y Anexo 1).
 */
public class HeadSoccerSkillTest {

    private static final float DT = 0.016f;
    private static final float DELTA = 0.01f;
    private static final float FRICTION = 0.85f;

    private Stadium stadium;
    private Rectangle field;
    private float groundY;

    @Before
    public void setUp() {
        stadium = new Stadium("Prueba", FRICTION);
        field = stadium.getLimitesCancha();
        groundY = field.y + field.height;
    }

    // ---------- Ayudas ----------

    /** Partido Jugador vs Jugador entre los dos países (el J1 juega a la derecha y el J2 a la izquierda). */
    private Match match(String country1, PlayerStats stats1, String country2, PlayerStats stats2)
            throws DOPOSoccerException {
        Character c1 = new Character("Uno", country1, stats1, skillOf(country1));
        Character c2 = new Character("Dos", country2, stats2, skillOf(country2));
        Match match = new Match(HeadSoccer.MODALITY_PVP, null, Match.BY_TIME, 1, stadium, c1, c2);
        match.startMatch();
        // Un paso para que los jugadores queden apoyados en el suelo.
        match.updateLogic(DT);
        return match;
    }

    private Match match(String country1, String country2) throws DOPOSoccerException {
        return match(country1, new PlayerStats(), country2, new PlayerStats());
    }

    private static Skill skillOf(String country) {
        return HeadSoccer.COUNTRY_SKILLS[Arrays.asList(HeadSoccer.COUNTRIES).indexOf(country)];
    }

    /** Pone el balón quieto en (x, y) con el tiro de poder del jugador {@code owner}. */
    private static void markedBallAt(Match match, int owner, float x, float y) {
        Ball ball = match.getBall();
        ball.resetPosition(x, y);
        ball.markPowerShot(owner, match.getPlayer(owner).getCharacter().getSkill());
    }

    /** Lanza el tiro sobre un balón suelto y avanza la física en el orden de Match.updateBall. */
    private void fly(Ball ball, Skill skill, int frames) {
        for (int i = 0; i < frames; i++) {
            ball.updatePhysics(DT, Match.GRAVITY, FRICTION);
            if (ball.hasPowerShot()) {
                skill.updateShot(ball, DT, field, groundY);
                ball.updatePowerShot(DT);
            }
            ball.checkCollision(field, stadium.getIzq(), stadium.getDer());
        }
    }

    private Ball launched(Ball ball, Skill skill, float x, float y, int direction) {
        ball.resetPosition(x, y);
        ball.markPowerShot(1, skill);
        skill.launch(ball, direction, null);
        return ball;
    }

    private void moveAway(Player player, float x) {
        player.resetPosition(x, groundY - player.getHeight());
    }

    // ---------- 1. Catálogo ----------

    @Test
    public void shouldOfferSixCountriesEachWithItsOwnSkill() throws DOPOSoccerException {
        // Los seis del juego van primero y en este orden; se pueden agregar más al final (Canadá).
        assertEquals(Arrays.asList("Colombia", "Corea del Sur", "Camerún", "Nigeria", "Estados Unidos", "Alemania"),
                Arrays.asList(HeadSoccer.COUNTRIES).subList(0, 6));
        assertEquals(HeadSoccer.COUNTRIES.length, HeadSoccer.COUNTRY_SKILLS.length);
        assertSkill("Colombia", Shrink.class, "Encogimiento", 35, "Encogido", 4f);
        assertSkill("Corea del Sur", BlueAura.class, "Aura Azul", 40, "Empuje", 1.5f);
        assertSkill("Camerún", Lightning.class, "Rayo", 60, "Electrocutado", 3f);
        assertSkill("Nigeria", Tornado.class, "Tornado", 40, "Inconsciente", 3f);
        assertSkill("Estados Unidos", Illusion.class, "Ilusión", 30, "Confusión", 3.0f);
        assertSkill("Alemania", FireBall.class, "Bola de Fuego", 45, "Quemado", 3f);
        assertEquals("Colombia", HeadSoccer.DEFAULT_PLAYER1_COUNTRY);
        assertEquals("Corea del Sur", HeadSoccer.DEFAULT_PLAYER2_COUNTRY);
    }

    private static void assertSkill(String country, Class<?> type, String name, int damage, String effect,
            float duration) throws DOPOSoccerException {
        Skill skill = skillOf(country);
        assertEquals(type, skill.getClass());
        assertEquals(name, skill.getName());
        assertEquals(damage, skill.getShotDamage());
        assertEquals(effect, skill.getEffectName());
        assertEquals(duration, skill.getEffectDuration(), DELTA);
        assertEquals(name, HeadSoccer.getCountrySkillName(country));
        assertEquals(damage, HeadSoccer.getCountryShotDamage(country));
    }

    @Test
    public void shouldGiveEachCharacterTheSkillOfItsCountry() throws DOPOSoccerException {
        HeadSoccer game = new HeadSoccer();
        game.createNewMatch(HeadSoccer.MODALITY_PVP, null, HeadSoccer.MATCH_BY_TIME, 1,
                "Ana", "Camerún", "PibeValderrama", "Beto", "Alemania", "PibeValderrama",
                HeadSoccer.DEFAULT_STADIUM, HeadSoccer.DEFAULT_BALL_TYPE);

        assertTrue(game.getCurrentMatch().getPlayer(1).getCharacter().getSkill() instanceof Lightning);
        assertTrue(game.getCurrentMatch().getPlayer(2).getCharacter().getSkill() instanceof FireBall);
        assertEquals("Rayo", game.getPlayerSkillName(1));
        assertEquals("Bola de Fuego", game.getPlayerSkillName(2));
        assertEquals("", new HeadSoccer().getPlayerSkillName(1));
    }

    @Test
    public void shouldGiveTheMachineACountryOfTheCatalogAndItsSkill() throws DOPOSoccerException {
        HeadSoccer game = new HeadSoccer();
        game.createNewMatch(HeadSoccer.MODALITY_PVM, "Experta", HeadSoccer.MATCH_BY_TIME, 1,
                "Ana", "Nigeria", "PibeValderrama", null, null, null, HeadSoccer.DEFAULT_STADIUM, HeadSoccer.DEFAULT_BALL_TYPE);
        String country = game.getPlayerCountry(2);

        assertTrue(Arrays.asList(HeadSoccer.COUNTRIES).contains(country));
        assertEquals(HeadSoccer.getCountrySkillName(country), game.getPlayerSkillName(2));
    }

    @Test
    public void shouldRejectCountriesOutOfTheCatalog() {
        HeadSoccer game = new HeadSoccer();
        try {
            game.registerProfile("Ana", "Brasil");
            fail("Brasil ya no está en el catálogo");
        } catch (DOPOSoccerException e) {
            assertEquals(DOPOSoccerException.INVALID_COUNTRY, e.getMessage());
        }
        try {
            game.createNewMatch(HeadSoccer.MODALITY_PVP, null, HeadSoccer.MATCH_BY_TIME, 1,
                    "Ana", "Japón", "PibeValderrama", "Beto", "Nigeria", "PibeValderrama",
                    HeadSoccer.DEFAULT_STADIUM, HeadSoccer.DEFAULT_BALL_TYPE);
            fail("País del jugador 1 inválido");
        } catch (DOPOSoccerException e) {
            assertEquals(DOPOSoccerException.INVALID_COUNTRY, e.getMessage());
        }
        try {
            game.createNewMatch(HeadSoccer.MODALITY_PVP, null, HeadSoccer.MATCH_BY_TIME, 1,
                    "Ana", "Nigeria", "PibeValderrama", "Beto", "Uruguay", "PibeValderrama",
                    HeadSoccer.DEFAULT_STADIUM, HeadSoccer.DEFAULT_BALL_TYPE);
            fail("País del jugador 2 inválido");
        } catch (DOPOSoccerException e) {
            assertEquals(DOPOSoccerException.INVALID_COUNTRY, e.getMessage());
        }
        try {
            HeadSoccer.getCountrySkillName("Francia");
            fail("Francia no tiene poder");
        } catch (DOPOSoccerException e) {
            assertEquals(DOPOSoccerException.INVALID_COUNTRY, e.getMessage());
        }
        assertNull("No se creó ningún partido", game.getCurrentMatch());
    }

    @Test
    public void shouldUseTheDefaultCountryWhenTheProfileHasNone() throws DOPOSoccerException {
        HeadSoccer game = new HeadSoccer();
        game.registerProfile("Ana", "  ");
        assertEquals("Colombia", game.getActiveProfile().getCountry());
    }

    // ---------- 2. Daño ----------

    @Test
    public void shouldComputeTheDamageWithTheKickMultiplier() {
        assertEquals(84, new Lightning().computeDamage(1.4f));
        assertEquals(40, new BlueAura().computeDamage(1.0f));
        assertEquals(42, new Illusion().computeDamage(1.4f));
    }

    @Test
    public void shouldReproduceTheExampleOfTheStatementWhenTheShotHitsTheRival() throws DOPOSoccerException {
        // Tiradora de Camerún (J2) con Kick 5 contra un rival (J1) con Survival 3: 60 × 1,4 = 84 → 120 − 84 = 36.
        Match match = match("Colombia", new PlayerStats(1, 1, 1, 3), "Camerún", new PlayerStats(1, 1, 5, 1));
        Player rival = match.getPlayer(1);
        assertEquals(120, rival.getCharacter().getCurrentHealth());
        Rectangle body = rival.getBounds();
        // En el lado del cuerpo por el que llega el tiro (el J2 tira hacia la derecha).
        markedBallAt(match, 2, body.x + 8, (float) body.getCenterY());

        match.updateLogic(DT);

        assertEquals(36, rival.getCharacter().getCurrentHealth());
        assertFalse("El impacto borra la marca", match.getBall().hasPowerShot());
        assertTrue("El balón rebota hacia atrás", match.getBall().getVelocityX() < 0);
        assertEquals(Lightning.SPEED / 2, Math.abs(match.getBall().getVelocityX()), 1f);
        assertEquals("Electrocutado", rival.getActiveEffect().getName());
        assertEquals(3f, rival.getActiveEffect().getRemaining(), DELTA);
        assertNull("El tirador no sufre su propio efecto", match.getPlayer(2).getActiveEffect());
    }

    @Test
    public void shouldNotDamageTheShooterWithItsOwnShot() throws DOPOSoccerException {
        Match match = match("Colombia", "Camerún");
        Player shooter = match.getPlayer(2);
        Rectangle body = shooter.getBounds();
        markedBallAt(match, 2, (float) body.getCenterX(), (float) body.getCenterY());

        match.updateLogic(DT);

        assertEquals(100, shooter.getCharacter().getCurrentHealth());
    }

    @Test
    public void shouldCountTheGoalWithoutDamageWhenTheShotDoesNotTouchTheRival() throws DOPOSoccerException {
        Match match = match("Colombia", "Corea del Sur");
        Player rival = match.getPlayer(1);
        moveAway(rival, 300);
        Rectangle rightGoal = stadium.getDer().getCoordenadasColision();
        markedBallAt(match, 2, rightGoal.x - Soccer.RADIUS - 4, groundY - 40);

        for (int i = 0; i < 10 && match.getScoreBoard().getScorePlayer2() == 0; i++) {
            match.updateLogic(DT);
        }

        assertEquals("El gol cuenta", 1, match.getScoreBoard().getScorePlayer2());
        assertEquals("Sin daño", 100, rival.getCharacter().getCurrentHealth());
        assertFalse(match.getBall().hasPowerShot());
        assertNull("Sin efecto", rival.getActiveEffect());
    }

    @Test
    public void shouldApplyTheImpactEvenIfTheRivalHeadsTheBallInTheSameFrame() throws DOPOSoccerException {
        Match match = match("Colombia", "Corea del Sur");
        Player rival = match.getPlayer(1);
        // El balón cae sobre la cabeza del rival: el cabeceo borraría la marca si se revisara antes.
        markedBallAt(match, 2, rival.getPosX() + rival.getWidth() / 2, rival.getPosY() - Soccer.RADIUS + 8);

        match.updateLogic(DT);

        assertEquals(100 - 40, rival.getCharacter().getCurrentHealth());
        assertFalse(match.getBall().hasPowerShot());
    }

    @Test
    public void shouldApplyTheImpactWhenTheRivalKicksABallThatTouchesItsBody() throws DOPOSoccerException {
        HeadSoccer game = new HeadSoccer();
        game.createNewMatch(HeadSoccer.MODALITY_PVP, HeadSoccer.MATCH_BY_TIME, HeadSoccer.DEFAULT_STADIUM);
        game.updateMatchLogic(DT);
        Match match = game.getCurrentMatch();
        Rectangle body = match.getPlayer(1).getBounds();
        markedBallAt(match, 2, body.x + 4, (float) body.getCenterY());

        try {
            game.playerKick(1);
            fail("El Empuje del impacto ya no le deja patear");
        } catch (DOPOSoccerException e) {
            assertEquals(DOPOSoccerException.ACTION_BLOCKED_BY_EFFECT, e.getMessage());
        }

        assertEquals(100 - 40, game.getPlayerHealth(1));
        assertFalse(game.isBallPowerShot());
        assertEquals(HeadSoccer.EFFECT_PUSH, game.getPlayerEffectName(1));
    }

    @Test
    public void shouldDeflectTheShotWithoutDamageWhenTheRivalReachesItWithTheFoot() throws DOPOSoccerException {
        HeadSoccer game = new HeadSoccer();
        game.createNewMatch(HeadSoccer.MODALITY_PVP, HeadSoccer.MATCH_BY_TIME, HeadSoccer.DEFAULT_STADIUM);
        game.updateMatchLogic(DT);
        Match match = game.getCurrentMatch();
        Player rival = match.getPlayer(1);
        // El J1 mira a la izquierda: el balón queda delante de su pie, sin tocar su cuerpo.
        float footY = rival.getPosY() + rival.getHeight() - (rival.getHeight() - rival.getWidth()) / 2;
        markedBallAt(match, 2, rival.getPosX() - Soccer.RADIUS - 10, footY);

        game.playerKick(1);
        game.updateMatchLogic(DT);

        assertFalse("El toque del rival borra la marca", game.isBallPowerShot());
        assertEquals(100, game.getPlayerHealth(1));
        assertTrue("La patada lo desvía hacia la izquierda", match.getBall().getVelocityX() < 0);
    }

    // ---------- 3. Trayectorias ----------

    @Test
    public void shouldLaunchTheBlueAuraStraightAndWithoutLosingSpeed() {
        Skill skill = new BlueAura();
        Ball ball = launched(new Soccer(), skill, 300, field.y + 150, 1);
        for (int i = 0; i < 30; i++) {
            fly(ball, skill, 1);
            assertEquals(0f, ball.getVelocityY(), 0.0001f);
            assertTrue(Math.abs(ball.getVelocityX()) >= BlueAura.SPEED - 0.5f);
            assertEquals(field.y + 150, ball.getPosY(), 0.01f);
        }
        assertTrue(ball.getVelocityX() > 0);
    }

    @Test
    public void shouldLiftAStraightShotKickedFromTheGroundAndKeepItStraight() {
        Skill skill = new BlueAura();
        Ball ball = new Soccer();
        ball.resetPosition(300, groundY - Soccer.RADIUS);
        ball.checkCollision(field, stadium.getIzq(), stadium.getDer());
        assertTrue(ball.isOnGround());
        ball.markPowerShot(1, skill);
        skill.launch(ball, 1, null);

        float lifted = groundY - Soccer.RADIUS - Skill.GROUND_SHOT_LIFT;
        assertEquals(lifted, ball.getPosY(), 0.01f);
        fly(ball, skill, 20);
        assertEquals("Vuela recto a esa altura", lifted, ball.getPosY(), 0.01f);
    }

    @Test
    public void shouldKeepTheBlueAuraSpeedAfterBouncingOnAWall() {
        Skill skill = new BlueAura();
        Ball ball = launched(new Soccer(), skill, field.x + field.width - 60, field.y + 150, 1);
        fly(ball, skill, 20);
        assertTrue("Rebotó en la pared derecha", ball.getVelocityX() < 0);
        assertEquals(BlueAura.SPEED, Math.abs(ball.getVelocityX()), 1f);
    }

    @Test
    public void shouldZigzagTheLightningAroundAStraightLine() {
        Skill skill = new Lightning();
        float startY = field.y + 150;
        Ball ball = launched(new Soccer(), skill, 200, startY, 1);
        float minY = startY;
        float maxY = startY;
        for (int i = 0; i < 60; i++) {
            fly(ball, skill, 1);
            minY = Math.min(minY, ball.getPosY());
            maxY = Math.max(maxY, ball.getPosY());
            assertEquals(Lightning.SPEED, Math.abs(ball.getVelocityX()), 1f);
        }
        assertTrue("Hay zigzag", maxY - minY > 2);
        assertTrue("Solo de pocos píxeles", maxY - minY <= 2 * Lightning.ZIGZAG_AMPLITUDE + 1);
    }

    @Test
    public void shouldKeepTheTornadoCloseToTheGround() {
        Skill skill = new Tornado();
        Ball ball = launched(new Soccer(), skill, 200, field.y + 100, 1);
        fly(ball, skill, 40);
        int bounces = 0;
        boolean wasRising = false;
        for (int i = 0; i < 120; i++) {
            fly(ball, skill, 1);
            float height = groundY - (ball.getPosY() + ball.getRadius());
            assertTrue("Altura " + height, height <= 40);
            boolean atWall = ball.getPosX() - ball.getRadius() <= field.x + 1
                    || ball.getPosX() + ball.getRadius() >= field.x + field.width - 1;
            if (!atWall) {
                // En el cuadro del rebote en la pared manda el rebote; en el siguiente, el tiro.
                assertEquals(Tornado.SPEED, Math.abs(ball.getVelocityX()), 1f);
            }
            boolean rising = ball.getVelocityY() < 0;
            if (rising && !wasRising) {
                bounces++;
            }
            wasRising = rising;
        }
        assertTrue("Rebota muchas veces: " + bounces, bounces >= 4);
    }

    @Test
    public void shouldLaunchTheShrinkShotAsAGlobeThatDivesWithDoubleGravity() {
        Skill skill = new Shrink();
        float startY = groundY - 40;
        Ball ball = launched(new Soccer(), skill, 200, startY, 1);
        assertEquals(Shrink.LAUNCH_SPEED_Y, ball.getVelocityY(), DELTA);
        float highest = startY;
        float previousVy = ball.getVelocityY();
        boolean checkedDive = false;
        for (int i = 0; i < 120 && !checkedDive; i++) {
            fly(ball, skill, 1);
            highest = Math.min(highest, ball.getPosY());
            if (previousVy >= 0 && ball.getVelocityY() > 0) {
                // Bajando: la velocidad crece al doble de la gravedad normal.
                assertEquals(2 * Match.GRAVITY * DT, ball.getVelocityY() - previousVy, 0.5f);
                checkedDive = true;
            }
            previousVy = ball.getVelocityY();
        }
        assertTrue(checkedDive);
        assertTrue("Sube alto", startY - highest > 150);
    }

    @Test
    public void shouldLaunchTheFireBallFastWithAQuarterOfTheGravity() {
        Skill skill = new FireBall();
        Ball ball = launched(new Soccer(), skill, 100, field.y + 100, 1);
        fly(ball, skill, 30);
        assertEquals(FireBall.SPEED, ball.getVelocityX(), 1f);
        assertEquals(0.25f * Match.GRAVITY * DT * 30, ball.getVelocityY(), 1f);
    }

    @Test
    public void shouldLaunchTheShotTheSameWayWithEveryKindOfBall() {
        for (Ball ball : new Ball[] { new Soccer(), new Basket(), new Bomb() }) {
            Skill skill = new BlueAura();
            launched(ball, skill, 300, field.y + 150, -1);
            fly(ball, skill, 10);
            assertEquals(-BlueAura.SPEED, ball.getVelocityX(), 1f);
            assertEquals(0f, ball.getVelocityY(), 0.0001f);
        }
    }

    @Test
    public void shouldKeepTheBombFuseRunningDuringAPowerShot() {
        Bomb bomb = new Bomb();
        Skill skill = new FireBall();
        launched(bomb, skill, 300, field.y + 150, 1);
        float before = bomb.getFuseTimeRemaining();
        fly(bomb, skill, 50);
        assertEquals(before - 50 * DT, bomb.getFuseTimeRemaining(), 0.01f);
    }

    @Test
    public void shouldReturnToNormalPhysicsWhenTheMarkIsCleared() {
        Skill skill = new BlueAura();
        Ball ball = launched(new Soccer(), skill, 300, field.y + 150, 1);
        fly(ball, skill, 5);
        assertEquals(0f, ball.getVelocityY(), 0.0001f);

        ball.clearPowerShot();
        fly(ball, skill, 10);

        assertTrue("Vuelve a caer con la gravedad", ball.getVelocityY() > 100);
        assertTrue("Y con el rozamiento del aire", ball.getVelocityX() < BlueAura.SPEED);
    }

    @Test
    public void shouldLaunchTheShotInTheMatchWhenTheBallIsKickedWithAura() throws DOPOSoccerException {
        Match match = match("Colombia", "Corea del Sur");
        Player shooter = match.getPlayer(2);
        shooter.addPowerBonus(Player.MAX_POWER);
        shooter.activatePower();
        Ball ball = match.getBall();
        ball.resetPosition(shooter.getPosX() + shooter.getWidth() + Soccer.RADIUS, groundY - Soccer.RADIUS);

        shooter.kick(ball, match.getPlayer(1));
        match.updateLogic(DT);

        assertTrue(ball.hasPowerShot());
        assertEquals("El Aura Azul reemplaza la patada normal", BlueAura.SPEED, ball.getVelocityX(), 1f);
        assertEquals(0f, ball.getVelocityY(), 0.0001f);
    }

    // ---------- 4. Ilusión ----------

    @Test
    public void shouldCreateSevenDecoysThatVanishAfterTwoAndAHalfSeconds() throws DOPOSoccerException {
        HeadSoccer game = new HeadSoccer();
        game.createNewMatch(HeadSoccer.MODALITY_PVP, null, HeadSoccer.MATCH_BY_TIME, 1,
                "Ana", "Colombia", "PibeValderrama", "Beto", "Estados Unidos", "PibeValderrama",
                HeadSoccer.DEFAULT_STADIUM, HeadSoccer.BALL_BASKET);
        Match match = game.getCurrentMatch();
        markedBallAt(match, 2, (float) field.getCenterX(), field.y + 60);
        assertFalse("Con Ilusión no hay halo", new Illusion().showsPowerHalo());
        assertTrue(new BlueAura().showsPowerHalo());

        game.updateMatchLogic(DT);

        assertEquals(Illusion.DECOY_COUNT, game.getDecoyBallBounds().size());
        assertEquals(7, Illusion.DECOY_COUNT);
        assertTrue(game.isBallPowerShot());
        assertFalse("El balón real no lleva halo", game.isBallPowerHaloVisible());
        int diameter = game.getBallBounds().width;
        for (Rectangle decoy : game.getDecoyBallBounds()) {
            assertEquals("Mismo tamaño que el real", diameter, decoy.width);
        }

        float elapsed = DT;
        while (elapsed < Illusion.DECOY_LIFETIME - 0.05f) {
            game.updateMatchLogic(DT);
            elapsed += DT;
            assertEquals("Los falsos no hacen goles", "0 - 0", game.getScoreText());
        }
        assertEquals(7, game.getDecoyBallBounds().size());
        for (int i = 0; i < 6; i++) {
            game.updateMatchLogic(DT);
        }
        assertTrue(game.getDecoyBallBounds().isEmpty());
    }

    @Test
    public void shouldKeepTheDecoysInsideTheField() throws DOPOSoccerException {
        Match match = match("Colombia", "Estados Unidos");
        markedBallAt(match, 2, (float) field.getCenterX(), field.y + 60);
        match.updateLogic(DT);
        for (int i = 0; i < 140; i++) {
            match.updateLogic(DT);
            for (Rectangle decoy : decoyBounds(match)) {
                assertTrue(field.contains(decoy));
            }
        }
    }

    private static java.util.List<Rectangle> decoyBounds(Match match) {
        java.util.List<Rectangle> bounds = new java.util.ArrayList<>();
        match.getDecoyBalls().forEach(decoy -> bounds.add(decoy.getBounds()));
        return bounds;
    }

    @Test
    public void shouldRemoveTheDecoysOnKickoffAndAtTheEndOfTheMatch() throws DOPOSoccerException {
        Match match = match("Colombia", "Estados Unidos");
        markedBallAt(match, 2, (float) field.getCenterX(), field.y + 60);
        match.updateLogic(DT);
        assertEquals(7, match.getDecoyBalls().size());
        match.kickoff();
        assertTrue(match.getDecoyBalls().isEmpty());

        markedBallAt(match, 2, (float) field.getCenterX(), field.y + 60);
        match.updateLogic(DT);
        assertEquals(7, match.getDecoyBalls().size());
        match.surrender(1);
        assertTrue(match.getDecoyBalls().isEmpty());
    }

    @Test
    public void shouldNotCreateDecoysForOtherSkillsAndHaveNoneWithoutAMatch() throws DOPOSoccerException {
        Match match = match("Colombia", "Nigeria");
        markedBallAt(match, 2, (float) field.getCenterX(), field.y + 60);
        match.updateLogic(DT);
        assertTrue(match.getDecoyBalls().isEmpty());
        assertTrue(new HeadSoccer().getDecoyBallBounds().isEmpty());
        assertFalse(new HeadSoccer().isBallPowerHaloVisible());
    }

    @Test
    public void shouldShowTheHaloForEveryShotExceptTheIllusion() throws DOPOSoccerException {
        HeadSoccer game = new HeadSoccer();
        game.createNewMatch(HeadSoccer.MODALITY_PVP, HeadSoccer.MATCH_BY_TIME, HeadSoccer.DEFAULT_STADIUM);
        markedBallAt(game.getCurrentMatch(), 2, (float) field.getCenterX(), field.y + 60);
        assertTrue(game.isBallPowerHaloVisible());
    }
}
