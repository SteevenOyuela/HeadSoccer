package domain;

import java.awt.Rectangle;
import java.io.Serializable;

/**
 * Jugador en la cancha: controla un {@link Character} y mantiene su estado físico
 * (posición, velocidad, contacto con el suelo). La posición es la esquina superior
 * izquierda de su caja de colisión.
 */
public class Player implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Tamaño de la caja de colisión con escala 1.0: cabeza (ancho) más el guayo (alto extra). */
    public static final int BASE_WIDTH = 56;
    public static final int BASE_HEIGHT = 72;

    /** Barra de poder: va de 0 a {@value #MAX_POWER} y se llena en 10 s de juego. */
    public static final float MAX_POWER = 100.0f;
    public static final float POWER_CHARGE_PER_SECOND = 10.0f;
    /** Lo que sube la barra de quien recibe un gol (un cuarto). */
    public static final float POWER_BONUS_ON_GOAL_CONCEDED = 25.0f;
    /**
     * Holgura numérica: al sumar muchos pasos pequeños en float, 10 s pueden dar 99,9999. Si a la
     * barra le falta menos que esto para llenarse, se da por llena.
     */
    private static final float POWER_FULL_TOLERANCE = 0.001f;

    /**
     * Impulso fijo de la patada sobre el balón (px/s). Kick no cambia la fuerza con la que sale
     * el balón (solo el daño al rival); es la misma fuerza que daba antes la estadística 3
     * (420 × 1,5 y 260 × 1,5).
     */
    public static final float KICK_FORCE_X = 630.0f;
    public static final float KICK_FORCE_Y = 390.0f;
    /** Distancia máxima entre el pie y el borde del balón para alcanzarlo. */
    public static final float KICK_REACH = 30.0f;
    /** Separación máxima (px) con el rival, delante del pie, para alcanzarlo con una patada. */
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
    protected float powerBar;
    /** Poder activado y aún sin usar: se gasta al tocar el balón (tiro de poder). */
    protected boolean hasAura;
    protected String[] controls;
    protected boolean controlsInverted;
    /**
     * Hacia dónde mira (y patea): cada jugador empieza mirando hacia el centro, es decir, hacia el
     * arco rival ({@link Match#attackDirection}): el J1 a la derecha y el J2 a la izquierda.
     */
    protected boolean facingRight;
    protected float kickCooldown;
    /** Efecto de tiro de poder que sufre ahora; null si ninguno. Solo uno a la vez (regla 8). */
    protected StatusEffect activeEffect;

    public Player(int playerId, Character character, float startX, float startY) {
        this.playerId = playerId;
        this.character = character;
        // El que juega a la izquierda usa la parte izquierda del teclado (A / D / W, S, Q) y el de la
        // derecha, las flechas, ↓ y Ctrl derecho (en Jugador vs Máquina el J1 acepta las dos).
        this.controls = Match.isLeftSide(playerId)
                ? new String[] { "A", "D", "W", "S", "Q" }
                : new String[] { "Izquierda", "Derecha", "Arriba", "Abajo", "Ctrl derecho" };
        // Cada uno mira hacia la portería rival (hacia el centro).
        this.facingRight = Match.attackDirection(playerId) > 0;
        this.powerBar = 0.0f;
        this.hasAura = false;
        this.controlsInverted = false;
        resetPosition(startX, startY);
    }

    /**
     * Aplica la velocidad horizontal del personaje en la dirección indicada.
     * Un efecto activo puede impedirlo o cambiar la velocidad ({@link StatusEffect#speedFactor}).
     * @param direction -1 izquierda, 1 derecha, 0 detenerse
     * @throws DOPOSoccerException PLAYER_STUNNED si el personaje está aturdido;
     *         ACTION_BLOCKED_BY_EFFECT si su efecto no le deja moverse
     */
    public void move(int direction) throws DOPOSoccerException {
        ensureCanAct();
        if (activeEffect != null && !activeEffect.canMove()) {
            throw new DOPOSoccerException(DOPOSoccerException.ACTION_BLOCKED_BY_EFFECT);
        }
        float speedFactor = activeEffect != null ? activeEffect.speedFactor() : 1.0f;
        int effectiveDirection = Integer.signum(direction) * (controlsInverted ? -1 : 1);
        velocityX = effectiveDirection * character.getEffectiveSpeed() * speedFactor;
        if (effectiveDirection != 0) {
            facingRight = effectiveDirection > 0;
        }
    }

    /**
     * Salta con el impulso del personaje, solo si está apoyado en el suelo (sin doble salto).
     * @throws DOPOSoccerException PLAYER_STUNNED si el personaje está aturdido;
     *         ACTION_BLOCKED_BY_EFFECT si su efecto no le deja saltar
     */
    public void jump() throws DOPOSoccerException {
        ensureCanAct();
        if (activeEffect != null && !activeEffect.canJump()) {
            throw new DOPOSoccerException(DOPOSoccerException.ACTION_BLOCKED_BY_EFFECT);
        }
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
        touchBall(ball);
    }

    /**
     * Toque real del balón (patada que lo alcanza o cabeceo). Si el jugador tiene aura, la gasta y
     * el balón queda marcado con el tiro de poder de su país. El jugador no lanza el tiro: el
     * {@link Match} ve la marca nueva y llama a {@link Skill#launch} después de este impulso, así
     * la trayectoria del poder reemplaza a la de la patada o el cabeceo.
     */
    private void touchBall(Ball ball) {
        ball.registerTouch(playerId);
        if (hasAura) {
            consumeAura();
            ball.markPowerShot(playerId, character.getSkill());
        }
    }

    /**
     * Carga la barra de poder ({@value #POWER_CHARGE_PER_SECOND} por segundo, tope
     * {@value #MAX_POWER}). Carga aunque el jugador esté aturdido o tenga aura.
     * @param dt segundos de juego transcurridos
     */
    public void chargePower(float dt) {
        addPowerBonus(POWER_CHARGE_PER_SECOND * dt);
    }

    /** Suma {@code amount} a la barra de poder, con tope en {@value #MAX_POWER}. */
    public void addPowerBonus(float amount) {
        powerBar = Math.min(MAX_POWER, powerBar + amount);
        if (MAX_POWER - powerBar < POWER_FULL_TOLERANCE) {
            powerBar = MAX_POWER;
        }
    }

    /** @return true si la barra de poder está llena */
    public boolean isPowerReady() {
        return powerBar >= MAX_POWER;
    }

    /** @return true si el poder está activado y aún no se ha usado */
    public boolean hasAura() {
        return hasAura;
    }

    /**
     * Activa el poder: la barra queda en 0 (y empieza a recargar) y el jugador queda con aura.
     * @throws DOPOSoccerException PLAYER_STUNNED si está aturdido; POWER_ALREADY_ACTIVE si ya
     *         tiene aura (aunque la barra esté llena otra vez); POWER_NOT_READY si la barra no
     *         está llena
     */
    public void activatePower() throws DOPOSoccerException {
        ensureCanAct();
        if (hasAura) {
            throw new DOPOSoccerException(DOPOSoccerException.POWER_ALREADY_ACTIVE);
        }
        if (!isPowerReady()) {
            throw new DOPOSoccerException(DOPOSoccerException.POWER_NOT_READY);
        }
        powerBar = 0;
        hasAura = true;
    }

    /** Quita el aura (al usar el tiro de poder o al terminar el partido). */
    public void consumeAura() {
        hasAura = false;
    }

    /**
     * Patada hacia donde mira el jugador (Anexo 2, Tabla 4). Si el balón está al alcance del pie,
     * ÚNICAMENTE lo impulsa, con fuerza fija ({@link #KICK_FORCE_X}, {@link #KICK_FORCE_Y}). Si no
     * tocó el balón y el rival está pegado delante del pie, le hace el daño de patada del jugador
     * (10 × multiplicadorKick); la patada no aturde por sí misma: solo si su vida llega a 0.
     * Si el jugador tiene aura y alcanza el balón, la gasta y el balón queda marcado con su tiro
     * de poder.
     * Entre patadas hay una pausa de {@link #KICK_COOLDOWN}; durante ella la patada no hace nada.
     * @param opponent rival que puede recibir la patada; puede ser null
     * @return daño que la patada le hizo de verdad al rival (0 si no lo tocó o no recibió daño)
     * @throws DOPOSoccerException PLAYER_STUNNED si el personaje está aturdido;
     *         ACTION_BLOCKED_BY_EFFECT si su efecto no le deja patear
     */
    public int kick(Ball ball, Player opponent) throws DOPOSoccerException {
        ensureCanAct();
        if (activeEffect != null && !activeEffect.canKick()) {
            throw new DOPOSoccerException(DOPOSoccerException.ACTION_BLOCKED_BY_EFFECT);
        }
        if (kickCooldown > 0) {
            return 0;
        }
        kickCooldown = KICK_COOLDOWN;
        int direction = facingRight ? 1 : -1;
        if (ball != null && canReachBall(ball, direction)) {
            ball.applyForce(direction * KICK_FORCE_X, -KICK_FORCE_Y);
            touchBall(ball);
            return 0;
        }
        if (opponent != null && isInKickContact(opponent, direction)) {
            return opponent.getCharacter().takeDamage(character.getStats().getKickDamage());
        }
        return 0;
    }

    /**
     * Aplica el efecto de un tiro de poder. Si ya tenía uno, lo termina ({@link StatusEffect#onEnd})
     * y el nuevo lo reemplaza (regla 8: no se acumulan). Aturdido (nocaut o bomba) no recibe
     * efectos nuevos.
     * @param match partido en curso (lo usa, por ejemplo, la Confusión); puede ser null
     * @return true si el efecto quedó aplicado
     */
    public boolean applyEffect(StatusEffect effect, Match match) {
        if (character.isStunned()) {
            return false;
        }
        clearEffect(match);
        activeEffect = effect;
        effect.onApply(this, match);
        return true;
    }

    /**
     * Avanza el efecto activo {@code dt} segundos; al terminar (o si el jugador entró en nocaut,
     * por ejemplo por la quemadura o una patada) se le quita.
     */
    public void updateEffect(float dt, Match match) {
        if (activeEffect == null) {
            return;
        }
        if (!character.isKnockedOut()) {
            activeEffect.update(this, dt, match);
            activeEffect.elapse(dt);
        }
        if (activeEffect.isFinished() || character.isKnockedOut()) {
            clearEffect(match);
        }
    }

    /** Quita el efecto activo, si hay, llamando a su {@link StatusEffect#onEnd}. */
    public void clearEffect(Match match) {
        if (activeEffect != null) {
            StatusEffect ending = activeEffect;
            activeEffect = null;
            ending.onEnd(this, match);
        }
    }

    /** @return el efecto que sufre ahora, o null si ninguno */
    public StatusEffect getActiveEffect() {
        return activeEffect;
    }

    /** Fija la velocidad del jugador (la usan los efectos que lo lanzan: Empuje, Inconsciente). */
    void setEffectVelocity(float vx, float vy) {
        velocityX = vx;
        velocityY = vy;
        if (vy < 0) {
            isGrounded = false;
        }
    }

    /**
     * Cambia el tamaño del personaje sin mover sus pies: así no se hunde al encogerse ni queda
     * dentro del piso al crecer.
     */
    void setScaleKeepingFeet(float scale) {
        float feetY = posY + getHeight();
        character.setScaleFactor(scale);
        posY = feetY - getHeight();
    }

    /**
     * Desplaza al jugador en x sin sacarlo de la cancha (lo usa el choque entre jugadores).
     * @return cuánto se movió de verdad (puede ser menos que dx si topa con el borde)
     */
    float shiftX(float dx, float minX, float maxX) {
        float before = posX;
        posX = Math.max(minX, Math.min(maxX - getWidth(), posX + dx));
        return posX - before;
    }

    /** Anula la velocidad horizontal solo si va en la dirección indicada (-1 o 1). */
    void stopMovingToward(int direction) {
        if (Math.signum(velocityX) == direction) {
            velocityX = 0;
        }
    }

    /**
     * Deja al jugador apoyado sobre la cabeza del rival (y = topY) sin contarlo como en el suelo:
     * no puede saltar desde ahí y se resbala hacia un lado.
     */
    void restOn(float topY) {
        posY = topY - getHeight();
        if (velocityY > 0) {
            velocityY = 0;
        }
        isGrounded = false;
    }

    /**
     * @param direction 1 si patea hacia la derecha, -1 hacia la izquierda
     * @return true si el balón está al alcance del pie ({@link #KICK_REACH} más su radio). Es la
     *         regla de {@link #kick}; la máquina la usa para saber cuándo patear.
     */
    boolean canReachBall(Ball ball, int direction) {
        float footX = direction > 0 ? posX + getWidth() : posX;
        float footY = posY + getHeight() - (getHeight() - getWidth()) / 2;
        float dx = ball.posX - footX;
        float dy = ball.posY - footY;
        float reach = KICK_REACH + ball.radius;
        return dx * dx + dy * dy <= reach * reach;
    }

    /** @return true si ya pasó la pausa entre patadas ({@link #KICK_COOLDOWN}) */
    boolean isKickReady() {
        return kickCooldown <= 0;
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

    /** Ubica al jugador para el saque; no cambia la barra de poder ni el aura. */
    public void resetPosition(float startX, float startY) {
        posX = startX;
        posY = startY;
        velocityX = 0;
        velocityY = 0;
        isGrounded = false;
        kickCooldown = 0;
        facingRight = Match.attackDirection(playerId) > 0;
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

    public float getPowerBar() {
        return powerBar;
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
