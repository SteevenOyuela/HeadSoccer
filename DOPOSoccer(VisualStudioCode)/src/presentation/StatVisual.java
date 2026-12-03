package presentation;

import java.awt.Color;

/**
 * Apariencia de cada estadística mejorable, en el MISMO orden que {@code HeadSoccer.STAT_IDS}
 * (una prueba lo exige): archivo del ícono en {@value ImageLoader#ICON_FOLDER}, la palabra del
 * valor que se ve en juego ("Vida 120 → 130") y el color de la tarjeta.
 */
public enum StatVisual {

    SPEED("stat_speed", "Velocidad", new Color(0x38BDF8)),
    JUMP("stat_jump", "Impulso", new Color(0x22C55E)),
    KICK("stat_kick", "Daño", new Color(0xF97316)),
    SURVIVAL("stat_survival", "Vida", new Color(0xEF4444));

    private final String iconFile;
    private final String valueLabel;
    private final Color color;

    StatVisual(String iconFile, String valueLabel, Color color) {
        this.iconFile = iconFile;
        this.valueLabel = valueLabel;
        this.color = color;
    }

    /** @return id de la estadística en el dominio (coincide con el nombre de la constante) */
    public String getStatId() {
        return name();
    }

    public String getIconFile() {
        return iconFile;
    }

    /** @return palabra del valor en juego: "Velocidad", "Impulso", "Daño" o "Vida" */
    public String getValueLabel() {
        return valueLabel;
    }

    public Color getColor() {
        return color;
    }
}
