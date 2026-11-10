package domain;

/**
 * Encogido (Colombia, 4 s): el personaje queda al {@value #SCALE} de su tamaño (su caja de
 * colisión también) y al terminar vuelve al normal. Los pies no se mueven al cambiar de tamaño.
 */
public class Shrunk extends StatusEffect {

    private static final long serialVersionUID = 1L;

    public static final String NAME = "Encogido";
    public static final float DURATION = 4.0f;
    public static final float SCALE = 0.6f;

    public Shrunk() {
        super(NAME, DURATION);
    }

    @Override
    public String getDescription() {
        return "Se encoge al 60 % de su tamaño y al terminar vuelve a la normalidad";
    }

    @Override
    public void onApply(Player target, Match match) {
        target.setScaleKeepingFeet(SCALE);
    }

    @Override
    public void onEnd(Player target, Match match) {
        target.setScaleKeepingFeet(Character.NORMAL_SCALE);
    }
}
