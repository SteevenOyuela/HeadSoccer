package presentation;

import java.awt.Color;
import java.awt.Font;

/**
 * Paleta, tipografía y espaciado de menús, HUD y diálogos.
 */
public final class Theme {

    public static final Color PRIMARY = new Color(0x1E293B);
    public static final Color PRIMARY_HOVER = new Color(0x334155);
    public static final Color PRIMARY_PRESSED = new Color(0x0F172A);
    public static final Color SURFACE = new Color(0xF8FAFC);
    public static final Color SURFACE_ALT = new Color(0xE2E8F0);
    public static final Color TEXT_ON_LIGHT = new Color(0x0F172A);
    public static final Color TEXT_ON_DARK = new Color(0xF8FAFC);
    public static final Color ACCENT = new Color(0x38BDF8);
    public static final Color ACCENT_HOVER = new Color(0x7DD3FC);
    public static final Color ACCENT_PRESSED = new Color(0x0EA5E9);
    public static final Color DISABLED = new Color(0x94A3B8);
    public static final Color BORDER = new Color(0x475569);
    public static final Color FALLBACK_BACKGROUND = new Color(20, 60, 30);

    /** Recuadro claro y semitransparente para tarjetas informativas (perfil). */
    public static final Color CARD_SURFACE = new Color(224, 242, 254, 220);
    public static final Color CARD_BORDER = new Color(186, 230, 253, 200);
    public static final Color COINS = new Color(0xB45309);
    public static final Color WINS = new Color(0x15803D);

    /** Sombra suave bajo los títulos de sección para que se lean sobre el fondo. */
    public static final Color TEXT_SHADOW = new Color(15, 23, 42, 160);

    /** HUD del partido: tarjetas oscuras translúcidas sobre la escena. */
    public static final Color HUD_CARD = new Color(15, 23, 42, 190);
    public static final Color HUD_CARD_BORDER = new Color(148, 163, 184, 120);
    public static final Color HUD_PILL = new Color(56, 189, 248, 60);
    public static final Color PLAYER_ONE = new Color(0xFF9800);
    public static final Color PLAYER_TWO = new Color(255, 90, 60);
    public static final Color ENERGY_TRACK = new Color(255, 255, 255, 40);

    /** Barra de poder: mismo tono para ambos jugadores, distinto de la energía. */
    public static final Color POWER = new Color(0xFBBF24);
    /** Texto del efecto que sufre un jugador en el HUD (alerta). */
    public static final Color EFFECT_ALERT = new Color(0xF87171);
    /** Verde de lo adquirido en la tienda y el inventario (sello, "Ya es tuyo", puntos). */
    public static final Color OWNED = new Color(0x22C55E);
    /** Punto indicador neutro de los carruseles. */
    public static final Color DOT_NEUTRAL = new Color(203, 213, 225, 150);
    public static final Color TEXT_MUTED = new Color(0xCBD5E1);
    /** Velo oscuro sobre la cancha mientras el partido está en pausa. */
    public static final Color PAUSE_VEIL = new Color(15, 23, 42, 150);
    /** Texto secundario (leyendas, pistas) sobre superficies claras. */
    public static final Color TEXT_SUBTLE = new Color(0x475569);
    /** Texto negro sobre el césped claro de la selección de jugadores. */
    public static final Color TEXT_BLACK = new Color(0x000000);

    public static final String FONT_FAMILY = "SansSerif";

    /** Goles del marcador. */
    public static final Font SCORE = new Font(FONT_FAMILY, Font.BOLD, 48);
    public static final Font TITLE = new Font(FONT_FAMILY, Font.BOLD, 32);
    public static final Font SUBTITLE = new Font(FONT_FAMILY, Font.BOLD, 20);

    /** Títulos de sección y datos del perfil: misma escala para todos. */
    public static final Font SECTION = new Font(FONT_FAMILY, Font.BOLD, 16);
    public static final Font BODY = new Font(FONT_FAMILY, Font.PLAIN, 14);
    public static final Font BODY_BOLD = new Font(FONT_FAMILY, Font.BOLD, 14);
    public static final Font LABEL = new Font(FONT_FAMILY, Font.BOLD, 12);
    
    /** Botones arcade compactos del HUD. */
    public static final Font HUD_BUTTON = new Font("Impact", Font.ITALIC, 16);

    public static final int SPACE_8 = 8;
    public static final int SPACE_16 = 16;
    public static final int SPACE_24 = 24;
    public static final int SPACE_32 = 32;
    public static final int SPACE_48 = 48;

    public static final int RADIUS = 16;

    private Theme() {
    }
}
