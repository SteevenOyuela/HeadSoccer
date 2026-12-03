package domain;

import java.awt.Rectangle;
import java.io.Serializable;

/**
 * Balón del partido. La posición ({@code posX}, {@code posY}) es su centro. Cada subclase decide
 * cómo responde a una fuerza ({@link #applyForce}) y cuánto rebota ({@link #checkCollision});
 * la gravedad, el rozamiento con el suelo y los rebotes contra la cancha y los travesaños son
 * comunes y viven aquí.
 */
public abstract class Ball implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Por debajo de esta rapidez (px/s) un rebote se apaga y el balón queda rodando. */
    protected static final float REST_SPEED = 60.0f;
    /** Cuadros por segundo de referencia para los factores "por cuadro" (rozamiento del aire). */
    protected static final float REFERENCE_FPS = 60.0f;

    protected float posX;
    protected float posY;
    protected float velocityX;
    protected float velocityY;
    protected float radius;
    /** Último jugador (1 o 2) que tocó el balón; 0 si nadie lo ha tocado desde el saque. */
    protected int lastTouchPlayerId;
    /** El balón está apoyado (en el suelo o sobre un travesaño) en este cuadro. */
    protected boolean onGround;

    /** Segundos que el balón conserva la marca de tiro de poder si nadie la borra antes. */
    public static final float POWER_SHOT_MAX_TIME = 3.0f;
    /** Jugador (1 o 2) cuyo tiro de poder lleva el balón; 0 si no lleva ninguno. */
    protected int powerShotOwnerId;
    /** Segundos desde que se marcó el tiro de poder. */
    protected float powerShotTime;
    /** Tiro de poder (del país del dueño) que lleva el balón; null si no lleva o si no tiene poder. */
    protected Skill powerShotSkill;
    /** El tiro marcado ya salió ({@link Skill#launch}); mientras sea false, Match debe lanzarlo. */
    protected boolean powerShotLaunched;
    /** Velocidad al empezar el último {@link #updatePhysics}: los tiros de poder rehacen ese paso. */
    protected float stepStartVelocityX;
    protected float stepStartVelocityY;

    protected Ball(float radius) {
        this.radius = radius;
    }

    /**
     * Aplica un impulso (en px/s) al balón; cada subclase lo escala según su peso.
     */
    public abstract void applyForce(float forceX, float forceY);

    /**
     * Resuelve los choques con el suelo, el techo y las paredes de la cancha y con los travesaños
     * de las dos porterías, con el rebote propio de la subclase.
     */
    public abstract void checkCollision(Rectangle stadiumBounds, Goal leftGoal, Goal rightGoal);

    /** @return nombre del tipo de balón, como lo muestra la interfaz */
    public abstract String getType();

    /**
     * Integra un paso: gravedad, rozamiento del aire y, si está apoyado, del suelo; luego avanza.
     * @param groundFriction fracción de la velocidad horizontal que conserva por segundo rodando
     */
    public void updatePhysics(float dt, float gravity, float groundFriction) {
        stepStartVelocityX = velocityX;
        stepStartVelocityY = velocityY;
        velocityY += gravity * dt;
        float drag = (float) Math.pow(airFriction(), dt * REFERENCE_FPS);
        velocityX *= drag;
        velocityY *= drag;
        if (onGround) {
            velocityX *= (float) Math.pow(groundFriction, dt);
        }
        posX += velocityX * dt;
        posY += velocityY * dt;
    }

    /** Ubica el balón quieto en el punto indicado (su centro), listo para caer. */
    public void resetPosition(float centerX, float centerY) {
        posX = centerX;
        posY = centerY;
        velocityX = 0;
        velocityY = 0;
        lastTouchPlayerId = 0;
        onGround = false;
        clearPowerShot();
        onReset();
    }

    /**
     * Un jugador toca el balón (patada o cabeceo). Si el balón llevaba el tiro de poder del otro
     * jugador, la marca se borra; si lo vuelve a tocar el mismo dueño, se conserva.
     */
    public void registerTouch(int playerId) {
        lastTouchPlayerId = playerId;
        if (powerShotOwnerId != 0 && powerShotOwnerId != playerId) {
            clearPowerShot();
        }
    }

    /**
     * Marca el balón como tiro de poder del jugador y reinicia su tiempo. El tiro queda pendiente
     * de salir: {@link Match} lo lanza ({@link Skill#launch}) en cuanto ve la marca nueva.
     * @param skill tiro del país del jugador; null deja solo la marca, sin trayectoria ni daño
     */
    public void markPowerShot(int playerId, Skill skill) {
        powerShotOwnerId = playerId;
        powerShotTime = 0;
        powerShotSkill = skill;
        powerShotLaunched = false;
    }

    /** Borra la marca; desde el siguiente cuadro el balón sigue su física normal. */
    public void clearPowerShot() {
        powerShotOwnerId = 0;
        powerShotTime = 0;
        powerShotSkill = null;
        powerShotLaunched = false;
    }

    /** @return true si hay una marca con tiro que todavía no ha salido */
    boolean isPowerShotLaunchPending() {
        return powerShotOwnerId != 0 && powerShotSkill != null && !powerShotLaunched;
    }

    void setPowerShotLaunched() {
        powerShotLaunched = true;
    }

    /**
     * Avanza el tiempo de la marca de tiro de poder; al llegar a {@link #POWER_SHOT_MAX_TIME}
     * se borra.
     */
    public void updatePowerShot(float dt) {
        if (powerShotOwnerId == 0) {
            return;
        }
        powerShotTime += dt;
        if (powerShotTime >= POWER_SHOT_MAX_TIME - 1e-4f) {
            clearPowerShot();
        }
    }

    public boolean hasPowerShot() {
        return powerShotOwnerId != 0;
    }

    /** @return jugador dueño del tiro de poder que lleva el balón, o 0 si no lleva ninguno */
    public int getPowerShotOwnerId() {
        return powerShotOwnerId;
    }

    /** @return tiro de poder que lleva el balón, o null si no lleva ninguno */
    public Skill getPowerShotSkill() {
        return powerShotSkill;
    }

    /** @return segundos desde que se marcó el tiro de poder */
    float getPowerShotTime() {
        return powerShotTime;
    }

    // ---------- Solo para los tiros de poder (Skill), dentro del paquete ----------

    /** Fija la velocidad del balón (px/s). */
    void setVelocity(float vx, float vy) {
        velocityX = vx;
        velocityY = vy;
    }

    /** Ubica el centro del balón sin cambiar su velocidad. */
    void setPosition(float centerX, float centerY) {
        posX = centerX;
        posY = centerY;
    }

    /**
     * Rehace el último avance de {@link #updatePhysics} con otra velocidad: deshace el
     * desplazamiento (que se hizo con la velocidad actual) y avanza {@code dt} con la nueva. Así
     * el tiro reemplaza la gravedad y el rozamiento normales por los suyos.
     */
    void redoStep(float vx, float vy, float dt) {
        posX += (vx - velocityX) * dt;
        posY += (vy - velocityY) * dt;
        velocityX = vx;
        velocityY = vy;
    }

    float getStepStartVelocityX() {
        return stepStartVelocityX;
    }

    float getStepStartVelocityY() {
        return stepStartVelocityY;
    }

    /** Se llama en cada saque; la bomba enciende aquí su mecha. */
    protected void onReset() {
    }

    /** @return fracción de la velocidad que conserva por cuadro en el aire (1 = sin rozamiento) */
    protected float airFriction() {
        return 1.0f;
    }

    /** @return true si el balón cumplió su tiempo y debe actuar (solo la bomba) */
    public boolean hasExpired() {
        return false;
    }

    /** Efecto al cumplirse el tiempo del balón; por defecto no hace nada. */
    public void onTimerExpired(Character p1, Character p2, float posP1X, float posP2X) {
    }

    /** @return segundos que faltan para que el balón actúe, o -1 si no tiene temporizador */
    public float getFuseTimeRemaining() {
        return -1.0f;
    }

    /**
     * Rebotes comunes dentro de la cancha y contra los travesaños.
     * @param restitution     rebote vertical (suelo, techo y travesaños)
     * @param wallRestitution rebote contra las paredes laterales
     */
    protected void bounceInside(Rectangle field, Goal leftGoal, Goal rightGoal, float restitution,
            float wallRestitution) {
        onGround = false;
        float ground = field.y + field.height;
        if (posY + radius >= ground) {
            posY = ground - radius;
            if (velocityY > 0) {
                velocityY = -velocityY * restitution;
            }
            if (Math.abs(velocityY) < REST_SPEED) {
                velocityY = 0;
            }
            onGround = true;
        } else if (posY - radius < field.y) {
            posY = field.y + radius;
            if (velocityY < 0) {
                velocityY = -velocityY * restitution;
            }
        }
        if (posX - radius < field.x) {
            posX = field.x + radius;
            if (velocityX < 0) {
                velocityX = -velocityX * wallRestitution;
            }
        } else if (posX + radius > field.x + field.width) {
            posX = field.x + field.width - radius;
            if (velocityX > 0) {
                velocityX = -velocityX * wallRestitution;
            }
        }
        bounceOffRectangle(leftGoal.getCrossbar(), restitution);
        bounceOffRectangle(rightGoal.getCrossbar(), restitution);
    }

    /** Choque círculo-rectángulo: saca el balón del rectángulo y refleja su velocidad normal. */
    protected void bounceOffRectangle(Rectangle bar, float restitution) {
        float closestX = clamp(posX, bar.x, bar.x + bar.width);
        float closestY = clamp(posY, bar.y, bar.y + bar.height);
        float dx = posX - closestX;
        float dy = posY - closestY;
        float distanceSq = dx * dx + dy * dy;
        if (distanceSq >= radius * radius) {
            return;
        }
        float normalX;
        float normalY;
        float distance = (float) Math.sqrt(distanceSq);
        if (distance < 0.0001f) {
            // El centro quedó dentro de la barra: se saca por arriba o por abajo.
            normalX = 0;
            normalY = posY < bar.getCenterY() ? -1 : 1;
            posY = normalY < 0 ? bar.y - radius : bar.y + bar.height + radius;
        } else {
            normalX = dx / distance;
            normalY = dy / distance;
            posX = closestX + normalX * radius;
            posY = closestY + normalY * radius;
        }
        float normalSpeed = velocityX * normalX + velocityY * normalY;
        if (normalSpeed < 0) {
            velocityX -= (1 + restitution) * normalSpeed * normalX;
            velocityY -= (1 + restitution) * normalSpeed * normalY;
        }
        if (normalY < -0.7f) {
            // Apoyado sobre el travesaño.
            if (Math.abs(velocityY) < REST_SPEED) {
                velocityY = 0;
            }
            onGround = true;
        }
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    /** @return caja que encierra el balón */
    public Rectangle getBounds() {
        int diameter = Math.round(radius * 2);
        return new Rectangle(Math.round(posX - radius), Math.round(posY - radius), diameter, diameter);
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

    public float getRadius() {
        return radius;
    }

    public int getLastTouchPlayerId() {
        return lastTouchPlayerId;
    }

    public boolean isOnGround() {
        return onGround;
    }
}
