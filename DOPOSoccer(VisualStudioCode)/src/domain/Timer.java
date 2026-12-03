package domain;

import java.io.Serializable;

/**
 * Reloj del partido (cuenta regresiva en segundos).
 */
public class Timer implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final int DEFAULT_DURATION = 60;

    private int duration;
    private int remainingSeconds;
    /** Fracción de segundo acumulada entre cuadros que todavía no completa un segundo. */
    private float pendingSeconds;

    /** Crea un reloj de 60 segundos (01:00). */
    public Timer() {
        this(DEFAULT_DURATION);
    }

    public Timer(int duration) {
        this.duration = duration;
        reset();
    }

    public int getDuration() {
        return duration;
    }

    public int getRemainingSeconds() {
        return remainingSeconds;
    }

    public void reset() {
        remainingSeconds = duration;
        pendingSeconds = 0;
    }

    /**
     * Descuenta {@code dt} segundos; nunca baja de 00:00.
     * @param dt segundos transcurridos desde el paso anterior
     */
    public void tick(float dt) {
        pendingSeconds += dt;
        while (pendingSeconds >= 1f && remainingSeconds > 0) {
            pendingSeconds -= 1f;
            remainingSeconds--;
        }
    }

    public boolean isTimeUp() {
        return remainingSeconds <= 0;
    }

    /** @return tiempo restante con formato mm:ss */
    public String getFormattedTime() {
        return String.format("%02d:%02d", remainingSeconds / 60, remainingSeconds % 60);
    }
}
