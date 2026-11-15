package domain;

import java.util.Random;

/**
 * Perfil "Torpe": escoge al azar sus movimientos. Cada {@value #MIN_REACTION_TIME}–
 * {@value #MAX_REACTION_TIME} s elige entre ir a la izquierda, a la derecha, quedarse quieta,
 * saltar o patear. Patea solo si el balón está cerca, y aun así con probabilidad; activa el poder
 * al azar cuando lo tiene listo.
 */
public class ClumsyBrain extends MachineBrain {

    private static final long serialVersionUID = 1L;

    public static final String PROFILE = "Torpe";

    /** Tiempo entre decisiones: se sortea en este rango. */
    public static final float MIN_REACTION_TIME = 0.4f;
    public static final float MAX_REACTION_TIME = 0.8f;
    /** No apunta a ninguna x: su error no se usa, pero se deja explícito. */
    public static final float AIM_ERROR = 0.0f;
    /** Distancia (px) al balón desde la que intenta patear. */
    public static final float KICK_DISTANCE = 70.0f;
    /** Probabilidad de patear de verdad cuando le toca "patear" y el balón está cerca. */
    public static final float KICK_PROBABILITY = 0.5f;
    /** Probabilidad, en cada decisión con la barra llena, de activar el poder. */
    public static final float POWER_PROBABILITY = 0.25f;

    /** Acciones entre las que sortea. */
    private static final int ACTION_LEFT = 0;
    private static final int ACTION_RIGHT = 1;
    private static final int ACTION_STILL = 2;
    private static final int ACTION_JUMP = 3;
    private static final int ACTION_KICK = 4;
    private static final int ACTION_COUNT = 5;

    public ClumsyBrain(Random random) {
        super(PROFILE, MIN_REACTION_TIME, AIM_ERROR, random);
    }

    @Override
    protected float nextReactionTime() {
        return MIN_REACTION_TIME + random.nextFloat() * (MAX_REACTION_TIME - MIN_REACTION_TIME);
    }

    @Override
    protected void decide(Player self, Player rival, Ball ball, Match match, float dt) {
        switch (random.nextInt(ACTION_COUNT)) {
            case ACTION_LEFT:
                moveInDirection(-1);
                break;
            case ACTION_RIGHT:
                moveInDirection(1);
                break;
            case ACTION_STILL:
                standStill();
                break;
            case ACTION_JUMP:
                jump(self);
                break;
            case ACTION_KICK:
            default:
                if (distanceToBall(self, ball) < KICK_DISTANCE && random.nextFloat() < KICK_PROBABILITY) {
                    kick(self, match);
                }
                break;
        }
        if (self.isPowerReady() && random.nextFloat() < POWER_PROBABILITY) {
            activatePower(self);
        }
    }
}
