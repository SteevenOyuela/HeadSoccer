package domain;

/**
 * Perfil del jugador activo (nombre, monedas y victorias).
 */
public class Profile {

    private String username;
    private int coins;
    private int wins;

    public Profile(String username, int coins, int wins) {
        this.username = username;
        this.coins = coins;
        this.wins = wins;
    }

    public String getUsername() {
        return username;
    }

    public int getCoins() {
        return coins;
    }

    public int getWins() {
        return wins;
    }
}
