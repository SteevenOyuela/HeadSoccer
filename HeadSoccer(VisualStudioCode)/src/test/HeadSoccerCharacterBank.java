package test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import domain.Character;
import domain.DOPOSoccerException;
import domain.HeadSoccer;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import org.junit.Before;
import org.junit.Test;

/**
 * Pruebas del banco de personajes: crear un partido con personajes del catálogo, rechazar ids
 * desconocidos, que cada personaje tenga el país elegido y que la máquina sortee su personaje y
 * su país (las estadísticas son del jugador: ver HeadSoccerCycle5Test).
 */
public class HeadSoccerCharacterBank {

    private HeadSoccer game;

    @Before
    public void setUp() {
        game = new HeadSoccer();
    }

    private void createMatch(String character1, String character2) throws DOPOSoccerException {
        game.createNewMatch(HeadSoccer.MODALITY_PVP, null, HeadSoccer.MATCH_BY_TIME, 1,
                "Ana", "Camerún", character1, "Beto", "Alemania", character2,
                HeadSoccer.DEFAULT_STADIUM, HeadSoccer.DEFAULT_BALL_TYPE);
    }

    @Test
    public void shouldCreateMatchWithChosenCharacters() throws DOPOSoccerException {
        createMatch("RigobertoUran", "PibeValderrama");

        assertEquals("RigobertoUran", game.getPlayerCharacterId(1));
        assertEquals("PibeValderrama", game.getPlayerCharacterId(2));
        assertEquals("Ana", game.getPlayerName(1));
        assertEquals("Beto", game.getPlayerName(2));
    }

    @Test
    public void shouldRejectUnknownCharacterId() {
        try {
            createMatch("PibeValderrama", "NoExiste");
            fail("Se esperaba DOPOSoccerException por personaje inválido");
        } catch (DOPOSoccerException e) {
            assertEquals(DOPOSoccerException.INVALID_CHARACTER, e.getMessage());
        }
        assertNull(game.getCurrentMatch());
    }

    @Test
    public void shouldRejectNullCharacterId() {
        try {
            createMatch(null, "PibeValderrama");
            fail("Se esperaba DOPOSoccerException por personaje nulo");
        } catch (DOPOSoccerException e) {
            assertEquals(DOPOSoccerException.INVALID_CHARACTER, e.getMessage());
        }
    }

    @Test
    public void shouldGiveCharacterTheChosenCountry() throws DOPOSoccerException {
        createMatch("PibeValderrama", "RigobertoUran");

        Character character1 = game.getCurrentMatch().getPlayer(1).getCharacter();
        Character character2 = game.getCurrentMatch().getPlayer(2).getCharacter();
        assertEquals("PibeValderrama", character1.getCharacterId());
        assertEquals("RigobertoUran", character2.getCharacterId());
        assertEquals("Camerún", character1.getCountry());
        assertEquals("Alemania", character2.getCountry());
        assertEquals("Camerún", game.getPlayerCountry(1));
    }

    @Test
    public void shouldUseDefaultCharacterInOverloadsWithoutCharacter() throws DOPOSoccerException {
        game.createNewMatch(HeadSoccer.MODALITY_PVP, HeadSoccer.MATCH_BY_TIME, HeadSoccer.DEFAULT_STADIUM);

        assertEquals(HeadSoccer.DEFAULT_CHARACTER_ID, game.getPlayerCharacterId(1));
        assertEquals(HeadSoccer.DEFAULT_CHARACTER_ID, game.getPlayerCharacterId(2));
    }

    @Test
    public void shouldExposeCatalogNames() throws DOPOSoccerException {
        assertEquals(HeadSoccer.CHARACTER_IDS.length, HeadSoccer.CHARACTER_NAMES.length);
        assertEquals("Rigoberto Urán", HeadSoccer.getCharacterName("RigobertoUran"));
    }

    @Test
    public void shouldReportGroundedAndVelocityThroughFacade() throws DOPOSoccerException {
        createMatch("PibeValderrama", "RigobertoUran");
        game.updateMatchLogic(0.1f);
        assertEquals(true, game.isPlayerGrounded(1));

        game.movePlayer(1, 1);
        assertEquals(game.getCurrentMatch().getPlayer(1).getCharacter().getEffectiveSpeed(),
                game.getPlayerVelocityX(1), 0.001f);
        game.jumpPlayer(1);
        assertEquals(false, game.isPlayerGrounded(1));
    }

    private void createMachineMatch(String character1) throws DOPOSoccerException {
        game.createNewMatch(HeadSoccer.MODALITY_PVM, "Experta", HeadSoccer.MATCH_BY_TIME, 1,
                "Ana", "Camerún", character1, null, null, null,
                HeadSoccer.DEFAULT_STADIUM, HeadSoccer.DEFAULT_BALL_TYPE);
    }

    @Test
    public void shouldDrawMachineCharacterAndCountryFromCatalog() throws DOPOSoccerException {
        createMachineMatch("PibeValderrama");

        assertTrue(Arrays.asList(HeadSoccer.CHARACTER_IDS).contains(game.getPlayerCharacterId(2)));
        assertTrue(Arrays.asList(HeadSoccer.COUNTRIES).contains(game.getPlayerCountry(2)));
        assertEquals(HeadSoccer.MACHINE_NAME, game.getPlayerName(2));
        assertEquals("PibeValderrama", game.getPlayerCharacterId(1));
        assertEquals("Camerún", game.getPlayerCountry(1));
    }

    @Test
    public void shouldIgnoreMachineDataSentByCaller() throws DOPOSoccerException {
        Set<String> countries = new HashSet<>();
        for (int i = 0; i < 50; i++) {
            game.createNewMatch(HeadSoccer.MODALITY_PVM, "Torpe", HeadSoccer.MATCH_BY_TIME, 1,
                    "Ana", "Camerún", "PibeValderrama", "Impostor", "Corea del Sur", "NoExiste",
                    HeadSoccer.DEFAULT_STADIUM, HeadSoccer.DEFAULT_BALL_TYPE);
            assertEquals(HeadSoccer.MACHINE_NAME, game.getPlayerName(2));
            assertTrue(Arrays.asList(HeadSoccer.CHARACTER_IDS).contains(game.getPlayerCharacterId(2)));
            countries.add(game.getPlayerCountry(2));
        }
        assertTrue("El país de la máquina debe sortearse, no tomarse del llamador", countries.size() > 1);
    }

    @Test
    public void shouldAllowMachineToGetAnyCharacterIncludingThePlayers() throws DOPOSoccerException {
        game = new HeadSoccer(new Random(7));
        Set<String> drawn = new HashSet<>();
        for (int i = 0; i < 200; i++) {
            createMachineMatch("PibeValderrama");
            drawn.add(game.getPlayerCharacterId(2));
        }
        assertEquals(new HashSet<>(Arrays.asList(HeadSoccer.CHARACTER_IDS)), drawn);
    }

    @Test
    public void shouldDrawTheSameMachineWithTheSameSeed() throws DOPOSoccerException {
        game = new HeadSoccer(new Random(42));
        createMachineMatch("PibeValderrama");
        String character = game.getPlayerCharacterId(2);
        String country = game.getPlayerCountry(2);

        game = new HeadSoccer(new Random(42));
        createMachineMatch("PibeValderrama");
        assertEquals(character, game.getPlayerCharacterId(2));
        assertEquals(country, game.getPlayerCountry(2));
    }

    @Test
    public void shouldStillValidatePlayerCharacterAgainstMachine() {
        try {
            createMachineMatch("NoExiste");
            fail("Se esperaba DOPOSoccerException por personaje inválido del jugador 1");
        } catch (DOPOSoccerException e) {
            assertEquals(DOPOSoccerException.INVALID_CHARACTER, e.getMessage());
        }
    }

}
