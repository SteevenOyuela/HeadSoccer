package domain;

import java.awt.Point;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Fachada del dominio DOPOSoccer. La capa de presentación solo se comunica con esta clase.
 */
public class HeadSoccer {

    /** Modalidades disponibles. */
    public static final String MODALITY_PVP = "PvsP";
    public static final String MODALITY_PVM = "PvsM";

    /** Tipos de partido. */
    public static final String MATCH_BY_TIME = Match.BY_TIME;
    public static final String MATCH_BY_GOALS = Match.BY_GOALS;
    /** Valores por defecto del parámetro del partido: 1 minuto, o 3 goles para ganar. */
    public static final int DEFAULT_MATCH_MINUTES = 1;
    public static final int DEFAULT_GOAL_LIMIT = 3;
    /** Metas de goles permitidas en un partido por goles. */
    public static final int[] GOAL_LIMITS = { 3, 5, 7 };

    /** Perfiles de comportamiento de la máquina (Jugador vs Máquina). */
    public static final String[] AI_PROFILES = {
        ClumsyBrain.PROFILE, OffensiveBrain.PROFILE, DefensiveBrain.PROFILE, ExpertBrain.PROFILE
    };
    /** Balones disponibles; el primero es el de por defecto. */
    public static final String BALL_SOCCER = Soccer.TYPE;
    public static final String BALL_BASKET = Basket.TYPE;
    public static final String BALL_BOMB = Bomb.TYPE;
    public static final String[] BALL_TYPES = { BALL_SOCCER, BALL_BASKET, BALL_BOMB };
    public static final String DEFAULT_BALL_TYPE = BALL_SOCCER;

    /** Nombre que lleva la máquina en el HUD. */
    public static final String MACHINE_NAME = "Máquina";

    /**
     * Catálogo de estadios. Todos comparten la geometría de la cancha; cambia la ambientación.
     * La presentación asocia cada nombre con su imagen de fondo.
     */
    public static final String[] STADIUM_NAMES = {
        "Estadio Amazónico", "Estadio Futuro", "Estadio Super", "Templo del Torneo",
        "Estadio Prehistórico", "Estadio Cafetero", "Estadio Marioverso", "Estadio Magos"
    };
    public static final String DEFAULT_STADIUM = STADIUM_NAMES[0];
    /** Caja de colisión de un jugador con escala 1.0, para que la vista dibuje a la misma medida. */
    public static final int PLAYER_BASE_WIDTH = Player.BASE_WIDTH;
    public static final int PLAYER_BASE_HEIGHT = Player.BASE_HEIGHT;

    /**
     * Catálogo de personajes. El id es interno (sin tildes ni espacios); el nombre es el que se
     * muestra. La presentación asocia cada id con sus imágenes; el dominio no conoce rutas.
     */
    public static final String[] CHARACTER_IDS = {
        "Aurelio", "BettyLaFea", "DiomedesDiaz", "ElManEsGerman", "Feid", "LuisAlfonso",
        "PadreDiegoJaramillo", "PedroElEscamoso", "PibeValderrama", "RigobertoUran", "Shakira",
        "TalCual", "TheSuso'sShow", "Westcol"
    };
    public static final String[] CHARACTER_NAMES = {
        "Aurelio", "Betty La Fea", "Diomedes Díaz", "El Man Es German", "Feid", "Luis Alfonso",
        "Padre Diego Jaramillo", "Pedro El Escamoso", "Pibe Valderrama", "Rigoberto Urán", "Shakira",
        "Tal Cual", "The Suso's Show", "Westcol"
    };
    /** Precios de la tienda (0 = personaje base, que todo perfil tiene desde el inicio). */
    public static final int PRICE_AURELIO = 300;
    public static final int PRICE_LUIS_ALFONSO = 350;
    public static final int PRICE_SHAKIRA = 400;
    public static final int PRICE_PEDRO_EL_ESCAMOSO = 450;
    public static final int PRICE_PADRE_DIEGO_JARAMILLO = 475;
    public static final int PRICE_WESTCOL = 500;
    public static final int PRICE_BETTY_LA_FEA = 535;
    public static final int PRICE_EL_MAN_ES_GERMAN = 550;
    public static final int PRICE_FEID = 575;
    public static final int PRICE_DIOMEDES_DIAZ = 600;
    public static final int PRICE_THE_SUSOS_SHOW = 650;

    /** Precio de cada personaje de {@link #CHARACTER_IDS}, en la misma posición. */
    public static final int[] CHARACTER_PRICES = {
        PRICE_AURELIO, PRICE_BETTY_LA_FEA, PRICE_DIOMEDES_DIAZ, PRICE_EL_MAN_ES_GERMAN, PRICE_FEID,
        PRICE_LUIS_ALFONSO, PRICE_PADRE_DIEGO_JARAMILLO, PRICE_PEDRO_EL_ESCAMOSO, 0, 0, PRICE_SHAKIRA,
        0, PRICE_THE_SUSOS_SHOW, PRICE_WESTCOL
    };
    /**
     * Personaje que se usa cuando no se elige ninguno (sobrecargas sin personaje). Debe ser base
     * (precio 0): el primero del catálogo ya no lo es.
     */
    public static final String DEFAULT_CHARACTER_ID = "TalCual";

    /**
     * Países disponibles, en el orden en que se muestran en los selectores. Cada país tiene su
     * tiro de poder en {@link #COUNTRY_SKILLS}, en la misma posición (Anexo 1 más Colombia y
     * Alemania). Para agregar un país: su nombre aquí y su {@link Skill} en la misma posición.
     */
    public static final String[] COUNTRIES = {
        "Colombia", "Corea del Sur", "Camerún", "Nigeria", "Estados Unidos", "Alemania"
    };
    /** Tiro de poder de cada país de {@link #COUNTRIES} (instancias sin estado, compartidas). */
    public static final Skill[] COUNTRY_SKILLS = {
        new Shrink(), new BlueAura(), new Lightning(), new Tornado(), new Illusion(), new FireBall()
    };

    /**
     * Nombres de los efectos de los tiros de poder, para que la presentación los reconozca (por
     * ejemplo, para elegir la pose o el tinte) sin depender de las clases de efecto.
     */
    public static final String EFFECT_PUSH = Push.NAME;
    public static final String EFFECT_ELECTROCUTED = Electrocuted.NAME;
    public static final String EFFECT_UNCONSCIOUS = Unconscious.NAME;
    public static final String EFFECT_CONFUSION = Confusion.NAME;
    public static final String EFFECT_SHRUNK = Shrunk.NAME;
    public static final String EFFECT_BURNED = Burned.NAME;

    /** Tipos de golpe ({@link #getLastHitKind}). */
    public static final String HIT_KICK = Match.HIT_KICK;
    public static final String HIT_POWER_SHOT = Match.HIT_POWER_SHOT;
    public static final String HIT_BURN = Match.HIT_BURN;

    /** Nombres y países por defecto cuando no se eligen en la selección de jugadores. */
    public static final String DEFAULT_PLAYER1_NAME = "Jugador 1";
    public static final String DEFAULT_PLAYER2_NAME = "Jugador 2";
    public static final String DEFAULT_PLAYER1_COUNTRY = "Colombia";
    public static final String DEFAULT_PLAYER2_COUNTRY = "Corea del Sur";

    /** Monedas que recibe el usuario registrado (Jugador 1) según el resultado del partido. */
    public static final int COINS_FOR_WIN = 100;
    public static final int COINS_FOR_DRAW = 25;
    public static final int COINS_FOR_LOSS = 25;

    /** Estadísticas que el Jugador 1 mejora con monedas (arreglos paralelos, en este orden). */
    public static final String STAT_SPEED = "SPEED";
    public static final String STAT_JUMP = "JUMP";
    public static final String STAT_KICK = "KICK";
    public static final String STAT_SURVIVAL = "SURVIVAL";
    public static final String[] STAT_IDS = { STAT_SPEED, STAT_JUMP, STAT_KICK, STAT_SURVIVAL };
    public static final String[] STAT_NAMES = { "Velocidad", "Salto", "Patada", "Vida" };
    /** Nivel máximo de una estadística. */
    public static final int STAT_MAX_LEVEL = PlayerStats.MAX_STAT;
    /** Lo que da {@link #getUpgradePrice} cuando la estadística ya está en el máximo. */
    public static final int UPGRADE_PRICE_MAXED = PlayerStats.UPGRADE_PRICE_MAXED;
    /** Ganador de un partido empatado (o aún sin terminar). */
    public static final int NO_WINNER = Match.NO_WINNER;

    private Match currentMatch;
    private Profile activeProfile;
    private List<Stadium> availableStadiums;
    /** Evita pagar dos veces el resultado de un mismo partido. */
    private boolean resultRecorded;
    private int lastCoinsEarned;
    /** El último partido terminado ya estaba pagado (se abrió de un archivo y se jugó otra vez). */
    private boolean lastResultAlreadyPaid;
    /** Sorteo del personaje y el país de la máquina en Jugador vs Máquina. */
    private final Random random;
    /** Dónde se guardan los perfiles; null = no se guarda nada (pruebas). */
    private ProfileRepository profileRepository;
    /** Dónde se guardan los partidos; null = no se pueden salvar ni abrir partidos. */
    private MatchRepository matchRepository;

    public HeadSoccer() {
        this(new Random());
    }

    /**
     * @param random generador con el que se sortean el personaje y el país de la máquina
     *               (con semilla fija, el sorteo es reproducible en pruebas)
     */
    public HeadSoccer(Random random) {
        this.random = random;
        activeProfile = new Profile("Jugador", DEFAULT_PLAYER1_COUNTRY, 0, 0);
        availableStadiums = new ArrayList<>();
        for (String name : STADIUM_NAMES) {
            availableStadiums.add(new Stadium(name, 0.85f));
        }
        currentMatch = null;
    }

    /**
     * Registra al usuario que jugará como Jugador 1 en todas las partidas. Empieza con 0 monedas
     * y 0 victorias; durante la sesión el perfil conserva lo que gane en cada partido.
     * @param username nombre del usuario; se recortan los espacios de los extremos
     * @param country  país favorito; si es vacío se usa {@link #DEFAULT_PLAYER1_COUNTRY}
     * @throws DOPOSoccerException INVALID_USERNAME si el nombre es nulo o vacío; INVALID_COUNTRY
     *         si el país no está en {@link #COUNTRIES}
     */
    public void registerProfile(String username, String country) throws DOPOSoccerException {
        if (isBlank(username)) {
            throw new DOPOSoccerException(DOPOSoccerException.INVALID_USERNAME);
        }
        String favoriteCountry = isBlank(country) ? DEFAULT_PLAYER1_COUNTRY : country;
        requireCountryIndex(favoriteCountry);
        Profile saved = profileRepository != null ? profileRepository.find(username) : null;
        if (saved != null) {
            saved.setCountry(favoriteCountry);
            activeProfile = saved;
        } else {
            activeProfile = new Profile(username.trim(), favoriteCountry, 0, 0);
        }
        saveProfile();
    }

    /**
     * @return true si hay un perfil guardado con ese nombre (sin distinguir mayúsculas), que
     *         {@link #registerProfile} recuperaría; false sin repositorio de perfiles o con el nombre vacío
     */
    public boolean hasSavedProfile(String username) {
        return profileRepository != null && !isBlank(username) && profileRepository.find(username) != null;
    }

    /**
     * Activa el guardado permanente de los perfiles: desde ahora, registrarse con un nombre ya
     * guardado recupera ese perfil (monedas, victorias, estadísticas y personajes), y el perfil se
     * guarda al registrarse, al terminar cada partido, en cada compra y en cada mejora. Sin llamar
     * a este método (como en las pruebas) no se lee ni se escribe nada.
     * @param repository dónde guardar; lo elige la presentación (el dominio no conoce archivos)
     */
    public void useProfileRepository(ProfileRepository repository) {
        profileRepository = repository;
    }

    /**
     * Activa salvar y abrir partidos ({@link #saveMatch} y {@link #openMatch}).
     * @param repository dónde guardar; lo elige la presentación (el dominio no conoce archivos)
     */
    public void useMatchRepository(MatchRepository repository) {
        matchRepository = repository;
    }

    /**
     * Guarda el perfil activo si hay repositorio de perfiles. Un fallo de escritura no interrumpe
     * el juego: el perfil sigue en memoria y se vuelve a intentar en el próximo guardado.
     */
    private void saveProfile() {
        if (profileRepository == null) {
            return;
        }
        try {
            profileRepository.save(activeProfile);
        } catch (DOPOSoccerException e) {
            // Sin disco disponible se sigue jugando con el perfil en memoria.
            Log.record("HeadSoccer.saveProfile", e);
        }
    }

    // ---------- Tienda e inventario ----------

    /** @return monedas del usuario registrado (Jugador 1) */
    public int getCoins() {
        return activeProfile.getCoins();
    }

    /** @return partidos ganados por el usuario registrado (Jugador 1) */
    public int getWins() {
        return activeProfile.getWins();
    }

    /** @return victorias seguidas del usuario registrado (Jugador 1) */
    public int getWinStreak() {
        return activeProfile.getWinStreak();
    }

    /**
     * @return precio del personaje en la tienda (0 si es base)
     * @throws DOPOSoccerException INVALID_CHARACTER si el id no está en el catálogo
     */
    public static int getCharacterPrice(String characterId) throws DOPOSoccerException {
        return CHARACTER_PRICES[requireCharacterIndex(characterId)];
    }

    /**
     * @return true si el personaje es base (precio 0): todo perfil lo tiene desde el inicio
     * @throws DOPOSoccerException INVALID_CHARACTER si el id no está en el catálogo
     */
    public static boolean isCharacterBase(String characterId) throws DOPOSoccerException {
        return getCharacterPrice(characterId) == 0;
    }

    /** @return ids de los personajes base, en orden de catálogo */
    static List<String> getBaseCharacterIds() {
        List<String> ids = new ArrayList<>();
        for (int i = 0; i < CHARACTER_IDS.length; i++) {
            if (CHARACTER_PRICES[i] == 0) {
                ids.add(CHARACTER_IDS[i]);
            }
        }
        return ids;
    }

    /** @return true si el usuario registrado tiene el personaje (false si el id no existe) */
    public boolean isCharacterOwned(String characterId) {
        return activeProfile.ownsCharacter(characterId);
    }

    /** @return ids de los personajes que se venden (precio mayor que 0), en orden de catálogo */
    public static String[] getShopCharacterIds() {
        List<String> ids = new ArrayList<>();
        for (int i = 0; i < CHARACTER_IDS.length; i++) {
            if (CHARACTER_PRICES[i] > 0) {
                ids.add(CHARACTER_IDS[i]);
            }
        }
        return ids.toArray(new String[0]);
    }

    /** @return ids de los personajes que tiene el usuario registrado, en orden de catálogo */
    public String[] getOwnedCharacterIds() {
        List<String> ids = new ArrayList<>();
        for (String id : CHARACTER_IDS) {
            if (activeProfile.ownsCharacter(id)) {
                ids.add(id);
            }
        }
        return ids.toArray(new String[0]);
    }

    /**
     * @return personajes que se pueden elegir en la selección: los del usuario registrado, que
     *         valen para el Jugador 1 y también para el Jugador 2 entre dos jugadores (la máquina
     *         los sortea entre todo el catálogo)
     */
    public String[] getSelectableCharacterIds() {
        return getOwnedCharacterIds();
    }

    /**
     * Compra un personaje de la tienda con las monedas del usuario registrado y guarda el perfil.
     * @throws DOPOSoccerException INVALID_CHARACTER si el id no está en el catálogo;
     *         CHARACTER_NOT_FOR_SALE si es base; CHARACTER_ALREADY_OWNED si ya lo tiene;
     *         NOT_ENOUGH_COINS (el mensaje dice cuánto falta) si no alcanzan las monedas
     */
    public void buyCharacter(String characterId) throws DOPOSoccerException {
        int price = getCharacterPrice(characterId);
        if (price == 0) {
            throw new DOPOSoccerException(DOPOSoccerException.CHARACTER_NOT_FOR_SALE);
        }
        activeProfile.buyCharacter(characterId, price);
        saveProfile();
    }

    // ---------- Mejora de estadísticas (Fase 6) ----------

    /**
     * @param statId uno de {@link #STAT_IDS}
     * @return nivel actual (1 a {@value PlayerStats#MAX_STAT}) de la estadística del Jugador 1
     * @throws DOPOSoccerException INVALID_STAT si no es una estadística
     */
    public int getStatLevel(String statId) throws DOPOSoccerException {
        return activeProfile.getStats().get(requireStat(statId));
    }

    /**
     * @return precio de subir un punto la estadística, o {@link #UPGRADE_PRICE_MAXED} si ya está
     *         en el máximo (ver {@link PlayerStats#getUpgradePrice})
     * @throws DOPOSoccerException INVALID_STAT si no es una estadística
     */
    public int getUpgradePrice(String statId) throws DOPOSoccerException {
        return activeProfile.getStats().getUpgradePrice(requireStat(statId));
    }

    /**
     * @return true si la estadística no está en el máximo y al Jugador 1 le alcanzan las monedas
     * @throws DOPOSoccerException INVALID_STAT si no es una estadística
     */
    public boolean canUpgradeStat(String statId) throws DOPOSoccerException {
        int price = getUpgradePrice(statId);
        return price != UPGRADE_PRICE_MAXED && activeProfile.getCoins() >= price;
    }

    /**
     * Sube un punto la estadística del Jugador 1 con sus monedas y guarda el perfil. Vale para los
     * partidos nuevos: el partido en curso conserva la copia de las estadísticas con que empezó.
     * @throws DOPOSoccerException INVALID_STAT si no es una estadística; STAT_AT_MAX si ya está en
     *         el máximo; NOT_ENOUGH_COINS (el mensaje dice cuánto falta) si no alcanzan las monedas
     */
    public void upgradeStat(String statId) throws DOPOSoccerException {
        PlayerStats.Stat stat = requireStat(statId);
        activeProfile.upgradeStat(stat, activeProfile.getStats().getUpgradePrice(stat));
        saveProfile();
    }

    /**
     * Valor que se ve en juego antes y después de la mejora: velocidad (px/s), impulso de salto,
     * daño de patada o vida máxima, con las fórmulas de {@link PlayerStats}.
     * @return { actual, siguiente }; en el máximo, los dos son iguales
     * @throws DOPOSoccerException INVALID_STAT si no es una estadística
     */
    public int[] getStatPreview(String statId) throws DOPOSoccerException {
        PlayerStats.Stat stat = requireStat(statId);
        PlayerStats current = activeProfile.getStats();
        PlayerStats next = current.copy();
        if (next.canUpgrade(stat)) {
            next.upgrade(stat);
        }
        return new int[] { statValue(current, stat), statValue(next, stat) };
    }

    /** Valor en juego de la estadística (ver {@link #getStatPreview}). */
    private static int statValue(PlayerStats stats, PlayerStats.Stat stat) {
        switch (stat) {
            case SPEED:
                return Math.round(Character.BASE_SPEED * stats.getSpeedMultiplier());
            case JUMP:
                return Math.round(Character.BASE_JUMP_FORCE * stats.getJumpMultiplier());
            case KICK:
                return stats.getKickDamage();
            default:
                return stats.getMaxHealth();
        }
    }

    /** @throws DOPOSoccerException INVALID_STAT si el id no está en {@link #STAT_IDS} */
    private static PlayerStats.Stat requireStat(String statId) throws DOPOSoccerException {
        for (PlayerStats.Stat stat : PlayerStats.Stat.values()) {
            if (stat.name().equals(statId)) {
                return stat;
            }
        }
        throw new DOPOSoccerException(DOPOSoccerException.INVALID_STAT);
    }

    /**
     * @throws DOPOSoccerException CHARACTER_NOT_OWNED si el usuario registrado no tiene el
     *         personaje (los ids ya se validaron contra el catálogo)
     */
    private void requireOwnedCharacter(String characterId) throws DOPOSoccerException {
        if (!activeProfile.ownsCharacter(characterId)) {
            throw new DOPOSoccerException(DOPOSoccerException.CHARACTER_NOT_OWNED);
        }
    }

    /**
     * Crea un partido con los valores por defecto del tipo elegido (1 minuto o 3 goles),
     * jugadores por defecto y sin perfil de máquina.
     * @throws DOPOSoccerException si la configuración no es válida (ver {@link #validateMatchSettings})
     */
    public void createNewMatch(String modality, String matchType, String stadiumName) throws DOPOSoccerException {
        int target = MATCH_BY_GOALS.equals(matchType) ? DEFAULT_GOAL_LIMIT : DEFAULT_MATCH_MINUTES;
        createNewMatch(modality, null, matchType, target, DEFAULT_PLAYER1_NAME, DEFAULT_PLAYER1_COUNTRY,
                DEFAULT_PLAYER2_NAME, DEFAULT_PLAYER2_COUNTRY, stadiumName);
    }

    /**
     * Crea e inicia un nuevo partido con toda la configuración elegida, el balón por defecto y
     * el personaje por defecto ({@link #DEFAULT_CHARACTER_ID}) para ambos jugadores.
     * @param aiProfile   perfil de la máquina; obligatorio solo en {@link #MODALITY_PVM}
     * @param targetValue minutos de juego (por tiempo) o goles para ganar (por goles)
     * @throws DOPOSoccerException si la configuración no es válida (ver {@link #validateMatchSettings}),
     *         o CHARACTER_NOT_SELECTED si el estadio es vacío o no existe
     */
    public void createNewMatch(String modality, String aiProfile, String matchType, int targetValue,
            String player1Name, String player1Country, String player2Name, String player2Country,
            String stadiumName) throws DOPOSoccerException {
        createNewMatch(modality, aiProfile, matchType, targetValue, player1Name, player1Country,
                player2Name, player2Country, stadiumName, DEFAULT_BALL_TYPE);
    }

    /**
     * Igual que el anterior, eligiendo además el balón del partido. Ambos jugadores usan el
     * personaje por defecto ({@link #DEFAULT_CHARACTER_ID}).
     * @param ballType uno de {@link #BALL_TYPES}
     * @throws DOPOSoccerException INVALID_BALL_TYPE si el balón no es uno de {@link #BALL_TYPES},
     *         además de los errores de configuración del partido
     */
    public void createNewMatch(String modality, String aiProfile, String matchType, int targetValue,
            String player1Name, String player1Country, String player2Name, String player2Country,
            String stadiumName, String ballType) throws DOPOSoccerException {
        createNewMatch(modality, aiProfile, matchType, targetValue, player1Name, player1Country,
                DEFAULT_CHARACTER_ID, player2Name, player2Country, DEFAULT_CHARACTER_ID, stadiumName, ballType);
    }

    /**
     * Crea e inicia un partido con toda la configuración, incluido el personaje de cada jugador.
     * Cada personaje toma las estadísticas de su jugador, el país que eligió y el tiro de poder
     * de ese país ({@link #COUNTRY_SKILLS}).
     * <p>En Jugador vs Máquina el usuario solo elige el perfil de la máquina: su nombre es
     * {@link #MACHINE_NAME} y su personaje y su país se sortean entre {@link #CHARACTER_IDS} y
     * {@link #COUNTRIES} (pueden coincidir con los del jugador 1). Los datos del jugador 2 que
     * se reciban en esa modalidad se ignoran.
     * @param player1CharacterId id del catálogo ({@link #CHARACTER_IDS}) del jugador 1
     * @param player2CharacterId id del catálogo del jugador 2; ignorado contra la máquina
     * @throws DOPOSoccerException INVALID_CHARACTER si algún id no está en el catálogo,
     *         INVALID_COUNTRY si algún país no está en {@link #COUNTRIES}, CHARACTER_NOT_OWNED si
     *         el J1 (o el J2 entre dos jugadores) elige un personaje que el usuario registrado no
     *         tiene ({@link #getSelectableCharacterIds}), además de los errores
     *         de configuración del partido y del balón
     */
    public void createNewMatch(String modality, String aiProfile, String matchType, int targetValue,
            String player1Name, String player1Country, String player1CharacterId,
            String player2Name, String player2Country, String player2CharacterId,
            String stadiumName, String ballType) throws DOPOSoccerException {
        startMatch(modality, aiProfile, matchType, targetValue, player1Name, player1Country, player1CharacterId,
                player2Name, player2Country, player2CharacterId, stadiumName, ballType, null, null);
    }

    /**
     * Revancha: crea un partido nuevo con la misma configuración que el partido que acaba de
     * terminar (modalidad, perfil de la máquina, tipo de partido con sus minutos o goles, estadio,
     * balón, y nombre, país y personaje de cada jugador). Contra la máquina se repiten su personaje
     * y su país (no se vuelven a sortear). Es un partido distinto (otro id), así que su resultado se
     * paga aparte; el Jugador 1 juega con las estadísticas que tenga su perfil en ese momento.
     * @throws DOPOSoccerException NO_MATCH_TO_REPLAY si no hay partido o todavía no ha terminado
     */
    public void createRematch() throws DOPOSoccerException {
        if (currentMatch == null || !currentMatch.isGameOver()) {
            throw new DOPOSoccerException(DOPOSoccerException.NO_MATCH_TO_REPLAY);
        }
        Match previous = currentMatch;
        Character first = previous.getPlayer(1).getCharacter();
        Character second = previous.getPlayer(2).getCharacter();
        int target = previous.isTimeMatch() ? previous.getDurationMinutes() : previous.getTargetGoals();
        boolean againstMachine = MODALITY_PVM.equals(previous.getModality());
        startMatch(previous.getModality(), previous.getAIProfile(), previous.getMatchType(), target,
                first.getName(), first.getCountry(), first.getCharacterId(),
                second.getName(), second.getCountry(), second.getCharacterId(),
                previous.getStadium().getNombre(), previous.getBall().getType(),
                againstMachine ? second.getCharacterId() : null, againstMachine ? second.getCountry() : null);
    }

    /**
     * Crea e inicia el partido (lo comparten {@link #createNewMatch} y {@link #createRematch}).
     * @param machineCharacterId personaje fijo de la máquina; null para sortearlo
     * @param machineCountry     país fijo de la máquina; null para sortearlo
     */
    private void startMatch(String modality, String aiProfile, String matchType, int targetValue,
            String player1Name, String player1Country, String player1CharacterId,
            String player2Name, String player2Country, String player2CharacterId,
            String stadiumName, String ballType, String machineCharacterId, String machineCountry)
            throws DOPOSoccerException {
        validateMatchSettings(modality, aiProfile, matchType, targetValue);
        Ball ball = createBall(ballType);
        Stadium stadium = isBlank(stadiumName) ? null : findStadium(stadiumName);
        if (stadium == null) {
            throw new DOPOSoccerException(DOPOSoccerException.CHARACTER_NOT_SELECTED);
        }
        boolean againstMachine = MODALITY_PVM.equals(modality);
        String machineProfile = againstMachine ? aiProfile : null;
        // Las estadísticas son del jugador: el J1 usa las de su perfil; el J2 y la máquina, las
        // iniciales (todo en 1) por ahora.
        Character character1 = createCharacter(player1CharacterId, player1Name, player1Country,
                activeProfile.getStats());
        Character character2 = againstMachine
                ? createCharacter(machineCharacterId != null ? machineCharacterId : randomItem(CHARACTER_IDS),
                        MACHINE_NAME, machineCountry != null ? machineCountry : randomItem(COUNTRIES), new PlayerStats())
                : createCharacter(player2CharacterId, player2Name, player2Country, new PlayerStats());
        // El J1 solo usa sus personajes; el J2 (entre dos jugadores) elige entre los mismos. La
        // máquina sortea entre todo el catálogo, comprado o no.
        requireOwnedCharacter(player1CharacterId);
        if (!againstMachine) {
            requireOwnedCharacter(player2CharacterId);
        }
        currentMatch = new Match(modality, machineProfile, matchType, targetValue, stadium, character1, character2,
                ball);
        if (againstMachine) {
            currentMatch.setMachineBrain(createMachineBrain(machineProfile, random));
        }
        currentMatch.startMatch();
        resultRecorded = false;
        lastResultAlreadyPaid = false;
        lastCoinsEarned = 0;
    }

    /**
     * Fábrica de cerebros de la máquina: uno por perfil, en el mismo orden que {@link #AI_PROFILES}.
     * @param random generador del cerebro (el mismo de la fachada, para que todo sea reproducible)
     * @throws DOPOSoccerException INVALID_AI_PROFILE si el perfil no es uno de {@link #AI_PROFILES}
     */
    public static MachineBrain createMachineBrain(String profile, Random random) throws DOPOSoccerException {
        switch (indexOf(AI_PROFILES, profile)) {
            case 0:
                return new ClumsyBrain(random);
            case 1:
                return new OffensiveBrain(random);
            case 2:
                return new DefensiveBrain(random);
            case 3:
                return new ExpertBrain(random);
            default:
                throw new DOPOSoccerException(DOPOSoccerException.INVALID_AI_PROFILE);
        }
    }

    /**
     * Valida la configuración de un partido sin crearlo, para avisar al usuario antes de seguir.
     * @throws DOPOSoccerException
     *         CHARACTER_NOT_SELECTED si la modalidad es vacía o desconocida;
     *         INVALID_AI_PROFILE si es Jugador vs Máquina y el perfil no es uno de {@link #AI_PROFILES};
     *         INVALID_MATCH_PARAMETER si el tipo de partido no existe o el parámetro es 0 o negativo;
     *         INVALID_GOAL_LIMIT si es por goles y la meta no es una de {@link #GOAL_LIMITS}
     */
    public void validateMatchSettings(String modality, String aiProfile, String matchType, int targetValue)
            throws DOPOSoccerException {
        if (!MODALITY_PVP.equals(modality) && !MODALITY_PVM.equals(modality)) {
            throw new DOPOSoccerException(DOPOSoccerException.CHARACTER_NOT_SELECTED);
        }
        if (MODALITY_PVM.equals(modality) && !contains(AI_PROFILES, aiProfile)) {
            throw new DOPOSoccerException(DOPOSoccerException.INVALID_AI_PROFILE);
        }
        boolean knownType = MATCH_BY_TIME.equals(matchType) || MATCH_BY_GOALS.equals(matchType);
        if (!knownType || targetValue <= 0) {
            throw new DOPOSoccerException(DOPOSoccerException.INVALID_MATCH_PARAMETER);
        }
        if (MATCH_BY_GOALS.equals(matchType) && !isAllowedGoalLimit(targetValue)) {
            throw new DOPOSoccerException(DOPOSoccerException.INVALID_GOAL_LIMIT);
        }
    }

    /**
     * @return personaje del catálogo (solo apariencia) controlado por {@code playerName}, con el
     *         país elegido, el tiro de poder de ese país y las estadísticas de ese jugador
     * @throws DOPOSoccerException INVALID_CHARACTER si el id no está en el catálogo;
     *         INVALID_COUNTRY si el país no está en {@link #COUNTRIES}
     */
    private static Character createCharacter(String characterId, String playerName, String country,
            PlayerStats stats) throws DOPOSoccerException {
        requireCharacterIndex(characterId);
        Skill skill = COUNTRY_SKILLS[requireCountryIndex(country)];
        return new Character(characterId, playerName, country, stats, skill);
    }

    /**
     * @return nombre del tiro de poder del país (por ejemplo "Rayo" para Camerún)
     * @throws DOPOSoccerException INVALID_COUNTRY si el país no está en {@link #COUNTRIES}
     */
    public static String getCountrySkillName(String country) throws DOPOSoccerException {
        return COUNTRY_SKILLS[requireCountryIndex(country)].getName();
    }

    /**
     * @return DañoTiro del tiro de poder del país (antes del multiplicadorKick)
     * @throws DOPOSoccerException INVALID_COUNTRY si el país no está en {@link #COUNTRIES}
     */
    public static int getCountryShotDamage(String country) throws DOPOSoccerException {
        return COUNTRY_SKILLS[requireCountryIndex(country)].getShotDamage();
    }

    /**
     * @return cómo sale el tiro de poder del país (por ejemplo "Recto, cubierto de electricidad")
     * @throws DOPOSoccerException INVALID_COUNTRY si el país no está en {@link #COUNTRIES}
     */
    public static String getCountryShotDescription(String country) throws DOPOSoccerException {
        return COUNTRY_SKILLS[requireCountryIndex(country)].getShotDescription();
    }

    /**
     * @return nombre del efecto que causa el tiro del país (uno de los EFFECT_*)
     * @throws DOPOSoccerException INVALID_COUNTRY si el país no está en {@link #COUNTRIES}
     */
    public static String getCountryEffectName(String country) throws DOPOSoccerException {
        return COUNTRY_SKILLS[requireCountryIndex(country)].createEffect().getName();
    }

    /**
     * @return segundos que dura el efecto del tiro del país
     * @throws DOPOSoccerException INVALID_COUNTRY si el país no está en {@link #COUNTRIES}
     */
    public static float getCountryEffectDuration(String country) throws DOPOSoccerException {
        return COUNTRY_SKILLS[requireCountryIndex(country)].createEffect().getDuration();
    }

    /**
     * @return qué le pasa al rival golpeado por el tiro del país, en una frase corta
     * @throws DOPOSoccerException INVALID_COUNTRY si el país no está en {@link #COUNTRIES}
     */
    public static String getCountryEffectDescription(String country) throws DOPOSoccerException {
        return COUNTRY_SKILLS[requireCountryIndex(country)].createEffect().getDescription();
    }

    private static int requireCountryIndex(String country) throws DOPOSoccerException {
        for (int i = 0; i < COUNTRIES.length; i++) {
            if (COUNTRIES[i].equals(country)) {
                return i;
            }
        }
        throw new DOPOSoccerException(DOPOSoccerException.INVALID_COUNTRY);
    }

    /**
     * @return nombre visible del personaje (con tildes y espacios)
     * @throws DOPOSoccerException INVALID_CHARACTER si el id no está en el catálogo
     */
    public static String getCharacterName(String characterId) throws DOPOSoccerException {
        return CHARACTER_NAMES[requireCharacterIndex(characterId)];
    }

    private String randomItem(String[] values) {
        return values[random.nextInt(values.length)];
    }

    private static int requireCharacterIndex(String characterId) throws DOPOSoccerException {
        int index = characterIndex(characterId);
        if (index < 0) {
            throw new DOPOSoccerException(DOPOSoccerException.INVALID_CHARACTER);
        }
        return index;
    }

    private static int characterIndex(String characterId) {
        for (int i = 0; i < CHARACTER_IDS.length; i++) {
            if (CHARACTER_IDS[i].equals(characterId)) {
                return i;
            }
        }
        return -1;
    }

    /**
     * @return el balón del tipo pedido
     * @throws DOPOSoccerException INVALID_BALL_TYPE si el tipo no existe
     */
    private static Ball createBall(String ballType) throws DOPOSoccerException {
        if (BALL_SOCCER.equals(ballType)) {
            return new Soccer();
        }
        if (BALL_BASKET.equals(ballType)) {
            return new Basket();
        }
        if (BALL_BOMB.equals(ballType)) {
            return new Bomb();
        }
        throw new DOPOSoccerException(DOPOSoccerException.INVALID_BALL_TYPE);
    }

    /** @return nombres de los estadios del catálogo, en orden */
    public String[] getAvailableStadiumNames() {
        String[] names = new String[availableStadiums.size()];
        for (int i = 0; i < names.length; i++) {
            names[i] = availableStadiums.get(i).getNombre();
        }
        return names;
    }

    /** @return nombre del estadio del partido en curso, o el estadio por defecto si no hay partido */
    public String getCurrentStadiumName() {
        return currentStadium().getNombre();
    }

    /** @return tipo del partido en curso ({@link #MATCH_BY_TIME} o {@link #MATCH_BY_GOALS}), o null */
    public String getMatchType() {
        return currentMatch != null ? currentMatch.getMatchType() : null;
    }

    /** @return goles para ganar si el partido en curso es por goles; 0 en otro caso */
    public int getTargetGoals() {
        return currentMatch != null ? currentMatch.getTargetGoals() : 0;
    }

    /** @return perfil de la máquina del partido en curso, o null si no hay máquina */
    public String getAIProfile() {
        return currentMatch != null ? currentMatch.getAIProfile() : null;
    }

    /**
     * Desplaza horizontalmente a un jugador.
     * @param playerId  1 o 2
     * @param direction -1 izquierda, 1 derecha, 0 detenerse
     * @throws DOPOSoccerException MATCH_PAUSED si el partido está en pausa, PLAYER_STUNNED si está aturdido
     */
    public void movePlayer(int playerId, int direction) throws DOPOSoccerException {
        Player player = activePlayer(playerId);
        if (player != null) {
            player.move(direction);
        }
    }

    /**
     * Hace saltar a un jugador si está en el suelo.
     * @throws DOPOSoccerException MATCH_PAUSED si el partido está en pausa, PLAYER_STUNNED si está aturdido
     */
    public void jumpPlayer(int playerId) throws DOPOSoccerException {
        Player player = activePlayer(playerId);
        if (player != null) {
            player.jump();
        }
    }

    /**
     * Patada del jugador hacia donde mira (ver {@link Player#kick}). No hace nada si no hay
     * partido, si ya terminó o si al jugador lo maneja la máquina. Antes se revisa si un tiro de
     * poder del rival ya le está pegando en el cuerpo: así la patada no borra la marca sin daño.
     * @throws DOPOSoccerException MATCH_PAUSED si el partido está en pausa, PLAYER_STUNNED si está aturdido
     */
    public void playerKick(int playerId) throws DOPOSoccerException {
        Player player = activePlayer(playerId);
        if (player != null) {
            currentMatch.kickBy(playerId);
        }
    }

    /**
     * Activa el poder del jugador (ver {@link Player#activatePower}). No hace nada si no hay
     * partido, si ya terminó o si al jugador lo maneja la máquina.
     * @throws DOPOSoccerException MATCH_PAUSED si el partido está en pausa; PLAYER_STUNNED,
     *         POWER_ALREADY_ACTIVE o POWER_NOT_READY según el estado del jugador
     */
    public void activatePower(int playerId) throws DOPOSoccerException {
        Player player = activePlayer(playerId);
        if (player != null) {
            player.activatePower();
        }
    }

    /** @return caja del balón, o un rectángulo vacío si no hay partido */
    public Rectangle getBallBounds() {
        return currentMatch != null ? currentMatch.getBall().getBounds() : new Rectangle();
    }

    /** @return tipo del balón del partido en curso (uno de {@link #BALL_TYPES}), o null */
    public String getBallType() {
        return currentMatch != null ? currentMatch.getBall().getType() : null;
    }

    /** @return segundos que faltan para que explote la bomba, o -1 si el balón no es una bomba */
    public float getBallFuseTime() {
        return currentMatch != null ? currentMatch.getBall().getFuseTimeRemaining() : -1.0f;
    }

    /** @return true justo después de que el jugador patea (para la animación del guayo) */
    public boolean isPlayerKicking(int playerId) {
        return currentMatch != null && currentMatch.getPlayer(playerId).isKicking();
    }

    /**
     * Lado de la cancha de cada jugador (no depende del partido): el J1 a la izquierda y el J2 o la
     * máquina a la derecha. La presentación lo usa para ordenar el HUD, el marcador y los aros.
     * @param playerId 1 o 2
     * @return true si el jugador juega en la mitad izquierda
     */
    public static boolean isLeftSide(int playerId) {
        return Match.isLeftSide(playerId);
    }

    /** @return true si el jugador mira hacia la derecha */
    public boolean isPlayerFacingRight(int playerId) {
        return currentMatch != null && currentMatch.getPlayer(playerId).isFacingRight();
    }

    /** @return jugador que anotó el último gol mientras dura su aviso; 0 si no hay aviso */
    public int getCelebratingScorer() {
        return currentMatch != null && currentMatch.getGoalCelebrationRemaining() > 0
                ? currentMatch.getLastScorerId() : 0;
    }

    /**
     * @return fracción (1 → 0) que queda del destello de la última explosión; 0 si no hay destello
     */
    public float getExplosionFlash() {
        return currentMatch != null ? currentMatch.getExplosionFlashRemaining() / Match.EXPLOSION_FLASH_TIME : 0;
    }

    /** @return centro de la última explosión de la bomba */
    public Point getExplosionCenter() {
        return currentMatch != null
                ? new Point(Math.round(currentMatch.getExplosionX()), Math.round(currentMatch.getExplosionY()))
                : new Point();
    }

    /** @return radio de impacto de la bomba (para dibujar la explosión) */
    public float getBombImpactRadius() {
        return Bomb.IMPACT_RADIUS;
    }

    /**
     * Avanza la lógica del partido en curso {@code dt} segundos. Si con eso el partido termina
     * (se acaba el tiempo o alguien llega a la meta), registra el resultado en el perfil.
     */
    public void updateMatchLogic(float dt) {
        if (currentMatch != null) {
            currentMatch.updateLogic(dt);
            recordResultIfFinished();
        }
    }

    /**
     * El jugador indicado se rinde: el partido termina, gana el rival y el resultado se registra
     * en el perfil del usuario.
     * @throws DOPOSoccerException SURRENDER_NOT_ALLOWED si no hay partido, si ya terminó o si
     *         quien se rinde es la máquina
     */
    public void surrender(int playerId) throws DOPOSoccerException {
        if (currentMatch == null || isMachineControlled(playerId)) {
            throw new DOPOSoccerException(DOPOSoccerException.SURRENDER_NOT_ALLOWED);
        }
        currentMatch.surrender(playerId);
        recordResultIfFinished();
    }

    /**
     * @return true si al jugador lo maneja la máquina (el jugador 2 en Jugador vs Máquina);
     *         el teclado no lo controla
     */
    public boolean isMachineControlled(int playerId) {
        return currentMatch != null && MODALITY_PVM.equals(currentMatch.getModality())
                && playerId == Match.MACHINE_PLAYER_ID;
    }

    /** @return perfil de la máquina (uno de {@link #AI_PROFILES}), o null sin partido o entre dos jugadores */
    public String getMachineProfile() {
        MachineBrain brain = currentMatch != null ? currentMatch.getMachineBrain() : null;
        return brain != null ? brain.getProfileName() : null;
    }

    /**
     * Pausa el partido en curso: el reloj, los jugadores y el balón se congelan y las acciones de
     * los jugadores lanzan MATCH_PAUSED. Sin partido o con el partido terminado no hace nada.
     */
    public void pauseMatch() {
        if (currentMatch != null) {
            currentMatch.pauseMatch();
        }
    }

    /** Reanuda el partido en pausa. */
    public void resumeMatch() {
        if (currentMatch != null) {
            currentMatch.resumeMatch();
        }
    }

    /** Pausa o reanuda el partido en curso (lo usa el botón Pausa / Reanudar). */
    public void togglePause() {
        if (currentMatch != null) {
            currentMatch.togglePause();
        }
    }

    /** @return true si hay un partido en pausa */
    public boolean isMatchPaused() {
        return currentMatch != null && currentMatch.isPaused();
    }

    /**
     * @return avance (0 → 1) de la celebración del último gol mientras dura; 0 si no hay celebración
     */
    public float getGoalCelebrationProgress() {
        if (currentMatch == null || currentMatch.getGoalCelebrationRemaining() <= 0) {
            return 0;
        }
        return 1 - currentMatch.getGoalCelebrationRemaining() / Match.GOAL_CELEBRATION_TIME;
    }

    /** @return true si hay un partido y está en muerte súbita */
    public boolean isSuddenDeath() {
        return currentMatch != null && currentMatch.isSuddenDeath();
    }

    /**
     * @return avance (0 → 1) del aviso de muerte súbita mientras dura; 0 si no hay aviso
     */
    public float getSuddenDeathAnnounceProgress() {
        if (currentMatch == null || currentMatch.getSuddenDeathAnnounceRemaining() <= 0) {
            return 0;
        }
        return 1 - currentMatch.getSuddenDeathAnnounceRemaining() / Match.SUDDEN_DEATH_ANNOUNCE_TIME;
    }

    /** @return true si hay un partido y ya terminó */
    public boolean isMatchOver() {
        return currentMatch != null && currentMatch.isGameOver();
    }

    /** @return 1 o 2 si el partido terminó con ganador; {@link #NO_WINNER} si empató o sigue en juego */
    public int getWinnerId() {
        return currentMatch != null ? currentMatch.getWinnerId() : NO_WINNER;
    }

    /** @return monedas que ganó el usuario en el último partido terminado (0 si aún no termina) */
    public int getLastCoinsEarned() {
        return lastCoinsEarned;
    }

    /**
     * @return true si el último partido terminado no pagó nada porque su resultado ya se había
     *         pagado (un partido guardado que se abrió y terminó otra vez)
     */
    public boolean isLastResultAlreadyPaid() {
        return lastResultAlreadyPaid;
    }

    /**
     * Paga una sola vez el resultado del partido al usuario registrado, que es el Jugador 1. El
     * perfil recuerda el id de cada partido pagado: si el mismo partido guardado se abre y se
     * termina otra vez, no paga monedas, victorias ni racha.
     */
    private void recordResultIfFinished() {
        if (resultRecorded || !currentMatch.isGameOver()) {
            return;
        }
        resultRecorded = true;
        lastResultAlreadyPaid = !activeProfile.markMatchPaid(currentMatch.getId());
        if (lastResultAlreadyPaid) {
            lastCoinsEarned = 0;
            return;
        }
        int winner = currentMatch.getWinnerId();
        if (winner == 1) {
            lastCoinsEarned = COINS_FOR_WIN;
            activeProfile.recordWin(lastCoinsEarned);
        } else if (winner == NO_WINNER) {
            lastCoinsEarned = COINS_FOR_DRAW;
            activeProfile.recordDraw(lastCoinsEarned);
        } else {
            lastCoinsEarned = COINS_FOR_LOSS;
            activeProfile.recordLoss(lastCoinsEarned);
        }
        saveProfile();
    }

    // ---------- Salvar y abrir partido ----------

    /**
     * Guarda el partido en curso en un archivo, para seguirlo después con {@link #openMatch}. Solo
     * se guarda en pausa. El archivo lleva el usuario registrado como dueño y el id del partido.
     * @param path dónde guardarlo (la ruta del archivo); la elige la presentación
     * @throws DOPOSoccerException NO_MATCH_TO_SAVE si no hay partido o ya terminó;
     *         MATCH_NOT_PAUSED si no está en pausa; IO_ACCESS_ERROR si no se pudo escribir o si
     *         no hay repositorio de partidos ({@link #useMatchRepository})
     */
    public void saveMatch(String path) throws DOPOSoccerException {
        if (currentMatch == null || currentMatch.isGameOver()) {
            throw new DOPOSoccerException(DOPOSoccerException.NO_MATCH_TO_SAVE);
        }
        if (!currentMatch.isPaused()) {
            throw new DOPOSoccerException(DOPOSoccerException.MATCH_NOT_PAUSED);
        }
        requireMatchRepository().save(new SavedMatch(activeProfile.getUsername(), currentMatch), path);
    }

    /**
     * Abre un partido guardado: reemplaza al partido actual y queda EN PAUSA, tal como se guardó
     * (marcador, reloj, posiciones, vida, poder, aura, efectos, tiro en vuelo, balones falsos,
     * mecha de la bomba, muerte súbita y, contra la máquina, su cerebro con su generador). Si
     * falla, el partido actual no cambia.
     * @param path dónde está guardado (la ruta del archivo); la elige la presentación
     * @throws DOPOSoccerException INVALID_SAVE_FILE si el archivo no existe, está dañado o es de
     *         otra versión; SAVE_FILE_OTHER_PROFILE si lo guardó otro usuario; IO_ACCESS_ERROR si
     *         no hay repositorio de partidos ({@link #useMatchRepository})
     */
    public void openMatch(String path) throws DOPOSoccerException {
        Match match = requireMatchRepository().load(path).matchFor(activeProfile.getUsername(), path);
        if (match.isGameOver()) {
            throw new DOPOSoccerException(DOPOSoccerException.INVALID_SAVE_FILE);
        }
        match.pauseMatch();
        currentMatch = match;
        resultRecorded = false;
        lastResultAlreadyPaid = false;
        lastCoinsEarned = 0;
    }

    /** @throws DOPOSoccerException IO_ACCESS_ERROR si no hay repositorio de partidos */
    private MatchRepository requireMatchRepository() throws DOPOSoccerException {
        if (matchRepository == null) {
            throw new DOPOSoccerException(DOPOSoccerException.IO_ACCESS_ERROR);
        }
        return matchRepository;
    }

    /**
     * Sale del partido en curso sin terminarlo: no hay ganador ni pago (ni monedas, ni victorias,
     * ni cambio de racha) y el partido se descarta. Si se guardó antes, se puede seguir con
     * {@link #openMatch}. Sin partido o con el partido terminado no hace nada.
     */
    public void leaveMatch() {
        if (currentMatch != null && !currentMatch.isGameOver()) {
            currentMatch = null;
            resultRecorded = false;
            lastResultAlreadyPaid = false;
            lastCoinsEarned = 0;
        }
    }

    /** @return modalidad del partido en curso ({@link #MODALITY_PVP} o {@link #MODALITY_PVM}), o null */
    public String getModality() {
        return currentMatch != null ? currentMatch.getModality() : null;
    }

    /** @return caja de colisión del jugador, o un rectángulo vacío si no hay partido. */
    public Rectangle getPlayerBounds(int playerId) {
        return currentMatch != null ? currentMatch.getPlayer(playerId).getBounds() : new Rectangle();
    }

    public String getPlayerName(int playerId) {
        return currentMatch != null ? currentMatch.getPlayer(playerId).getCharacter().getName() : "";
    }

    public String getPlayerCountry(int playerId) {
        return currentMatch != null ? currentMatch.getPlayer(playerId).getCharacter().getCountry() : "";
    }

    /** @return vida actual del jugador, o 0 si no hay partido */
    public int getPlayerHealth(int playerId) {
        return currentMatch != null ? currentMatch.getPlayer(playerId).getCharacter().getCurrentHealth() : 0;
    }

    /** @return vida máxima del jugador (según su Survival), o la vida base si no hay partido */
    public int getPlayerMaxHealth(int playerId) {
        return currentMatch != null
                ? currentMatch.getPlayer(playerId).getCharacter().getMaxHealth()
                : PlayerStats.BASE_HEALTH;
    }

    /** @return true mientras el jugador está aturdido porque su vida llegó a 0 */
    public boolean isPlayerKnockedOut(int playerId) {
        return currentMatch != null && currentMatch.getPlayer(playerId).getCharacter().isKnockedOut();
    }

    /**
     * @return copia de las estadísticas del jugador en el partido: { speed, jump, kick, survival };
     *         las iniciales (todo en 1) si no hay partido
     */
    public int[] getPlayerStats(int playerId) {
        return currentMatch != null
                ? currentMatch.getPlayer(playerId).getCharacter().getStats().toArray()
                : new PlayerStats().toArray();
    }

    /** @return id del catálogo del personaje del jugador, o null si no hay partido */
    public String getPlayerCharacterId(int playerId) {
        return currentMatch != null ? currentMatch.getPlayer(playerId).getCharacter().getCharacterId() : null;
    }

    /** @return true si el jugador está apoyado en el suelo (false si no hay partido) */
    public boolean isPlayerGrounded(int playerId) {
        return currentMatch != null && currentMatch.getPlayer(playerId).isGrounded();
    }

    /** @return velocidad horizontal del jugador en px/s (negativa hacia la izquierda); 0 sin partido */
    public float getPlayerVelocityX(int playerId) {
        return currentMatch != null ? currentMatch.getPlayer(playerId).getVelocityX() : 0;
    }

    public float getPlayerScale(int playerId) {
        return currentMatch != null
                ? currentMatch.getPlayer(playerId).getCharacter().getScaleFactor()
                : Character.NORMAL_SCALE;
    }

    public boolean isPlayerStunned(int playerId) {
        return currentMatch != null && currentMatch.getPlayer(playerId).getCharacter().isStunned();
    }

    /** @return barra de poder del jugador (0 a 100), o 0 si no hay partido */
    public float getPlayerPower(int playerId) {
        return currentMatch != null ? currentMatch.getPlayer(playerId).getPowerBar() : 0;
    }

    /** @return true si la barra de poder del jugador está llena */
    public boolean isPlayerPowerReady(int playerId) {
        return currentMatch != null && currentMatch.getPlayer(playerId).isPowerReady();
    }

    /** @return true si el jugador tiene el poder activado (aura) y aún no lo ha usado */
    public boolean playerHasAura(int playerId) {
        return currentMatch != null && currentMatch.getPlayer(playerId).hasAura();
    }

    /** @return true si el balón lleva un tiro de poder */
    public boolean isBallPowerShot() {
        return currentMatch != null && currentMatch.getBall().hasPowerShot();
    }

    /** @return dueño (1 o 2) del tiro de poder que lleva el balón, o 0 si no lleva ninguno */
    public int getBallPowerShotOwner() {
        return currentMatch != null ? currentMatch.getBall().getPowerShotOwnerId() : 0;
    }

    /**
     * @return true si el balón lleva un tiro de poder que muestra el halo dorado (todos menos
     *         Ilusión, para que el real no se distinga de los falsos)
     */
    public boolean isBallPowerHaloVisible() {
        if (currentMatch == null || !currentMatch.getBall().hasPowerShot()) {
            return false;
        }
        Skill shot = currentMatch.getBall().getPowerShotSkill();
        return shot == null || shot.showsPowerHalo();
    }

    /** @return cajas de los balones falsos de Ilusión que hay en la cancha (vacía si no hay) */
    public List<Rectangle> getDecoyBallBounds() {
        List<Rectangle> bounds = new ArrayList<>();
        if (currentMatch != null) {
            for (DecoyBall decoy : currentMatch.getDecoyBalls()) {
                bounds.add(decoy.getBounds());
            }
        }
        return bounds;
    }

    /** @return contador de golpes con daño del partido: sube con cada golpe (0 sin partido) */
    public int getLastHitSequence() {
        return currentMatch != null ? currentMatch.getLastHitSequence() : 0;
    }

    /** @return jugador (1 o 2) que recibió el último golpe, o 0 */
    public int getLastHitTargetId() {
        return currentMatch != null ? currentMatch.getLastHitTargetId() : 0;
    }

    /** @return daño del último golpe, o 0 */
    public int getLastHitDamage() {
        return currentMatch != null ? currentMatch.getLastHitDamage() : 0;
    }

    /** @return tipo del último golpe (HIT_KICK, HIT_POWER_SHOT o HIT_BURN), o null */
    public String getLastHitKind() {
        return currentMatch != null ? currentMatch.getLastHitKind() : null;
    }

    /** @return nombre del tiro de poder que lleva el balón, o null si no lleva ninguno */
    public String getBallPowerShotSkillName() {
        if (currentMatch == null || !currentMatch.getBall().hasPowerShot()) {
            return null;
        }
        Skill shot = currentMatch.getBall().getPowerShotSkill();
        return shot != null ? shot.getName() : null;
    }

    /** @return nombre del efecto que sufre el jugador (uno de los EFFECT_*), o null si ninguno */
    public String getPlayerEffectName(int playerId) {
        StatusEffect effect = activeEffect(playerId);
        return effect != null ? effect.getName() : null;
    }

    /** @return segundos que le quedan al efecto del jugador, o 0 si no tiene */
    public float getPlayerEffectRemaining(int playerId) {
        StatusEffect effect = activeEffect(playerId);
        return effect != null ? effect.getRemaining() : 0;
    }

    /** @return true si el jugador sufre el efecto de un tiro de poder */
    public boolean isPlayerUnderEffect(int playerId) {
        return activeEffect(playerId) != null;
    }

    private StatusEffect activeEffect(int playerId) {
        return currentMatch != null ? currentMatch.getPlayer(playerId).getActiveEffect() : null;
    }

    /** @return nombre del tiro de poder del jugador (el de su país), o "" si no hay partido */
    public String getPlayerSkillName(int playerId) {
        if (currentMatch == null) {
            return "";
        }
        Skill skill = currentMatch.getPlayer(playerId).getCharacter().getSkill();
        return skill != null ? skill.getName() : "";
    }

    /**
     * @return el jugador del partido en curso que el teclado puede mover, o null si no hay partido,
     *         si ya terminó o si a ese jugador lo maneja la máquina
     */
    private Player activePlayer(int playerId) throws DOPOSoccerException {
        if (currentMatch == null || currentMatch.isGameOver() || isMachineControlled(playerId)) {
            return null;
        }
        if (currentMatch.getEstado() == Match.PAUSADA) {
            throw new DOPOSoccerException(DOPOSoccerException.MATCH_PAUSED);
        }
        return currentMatch.getPlayer(playerId);
    }

    public Match getCurrentMatch() {
        return currentMatch;
    }

    public Profile getActiveProfile() {
        return activeProfile;
    }

    /** @return goles del jugador (1 o 2) en el partido actual, o 0 si no hay partido */
    public int getPlayerScore(int playerId) {
        return currentMatch != null ? currentMatch.getScoreBoard().getScore(playerId) : 0;
    }

    /** @return marcador con formato "x - y" */
    public String getScoreText() {
        if (currentMatch == null) {
            return "0 - 0";
        }
        ScoreBoard sb = currentMatch.getScoreBoard();
        return sb.getScorePlayer1() + " - " + sb.getScorePlayer2();
    }

    /** @return tiempo restante con formato mm:ss */
    public String getFormattedTime() {
        if (currentMatch == null) {
            return new Timer().getFormattedTime();
        }
        return currentMatch.getTimer().getFormattedTime();
    }

    public Rectangle getStadiumBounds() {
        return currentStadium().getLimitesCancha();
    }

    public Rectangle getLeftGoalBounds() {
        return currentStadium().getIzq().getCoordenadasColision();
    }

    public Rectangle getRightGoalBounds() {
        return currentStadium().getDer().getCoordenadasColision();
    }

    private Stadium currentStadium() {
        return currentMatch != null ? currentMatch.getStadium() : availableStadiums.get(0);
    }

    private Stadium findStadium(String name) {
        for (Stadium s : availableStadiums) {
            if (s.getNombre().equals(name)) {
                return s;
            }
        }
        return null;
    }

    private static boolean isAllowedGoalLimit(int goals) {
        for (int allowed : GOAL_LIMITS) {
            if (allowed == goals) {
                return true;
            }
        }
        return false;
    }

    private static boolean contains(String[] values, String value) {
        return indexOf(values, value) >= 0;
    }

    /** @return posición de {@code value} en {@code values}, o −1 si no está (o es null) */
    private static int indexOf(String[] values, String value) {
        for (int i = 0; i < values.length; i++) {
            if (values[i].equals(value)) {
                return i;
            }
        }
        return -1;
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
