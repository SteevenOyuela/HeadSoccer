package domain;

/**
 * Perfil del usuario registrado: nombre, país favorito, monedas, victorias (totales y
 * consecutivas) y sus estadísticas de jugador. El usuario registrado es siempre el Jugador 1 de
 * cada partido.
 */
public class Profile {

    /** País con el que arranca un perfil si no se elige otro. */
    public static final String DEFAULT_COUNTRY = "Colombia";

    private String username;
    private String country;
    private int coins;
    private int wins;
    private int winStreak;
    /** Progreso del jugador: estadísticas Speed, Jump, Kick y Survival (todas en 1 al empezar). */
    private PlayerStats stats;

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
