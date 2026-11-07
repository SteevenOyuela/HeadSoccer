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

    /** Impulso base de la patada (px/s), multiplicado por la fuerza efectiva del personaje. */
    public static final float KICK_FORCE_X = 420.0f;
    public static final float KICK_FORCE_Y = 260.0f;
    /** Distancia máxima entre el pie y el borde del balón para alcanzarlo. */
    public static final float KICK_REACH = 30.0f;
    /** Separación máxima (px) con el rival, delante del pie, para aturdirlo de una patada. */
    public static final int KICK_CONTACT_RANGE = 16;
    /** Tiempo entre patadas y duración de la animación del guayo. */
    public static final float KICK_COOLDOWN = 0.35f;
    public static final float KICK_ANIMATION_TIME = 0.2f;
    /** Cabeceo: rebote contra la cabeza e impulso mínimo hacia arriba cuando el balón cae encima. */
    public static final float HEAD_RESTITUTION = 0.8f;
    public static final float HEADER_IMPULSE = 450.0f;
    public static final float HEADER_SIDE_IMPULSE = 180.0f;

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
    /** Hacia dónde mira (y patea): el jugador 2 empieza mirando a la derecha y el 1 a la izquierda. */
    protected boolean facingRight;
    protected float kickCooldown;

    public Player(int playerId, Character character, float startX, float startY) {
        this.playerId = playerId;
        this.character = character;
        // El jugador 1 juega a la derecha con las flechas; el jugador 2, a la izquierda con A / D / W.
        this.controls = playerId == 1
                ? new String[] { "Izquierda", "Derecha", "Arriba", "Abajo" }
                : new String[] { "A", "D", "W", "S" };
        // Cada uno mira hacia la portería rival: el jugador 2 juega a la izquierda.
        this.facingRight = playerId == 2;
        this.energyBar = 0.0f;
        this.controlsInverted = false;
        resetPosition(startX, startY);
    }

    /**
     * Aplica la velocidad horizontal del personaje en la dirección indicada.
     * @param direction -1 izquierda, 1 derecha, 0 detenerse
     * @throws DOPOSoccerException PLAYER_STUNNED si el personaje está aturdido
     */
    public void move(int direction) throws DOPOSoccerException {
        ensureCanAct();
        int effectiveDirection = Integer.signum(direction) * (controlsInverted ? -1 : 1);
        velocityX = effectiveDirection * character.getEffectiveSpeed();
        if (effectiveDirection != 0) {
            facingRight = effectiveDirection > 0;
        }
    }

    /**
     * Salta con el impulso del personaje, solo si está apoyado en el suelo (sin doble salto).
     * @throws DOPOSoccerException PLAYER_STUNNED si el personaje está aturdido
     */
    public void jump() throws DOPOSoccerException {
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
        kickCooldown = Math.max(0, kickCooldown - dt);
        if (character.isStunned()) {
            velocityX = 0;
        }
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

    /**
     * Cabeceo: si el balón toca la cabeza (círculo superior del avatar), lo saca de ella y lo
     * hace rebotar teniendo en cuenta la velocidad del jugador. Si cae por encima, recibe un
     * impulso parabólico hacia arriba y hacia el lado en que tocó la cabeza.
     */
    public void head(Ball ball) {
        float headRadius = getWidth() / 2;
        float headX = posX + headRadius;
        float headY = posY + headRadius;
        float dx = ball.posX - headX;
        float dy = ball.posY - headY;
        float minDistance = headRadius + ball.radius;
        float distance = (float) Math.sqrt(dx * dx + dy * dy);
        if (distance >= minDistance || distance < 0.0001f) {
            return;
        }
        float normalX = dx / distance;
        float normalY = dy / distance;
        ball.posX = headX + normalX * minDistance;
        ball.posY = headY + normalY * minDistance;

        float relativeX = ball.velocityX - velocityX;
        float relativeY = ball.velocityY - velocityY;
        float normalSpeed = relativeX * normalX + relativeY * normalY;
        if (normalSpeed < 0) {
            ball.velocityX -= (1 + HEAD_RESTITUTION) * normalSpeed * normalX;
            ball.velocityY -= (1 + HEAD_RESTITUTION) * normalSpeed * normalY;
        }
        if (normalY < -0.5f) {
            ball.velocityY = Math.min(ball.velocityY, -HEADER_IMPULSE);
            ball.velocityX += normalX * HEADER_SIDE_IMPULSE + velocityX * 0.5f;
        }
        ball.lastTouchPlayerId = playerId;
    }

    /**
     * Patada hacia donde mira el jugador. Si el balón está al alcance del pie, recibe un impulso
     * proporcional a la fuerza efectiva del personaje. Si el rival está pegado delante del pie,
     * queda aturdido {@link Character#STUN_DURATION} segundos. Entre patadas hay una pausa de
     * {@link #KICK_COOLDOWN}; durante ella la patada no hace nada.
     * @param opponent rival que puede recibir la patada; puede ser null
     * @throws DOPOSoccerException PLAYER_STUNNED si el personaje está aturdido
     */
    public void kick(Ball ball, Player opponent) throws DOPOSoccerException {
        ensureCanAct();
        if (kickCooldown > 0) {
            return;
        }
        kickCooldown = KICK_COOLDOWN;
        int direction = facingRight ? 1 : -1;
        float footX = facingRight ? posX + getWidth() : posX;
        float footY = posY + getHeight() - (getHeight() - getWidth()) / 2;
        if (ball != null) {
            float dx = ball.posX - footX;
            float dy = ball.posY - footY;
            float reach = KICK_REACH + ball.radius;
            if (dx * dx + dy * dy <= reach * reach) {
                float strength = character.getEffectiveStrength();
                ball.applyForce(direction * KICK_FORCE_X * strength, -KICK_FORCE_Y * strength);
                ball.lastTouchPlayerId = playerId;
            }
        }
        if (opponent != null && isInKickContact(opponent, direction)) {
            opponent.getCharacter().applyStun(Character.STUN_DURATION);
        }
    }

    /** El rival está a distancia de contacto cuerpo a cuerpo, delante del pie. */
    private boolean isInKickContact(Player opponent, int direction) {
        Rectangle body = getBounds();
        Rectangle reach = direction > 0
                ? new Rectangle(body.x, body.y, body.width + KICK_CONTACT_RANGE, body.height)
                : new Rectangle(body.x - KICK_CONTACT_RANGE, body.y, body.width + KICK_CONTACT_RANGE, body.height);
        return reach.intersects(opponent.getBounds());
    }

    /** @return true durante la animación de la patada (justo después de patear) */
    public boolean isKicking() {
        return kickCooldown > KICK_COOLDOWN - KICK_ANIMATION_TIME;
    }

    public boolean isFacingRight() {
        return facingRight;
    }

    public void resetPosition(float startX, float startY) {
        posX = startX;
        posY = startY;
        velocityX = 0;
        velocityY = 0;
        isGrounded = false;
        kickCooldown = 0;
        facingRight = playerId == 2;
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

    private void ensureCanAct() throws DOPOSoccerException {
        if (character.isStunned()) {
            throw new DOPOSoccerException(DOPOSoccerException.PLAYER_STUNNED);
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
