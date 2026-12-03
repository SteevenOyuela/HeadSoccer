package domain;

/** Electrocutado (Camerún, 3 s): no puede saltar y se mueve al 50 % de su velocidad. */
public class Electrocuted extends StatusEffect {

    private static final long serialVersionUID = 1L;

    public static final String NAME = "Electrocutado";
    public static final float DURATION = 3.0f;
    public static final float SPEED_FACTOR = 0.5f;

    public Electrocuted() {
        super(NAME, DURATION);
    }

    @Override
    public String getDescription() {
        return "No puede saltar y se mueve al 50 % de su velocidad habitual acostumbrada";
    }

    @Override
    public boolean canJump() {
        return false;
    }

    @Override
    public float speedFactor() {
        return SPEED_FACTOR;
    }
}
