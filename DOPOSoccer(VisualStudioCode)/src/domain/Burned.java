package domain;

/**
 * Quemado (Alemania, 3 s): pierde {@value #DAMAGE_PER_SECOND} de vida por cada segundo completo
 * (en t = 1, 2 y 3 s; 15 en total). Es un daño fijo, sin el multiplicadorKick del tirador.
 */
public class Burned extends StatusEffect {

    private static final long serialVersionUID = 1L;

    public static final String NAME = "Quemado";
    public static final float DURATION = 3.0f;
    public static final int DAMAGE_PER_SECOND = 5;
    /** Holgura numérica: sumar pasos de 0.016 s puede dar 2.9999 en vez de 3. */
    private static final float TICK_TOLERANCE = 1e-3f;

    private float elapsed;
    private int ticksApplied;

    public Burned() {
        super(NAME, DURATION);
    }

    @Override
    public String getDescription() {
        return "Pierde 5 de vida por cada segundo, el total del efecto es 15 de vida";
    }

    @Override
    public void update(Player target, float dt, Match match) {
        elapsed += dt;
        int totalTicks = Math.round(getDuration());
        while (ticksApplied < totalTicks && elapsed >= ticksApplied + 1 - TICK_TOLERANCE) {
            ticksApplied++;
            int damage = target.getCharacter().takeDamage(DAMAGE_PER_SECOND);
            if (match != null) {
                match.recordHit(target.getPlayerId(), damage, Match.HIT_BURN);
            }
        }
    }
}
