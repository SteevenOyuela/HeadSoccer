package domain;

import java.awt.Rectangle;
import java.io.Serializable;

/**
 * Tiro de poder de un país (enunciado: Personajes y poderes, y Anexo 1). Cada subclase decide cómo
 * sale el tiro ({@link #launch}), qué trayectoria sigue mientras el balón lleva la marca
 * ({@link #updateShot}) y qué efecto sufre el rival si lo golpea ({@link #createEffect}). No guarda
 * estado mutable: una misma instancia la comparten todos los personajes del país; lo que cambia
 * durante el tiro vive en el {@link Ball} y lo que cambia durante el efecto, en el
 * {@link StatusEffect}.
 * <p>El daño del tiro es {@code DañoTiro × multiplicadorKick} del tirador ({@link #computeDamage}).
 */
public abstract class Skill implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String name;
    private final int shotDamage;

    /**
     * @param name       nombre del tiro, como lo muestra la interfaz
     * @param shotDamage DañoTiro del Anexo 1 (daño real × 5)
     */
    protected Skill(String name, int shotDamage) {
        this.name = name;
        this.shotDamage = shotDamage;
    }

    /** @return efecto nuevo (con su propio tiempo) para el rival golpeado por este tiro */
    public abstract StatusEffect createEffect();

    /** @return cómo sale el tiro, en una frase corta (Anexo 1, "Cómo sale el tiro") */
    public abstract String getShotDescription();

    /**
     * Cómo sale el tiro: fija la velocidad del balón (reemplaza el impulso de la patada o del
     * cabeceo que lo provocó).
     * @param direction +1 si el tirador mira a la derecha, −1 si mira a la izquierda
     * @param match     partido en curso (solo lo usa Ilusión para crear los balones falsos);
     *                  puede ser null fuera de un partido
     */
    public abstract void launch(Ball ball, int direction, Match match);

    /**
     * Trayectoria propia del tiro. Se llama en cada cuadro mientras el balón lleva la marca,
     * justo después de {@link Ball#updatePhysics}: rehace ese paso con la velocidad del tiro.
     */
    public abstract void updateShot(Ball ball, float dt, Rectangle field, float groundY);

    /** @return true si el balón muestra el halo dorado del tiro de poder (Ilusión no lo muestra) */
    public boolean showsPowerHalo() {
        return true;
    }

    /** @return daño al rival: {@code Math.round(DañoTiro × multiplicadorKick)} */
    public int computeDamage(float kickMultiplier) {
        return Math.round(shotDamage * kickMultiplier);
    }

    /**
     * Los tiros rectos que salen de una patada a ras de suelo se elevan {@link #GROUND_SHOT_LIFT}
     * px: así vuelan rectos a la altura de la rodilla (y siguen pegándole al cuerpo del rival) en
     * vez de arrastrarse por el pasto, donde todos se verían iguales.
     */
    protected static void liftOffGround(Ball ball) {
        if (ball.isOnGround()) {
            ball.setPosition(ball.getPosX(), ball.getPosY() - GROUND_SHOT_LIFT);
        }
    }

    /** Altura (px) que gana un tiro recto lanzado desde el suelo. */
    public static final float GROUND_SHOT_LIFT = 26.0f;

    /**
     * @return hacia dónde va el balón al empezar el paso (+1 derecha, −1 izquierda); tras un
     *         rebote en la pared cambia de sentido
     */
    protected static int horizontalDirection(Ball ball) {
        return ball.getStepStartVelocityX() < 0 ? -1 : 1;
    }

    public String getName() {
        return name;
    }

    /** @return DañoTiro del Anexo 1 */
    public int getShotDamage() {
        return shotDamage;
    }

    /** @return nombre del efecto que causa este tiro */
    public String getEffectName() {
        return createEffect().getName();
    }

    /** @return segundos que dura el efecto que causa este tiro */
    public float getEffectDuration() {
        return createEffect().getDuration();
    }
}
