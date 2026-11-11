package presentation;

import domain.DOPOSoccerException;
import domain.HeadSoccer;
import java.awt.Color;

/**
 * Apariencia del poder de cada país: colores (aura, estela, efectos y textos), ícono en
 * {@value ImageLoader#ICON_FOLDER} y bandera en {@value ImageLoader#FLAG_FOLDER}. Va en el MISMO orden que {@link HeadSoccer#COUNTRIES} (como
 * {@link CharacterSkin} con los personajes); una prueba lo verifica.
 * <p>Cada país se distingue por la FORMA de su aura y de su estela, no solo por el color:
 * Colombia destellos tricolor, Corea del Sur llama azul / cometa, Camerún chispas / rayos,
 * Nigeria anillos que giran / espiral, Estados Unidos copias fantasma (sin estela) y Alemania
 * fuego / humo.
 */
public enum PowerVisual {

    COLOMBIA("Colombia", new Color(0xFCD116), new Color(0x003893), new Color(0xCE1126), "encogimiento", "banderaColombia"),
    SOUTH_KOREA("Corea del Sur", new Color(0x2563EB), new Color(0x22D3EE), new Color(0x22D3EE), "aura_azul", "banderaCoreaDelSur"),
    CAMEROON("Camerún", new Color(0xFACC15), new Color(0x7C3AED), new Color(0x7C3AED), "rayo", "banderaCamerun"),
    NIGERIA("Nigeria", new Color(0x16A34A), new Color(0xF8FAFC), new Color(0xF8FAFC), "tornado", "banderaNigeria"),
    UNITED_STATES("Estados Unidos", new Color(0x1E3A8A), new Color(0xDC2626), new Color(0xDC2626), "ilusion", "banderaEstadosUnidos"),
    GERMANY("Alemania", new Color(0xF97316), new Color(0xDC2626), new Color(0xDC2626), "bola_de_fuego", "banderaAlemania");

    private final String country;
    private final Color primary;
    private final Color secondary;
    /** Tercer color (solo Colombia tiene tres: amarillo, azul y rojo); en los demás, el secundario. */
    private final Color accent;
    private final String iconFile;
    /** Archivo de la bandera sin extensión (así no hay que convertir nombres con tilde). */
    private final String flagFile;

    PowerVisual(String country, Color primary, Color secondary, Color accent, String iconFile, String flagFile) {
        this.country = country;
        this.primary = primary;
        this.secondary = secondary;
        this.accent = accent;
        this.iconFile = iconFile;
        this.flagFile = flagFile;
    }

    /** @return la apariencia del país, o null si no hay (por ejemplo, un país nuevo sin agregar aquí) */
    public static PowerVisual byCountry(String country) {
        for (PowerVisual visual : values()) {
            if (visual.country.equals(country)) {
                return visual;
            }
        }
        return null;
    }

    /** @return la apariencia del país cuyo tiro se llama {@code skillName}, o null */
    public static PowerVisual bySkillName(String skillName) {
        if (skillName == null) {
            return null;
        }
        for (PowerVisual visual : values()) {
            try {
                if (skillName.equals(HeadSoccer.getCountrySkillName(visual.country))) {
                    return visual;
                }
            } catch (DOPOSoccerException e) {
                // País que ya no está en el catálogo: no coincide.
            }
        }
        return null;
    }

    /** @return la apariencia del país cuyo tiro causa el efecto {@code effectName}, o null */
    public static PowerVisual byEffectName(String effectName) {
        if (effectName == null) {
            return null;
        }
        for (PowerVisual visual : values()) {
            try {
                if (effectName.equals(HeadSoccer.getCountryEffectName(visual.country))) {
                    return visual;
                }
            } catch (DOPOSoccerException e) {
                // País que ya no está en el catálogo: no coincide.
            }
        }
        return null;
    }

    public String getCountry() {
        return country;
    }

    public Color getPrimary() {
        return primary;
    }

    public Color getSecondary() {
        return secondary;
    }

    public Color getAccent() {
        return accent;
    }

    /** @return nombre del archivo del ícono sin extensión (se aceptan .jpg, .png y .jpeg) */
    public String getIconFile() {
        return iconFile;
    }

    /** @return nombre del archivo de la bandera sin extensión, en {@value ImageLoader#FLAG_FOLDER} */
    public String getFlagFile() {
        return flagFile;
    }
}
