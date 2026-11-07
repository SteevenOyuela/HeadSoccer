package presentation;

import domain.HeadSoccer;
import java.awt.image.BufferedImage;

/**
 * Ambientación visual de cada estadio del catálogo del dominio ({@link HeadSoccer#STADIUM_NAMES},
 * en el mismo orden): imagen de fondo y fila de la línea del suelo.
 * {@code groundLine} es esa fila como fracción del alto de la imagen, medida sobre cada archivo:
 * ahí se apoya el suelo de la cancha del dominio. Si cambias una imagen, vuelve a medirla.
 */
public enum StadiumBackground {
    STADIUM_1(0, "Imagen_Capa_3(Estadio1)", 0.947),
    STADIUM_2(1, "Imagen_Capa_3(Estadio2)", 0.874),
    STADIUM_3(2, "Imagen_Capa_3(Estadio3)", 0.932),
    STADIUM_4(3, "Imagen_Capa_3(Estadio4)", 0.920), 
    STADIUM_5(4, "Imagen_Capa_3(Estadio5)", 0.874),
    STADIUM_6(5, "Imagen_Capa_3(Estadio6)", 0.874),
    STADIUM_7(6, "Imagen_Capa_3(Estadio7)", 0.874),
    STADIUM_8(7, "Imagen_Capa_3(Estadio8)", 0.931);

    private final String stadiumName;
    private final String imageName;
    private final double groundLine;
    /** Imagen cargada la primera vez que se pide; compartida por la partida y la selección. */
    private BufferedImage image;

    StadiumBackground(int catalogIndex, String imageName, double groundLine) {
        this.stadiumName = HeadSoccer.STADIUM_NAMES[catalogIndex];
        this.imageName = imageName;
        this.groundLine = groundLine;
    }

    /** @return nombre del estadio en el dominio (el que recibe {@code createNewMatch}) */
    public String getStadiumName() {
        return stadiumName;
    }

    public double getGroundLine() {
        return groundLine;
    }

    /** @return la imagen de fondo, cargada una sola vez; null si no se encuentra el archivo */
    public BufferedImage getImage() {
        if (image == null) {
            image = ImageLoader.load(imageName);
        }
        return image;
    }

    /** @return el fondo del estadio con ese nombre del dominio, o el primero si no existe */
    public static StadiumBackground byStadiumName(String stadiumName) {
        for (StadiumBackground stadium : values()) {
            if (stadium.stadiumName.equals(stadiumName)) {
                return stadium;
            }
        }
        return STADIUM_1;
    }
}
