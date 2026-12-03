package domain;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.Serializable;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Perfil del usuario registrado: nombre, país favorito, monedas, victorias (totales y
 * consecutivas), sus estadísticas de jugador y los personajes que tiene (inventario). El usuario
 * registrado es siempre el Jugador 1 de cada partido. Es {@link Serializable}: la fachada lo
 * guarda en el archivo de perfiles para que las monedas y las compras sigan ahí al volver a jugar.
 */
public class Profile implements Serializable {

    private static final long serialVersionUID = 1L;

    /** País con el que arranca un perfil si no se elige otro. */
    public static final String DEFAULT_COUNTRY = "Colombia";

    private String username;
    private String country;
    private int coins;
    private int wins;
    private int winStreak;
    /** Progreso del jugador: estadísticas Speed, Jump, Kick y Survival (todas en 1 al empezar). */
    private PlayerStats stats;
    /** Ids de los personajes que tiene: los base desde el inicio, más los comprados. */
    private Set<String> ownedCharacters;
    /**
     * Ids de los partidos cuyo resultado ya se pagó ({@link Match#getId}): abrir dos veces el
     * mismo partido guardado no paga dos veces. Los perfiles guardados antes de este campo lo
     * traen en null; {@link #readObject} lo deja vacío.
     */
    private Set<String> paidMatchIds;

    public Profile(String username, int coins, int wins) {
        this(username, DEFAULT_COUNTRY, coins, wins);
    }

    public Profile(String username, String country, int coins, int wins) {
        this.username = username;
        this.country = country;
        this.coins = coins;
        this.wins = wins;
        this.winStreak = 0;
        this.stats = new PlayerStats();
        this.ownedCharacters = new LinkedHashSet<>(HeadSoccer.getBaseCharacterIds());
        this.paidMatchIds = new LinkedHashSet<>();
    }

    /** Lee el perfil del archivo; uno guardado antes de {@link #paidMatchIds} empieza sin partidos pagados. */
    private void readObject(ObjectInputStream in) throws IOException, ClassNotFoundException {
        in.defaultReadObject();
        if (paidMatchIds == null) {
            paidMatchIds = new LinkedHashSet<>();
        }
        // Un personaje comprado con su id viejo (renombrado en el catálogo) se conserva con el nuevo.
        Set<String> owned = new LinkedHashSet<>();
        for (String id : ownedCharacters) {
            owned.add(Character.currentCharacterId(id));
        }
        ownedCharacters = owned;
    }

    /**
     * Marca el partido como pagado.
     * @param matchId id del partido ({@link Match#getId})
     * @return true si es la primera vez (hay que pagarlo); false si ya se había pagado
     */
    public boolean markMatchPaid(String matchId) {
        return paidMatchIds.add(matchId);
    }

    /** @return true si el resultado de ese partido ya se pagó a este perfil */
    public boolean isMatchPaid(String matchId) {
        return paidMatchIds.contains(matchId);
    }

    /** Suma una victoria (total y racha) y las monedas ganadas. */
    public void recordWin(int coinsEarned) {
        wins++;
        winStreak++;
        coins += coinsEarned;
    }

    /** Un empate suma monedas pero corta la racha de victorias consecutivas. */
    public void recordDraw(int coinsEarned) {
        winStreak = 0;
        coins += coinsEarned;
    }

    /** Una derrota suma las monedas de consolación y corta la racha. */
    public void recordLoss(int coinsEarned) {
        winStreak = 0;
        coins += coinsEarned;
    }

    /**
     * Compra un personaje: descuenta su precio y lo agrega al inventario. Si falla, nada cambia.
     * @param characterId id del catálogo (la fachada ya validó que exista y que se venda)
     * @param price       precio en monedas
     * @throws DOPOSoccerException CHARACTER_ALREADY_OWNED si ya lo tiene; NOT_ENOUGH_COINS (con lo
     *         que falta) si no le alcanzan las monedas
     */
    public void buyCharacter(String characterId, int price) throws DOPOSoccerException {
        if (ownsCharacter(characterId)) {
            throw new DOPOSoccerException(DOPOSoccerException.CHARACTER_ALREADY_OWNED);
        }
        if (coins < price) {
            throw DOPOSoccerException.notEnoughCoins(price - coins);
        }
        coins -= price;
        ownedCharacters.add(characterId);
    }

    /**
     * Mejora una estadística: descuenta el precio y la sube un punto. Si falla, nada cambia.
     * @param stat  estadística a subir
     * @param price precio en monedas (la fachada lo toma de {@link PlayerStats#getUpgradePrice})
     * @throws DOPOSoccerException STAT_AT_MAX si ya está en {@value PlayerStats#MAX_STAT};
     *         NOT_ENOUGH_COINS (con lo que falta) si no le alcanzan las monedas
     */
    public void upgradeStat(PlayerStats.Stat stat, int price) throws DOPOSoccerException {
        if (!stats.canUpgrade(stat)) {
            throw new DOPOSoccerException(DOPOSoccerException.STAT_AT_MAX);
        }
        if (coins < price) {
            throw DOPOSoccerException.notEnoughCoins(price - coins);
        }
        stats.upgrade(stat);
        coins -= price;
    }

    /** @return true si el personaje está en el inventario del perfil */
    public boolean ownsCharacter(String characterId) {
        return ownedCharacters.contains(characterId);
    }

    /** Cambia el país favorito (al volver a registrarse con el mismo nombre). */
    void setCountry(String country) {
        this.country = country;
    }

    public String getUsername() {
        return username;
    }

    public String getCountry() {
        return country;
    }

    public int getCoins() {
        return coins;
    }

    public int getWins() {
        return wins;
    }

    /** @return las estadísticas del jugador (el objeto del perfil: las mejoras quedan guardadas) */
    public PlayerStats getStats() {
        return stats;
    }

    /** @return victorias consecutivas hasta el último partido */
    public int getWinStreak() {
        return winStreak;
    }
}
