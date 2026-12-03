package domain;

import java.io.Serializable;

/**
 * Estadísticas de un jugador: Speed, Jump, Kick y Survival. Son del JUGADOR, no del personaje:
 * aplican a cualquier personaje que use. Todas empiezan en {@value #MIN_STAT} y pueden subir hasta
 * {@value #MAX_STAT}; cada punto por encima de 1 suma un {@value #STAT_STEP} (10 %) sobre el valor
 * base de la estadística (enunciado, sección Estadísticas y Anexo 2).
 */
public class PlayerStats implements Serializable {

    private static final long serialVersionUID = 1L;

    public static final int MIN_STAT = 1;
    public static final int MAX_STAT = 10;
    /** Incremento por cada punto de estadística por encima de 1 (10 %). */
    public static final float STAT_STEP = 0.10f;
    /** Vida máxima con Survival 1. */
    public static final int BASE_HEALTH = 100;
    /** Daño de una patada normal con Kick 1. */
    public static final int KICK_BASE_DAMAGE = 10;

    /** Precio de subir una estadística del nivel 1 al 2. */
    public static final int UPGRADE_BASE_PRICE = 500;
    /** Cada nivel cuesta este factor por el precio del anterior (500, 1000, 2000…). */
    public static final int UPGRADE_PRICE_FACTOR = 2;
    /** Precio de una estadística que ya está en {@value #MAX_STAT}: no se puede mejorar. */
    public static final int UPGRADE_PRICE_MAXED = -1;

    /** Estadísticas que se pueden mejorar con monedas (Fase 6). */
    public enum Stat {
        SPEED, JUMP, KICK, SURVIVAL
    }

    private int speed;
    private int jump;
    private int kick;
    private int survival;

    /** Estadísticas iniciales: todas en {@value #MIN_STAT}. */
    public PlayerStats() {
        speed = MIN_STAT;
        jump = MIN_STAT;
        kick = MIN_STAT;
        survival = MIN_STAT;
    }

    /**
     * @throws DOPOSoccerException INVALID_STAT_RANGE si alguna está fuera de
     *         [{@value #MIN_STAT}, {@value #MAX_STAT}]
     */
    public PlayerStats(int speed, int jump, int kick, int survival) throws DOPOSoccerException {
        if (!isValid(speed) || !isValid(jump) || !isValid(kick) || !isValid(survival)) {
            throw new DOPOSoccerException(DOPOSoccerException.INVALID_STAT_RANGE);
        }
        this.speed = speed;
        this.jump = jump;
        this.kick = kick;
        this.survival = survival;
    }

    /** @return una copia independiente (para que un partido no vea mejoras hechas a mitad de juego) */
    public PlayerStats copy() {
        PlayerStats copy = new PlayerStats();
        copy.speed = speed;
        copy.jump = jump;
        copy.kick = kick;
        copy.survival = survival;
        return copy;
    }

    /** vidaMax = 100 × (1 + 0,10 × (Survival − 1)): 100, 110, …, 190 (Tabla 2). */
    public int getMaxHealth() {
        return Math.round(BASE_HEALTH * multiplier(survival));
    }

    /** multiplicadorKick = 1 + 0,10 × (Kick − 1): 1.0 … 1.9 (Tabla 3). */
    public float getKickMultiplier() {
        return multiplier(kick);
    }

    /** Daño de una patada normal: 10 × multiplicadorKick, redondeado (Tabla 3: 10 … 19). */
    public int getKickDamage() {
        return Math.round(KICK_BASE_DAMAGE * getKickMultiplier());
    }

    /** Multiplicador de la velocidad de desplazamiento: 1 + 0,10 × (Speed − 1). */
    public float getSpeedMultiplier() {
        return multiplier(speed);
    }

    /**
     * Multiplicador del impulso de salto: √(1 + 0,10 × (Jump − 1)).
     * <p>El enunciado define Jump como la ALTURA del salto (+10 % por punto). Con gravedad
     * constante, la altura máxima es v² / (2g): crece con el cuadrado de la velocidad vertical
     * inicial. Para que la altura suba un 10 % por punto, el impulso se multiplica por la raíz
     * cuadrada de ese factor.
     */
    public float getJumpMultiplier() {
        return (float) Math.sqrt(multiplier(jump));
    }

    /** @return true si la estadística aún no llega a {@value #MAX_STAT} */
    public boolean canUpgrade(Stat stat) {
        return get(stat) < MAX_STAT;
    }

    /**
     * Precio de subir un punto la estadística, por estadística: del nivel N al N+1 cuesta
     * {@value #UPGRADE_BASE_PRICE} × {@value #UPGRADE_PRICE_FACTOR}^(N−1) (1→2: 500, 2→3: 1000,
     * 3→4: 2000…), y cada estadística lleva su propia cuenta. Es el único lugar donde se calcula
     * el precio: para pasar a una cuenta global (todas las mejoras compradas) basta con cambiar
     * el exponente aquí.
     * @return el precio, o {@value #UPGRADE_PRICE_MAXED} si ya está en {@value #MAX_STAT}
     */
    public int getUpgradePrice(Stat stat) {
        if (!canUpgrade(stat)) {
            return UPGRADE_PRICE_MAXED;
        }
        int price = UPGRADE_BASE_PRICE;
        for (int level = MIN_STAT; level < get(stat); level++) {
            price *= UPGRADE_PRICE_FACTOR;
        }
        return price;
    }

    /**
     * Sube un punto la estadística (el precio lo cobra {@link Profile#upgradeStat}).
     * @throws DOPOSoccerException INVALID_STAT_RANGE si ya está en {@value #MAX_STAT}
     */
    public void upgrade(Stat stat) throws DOPOSoccerException {
        if (!canUpgrade(stat)) {
            throw new DOPOSoccerException(DOPOSoccerException.INVALID_STAT_RANGE);
        }
        switch (stat) {
            case SPEED:
                speed++;
                break;
            case JUMP:
                jump++;
                break;
            case KICK:
                kick++;
                break;
            default:
                survival++;
        }
    }

    /** @return el valor (1..10) de la estadística */
    public int get(Stat stat) {
        switch (stat) {
            case SPEED:
                return speed;
            case JUMP:
                return jump;
            case KICK:
                return kick;
            default:
                return survival;
        }
    }

    /** @return { speed, jump, kick, survival } */
    public int[] toArray() {
        return new int[] { speed, jump, kick, survival };
    }

    public int getSpeed() {
        return speed;
    }

    public int getJump() {
        return jump;
    }

    public int getKick() {
        return kick;
    }

    public int getSurvival() {
        return survival;
    }

    private static boolean isValid(int stat) {
        return stat >= MIN_STAT && stat <= MAX_STAT;
    }

    /** 1 + 0,10 × (estadística − 1). */
    private static float multiplier(int stat) {
        return 1 + STAT_STEP * (stat - MIN_STAT);
    }
}
