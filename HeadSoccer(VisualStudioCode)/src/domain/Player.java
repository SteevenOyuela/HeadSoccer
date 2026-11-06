package domain;

import java.awt.Rectangle;

/**
 * Jugador en la cancha: controla un {@link Character} y mantiene su estado físico
 * (posición, velocidad, contacto con el suelo). La posición es la esquina superior
 * izquierda de su caja de colisión.
 */
public class Player {

    /** Tamaño de la caja de colisión con escala 1.0: cabeza (ancho) más el guayo (alto extra). */
    public static final int BASE_WIDTH = 56;
    public static final int BASE_HEIGHT = 72;

    public static final float MAX_ENERGY = 100.0f;

    protected int playerId;
    protected Character character;
    protected float posX;
    protected float posY;
    protected float velocityX;
    protected float velocityY;
    protected boolean isGrounded;
    protected float energyBar;
    protected String[] controls;
    protected boolean controlsInverted;

    public Player(int playerId, Character character, float startX, float startY) {
        this.playerId = playerId;
        this.character = character;
        this.controls = playerId == 1
                ? new String[] { "A", "D", "W" }
                : new String[] { "Izquierda", "Derecha", "Arriba" };
        this.energyBar = 0.0f;
        this.controlsInverted = false;
        resetPosition(startX, startY);
    }

    /**
     * Aplica la velocidad horizontal del personaje en la dirección indicada.
     * @param direction -1 izquierda, 1 derecha, 0 detenerse
     * @throws POOBSoccerException PLAYER_STUNNED si el personaje está aturdido
     */
    public void move(int direction) throws POOBSoccerException {
        ensureCanAct();
        int effectiveDirection = Integer.signum(direction) * (controlsInverted ? -1 : 1);
        velocityX = effectiveDirection * character.getEffectiveSpeed();
    }

    /**
     * Salta con el impulso del personaje, solo si está apoyado en el suelo (sin doble salto).
     * @throws POOBSoccerException PLAYER_STUNNED si el personaje está aturdido
     */
    public void jump() throws POOBSoccerException {
        ensureCanAct();
        if (isGrounded) {
            velocityY = -character.getEffectiveJumpForce();
            isGrounded = false;
        }
    }

    /**
     * Integra un paso de física: gravedad, desplazamiento, límites laterales y apoyo en el suelo.
     * @param dt     segundos transcurridos desde el paso anterior
     * @param gravity aceleración vertical en px/s²
     * @param groundY coordenada y del suelo
     * @param minX   borde izquierdo de la cancha
     * @param maxX   borde derecho de la cancha
     */
    public void updatePhysics(float dt, float gravity, float groundY, float minX, float maxX) {
        velocityY += gravity * dt;
        posX += velocityX * dt;
        posY += velocityY * dt;

        float width = getWidth();
        if (posX < minX) {
            posX = minX;
            velocityX = 0;
        } else if (posX + width > maxX) {
            posX = maxX - width;
            velocityX = 0;
        }

        float height = getHeight();
        if (posY + height >= groundY) {
            posY = groundY - height;
            velocityY = 0;
            isGrounded = true;
        } else {
            isGrounded = false;
        }
    }

    /**
     * Frena el desplazamiento horizontal por rozamiento con el suelo; en el aire no tiene efecto.
     * @param friction factor por paso entre 0 (frena en seco) y 1 (sin rozamiento)
     */
    public void applyFriction(float friction) {
        if (isGrounded) {
            velocityX *= friction;
        }
    }

    public void resetPosition(float startX, float startY) {
        posX = startX;
        posY = startY;
        velocityX = 0;
        velocityY = 0;
        isGrounded = false;
    }

    public Rectangle getBounds() {
        return new Rectangle(Math.round(posX), Math.round(posY), Math.round(getWidth()), Math.round(getHeight()));
    }

    public float getWidth() {
        return BASE_WIDTH * character.getScaleFactor();
    }

    public float getHeight() {
        return BASE_HEIGHT * character.getScaleFactor();
    }

    private void ensureCanAct() throws POOBSoccerException {
        if (character.isStunned()) {
            throw new POOBSoccerException(POOBSoccerException.PLAYER_STUNNED);
        }
    }

    public int getPlayerId() {
        return playerId;
    }

    public Character getCharacter() {
        return character;
    }

    public float getPosX() {
        return posX;
    }

    public float getPosY() {
        return posY;
    }

    public float getVelocityX() {
        return velocityX;
    }

    public float getVelocityY() {
        return velocityY;
    }

    public boolean isGrounded() {
        return isGrounded;
    }

    public float getEnergyBar() {
        return energyBar;
    }

    public String[] getControls() {
        return controls.clone();
    }

    public boolean isControlsInverted() {
        return controlsInverted;
    }

    public void setControlsInverted(boolean controlsInverted) {
        this.controlsInverted = controlsInverted;
    }
}
