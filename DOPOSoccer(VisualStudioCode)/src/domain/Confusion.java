package domain;

/**
 * Confusión (Estados Unidos, 2.5 s, como dice el Anexo 1): el rival no sabe cuál es el balón
 * real. No cambia su control; los balones falsos de Ilusión que haya en la cancha duran hasta que
 * termine el efecto.
 */
public class Confusion extends StatusEffect {

    private static final long serialVersionUID = 1L;

    public static final String NAME = "Confusión";
    public static final float DURATION = 2.5f;

    public Confusion() {
        super(NAME, DURATION);
    }

    @Override
    public String getDescription() {
        return "El rival no sabe cuál es el balón real y los balones falsos generan confusión";
    }

    @Override
    public void onApply(Player target, Match match) {
        if (match != null) {
            match.extendDecoys(getDuration());
        }
    }

    @Override
    public void onEnd(Player target, Match match) {
        if (match != null) {
            match.clearDecoys();
        }
    }
}
