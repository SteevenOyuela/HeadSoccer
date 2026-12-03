package domain;

import java.awt.Rectangle;

/**
 * Balón bomba: rebota poco y, en cada saque, enciende una mecha de 10 s. Al llegar a 0 explota
 * y aturde 3 s a los jugadores que estén dentro de su radio de impacto.
 */
public class Bomb extends Ball {

    private static final long serialVersionUID = 1L;

    public static final String TYPE = "Bomba";
    public static final float RADIUS = 18.0f;
    public static final float FUSE_TIME = 10.0f;
    public static final float IMPACT_RADIUS = 110.0f;
    private static final float BOUNCE = 0.5f;

    private float tiempoParaExplosion = FUSE_TIME;
    private float radioDeImpacto = IMPACT_RADIUS;
    private boolean estaActivada;
    /** Posición horizontal (centro) de cada jugador en el momento de la explosión. */
    private float explosionP1X;
    private float explosionP2X;

    public Bomb() {
        super(RADIUS);
    }

    /** Enciende la mecha: la bomba explotará en {@link #FUSE_TIME} segundos. */
    public void iniciarTemporizador() {
        tiempoParaExplosion = FUSE_TIME;
        estaActivada = true;
    }

    /** Además de la física, consume la mecha mientras está encendida. */
    @Override
    public void updatePhysics(float dt, float gravity, float groundFriction) {
        super.updatePhysics(dt, gravity, groundFriction);
        if (estaActivada) {
            tiempoParaExplosion = Math.max(0, tiempoParaExplosion - dt);
        }
    }

    /**
     * Explota: aturde a los jugadores cercanos y apaga la mecha.
     * @param posP1X centro horizontal del jugador 1
     * @param posP2X centro horizontal del jugador 2
     */
    public void explotar(Character p1, Character p2, float posP1X, float posP2X) {
        explosionP1X = posP1X;
        explosionP2X = posP2X;
        aturdirJugadoresCercanos(p1, p2);
        estaActivada = false;
    }

    /** Aplica {@link Character#STUN_DURATION} a cada jugador dentro del radio de impacto. */
    public void aturdirJugadoresCercanos(Character p1, Character p2) {
        if (Math.abs(posX - explosionP1X) <= radioDeImpacto) {
            p1.applyStun(Character.STUN_DURATION);
        }
        if (Math.abs(posX - explosionP2X) <= radioDeImpacto) {
            p2.applyStun(Character.STUN_DURATION);
        }
    }

    @Override
    public boolean hasExpired() {
        return estaActivada && tiempoParaExplosion <= 0;
    }

    @Override
    public void onTimerExpired(Character p1, Character p2, float posP1X, float posP2X) {
        explotar(p1, p2, posP1X, posP2X);
    }

    @Override
    protected void onReset() {
        iniciarTemporizador();
    }

    @Override
    public float getFuseTimeRemaining() {
        return estaActivada ? tiempoParaExplosion : -1.0f;
    }

    @Override
    public void applyForce(float forceX, float forceY) {
        velocityX += forceX;
        velocityY += forceY;
    }

    @Override
    public void checkCollision(Rectangle stadiumBounds, Goal leftGoal, Goal rightGoal) {
        bounceInside(stadiumBounds, leftGoal, rightGoal, BOUNCE, BOUNCE);
    }

    @Override
    public String getType() {
        return TYPE;
    }

    public boolean isActivada() {
        return estaActivada;
    }

    public float getRadioDeImpacto() {
        return radioDeImpacto;
    }
}
