package domain;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.Serializable;

/**
 * Personaje en la cancha: apariencia del catálogo (id), nombre y país del jugador que lo
 * controla, sus estadísticas de jugador ({@link PlayerStats}) traducidas a valores físicos
 * (px/s), su vida y el aturdimiento.
 * <p>Cuando la vida llega a 0 (nocaut) queda aturdido {@value #STUN_DURATION} s y, al terminar,
 * su vida vuelve a la máxima. Otros aturdimientos (la explosión de la bomba) no cambian la vida.
 */
public class Character implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Velocidad horizontal con Speed 1 (px/s). */
    public static final float BASE_SPEED = 260.0f;
    /** Impulso de salto con Jump 1 (px/s). */
    public static final float BASE_JUMP_FORCE = 460.0f;

    public static final float NORMAL_SCALE = 1.0f;
    /** Duración del aturdimiento por nocaut (vida en 0) o por la explosión de la bomba. */
    public static final float STUN_DURATION = 3.0f;

    /** Id del personaje en el catálogo ({@link HeadSoccer#CHARACTER_IDS}); null si no viene de él. */
    private String characterId;
    private String name;
    private String country;
    private PlayerStats stats;
    private int currentHealth;
    private float scaleFactor;
    private boolean isStunned;
    private float stunTimeRemaining;
    /** El aturdimiento actual viene de que la vida llegó a 0: al terminar, la vida se restaura. */
    private boolean knockedOut;
    private Skill skill;

    /**
     * @param name    nombre del jugador que lo controla
     * @param country país elegido por el jugador
     * @param stats   estadísticas del jugador (se usa una copia)
     */
    public Character(String name, String country, PlayerStats stats, Skill skill) {
        this(null, name, country, stats, skill);
    }

    /**
     * @param characterId id del personaje en el catálogo del dominio
     * @param name        nombre del jugador que lo controla
     * @param country     país elegido por el jugador
     * @param stats       estadísticas del jugador (se usa una copia)
     */
    public Character(String characterId, String name, String country, PlayerStats stats, Skill skill) {
        this.characterId = characterId;
        this.name = name;
        this.country = country;
        this.stats = stats.copy();
        this.skill = skill;
        resetState();
    }

    /**
     * Ids viejos del catálogo y el id que los reemplaza, en paralelo. Se usan al leer perfiles y
     * partidos guardados antes del cambio de nombre ("ElManEsJerman" pasó a "ElManEsGerman",
     * "AlvaroUribe" a "TalCual" y "PabloEscobar" a "TheSuso'sShow"). No borrar los anteriores.
     */
    private static final String[] LEGACY_CHARACTER_IDS = {
        "ElManEsJerman", "AlvaroUribe", "PabloEscobar"
    };
    private static final String[] RENAMED_CHARACTER_IDS = {
        "ElManEsGerman", "TalCual", "TheSuso'sShow"
    };

    /**
     * @param characterId id leído de un archivo (puede ser null)
     * @return el id actual del catálogo: el nuevo si era un id viejo, o el mismo si no
     */
    static String currentCharacterId(String characterId) {
        for (int i = 0; i < LEGACY_CHARACTER_IDS.length; i++) {
            if (LEGACY_CHARACTER_IDS[i].equals(characterId)) {
                return RENAMED_CHARACTER_IDS[i];
            }
        }
        return characterId;
    }

    /** Un partido guardado con un id viejo abre con el id actual (y su apariencia). */
    private void readObject(ObjectInputStream in) throws IOException, ClassNotFoundException {
        in.defaultReadObject();
        characterId = currentCharacterId(characterId);
    }

    /** Estado de inicio de partido: vida al máximo, tamaño normal y sin aturdimiento. */
    public void resetState() {
        currentHealth = getMaxHealth();
        scaleFactor = NORMAL_SCALE;
        isStunned = false;
        stunTimeRemaining = 0;
        knockedOut = false;
    }

    /**
     * Aturde al personaje: no puede moverse, saltar ni patear hasta que pase {@code duration}.
     * Un nuevo aturdimiento reinicia la cuenta.
     * @param duration segundos de aturdimiento (normalmente {@link #STUN_DURATION})
     */
    public void applyStun(float duration) {
        isStunned = true;
        stunTimeRemaining = duration;
    }

    /**
     * Resta vida sin bajar de 0. Si llega a 0 queda aturdido {@link #STUN_DURATION} s (nocaut).
     * Mientras está aturdido no recibe daño.
     * @param damage daño a aplicar; 0 o negativo no hace nada
     * @return el daño realmente aplicado
     */
    public int takeDamage(int damage) {
        if (isStunned || damage <= 0) {
            return 0;
        }
        int applied = Math.min(damage, currentHealth);
        currentHealth -= applied;
        if (currentHealth == 0) {
            knockedOut = true;
            applyStun(STUN_DURATION);
        }
        return applied;
    }

    /**
     * Descuenta el tiempo de aturdimiento; al llegar a 0 el personaje recupera el control y, si
     * fue un nocaut, su vida vuelve a la máxima.
     * @param dt segundos transcurridos desde el paso anterior
     */
    public void updateTimers(float dt) {
        if (!isStunned) {
            return;
        }
        stunTimeRemaining -= dt;
        if (stunTimeRemaining <= 0) {
            stunTimeRemaining = 0;
            isStunned = false;
            if (knockedOut) {
                knockedOut = false;
                currentHealth = getMaxHealth();
            }
        }
    }

    /** Velocidad horizontal: {@link #BASE_SPEED} × multiplicador de Speed. */
    public float getEffectiveSpeed() {
        return BASE_SPEED * stats.getSpeedMultiplier();
    }

    /** Impulso de salto: {@link #BASE_JUMP_FORCE} × multiplicador de Jump (ver {@link PlayerStats#getJumpMultiplier}). */
    public float getEffectiveJumpForce() {
        return BASE_JUMP_FORCE * stats.getJumpMultiplier();
    }

    /** @return vida máxima según Survival */
    public int getMaxHealth() {
        return stats.getMaxHealth();
    }

    public int getCurrentHealth() {
        return currentHealth;
    }

    /** @return true mientras dura el aturdimiento por haber llegado a 0 de vida */
    public boolean isKnockedOut() {
        return knockedOut;
    }

    /** @return las estadísticas del jugador con las que juega este personaje */
    public PlayerStats getStats() {
        return stats;
    }

    public String getCharacterId() {
        return characterId;
    }

    public String getName() {
        return name;
    }

    public String getCountry() {
        return country;
    }

    public float getScaleFactor() {
        return scaleFactor;
    }

    /** Cambia el tamaño (lo usa el efecto Encogido a través de {@link Player#setScaleKeepingFeet}). */
    void setScaleFactor(float scaleFactor) {
        this.scaleFactor = scaleFactor;
    }

    public boolean isStunned() {
        return isStunned;
    }

    public float getStunTimeRemaining() {
        return stunTimeRemaining;
    }

    public Skill getSkill() {
        return skill;
    }
}
