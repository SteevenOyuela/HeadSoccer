package test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import domain.DOPOSoccerException;
import domain.HeadSoccer;
import domain.Match;
import domain.Player;
import java.awt.Rectangle;
import org.junit.Before;
import org.junit.Test;

/**
 * Choque entre jugadores: no se atraviesan ni se enciman; solo se pasa al otro lado saltando.
 */
public class HeadSoccerPlayerCollisionTest {

    private static final float DT = 1f / 60f;
    private static final float EPSILON = 0.01f;

    private HeadSoccer game;
    private Match match;
    private Player player1;
    private Player player2;
    private Rectangle field;
    private float groundY;

    @Before
    public void setUp() throws DOPOSoccerException {
        game = new HeadSoccer();
        game.createNewMatch(HeadSoccer.MODALITY_PVP, HeadSoccer.MATCH_BY_GOALS, HeadSoccer.DEFAULT_STADIUM);
        match = game.getCurrentMatch();
        player1 = match.getPlayer(1);
        player2 = match.getPlayer(2);
        field = match.getStadium().getLimitesCancha();
        groundY = field.y + field.height;
    }

    /** Ubica a ambos jugadores en el suelo (J2 a la izquierda en x2, J1 a la derecha en x1). */
    private void placeOnGround(float x2, float x1) {
        player2.resetPosition(x2, groundY - player2.getHeight());
        player1.resetPosition(x1, groundY - player1.getHeight());
    }

    /** Avanza un cuadro con el balón lejos (arriba en el centro) para que no estorbe. */
    private void step() {
        match.getBall().resetPosition(field.x + field.width / 2f, field.y + 20);
        match.updateLogic(DT);
    }

    private float gap() {
        return player1.getPosX() - (player2.getPosX() + player2.getWidth());
    }

    @Test
    public void shouldStopNoseToNoseWhenWalkingIntoEachOther() throws DOPOSoccerException {
        placeOnGround(field.x + 150, field.x + 260);
        for (int i = 0; i < 120; i++) {
            player2.move(1);
            player1.move(-1);
            step();
            assertTrue("se enciman en el cuadro " + i, gap() >= Match.MIN_PLAYER_GAP - EPSILON);
        }
        assertTrue("deberían quedar pegados", gap() <= Match.MIN_PLAYER_GAP + 1f);
    }

    @Test
    public void shouldPushApartPlayersThatStartOverlapped() {
        placeOnGround(field.x + 200, field.x + 220);
        step();
        assertTrue(gap() >= Match.MIN_PLAYER_GAP - EPSILON);
    }

    @Test
    public void shouldPushTheOtherPlayerWhenOneIsAgainstTheWall() {
        placeOnGround(field.x, field.x + 10);
        step();
        assertTrue(player2.getPosX() >= field.x - EPSILON);
        assertTrue(gap() >= Match.MIN_PLAYER_GAP - EPSILON);
    }

    @Test
    public void shouldNotPassThroughWithoutJumping() throws DOPOSoccerException {
        placeOnGround(field.x + 150, field.x + 260);
        for (int i = 0; i < 180; i++) {
            player2.move(1);
            step();
        }
        assertTrue(player2.getPosX() + player2.getWidth() <= player1.getPosX() + EPSILON);
    }

    @Test
    public void shouldPassToTheOtherSideByJumping() throws DOPOSoccerException {
        placeOnGround(field.x + 150, field.x + 260);
        boolean jumped = false;
        for (int i = 0; i < 180; i++) {
            player2.move(1);
            if (!jumped && gap() <= Match.MIN_PLAYER_GAP + 1f) {
                player2.jump();
                jumped = true;
            }
            step();
        }
        assertTrue(jumped);
        assertTrue("J2 debería quedar a la derecha del J1", player2.getPosX() >= player1.getPosX() + player1.getWidth());
        assertTrue(player2.isGrounded());
    }

    @Test
    public void shouldNotStayStackedOnTheRivalsHead() {
        float x = field.x + 300;
        player1.resetPosition(x, groundY - player1.getHeight());
        player2.resetPosition(x + 10, groundY - player1.getHeight() - player2.getHeight() - 5);
        for (int i = 0; i < 120; i++) {
            step();
        }
        Rectangle a = player1.getBounds();
        Rectangle b = player2.getBounds();
        assertFalse("no deben quedar encimados", a.intersects(b));
        assertTrue(player2.isGrounded());
    }
}
