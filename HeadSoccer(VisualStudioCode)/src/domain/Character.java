package domain;

/**
 * Personaje jugable: nombre, país y estadísticas base en escala 1 a 5,
 * traducidas a valores físicos efectivos (px/s) para el motor de movimiento.
 */
public class Character {

    public static final int MIN_STAT = 1;
    public static final int MAX_STAT = 5;

    /** Velocidad horizontal efectiva: estadística 1 → 180 px/s, 5 → 340 px/s. */
    public static final float MIN_SPEED = 180.0f;
    public static final float MAX_SPEED = 340.0f;
    /** Impulso de salto efectivo: estadística 1 → 380 px/s, 5 → 540 px/s. */
    public static final float MIN_JUMP_FORCE = 380.0f;
    public static final float MAX_JUMP_FORCE = 540.0f;
    /** Multiplicador de fuerza de patada: estadística 1 → 1.0, 5 → 2.0. */
    public static final float MIN_STRENGTH = 1.0f;
    public static final float MAX_STRENGTH = 2.0f;

    public static final float NORMAL_SCALE = 1.0f;
    /** Duración del aturdimiento por patada directa o explosión de la bomba. */
    public static final float STUN_DURATION = 3.0f;

    private String name;
    private String country;
    private int baseSpeed;
    private int baseJumpForce;
    private int baseStrength;
    private float speed;
    private float jumpForce;
    private float strength;
    private float scaleFactor;
    private boolean isStunned;
    private float stunTimeRemaining;
    private Skill skill;

    /**
     * @throws DOPOSoccerException INVALID_STAT_RANGE si alguna estadística está fuera de [1, 5]
     */
    public Character(String name, String country, int baseSpeed, int baseJumpForce, int baseStrength,
            Skill skill) throws DOPOSoccerException {
        if (!isValidStat(baseSpeed) || !isValidStat(baseJumpForce) || !isValidStat(baseStrength)) {
            throw new DOPOSoccerException(DOPOSoccerException.INVALID_STAT_RANGE);
        }
        this.name = name;
        this.country = country;
        this.baseSpeed = baseSpeed;
        this.baseJumpForce = baseJumpForce;
        this.baseStrength = baseStrength;
        this.skill = skill;
        resetStats();
    }

    /** Restaura los valores efectivos desde las estadísticas base y quita efectos temporales. */
    public void resetStats() {
        speed = mapStat(baseSpeed, MIN_SPEED, MAX_SPEED);
        jumpForce = mapStat(baseJumpForce, MIN_JUMP_FORCE, MAX_JUMP_FORCE);
        strength = mapStat(baseStrength, MIN_STRENGTH, MAX_STRENGTH);
        scaleFactor = NORMAL_SCALE;
        isStunned = false;
        stunTimeRemaining = 0;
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
     * Descuenta el tiempo de aturdimiento; al llegar a 0 el personaje recupera el control.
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
        }
    }

    public float getEffectiveSpeed() {
        return speed;
    }

    public float getEffectiveJumpForce() {
        return jumpForce;
    }

    public float getEffectiveStrength() {
        return strength;
    }

    public String getName() {
        return name;
    }

    public String getCountry() {
        return country;
    }

    public int getBaseSpeed() {
        return baseSpeed;
    }

    public int getBaseJumpForce() {
        return baseJumpForce;
    }

    public int getBaseStrength() {
        return baseStrength;
    }

    public float getScaleFactor() {
        return scaleFactor;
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

    private static boolean isValidStat(int stat) {
        return stat >= MIN_STAT && stat <= MAX_STAT;
    }

    /** Interpola linealmente una estadística 1..5 al rango [min, max]. */
    private static float mapStat(int stat, float min, float max) {
        return min + (stat - MIN_STAT) * (max - min) / (MAX_STAT - MIN_STAT);
    }
}
