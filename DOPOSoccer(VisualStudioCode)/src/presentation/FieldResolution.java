package presentation;

import java.awt.Dimension;

/**
 * Las tres resoluciones de la cancha que se eligen en los detalles del partido (enunciado:
 * "Cancha en tres resoluciones"). Cada una es el tamaño de la ventana (con bordes) en que se juega;
 * todas tienen la proporción 16:10 del tamaño base, así que la cancha se escala sin deformarse
 * ({@link MatchPanel} la dibuja con una escala uniforme). La más pequeña es el tamaño base
 * ({@link HeadSoccerGUI#BASE_WIDTH} × {@link HeadSoccerGUI#BASE_HEIGHT}), que también es el mínimo
 * de la ventana. No tiene Swing, para probarla sin ventana.
 */
public enum FieldResolution {

    SMALL(1024, 640, "pequeña"),
    MEDIUM(1280, 800, "mediana"),
    LARGE(1536, 960, "grande");

    private final int width;
    private final int height;
    private final String sizeName;

    FieldResolution(int width, int height, String sizeName) {
        this.width = width;
        this.height = height;
        this.sizeName = sizeName;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    /** @return "1280 × 800", para el resumen del partido */
    public String getDimensions() {
        return width + " × " + height;
    }

    /** @return "1280 × 800 (mediana)", para la lista desplegable */
    public String getLabel() {
        return getDimensions() + " (" + sizeName + ")";
    }

    /** @return true si la ventana de esta resolución cabe completa en {@code maxWidth} × {@code maxHeight} */
    public boolean fits(int maxWidth, int maxHeight) {
        return width <= maxWidth && height <= maxHeight;
    }

    /**
     * @return el tamaño de ventana de esta resolución; si no cabe en la pantalla
     *         ({@code maxWidth} × {@code maxHeight}), reducido con la misma proporción hasta que
     *         quepa, sin bajar del tamaño base
     */
    public Dimension fittedTo(int maxWidth, int maxHeight) {
        double factor = Math.min(1, Math.min(maxWidth / (double) width, maxHeight / (double) height));
        int w = Math.max(SMALL.width, (int) Math.round(width * factor));
        int h = Math.max(SMALL.height, (int) Math.round(height * factor));
        return new Dimension(w, h);
    }

    /** @return la resolución cuyo ancho se parece más a {@code windowWidth} (la de la ventana actual) */
    public static FieldResolution closestTo(int windowWidth) {
        FieldResolution best = SMALL;
        for (FieldResolution resolution : values()) {
            if (Math.abs(resolution.width - windowWidth) < Math.abs(best.width - windowWidth)) {
                best = resolution;
            }
        }
        return best;
    }
}
