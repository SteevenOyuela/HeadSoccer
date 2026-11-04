package domain;

/**
 * Reloj del partido (cuenta regresiva en segundos).
 */
public class Timer {

    public static final int DEFAULT_DURATION = 60;

    private int duration;
    private int remainingSeconds;

    /** Crea un reloj de 60 segundos (01:00). */
    public Timer() {
        this(DEFAULT_DURATION);
    }

    public Timer(int duration) {
        this.duration = duration;
        this.remainingSeconds = duration;
    }

    public int getDuration() {
        return duration;
    }

    public int getRemainingSeconds() {
        return remainingSeconds;
    }

    public void reset() {
        remainingSeconds = duration;
    }

    /** @return tiempo restante con formato mm:ss */
    public String getFormattedTime() {
        return String.format("%02d:%02d", remainingSeconds / 60, remainingSeconds % 60);
    }
}
