package domain;

import java.io.Serializable;

/**
 * Efecto de un tiro de poder sobre el rival (Anexo 1, "Efecto si golpea al rival"). A diferencia
 * de {@link Skill}, tiene estado: cada impacto crea una instancia nueva ({@link Skill#createEffect})
 * con su propio tiempo restante.
 * <p>Ciclo de vida, llamado por {@link Player}: {@link #onApply} al aplicarse, {@link #update} en
 * cada paso de juego y {@link #onEnd} al terminar, al ser reemplazado por otro efecto (regla 8),
 * al entrar en nocaut o al terminar el partido. Por defecto no hace nada y no restringe nada.
 */
public abstract class StatusEffect implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String name;
    private final float duration;
    private float remaining;

    protected StatusEffect(String name, float duration) {
        this.name = name;
        this.duration = duration;
        this.remaining = duration;
    }

    /** @return qué le pasa al rival, en una frase corta (Anexo 1, "Efecto si golpea al rival") */
    public abstract String getDescription();

    /** Al aplicarse sobre {@code target}. @param match partido en curso; puede ser null */
    public void onApply(Player target, Match match) {
    }

    /** En cada paso de juego, antes de descontar {@code dt} del tiempo restante. */
    public void update(Player target, float dt, Match match) {
    }

    /** Al terminar, al ser reemplazado o al quitarse; deshace lo que cambió {@link #onApply}. */
    public void onEnd(Player target, Match match) {
    }

    public boolean canMove() {
        return true;
    }

    public boolean canJump() {
        return true;
    }

    public boolean canKick() {
        return true;
    }

    /** @return factor de la velocidad al moverse (1 = normal) */
    public float speedFactor() {
        return 1.0f;
    }

    /** Descuenta {@code dt} del tiempo restante. */
    void elapse(float dt) {
        remaining = Math.max(0, remaining - dt);
    }

    public boolean isFinished() {
        return remaining <= 1e-4f;
    }

    public float getRemaining() {
        return remaining;
    }

    /** @return segundos transcurridos desde que se aplicó */
    public float getElapsed() {
        return duration - remaining;
    }

    public float getDuration() {
        return duration;
    }

    public String getName() {
        return name;
    }
}
