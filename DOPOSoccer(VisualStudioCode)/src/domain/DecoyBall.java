package domain;

import java.awt.Rectangle;
import java.io.Serializable;

/**
 * Balón falso de Ilusión. Solo guarda posición (centro), velocidad y radio: viaja en línea recta,
 * sin gravedad, y rebota sin perder rapidez en el suelo, el techo y los bordes de la cancha. No
 * extiende {@link Ball} a propósito: no toca a los jugadores, no hace goles, no hace daño ni
 * explota.
 */
public class DecoyBall implements Serializable {

    private static final long serialVersionUID = 1L;

    private float posX;
    private float posY;
    private float velocityX;
    private float velocityY;
    private final float radius;
    /** Segundos que le quedan antes de desaparecer. */
    private float timeRemaining;

    public DecoyBall(float posX, float posY, float radius, float velocityX, float velocityY, float lifetime) {
        this.posX = posX;
        this.posY = posY;
        this.radius = radius;
        this.velocityX = velocityX;
        this.velocityY = velocityY;
        this.timeRemaining = lifetime;
    }

    /** Avanza un paso y rebota contra los bordes de la cancha. */
    public void update(float dt, Rectangle field) {
        timeRemaining -= dt;
        posX += velocityX * dt;
        posY += velocityY * dt;
        if (posX - radius < field.x) {
            posX = field.x + radius;
            velocityX = Math.abs(velocityX);
        } else if (posX + radius > field.x + field.width) {
            posX = field.x + field.width - radius;
            velocityX = -Math.abs(velocityX);
        }
        if (posY - radius < field.y) {
            posY = field.y + radius;
            velocityY = Math.abs(velocityY);
        } else if (posY + radius > field.y + field.height) {
            posY = field.y + field.height - radius;
            velocityY = -Math.abs(velocityY);
        }
    }

    /** Le da al menos {@code seconds} más de vida (si le quedaba menos). */
    public void extendLifetime(float seconds) {
        timeRemaining = Math.max(timeRemaining, seconds);
    }

    /** @return true cuando ya cumplió su tiempo y debe desaparecer */
    public boolean hasExpired() {
        return timeRemaining <= 1e-4f;
    }

    /** @return caja que lo encierra, con el mismo redondeo que {@link Ball#getBounds} */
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
}
