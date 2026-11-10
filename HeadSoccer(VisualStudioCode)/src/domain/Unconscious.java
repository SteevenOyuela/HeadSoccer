package domain;

/**
 * Inconsciente (Nigeria, 3 s): el rival es lanzado al aire y no puede moverse, saltar ni patear.
 * No es un aturdimiento: no depende de la vida ni la restaura.
 */
public class Unconscious extends StatusEffect {

    private static final long serialVersionUID = 1L;

    public static final String NAME = "Inconsciente";
    public static final float DURATION = 3.0f;
    /** Velocidad vertical con la que sale lanzado (px/s). */
    public static final float LAUNCH_SPEED_Y = -650.0f;

    public Unconscious() {
        super(NAME, DURATION);
    }

    @Override
    public String getDescription() {
        return "Es lanzado al aire, cae al suelo y no puede hacer nada durante";
    }

    @Override
    public void onApply(Player target, Match match) {
        target.setEffectVelocity(0, LAUNCH_SPEED_Y);
    }

    @Override
    public boolean canMove() {
        return false;
    }

    @Override
    public boolean canJump() {
        return false;
    }

    @Override
    public boolean canKick() {
        return false;
    }
}
