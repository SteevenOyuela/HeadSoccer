package test;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import domain.DOPOSoccerException;
import domain.HeadSoccer;
import domain.Profile;
import presentation.CarouselModel;
import presentation.InventoryCarouselItems;
import java.io.File;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.Arrays;
import java.util.Random;
import org.junit.Before;
import org.junit.Test;
import persistence.FileProfileRepository;

/**
 * Pruebas de la tienda y el inventario de personajes: perfil nuevo con los 3 base, compras
 * (monedas exactas y errores), quién puede elegir qué personaje, el archivo de guardado y el
 * índice circular del carrusel de la tienda ({@link CarouselModel}).
 */
public class HeadSoccerShopTest {

    private static final String[] BASE_IDS = {
        "PibeValderrama", "RigobertoUran", "TalCual"
    };

    private HeadSoccer game;

    @Before
    public void setUp() throws DOPOSoccerException {
        game = new HeadSoccer();
        game.registerProfile("Ana", "Colombia");
    }

    private void giveCoins(int coins) {
        game.getActiveProfile().recordWin(coins);
    }

    private void createPvpMatch(String character1, String character2) throws DOPOSoccerException {
        game.createNewMatch(HeadSoccer.MODALITY_PVP, null, HeadSoccer.MATCH_BY_TIME, 1,
                "Ana", "Colombia", character1, "Beto", "Alemania", character2,
                HeadSoccer.DEFAULT_STADIUM, HeadSoccer.DEFAULT_BALL_TYPE);
    }

    private void createMachineMatch(String character1) throws DOPOSoccerException {
        game.createNewMatch(HeadSoccer.MODALITY_PVM, "Experta", HeadSoccer.MATCH_BY_TIME, 1,
                "Ana", "Colombia", character1, null, null, null,
                HeadSoccer.DEFAULT_STADIUM, HeadSoccer.DEFAULT_BALL_TYPE);
    }

    @Test
    public void shouldStartWithExactlyTheThreeBaseCharacters() {
        assertArrayEquals(BASE_IDS, game.getOwnedCharacterIds());
        assertArrayEquals(BASE_IDS, game.getSelectableCharacterIds());
        assertEquals(0, game.getCoins());
    }

    @Test
    public void shouldExposeTheCatalogPrices() throws DOPOSoccerException {
        assertEquals(HeadSoccer.CHARACTER_IDS.length, HeadSoccer.CHARACTER_PRICES.length);
        for (String base : BASE_IDS) {
            assertEquals(0, HeadSoccer.getCharacterPrice(base));
            assertTrue(HeadSoccer.isCharacterBase(base));
        }
        assertEquals(300, HeadSoccer.getCharacterPrice("Aurelio"));
        assertEquals(350, HeadSoccer.getCharacterPrice("LuisAlfonso"));
        assertEquals(400, HeadSoccer.getCharacterPrice("Shakira"));
        assertEquals(450, HeadSoccer.getCharacterPrice("PedroElEscamoso"));
        assertEquals(500, HeadSoccer.getCharacterPrice("Westcol"));
        assertEquals(535, HeadSoccer.getCharacterPrice("BettyLaFea"));
        assertEquals(550, HeadSoccer.getCharacterPrice("ElManEsGerman"));
        assertEquals(575, HeadSoccer.getCharacterPrice("Feid"));
        assertEquals(600, HeadSoccer.getCharacterPrice("DiomedesDiaz"));
        assertEquals(650, HeadSoccer.getCharacterPrice("TheSuso'sShow"));
        assertEquals(475, HeadSoccer.getCharacterPrice("PadreDiegoJaramillo"));
        assertFalse(HeadSoccer.isCharacterBase("Aurelio"));
        assertFalse("Feid ya no es base", HeadSoccer.isCharacterBase("Feid"));
        assertFalse("Betty La Fea ya no es base", HeadSoccer.isCharacterBase("BettyLaFea"));
        assertArrayEquals(new String[] { "Aurelio", "BettyLaFea", "DiomedesDiaz", "ElManEsGerman", "Feid",
                "LuisAlfonso", "PadreDiegoJaramillo", "PedroElEscamoso", "Shakira", "TheSuso'sShow", "Westcol" },
                HeadSoccer.getShopCharacterIds());
    }

    @Test
    public void shouldDiscountExactCoinsAndAddTheCharacter() throws DOPOSoccerException {
        giveCoins(450);

        game.buyCharacter("Aurelio");

        assertEquals(150, game.getCoins());
        assertTrue(game.isCharacterOwned("Aurelio"));
        assertArrayEquals(new String[] { "Aurelio", "PibeValderrama", "RigobertoUran", "TalCual" },
                game.getOwnedCharacterIds());
    }

    @Test
    public void shouldRejectPurchaseWithoutEnoughCoinsAndChangeNothing() {
        giveCoins(150);
        try {
            game.buyCharacter("LuisAlfonso");
            fail("Se esperaba NOT_ENOUGH_COINS");
        } catch (DOPOSoccerException e) {
            assertTrue(e.getMessage().startsWith(DOPOSoccerException.NOT_ENOUGH_COINS));
            assertTrue("El mensaje debe decir cuánto falta", e.getMessage().contains("200"));
        }
        assertEquals(150, game.getCoins());
        assertFalse(game.isCharacterOwned("LuisAlfonso"));
        assertArrayEquals(BASE_IDS, game.getOwnedCharacterIds());
    }

    @Test
    public void shouldRejectBuyingTheSameCharacterTwice() throws DOPOSoccerException {
        giveCoins(1000);
        game.buyCharacter("TheSuso'sShow");
        try {
            game.buyCharacter("TheSuso'sShow");
            fail("Se esperaba CHARACTER_ALREADY_OWNED");
        } catch (DOPOSoccerException e) {
            assertEquals(DOPOSoccerException.CHARACTER_ALREADY_OWNED, e.getMessage());
        }
        assertEquals(350, game.getCoins());
    }

    @Test
    public void shouldRejectBuyingABaseCharacter() {
        giveCoins(1000);
        try {
            game.buyCharacter("PibeValderrama");
            fail("Se esperaba CHARACTER_NOT_FOR_SALE");
        } catch (DOPOSoccerException e) {
            assertEquals(DOPOSoccerException.CHARACTER_NOT_FOR_SALE, e.getMessage());
        }
        assertEquals(1000, game.getCoins());
    }

    @Test
    public void shouldRejectBuyingAnUnknownCharacter() {
        try {
            game.buyCharacter("NoExiste");
            fail("Se esperaba INVALID_CHARACTER");
        } catch (DOPOSoccerException e) {
            assertEquals(DOPOSoccerException.INVALID_CHARACTER, e.getMessage());
        }
    }

    @Test
    public void shouldRejectPlayerOneWithACharacterNotOwned() {
        try {
            createPvpMatch("Aurelio", "PibeValderrama");
            fail("Se esperaba CHARACTER_NOT_OWNED");
        } catch (DOPOSoccerException e) {
            assertEquals(DOPOSoccerException.CHARACTER_NOT_OWNED, e.getMessage());
        }
        assertNull(game.getCurrentMatch());
        try {
            createMachineMatch("Aurelio");
            fail("Se esperaba CHARACTER_NOT_OWNED también contra la máquina");
        } catch (DOPOSoccerException e) {
            assertEquals(DOPOSoccerException.CHARACTER_NOT_OWNED, e.getMessage());
        }
    }

    @Test
    public void shouldRejectPlayerTwoWithACharacterNotOwnedByPlayerOne() {
        try {
            createPvpMatch("PibeValderrama", "PedroElEscamoso");
            fail("Se esperaba CHARACTER_NOT_OWNED");
        } catch (DOPOSoccerException e) {
            assertEquals(DOPOSoccerException.CHARACTER_NOT_OWNED, e.getMessage());
        }
    }

    @Test
    public void shouldAllowBothPlayersToUseACharacterBoughtByPlayerOne() throws DOPOSoccerException {
        giveCoins(450);
        game.buyCharacter("PedroElEscamoso");

        createPvpMatch("PibeValderrama", "PedroElEscamoso");
        assertEquals("PedroElEscamoso", game.getPlayerCharacterId(2));

        createPvpMatch("PedroElEscamoso", "PibeValderrama");
        assertEquals("PedroElEscamoso", game.getPlayerCharacterId(1));
    }

    @Test
    public void shouldLetTheMachineGetACharacterThePlayerDoesNotOwn() throws DOPOSoccerException {
        game = new HeadSoccer(new Random(7));
        game.registerProfile("Ana", "Colombia");
        boolean drewNotOwned = false;
        for (int i = 0; i < 20 && !drewNotOwned; i++) {
            createMachineMatch("PibeValderrama");
            drewNotOwned = !game.isCharacterOwned(game.getPlayerCharacterId(2));
        }
        assertTrue("La máquina sortea entre todos los personajes, comprados o no", drewNotOwned);
    }

    @Test
    public void shouldKeepCoinsAndPurchasesInTheProfilesFile() throws DOPOSoccerException, IOException {
        File file = File.createTempFile("perfiles", ".dat");
        file.delete();
        try {
            game = new HeadSoccer();
            game.useProfileRepository(new FileProfileRepository(file.getPath()));
            assertFalse(game.hasSavedProfile("Ana"));
            game.registerProfile("Ana", "Colombia");
            assertTrue(game.hasSavedProfile(" ANA "));
            assertFalse(game.hasSavedProfile("Beto"));
            assertFalse(game.hasSavedProfile("  "));
            giveCoins(500);
            game.buyCharacter("Aurelio");
            assertTrue(file.isFile());

            HeadSoccer reopened = new HeadSoccer();
            reopened.useProfileRepository(new FileProfileRepository(file.getPath()));
            reopened.registerProfile("ana", "Nigeria");
            assertEquals(200, reopened.getCoins());
            assertTrue(reopened.isCharacterOwned("Aurelio"));
            assertEquals("Nigeria", reopened.getActiveProfile().getCountry());

            reopened.registerProfile("Beto", "Colombia");
            assertEquals(0, reopened.getCoins());
            assertArrayEquals(BASE_IDS, reopened.getOwnedCharacterIds());
        } finally {
            file.delete();
        }
    }

    @Test
    public void shouldNotTouchAnyFileWithoutProfilesFile() throws DOPOSoccerException {
        giveCoins(500);
        game.buyCharacter("Aurelio");

        HeadSoccer other = new HeadSoccer();
        assertFalse(other.hasSavedProfile("Jugador"));
        other.registerProfile("Ana", "Colombia");
        assertEquals(0, other.getCoins());
        assertFalse(other.isCharacterOwned("Aurelio"));
    }

    // ---------- Carrusel de la tienda (CarouselModel) ----------

    @Test
    public void carouselShouldWrapForward() {
        CarouselModel model = new CarouselModel(6);
        model.goTo(5);
        model.next();
        assertEquals(0, model.current());
        assertEquals(1, model.indexAt(1));
        assertEquals(5, model.indexAt(-1));
    }

    @Test
    public void carouselShouldWrapBackward() {
        CarouselModel model = new CarouselModel(6);
        model.previous();
        assertEquals(5, model.current());
        model.previous();
        assertEquals(4, model.current());
    }

    @Test
    public void carouselShouldGoToAnIndexAndMeasureTheShortestOffset() {
        CarouselModel model = new CarouselModel(6);
        model.goTo(3);
        assertEquals(3, model.current());
        assertEquals(1, model.offsetOf(4));
        assertEquals(-1, model.offsetOf(2));
        assertEquals(-2, model.offsetOf(1));
        assertEquals(2, model.offsetOf(5));
        assertEquals(3, model.offsetOf(0));
        try {
            model.goTo(6);
            fail("Se esperaba IllegalArgumentException por índice fuera del carrusel");
        } catch (IllegalArgumentException e) {
            assertEquals(3, model.current());
        }
    }

    @Test
    public void carouselShouldStartAtTheFirstNotOwned() {
        assertEquals(0, CarouselModel.initialIndex(new boolean[] { false, false, false }));
        assertEquals(2, CarouselModel.initialIndex(new boolean[] { true, true, false, false }));
        assertEquals(0, CarouselModel.initialIndex(new boolean[] { true, true, true }));
        assertEquals(0, CarouselModel.initialIndex(new boolean[0]));
    }

    @Test
    public void carouselWithOneElementShouldStayInPlace() {
        CarouselModel model = new CarouselModel(1);
        model.next();
        assertEquals(0, model.current());
        model.previous();
        assertEquals(0, model.current());
        assertEquals(0, model.indexAt(1));
        assertEquals(0, model.offsetOf(0));
    }

    // ---------- Carrusel del inventario (InventoryCarouselItems) ----------

    @Test
    public void inventoryCarouselShouldEndWithTheShopSlotWhileCharactersAreMissing() {
        assertEquals(Arrays.asList("PibeValderrama", "RigobertoUran", "TalCual",
                InventoryCarouselItems.SHOP_SLOT),
                InventoryCarouselItems.build(game.getOwnedCharacterIds(), HeadSoccer.CHARACTER_IDS.length));
    }

    @Test
    public void inventoryCarouselShouldNotHaveTheShopSlotWithEverything() throws DOPOSoccerException {
        giveCoins(10000);
        for (String id : HeadSoccer.getShopCharacterIds()) {
            game.buyCharacter(id);
        }
        String[] owned = game.getOwnedCharacterIds();
        assertEquals(HeadSoccer.CHARACTER_IDS.length, owned.length);
        assertEquals(Arrays.asList(owned), InventoryCarouselItems.build(owned, HeadSoccer.CHARACTER_IDS.length));
    }

    @Test
    public void inventoryCarouselShouldStartAtTheJustBoughtCharacter() throws DOPOSoccerException {
        String[] before = game.getOwnedCharacterIds();
        assertEquals(0, InventoryCarouselItems.initialIndex(null, before));
        assertEquals(0, InventoryCarouselItems.initialIndex(before, before));

        // Shakira queda en medio (Pibe, Rigo, Shakira, TalCual): su índice no se confunde con el 0
        // que se usa cuando no hay nada nuevo.
        giveCoins(500);
        game.buyCharacter("Shakira");
        String[] after = game.getOwnedCharacterIds();
        assertEquals(2, InventoryCarouselItems.initialIndex(before, after));
        assertEquals("Shakira", after[InventoryCarouselItems.initialIndex(before, after)]);
    }

    @Test
    public void shouldKeepCharacterBoughtWithOldIdWhenLoadingProfile() throws Exception {
        // Perfil guardado cuando El Man Es German tenía el id "ElManEsJerman".
        Profile old = new Profile("Ana", 1000, 0);
        old.buyCharacter("ElManEsJerman", 550);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
            out.writeObject(old);
        }
        Profile loaded;
        try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            loaded = (Profile) in.readObject();
        }
        assertTrue(loaded.ownsCharacter("ElManEsGerman"));
        assertFalse(loaded.ownsCharacter("ElManEsJerman"));
        assertEquals(450, loaded.getCoins());
    }
}
