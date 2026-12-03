package presentation;

/**
 * Índice de un carrusel circular, sin Swing (se prueba aparte): el elemento actual, el anterior
 * y el siguiente, ir a uno en particular y dar la vuelta después del último y antes del primero.
 */
public class CarouselModel {

    private int size;
    private int current;

    /** @param size cantidad de elementos (0 o más) */
    public CarouselModel(int size) {
        setSize(size);
    }

    /** Cambia la cantidad de elementos; el actual se conserva si sigue existiendo. */
    public void setSize(int size) {
        if (size < 0) {
            throw new IllegalArgumentException("El carrusel no puede tener tamaño negativo: " + size);
        }
        this.size = size;
        if (current >= size) {
            current = 0;
        }
    }

    public int size() {
        return size;
    }

    /** @return índice del elemento actual (0 si está vacío) */
    public int current() {
        return current;
    }

    /** Avanza al siguiente; después del último va el primero. */
    public void next() {
        current = indexAt(1);
    }

    /** Retrocede al anterior; antes del primero va el último. */
    public void previous() {
        current = indexAt(-1);
    }

    /**
     * Va al elemento {@code index}.
     * @throws IllegalArgumentException si el índice no existe
     */
    public void goTo(int index) {
        if (index < 0 || index >= size) {
            throw new IllegalArgumentException("Índice fuera del carrusel: " + index);
        }
        current = index;
    }

    /** @return índice del elemento a {@code offset} posiciones del actual, dando la vuelta (0 si está vacío) */
    public int indexAt(int offset) {
        return size == 0 ? 0 : Math.floorMod(current + offset, size);
    }

    /**
     * @return a cuántas posiciones del actual está {@code index} por el camino más corto: negativo
     *         a la izquierda y positivo a la derecha. Con un número par de elementos, el opuesto
     *         queda a la derecha (con 2 elementos, el otro es el siguiente)
     */
    public int offsetOf(int index) {
        if (size == 0) {
            return 0;
        }
        int forward = Math.floorMod(index - current, size);
        return forward > size / 2 ? forward - size : forward;
    }

    /**
     * @param owned si cada elemento ya está comprado, en orden
     * @return el primer elemento no comprado; si se tienen todos (o no hay ninguno), 0
     */
    public static int initialIndex(boolean[] owned) {
        for (int i = 0; i < owned.length; i++) {
            if (!owned[i]) {
                return i;
            }
        }
        return 0;
    }
}
