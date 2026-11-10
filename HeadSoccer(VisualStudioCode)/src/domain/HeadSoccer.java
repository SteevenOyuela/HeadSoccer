package domain;

import java.awt.Point;
import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Fachada del dominio POOBSoccer. La capa de presentación solo se comunica con esta clase.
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
    public static final String[] AI_PROFILES = { "Torpe", "Ofensiva", "Defensiva", "Experta" };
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
        "Estadio Clásico", "Arena Futura", "Coliseo Super", "Templo del Torneo",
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
        "AlvaroUribe", "BettyLaFea", "Feid", "LuisAlfonso", "PibeValderrama", "RigobertoUran"
    };
    public static final String[] CHARACTER_NAMES = {
        "Álvaro Uribe", "Betty La Fea", "Feid", "Luis Alfonso", "Pibe Valderrama", "Rigoberto Urán"
    };
    /** Personaje que se usa cuando no se elige ninguno (sobrecargas sin personaje). */
    public static final String DEFAULT_CHARACTER_ID = CHARACTER_IDS[0];

    /** Países disponibles, en el orden en que se muestran en los selectores. */
    public static final String[] COUNTRIES = {
        "Colombia", "Brasil", "Argentina", "México", "Portugal", "Países Bajos", "Bélgica", "Uruguay",
        "Croacia", "Japón", "España", "Francia", "Alemania", "Italia", "Inglaterra"
    };

    /** Nombres y países por defecto cuando no se eligen en la selección de jugadores. */
    public static final String DEFAULT_PLAYER1_NAME = "Jugador 1";
    public static final String DEFAULT_PLAYER2_NAME = "Jugador 2";
    public static final String DEFAULT_PLAYER1_COUNTRY = "Colombia";
    public static final String DEFAULT_PLAYER2_COUNTRY = "Brasil";

    /** Monedas que recibe el usuario registrado (Jugador 1) según el resultado del partido. */
    public static final int COINS_FOR_WIN = 100;
    public static final int COINS_FOR_DRAW = 25;
    public static final int COINS_FOR_LOSS = 10;
    /** Ganador de un partido empatado (o aún sin terminar). */
    public static final int NO_WINNER = Match.NO_WINNER;

    private Match currentMatch;
    private Profile activeProfile;
    private List<Stadium> availableStadiums;
    /** Evita pagar dos veces el resultado de un mismo partido. */
    private boolean resultRecorded;
    private int lastCoinsEarned;
    /** Sorteo del personaje y el país de la máquina en Jugador vs Máquina. */
    private final Random random;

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
     * @throws DOPOSoccerException INVALID_USERNAME si el nombre es nulo o vacío
     */
    public void registerProfile(String username, String country) throws DOPOSoccerException {
        if (isBlank(username)) {
            throw new DOPOSoccerException(DOPOSoccerException.INVALID_USERNAME);
        }
        String favoriteCountry = isBlank(country) ? DEFAULT_PLAYER1_COUNTRY : country;
        activeProfile = new Profile(username.trim(), favoriteCountry, 0, 0);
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
     * Cada personaje toma las estadísticas del catálogo y el país que eligió su jugador.
     * <p>En Jugador vs Máquina el usuario solo elige el perfil de la máquina: su nombre es
     * {@link #MACHINE_NAME} y su personaje y su país se sortean entre {@link #CHARACTER_IDS} y
     * {@link #COUNTRIES} (pueden coincidir con los del jugador 1). Los datos del jugador 2 que
     * se reciban en esa modalidad se ignoran.
     * @param player1CharacterId id del catálogo ({@link #CHARACTER_IDS}) del jugador 1
     * @param player2CharacterId id del catálogo del jugador 2; ignorado contra la máquina
     * @throws DOPOSoccerException INVALID_CHARACTER si algún id no está en el catálogo,
     *         además de los errores de configuración del partido y del balón
     */
    public void createNewMatch(String modality, String aiProfile, String matchType, int targetValue,
            String player1Name, String player1Country, String player1CharacterId,
            String player2Name, String player2Country, String player2CharacterId,
            String stadiumName, String ballType) throws DOPOSoccerException {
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
                ? createCharacter(randomItem(CHARACTER_IDS), MACHINE_NAME, randomItem(COUNTRIES), new PlayerStats())
                : createCharacter(player2CharacterId, player2Name, player2Country, new PlayerStats());
        currentMatch = new Match(modality, machineProfile, matchType, targetValue, stadium, character1, character2,
                ball);
        currentMatch.startMatch();
        resultRecorded = false;
        lastCoinsEarned = 0;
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
     *         país elegido y las estadísticas de ese jugador
     * @throws DOPOSoccerException INVALID_CHARACTER si el id no está en el catálogo
     */
    private static Character createCharacter(String characterId, String playerName, String country,
            PlayerStats stats) throws DOPOSoccerException {
        requireCharacterIndex(characterId);
        return new Character(characterId, playerName, country, stats, null);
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
     * partido, si ya terminó o si al jugador lo maneja la máquina.
     * @throws DOPOSoccerException MATCH_PAUSED si el partido está en pausa, PLAYER_STUNNED si está aturdido
     */
    public void playerKick(int playerId) throws DOPOSoccerException {
        Player player = activePlayer(playerId);
        if (player != null) {
            player.kick(currentMatch.getBall(), currentMatch.getPlayer(playerId == 1 ? 2 : 1));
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
        return currentMatch != null && MODALITY_PVM.equals(currentMatch.getModality()) && playerId == 2;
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

    /** Paga una sola vez el resultado del partido al usuario registrado, que es el Jugador 1. */
    private void recordResultIfFinished() {
        if (resultRecorded || !currentMatch.isGameOver()) {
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
        resultRecorded = true;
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
        for (String candidate : values) {
            if (candidate.equals(value)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
