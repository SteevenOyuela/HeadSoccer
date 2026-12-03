package domain;

/**
 * Empuje (Corea del Sur, 1.5 s): el rival es lanzado hacia SU propio arco (el J1 defiende el arco
 * izquierdo, el J2 el derecho; ver {@link Match#isLeftSide}) y, mientras dura, no puede moverse, saltar ni patear. El empuje se
 * mantiene y se va frenando poco a poco (no lo para en seco el rozamiento del suelo).
 */
public class Push extends StatusEffect {

    private static final long serialVersionUID = 1L;

    public static final String NAME = "Empuje";
    public static final float DURATION = 1.5f;
    /** Velocidad inicial del empuje (px/s): hacia el arco propio y hacia arriba. */
    public static final float PUSH_SPEED_X = 700.0f;
    public static final float PUSH_SPEED_Y = -250.0f;

    public Push() {
        super(NAME, DURATION);
    }

    @Override
    public String getDescription() {
        return "El rival es lanzado hacia su propio arco, junto al balón, y no puede moverse";
    }

    /** Hacia su propio arco: lo contrario de hacia donde ataca (J1 → −x, J2 → +x). */
    private static int ownGoalDirection(Player target) {
        return -Match.attackDirection(target.getPlayerId());
    }

    @Override
    public void onApply(Player target, Match match) {
        target.setEffectVelocity(ownGoalDirection(target) * PUSH_SPEED_X, PUSH_SPEED_Y);
    }

    /** La velocidad horizontal baja en línea recta desde {@link #PUSH_SPEED_X} hasta 0. */
    @Override
    public void update(Player target, float dt, Match match) {
        float fraction = Math.max(0, getRemaining() - dt) / getDuration();
        target.setEffectVelocity(ownGoalDirection(target) * PUSH_SPEED_X * fraction, target.getVelocityY());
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
