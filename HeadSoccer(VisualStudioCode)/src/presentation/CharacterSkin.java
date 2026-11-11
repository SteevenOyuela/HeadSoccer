package presentation;

import domain.HeadSoccer;

/**
 * Apariencia de cada personaje del catálogo del dominio ({@link HeadSoccer#CHARACTER_IDS}, en el
 * mismo orden): carpeta de imágenes dentro de {@value ImageLoader#CHARACTER_FOLDER}. Cada carpeta
 * trae una imagen por {@link Pose}, con fondo magenta y el personaje mirando a la derecha.
 * Los personajes son solo apariencia: las estadísticas son del jugador.
 */
public enum CharacterSkin {
    ALVARO_URIBE(0, "AlvaroUribe"),
    AURELIO(1, "Aurelio"),
    BETTY_LA_FEA(2, "BettyLaFea"),
    DIOMEDES_DIAZ(3, "DiomedesDiaz"),
    EL_MAN_ES_JERMAN(4, "ElManEsGerman"),
    FEID(5, "Feid"),
    LUIS_ALFONSO(6, "LuisAlfonso"),
    PABLO_ESCOBAR(7, "PabloEscobar"),
    PADRE_DIEGO_JARAMILLO(8, "PadreDiegoJaramillo"),
    PEDRO_EL_ESCAMOSO(9, "PedroElEscamoso"),
    PIBE_VALDERRAMA(10, "PibeValderrama"),
    RIGOBERTO_URAN(11, "RigobertoUran"),
    SHAKIRA(12, "Shakira"),
    WESTCOL(13, "Westcol");

    /** Imágenes de cada personaje; el nombre de archivo es {@code fileName} + extensión. */
    public enum Pose {
        IDLE("idle"), RUN_1("run_1"), RUN_2("run_2"), JUMP("jump"), STUNNED("stunned"), KICK("kick");

        private final String fileName;

        Pose(String fileName) {
            this.fileName = fileName;
        }

        public String getFileName() {
            return fileName;
        }
    }

    private final String characterId;
    private final String displayName;
    private final String folder;

    CharacterSkin(int catalogIndex, String folder) {
        this.characterId = HeadSoccer.CHARACTER_IDS[catalogIndex];
        this.displayName = HeadSoccer.CHARACTER_NAMES[catalogIndex];
        this.folder = folder;
    }

    /** @return id del personaje en el dominio (el que recibe {@code createNewMatch}) */
    public String getCharacterId() {
        return characterId;
    }

    /** @return nombre visible, con tildes y espacios */
    public String getDisplayName() {
        return displayName;
    }

    /** @return carpeta de sus imágenes dentro de {@value ImageLoader#CHARACTER_FOLDER} */
    public String getFolder() {
        return folder;
    }

    /** @return la apariencia del personaje con ese id del dominio, o null si no existe */
    public static CharacterSkin byId(String characterId) {
        for (CharacterSkin skin : values()) {
            if (skin.characterId.equals(characterId)) {
                return skin;
            }
        }
        return null;
    }
}
