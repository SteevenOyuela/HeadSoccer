package test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import domain.Burned;
import domain.Character;
import domain.DOPOSoccerException;
import domain.HeadSoccer;
import domain.Match;
import domain.Player;
import domain.PlayerStats;
import domain.Skill;
import domain.Stadium;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import org.junit.Test;
import presentation.ImageLoader;
import presentation.MagentaKey;
import presentation.ParticleSystem;
import presentation.PowerIcons;
import presentation.CoinIcon;
import presentation.CountryFlag;
import presentation.PowerVisual;

/**
 * Fase 5, parte visual que se puede comprobar sin pantalla: el catálogo {@link PowerVisual} va en
 * el orden de los países y los íconos pierden el fondo magenta sin perder sus colores.
 */
public class HeadSoccerVisualTest {

    private static final int MAGENTA = 0xFFFF00FF;
    private static final int OUTLINE = 0xFF101010;
    private static final int VIOLET = 0xFF7C3AED;

    @Test
    public void shouldListOneVisualPerCountryInTheSameOrder() {
        PowerVisual[] visuals = PowerVisual.values();
        assertEquals("Un PowerVisual por país", HeadSoccer.COUNTRIES.length, visuals.length);
        for (int i = 0; i < visuals.length; i++) {
            assertEquals("Mismo orden que HeadSoccer.COUNTRIES", HeadSoccer.COUNTRIES[i], visuals[i].getCountry());
            assertEquals(visuals[i], PowerVisual.byCountry(HeadSoccer.COUNTRIES[i]));
            assertNotNull(visuals[i].getPrimary());
            assertNotNull(visuals[i].getSecondary());
        }
        assertEquals(PowerVisual.CAMEROON, PowerVisual.bySkillName("Rayo"));
        assertEquals(PowerVisual.UNITED_STATES, PowerVisual.bySkillName("Ilusión"));
    }

    /** Fondo magenta, un marco oscuro y, dentro, magenta y violeta: solo el fondo de afuera se va. */
    @Test
    public void shouldOnlyRemoveTheMagentaConnectedToTheBorder() {
        int size = 40;
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                boolean frame = x >= 8 && x < 32 && y >= 8 && y < 32;
                boolean inside = x >= 11 && x < 29 && y >= 11 && y < 29;
                int color = MAGENTA;
                if (frame && !inside) {
                    color = OUTLINE;
                } else if (inside) {
                    color = x < 20 ? MAGENTA : VIOLET;
                }
                image.setRGB(x, y, color);
            }
        }

        BufferedImage keyed = MagentaKey.removeConnectedToBorder(image);

        assertEquals("El fondo de afuera queda transparente", 0, keyed.getRGB(0, 0) >>> 24);
        assertEquals(0, keyed.getRGB(39, 20) >>> 24);
        assertEquals("El contorno detiene el relleno", 255, keyed.getRGB(9, 9) >>> 24);
        assertEquals("El magenta encerrado se conserva", MAGENTA, keyed.getRGB(15, 15));
        assertEquals("El violeta se conserva", VIOLET, keyed.getRGB(25, 25));
        // El filtro global sí borraría el magenta de adentro.
        assertEquals(0, MagentaKey.removeAll(image).getRGB(15, 15) >>> 24);
    }

    /** El ícono real de Rayo: sin fondo, pero con su violeta intacto (el filtro global lo borraría). */
    @Test
    public void shouldKeepTheVioletOfTheLightningIcon() {
        BufferedImage raw = ImageLoader.loadIcon(PowerVisual.CAMEROON.getIconFile());
        assertNotNull("Falta iconsResources/rayo.jpg", raw);
        BufferedImage keyed = MagentaKey.removeConnectedToBorder(raw);
        assertEquals("Esquina transparente", 0, keyed.getRGB(0, 0) >>> 24);

        int violetKept = countOpaqueViolet(keyed);
        int violetGlobal = countOpaqueViolet(MagentaKey.removeAll(raw));
        int total = raw.getWidth() * raw.getHeight();
        assertTrue("El ícono conserva mucho violeta: " + violetKept, violetKept > total / 20);
        assertTrue("Más violeta que con el filtro global (" + violetGlobal + ")", violetKept > violetGlobal);
    }

    @Test
    public void shouldGiveEveryCountryAnIcon() {
        for (PowerVisual visual : PowerVisual.values()) {
            // Un país nuevo sin archivo usa el ícono de respaldo: nunca queda sin ícono.
            BufferedImage icon = PowerIcons.icon(visual);
            assertNotNull(icon);
            assertEquals("Cuadrado", icon.getWidth(), icon.getHeight());
            assertEquals(24, PowerIcons.icon(visual, 24).getWidth());
        }
        // Los seis países del juego traen su ícono en iconsResources/.
        for (int i = 0; i < 6; i++) {
            PowerVisual visual = PowerVisual.values()[i];
            assertTrue("Existe el archivo de " + visual, PowerIcons.hasIconFile(visual));
        }
    }

    @Test
    public void shouldGiveEveryCountryAFlagFile() {
        for (PowerVisual visual : PowerVisual.values()) {
            assertNotNull("Archivo de bandera de " + visual, visual.getFlagFile());
            assertTrue("Archivo de bandera de " + visual, !visual.getFlagFile().isEmpty());
        }
        // Los seis países del juego traen su bandera en flagResources/; uno desconocido no.
        for (int i = 0; i < 6; i++) {
            PowerVisual visual = PowerVisual.values()[i];
            assertNotNull("Existe " + visual.getFlagFile(), ImageLoader.loadFlag(visual.getFlagFile()));
            assertTrue(CountryFlag.hasFlagFile(visual.getCountry()));
        }
        assertTrue(!CountryFlag.hasFlagFile("Atlántida"));
        assertTrue(!CountryFlag.hasFlagFile(null));
    }

    // ---------- Partículas ----------

    @Test
    public void shouldKeepParticlesWithinTheBudgetAndRemoveTheDeadOnes() {
        ParticleSystem particles = new ParticleSystem();
        for (int i = 0; i < ParticleSystem.MAX_PARTICLES + 50; i++) {
            particles.spawn(ParticleSystem.Type.SPARK, 100, 100, 10, -50, i % 2 == 0 ? 0.1f : 1f, 2, java.awt.Color.YELLOW);
        }
        assertEquals("Nunca pasa del máximo preasignado", ParticleSystem.MAX_PARTICLES, particles.size());

        particles.update(0.2f);
        assertEquals("Las de vida corta murieron", ParticleSystem.MAX_PARTICLES / 2, particles.size());

        particles.setBudget(10);
        particles.clear();
        for (int i = 0; i < 20; i++) {
            particles.spawn(ParticleSystem.Type.SMOKE, 0, 0, 0, 0, 1f, 3, java.awt.Color.GRAY);
        }
        assertEquals("Respeta el presupuesto reducido", 10, particles.size());
        particles.clear();
        assertEquals(0, particles.size());
    }

    // ---------- Descripciones del dominio para las tarjetas de país ----------

    /** Nombre y duración del efecto de cada país: la tabla "Efectos (Fase 4)" de CLAUDE.md. */
    @Test
    public void shouldMatchTheEffectTableOfClaudeMd() throws DOPOSoccerException {
        Object[][] table = {
            { "Colombia", "Encogido", 4f }, { "Corea del Sur", "Empuje", 1.5f },
            { "Camerún", "Electrocutado", 3f }, { "Nigeria", "Inconsciente", 3f },
            { "Estados Unidos", "Confusión", 2.5f }, { "Alemania", "Quemado", 3f },
        };
        for (Object[] row : table) {
            String country = (String) row[0];
            assertEquals(country, row[1], HeadSoccer.getCountryEffectName(country));
            assertEquals(country, (Float) row[2], HeadSoccer.getCountryEffectDuration(country), 0.001f);
        }
        try {
            HeadSoccer.getCountryEffectName("Brasil");
            fail("Brasil no está en el catálogo");
        } catch (DOPOSoccerException e) {
            assertEquals(DOPOSoccerException.INVALID_COUNTRY, e.getMessage());
        }
    }

    // ---------- Evento de golpe ----------

    private static Match match(String country1, PlayerStats stats1, String country2, PlayerStats stats2)
            throws DOPOSoccerException {
        Character c1 = new Character("Uno", country1, stats1, skillOf(country1));
        Character c2 = new Character("Dos", country2, stats2, skillOf(country2));
        Match match = new Match(HeadSoccer.MODALITY_PVP, null, Match.BY_TIME, 3, new Stadium("Prueba", 0.85f), c1, c2);
        match.startMatch();
        match.updateLogic(0.016f);
        return match;
    }

    private static Skill skillOf(String country) {
        return HeadSoccer.COUNTRY_SKILLS[Arrays.asList(HeadSoccer.COUNTRIES).indexOf(country)];
    }

    @Test
    public void shouldRecordThePowerShotHitOfTheStatementExample() throws DOPOSoccerException {
        Match match = match("Colombia", new PlayerStats(1, 1, 1, 3), "Camerún", new PlayerStats(1, 1, 5, 1));
        assertEquals(0, match.getLastHitSequence());
        Rectangle body = match.getPlayer(1).getBounds();
        match.getBall().resetPosition(body.x + 8, (float) body.getCenterY());
        match.getBall().markPowerShot(2, match.getPlayer(2).getCharacter().getSkill());

        match.updateLogic(0.016f);

        assertEquals(1, match.getLastHitSequence());
        assertEquals(1, match.getLastHitTargetId());
        assertEquals(84, match.getLastHitDamage());
        assertEquals(Match.HIT_POWER_SHOT, match.getLastHitKind());
    }

    @Test
    public void shouldCountEveryHitWithItsDamageAndKind() throws DOPOSoccerException {
        HeadSoccer game = new HeadSoccer();
        game.createNewMatch(HeadSoccer.MODALITY_PVP, HeadSoccer.MATCH_BY_TIME, HeadSoccer.DEFAULT_STADIUM);
        game.updateMatchLogic(0.016f);
        Match match = game.getCurrentMatch();
        assertEquals(0, game.getLastHitSequence());
        assertNull(game.getLastHitKind());

        // Patada del J1 pegado al J2 (sin balón al alcance).
        Player kicker = match.getPlayer(1);
        Player rival = match.getPlayer(2);
        kicker.resetPosition(rival.getPosX() - kicker.getWidth() - 4, rival.getPosY());
        match.getBall().resetPosition(100, 200);
        game.playerKick(1);
        assertEquals(1, game.getLastHitSequence());
        assertEquals(2, game.getLastHitTargetId());
        assertEquals(10, game.getLastHitDamage());
        assertEquals(HeadSoccer.HIT_KICK, game.getLastHitKind());

        // Quemadura: un −5 por segundo, cada uno es un golpe.
        rival.applyEffect(new Burned(), match);
        for (int i = 0; i < 66; i++) {
            game.updateMatchLogic(0.016f);
        }
        assertEquals(2, game.getLastHitSequence());
        assertEquals(5, game.getLastHitDamage());
        assertEquals(HeadSoccer.HIT_BURN, game.getLastHitKind());

        // Sin daño (aturdido) no hay golpe.
        rival.getCharacter().applyStun(3f);
        match.recordHit(1, 0, Match.HIT_KICK);
        assertEquals(2, game.getLastHitSequence());
    }

    @Test
    public void shouldExposeTheSkillNameOfThePowerShotOnTheBall() throws DOPOSoccerException {
        HeadSoccer game = new HeadSoccer();
        assertNull(game.getBallPowerShotSkillName());
        game.createNewMatch(HeadSoccer.MODALITY_PVP, HeadSoccer.MATCH_BY_TIME, HeadSoccer.DEFAULT_STADIUM);
        assertNull(game.getBallPowerShotSkillName());
        Match match = game.getCurrentMatch();
        match.getBall().markPowerShot(2, match.getPlayer(2).getCharacter().getSkill());
        assertEquals("Aura Azul", game.getBallPowerShotSkillName());
    }

    private static int countOpaqueViolet(BufferedImage image) {
        int count = 0;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int argb = image.getRGB(x, y);
                int r = (argb >> 16) & 0xFF;
                int g = (argb >> 8) & 0xFF;
                int b = argb & 0xFF;
                if ((argb >>> 24) > 200 && b > g + 40 && r > g + 15 && b > 90) {
                    count++;
                }
            }
        }
        return count;
    }

    /** La moneda sale de iconsResources/coin.jpg: sin fondo magenta y con el hueco central transparente. */
    @Test
    public void coinShouldBeDrawnFromTheImageWithTransparentBackgroundAndHole() {
        assertNotNull("Falta iconsResources/coin.jpg", ImageLoader.loadIcon("coin"));
        int size = 64;
        BufferedImage canvas = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = canvas.createGraphics();
        CoinIcon.paint(g2, 0, 0, size);
        g2.dispose();
        int center = size / 2;
        assertEquals("El hueco del centro debe ser transparente", 0, canvas.getRGB(center, center) >>> 24);
        assertEquals("La esquina debe ser transparente", 0, canvas.getRGB(1, 1) >>> 24);
        // El anillo dorado, entre el hueco y el borde, es opaco.
        int ring = canvas.getRGB(center, size / 5);
        assertEquals(255, ring >>> 24);
        assertTrue("El anillo es dorado (más rojo que azul)", ((ring >> 16) & 0xFF) > (ring & 0xFF) + 60);
    }
}
