package presentation;

import java.awt.Color;
import java.util.HashMap;
import java.util.Map;

/**
 * Ayudas de los efectos visuales del partido, para no crear objetos en cada cuadro:
 * colores con alfa en caché (el alfa se redondea a pasos de {@value #ALPHA_STEP}) y un
 * pseudoaleatorio determinista (el mismo {@code seed} da siempre el mismo valor), con el que los
 * destellos, rayos y llamas "parpadean" sin usar {@code Random}. Solo se usa en el hilo de Swing.
 */
final class FxPalette {

    private static final int ALPHA_STEP = 8;
    private static final Map<Integer, Color> CACHE = new HashMap<>();

    private FxPalette() {
    }

    /** @return {@code color} con el alfa indicado (0–255), reutilizando la misma instancia */
    static Color alpha(Color color, int alpha) {
        int a = Math.max(0, Math.min(255, Math.round(alpha / (float) ALPHA_STEP) * ALPHA_STEP));
        int key = (a << 24) | (color.getRGB() & 0xFFFFFF);
        return CACHE.computeIfAbsent(key, k -> new Color(k, true));
    }

    /** @return un valor en [0, 1) que depende solo de {@code seed} */
    static float hash(int seed) {
        int x = seed * 0x9E3779B1;
        x ^= x >>> 15;
        x *= 0x85EBCA77;
        x ^= x >>> 13;
        x *= 0xC2B2AE3D;
        x ^= x >>> 16;
        return (x >>> 8) / 16_777_216f;
    }

    /** @return segundos de reloj (para animaciones que siguen el tiempo real) */
    static double seconds(long nanoTime) {
        return nanoTime / 1e9;
    }

    /** @return parte fraccionaria de {@code value}, en [0, 1) */
    static float fraction(double value) {
        return (float) (value - Math.floor(value));
    }
}
