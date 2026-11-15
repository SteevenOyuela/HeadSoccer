package domain;

/**
 * Excepción centralizada de POOBSoccer.
 * Toda regla de negocio o restricción técnica del sistema se controla mediante esta clase.
 */
public class DOPOSoccerException extends Exception {

    // ---------- Configuración de partido ----------
    public static final String INVALID_MATCH_PARAMETER =
            "El tiempo en minutos o el número de goles debe ser un entero positivo mayor a cero.";
    public static final String INVALID_RESOLUTION =
            "La resolución seleccionada no es soportada por el estadio.";
    public static final String SAME_CHARACTER_ERROR =
            "Los jugadores deben elegir personajes válidos del catálogo.";
    public static final String INVALID_AI_PROFILE =
            "Debe especificar un perfil válido para la máquina (Torpe, Ofensiva, Defensiva, Experta).";
    public static final String INVALID_MODALITY_FOR_SURVIVAL =
            "El modo Supervivencia solo está disponible en la modalidad Jugador vs Máquina (PvsM).";
    public static final String INVALID_GOAL_LIMIT =
            "El límite de goles para un partido por goles debe ser exactamente 3, 5 o 7.";
    public static final String INVALID_STAT_RANGE =
            "Las estadísticas Speed, Jump, Kick y Survival deben estar entre 1 y 10.";
    public static final String INVALID_BALL_TYPE =
            "Debe elegir un balón válido (Clásico, Baloncesto o Bomba).";
    public static final String INVALID_CHARACTER =
            "Debe elegir un personaje válido del catálogo.";
    public static final String INVALID_COUNTRY =
            "Debe elegir un país válido del catálogo (Colombia, Corea del Sur, Camerún, Nigeria, Estados Unidos o Alemania).";
    public static final String CHARACTER_NOT_SELECTED =
            "Ambos jugadores deben contar con un personaje y país válido seleccionado.";

    // ---------- Reglas de juego ----------
    public static final String POWER_NOT_READY =
            "Todavía no se puede activar el poder: la barra de poder debe estar llena (100 %).";
    public static final String POWER_ALREADY_ACTIVE =
            "Ya tienes un poder activo: úsalo tocando el balón antes de activar otro.";
    public static final String ACTION_BLOCKED_BY_EFFECT =
            "El personaje no puede hacer esa acción mientras sufre el efecto de un tiro de poder.";
    public static final String PLAYER_STUNNED =
            "El personaje se encuentra aturdido (3s) y no puede moverse, saltar ni patear.";
    public static final String MATCH_PAUSED =
            "No se pueden ejecutar acciones físicas mientras el partido está en pausa.";
    public static final String SURRENDER_NOT_ALLOWED =
            "No es posible rendirse cuando el partido ya ha finalizado o en modo MvsM.";

    // ---------- Perfil ----------
    public static final String INVALID_USERNAME =
            "Debe ingresar un nombre de usuario para registrar el perfil.";

    // ---------- Tienda e inventario ----------
    public static final String INSUFFICIENT_COINS =
            "Monedas insuficientes en el perfil para adquirir el artículo seleccionado.";
    public static final String ITEM_ALREADY_PURCHASED =
            "El artículo seleccionado ya fue desbloqueado previamente en el inventario.";
    public static final String ITEM_NOT_UNLOCKED =
            "No se puede equipar un personaje o guayo que no ha sido desbloqueado.";
    public static final String CHARACTER_NOT_FOR_SALE =
            "Ese personaje es de los base: ya lo tienes y no se vende en la tienda.";
    public static final String CHARACTER_ALREADY_OWNED =
            "Ya compraste ese personaje: lo encuentras en tu inventario.";
    /** Prefijo del mensaje: se completa con las monedas que faltan (ver {@link #notEnoughCoins}). */
    public static final String NOT_ENOUGH_COINS =
            "No tienes suficientes monedas. Te faltan ";
    public static final String CHARACTER_NOT_OWNED =
            "Ese personaje no está en tu inventario: cómpralo primero en la tienda.";

    // ---------- Mejora de estadísticas ----------
    public static final String INVALID_STAT =
            "Esa estadística no existe: las mejorables son Velocidad, Salto, Patada y Vida.";
    public static final String STAT_AT_MAX =
            "Esa estadística ya está en el nivel máximo (10): no se puede mejorar más.";

    // ---------- Persistencia ----------
    public static final String FILE_NOT_FOUND =
            "El archivo especificado no existe o no pudo ser localizado en la ruta.";
    public static final String INVALID_FILE_FORMAT =
            "El formato o la extensión del archivo seleccionado no es válido.";
    public static final String CORRUPTED_DATA_LINE =
            "Error de estructura o tipos de datos al importar en la línea: ";
    public static final String IO_ACCESS_ERROR =
            "Error de entrada/salida o permisos insuficientes al procesar el archivo.";
    public static final String CLASS_REFLECTION_ERROR =
            "No se pudo instanciar dinámicamente la clase de dominio especificada.";

    // ---------- Salvar y abrir partido ----------
    public static final String NO_MATCH_TO_SAVE =
            "No hay un partido en curso para guardar (no se ha empezado o ya terminó).";
    public static final String MATCH_NOT_PAUSED =
            "Solo se puede guardar el partido mientras está en pausa: pausa el juego e inténtalo de nuevo.";
    public static final String INVALID_SAVE_FILE =
            "No se pudo abrir el partido: el archivo no existe, está dañado o es de otra versión del juego.";
    public static final String SAVE_FILE_OTHER_PROFILE =
            "Ese partido fue guardado por otro usuario: solo su dueño puede abrirlo.";

    // ---------- Errores inesperados ----------
    /** Texto genérico para el usuario; el detalle técnico queda en el registro de errores ({@link Log}). */
    public static final String UNEXPECTED_ERROR =
            "Ocurrió un error inesperado. Los detalles quedaron en el registro de errores.";

    /**
     * Crea la excepción con uno de los mensajes constantes de la clase.
     * @param message mensaje descriptivo del error
     */
    public DOPOSoccerException(String message) {
        super(message);
    }

    /**
     * Crea la excepción conservando la causa original (útil en persistencia y reflexión).
     * @param message mensaje descriptivo del error
     * @param cause excepción original que provocó el error
     */
    public DOPOSoccerException(String message, Throwable cause) {
        super(message, cause);
    }

    /**
     * @param missing monedas que le faltan al perfil para la compra o la mejora
     * @return excepción {@link #NOT_ENOUGH_COINS} con la cantidad que falta al final del mensaje
     */
    public static DOPOSoccerException notEnoughCoins(int missing) {
        return new DOPOSoccerException(NOT_ENOUGH_COINS + missing + (missing == 1 ? " moneda." : " monedas."));
    }
}
