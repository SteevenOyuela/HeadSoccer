package test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import domain.Goal;
import domain.HeadSoccer;
import domain.Match;
import domain.POOBSoccerException;
import domain.Stadium;

import java.awt.Rectangle;
import org.junit.Before;
import org.junit.Test;

/**
 * Pruebas unitarias del Mini-Ciclo 1: arquitectura base, escenario y estado inicial del partido.
 */
public class HeadSoccerCycle1Test {

    private HeadSoccer game;

    @Before
    public void setUp() {
        game = new HeadSoccer();
    }

    @Test
    public void shouldInitializeMatchWithZeroScoreAndCorrectStadiumBounds() throws POOBSoccerException {
        game.createNewMatch("PvsP", "Por Tiempo (60s)", HeadSoccer.DEFAULT_STADIUM);
        Match match = game.getCurrentMatch();

        // Marcador en 0 - 0 y partida no finalizada
        assertEquals("0 - 0", game.getScoreText());
        assertEquals(0, match.getScoreBoard().getScorePlayer1());
        assertEquals(0, match.getScoreBoard().getScorePlayer2());
        assertFalse(match.isGameOver());

        // Arcos con su dueño correcto y dentro de los límites de la cancha
        Stadium stadium = match.getStadium();
        Rectangle field = stadium.getLimitesCancha();
        Goal left = stadium.getIzq();
        Goal right = stadium.getDer();

        assertEquals(1, left.getIdDueno());
        assertEquals(2, right.getIdDueno());
        assertTrue(field.contains(left.getCoordenadasColision()));
        assertTrue(field.contains(right.getCoordenadasColision()));

        // El arco izquierdo está a la izquierda del centro y el derecho a la derecha
        assertTrue(left.getCoordenadasColision().getCenterX() < field.getCenterX());
        assertTrue(right.getCoordenadasColision().getCenterX() > field.getCenterX());
    }

    @Test
    public void shouldThrowExceptionWhenCreatingMatchWithNullModality() {
        try {
            game.createNewMatch(null, "Por Tiempo (60s)", HeadSoccer.DEFAULT_STADIUM);
            fail("Se esperaba POOBSoccerException por modalidad nula");
        } catch (POOBSoccerException e) {
            assertEquals(POOBSoccerException.CHARACTER_NOT_SELECTED, e.getMessage());
            assertNull(game.getCurrentMatch());
        }
    }
}
