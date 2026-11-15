package presentation;

import domain.HeadSoccer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Stroke;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.Locale;

/**
 * Efectos visuales del partido que dependen de lo que pasó entre cuadros (el dominio solo da el
 * estado; esta clase detecta los cambios). Todo se dibuja en coordenadas del dominio, dentro de
 * {@code fieldTransform()}:
 * <ul>
 * <li>Al ACTIVAR el poder (sin aura → con aura): anillo expansivo del color del país (0.4 s) y un
 * letrero de 0.8 s con el ícono y "¡TIRO!" sobre el jugador.</li>
 * <li>Estela del balón según el tiro, con las últimas {@value #TRAIL_LENGTH} posiciones; Ilusión
 * no lleva estela (los 8 balones se ven iguales).</li>
 * <li>Partículas de los efectos: polvo del Empuje, humo y llamas del Quemado, chispas del
 * Electrocutado y "puf" de humo al encogerse y al volver a su tamaño.</li>
 * <li>Golpes ({@link HeadSoccer#getLastHitSequence}): número flotante "-84" (más grande y del color
 * del país si fue un tiro de poder), destello sobre el golpeado y, con un tiro de poder, una
 * sacudida de ±{@value #SHAKE_PIXELS} px de la cancha (el HUD no se mueve).</li>
 * </ul>
 * En pausa no avanza nada. {@link #reset} lo vacía al empezar o terminar un partido.
 */
final class MatchVisuals {

    private static final int TRAIL_LENGTH = 12;
    private static final float RING_TIME = 0.4f;
    private static final float BANNER_TIME = 0.8f;
    private static final float BANNER_POP_TIME = 0.12f;
    private static final float NUMBER_TIME = 0.9f;
    private static final float NUMBER_RISE = 42f;
    private static final float FLASH_TIME = 0.25f;
    private static final float SHAKE_TIME = 0.2f;
    private static final float SHAKE_PIXELS = 3f;
    private static final int MAX_NUMBERS = 8;
    /** Promedio de duración del cuadro a partir del cual se reducen las partículas. */
    private static final float SLOW_FRAME = 1f / 40f;
    private static final float FAST_FRAME = 1f / 55f;
    private static final int REDUCED_BUDGET = ParticleSystem.MAX_PARTICLES / 2;

    private static final Font BANNER_FONT = new Font(Theme.FONT_FAMILY, Font.BOLD | Font.ITALIC, 18);
    private static final Font NUMBER_FONT = new Font(Theme.FONT_FAMILY, Font.BOLD, 18);
    private static final Font NUMBER_FONT_BIG = new Font(Theme.FONT_FAMILY, Font.BOLD, 30);
    private static final Stroke RING_STROKE = new BasicStroke(5f);
    private static final Stroke TRAIL_STROKE = new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    private static final Stroke BOLT_GLOW = new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    private static final Stroke BOLT_CORE = new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    private static final Color BANNER_BACK = new Color(15, 23, 42, 210);
    private static final Color TEXT_SHADOW = new Color(15, 23, 42);
    private static final Color KICK_COLOR = Color.WHITE;
    private static final Color BURN_COLOR = new Color(0xF97316);
    private static final Color SMOKE = new Color(0xE2E8F0);
    private static final Color DARK_SMOKE = new Color(0x475569);
    private static final Color DUST = new Color(0xD6B98C);
    private static final Color SPARK_BLUE = new Color(0xBFDBFE);
    private static final Color FIRE_YELLOW = new Color(0xFDE047);

    private final ParticleSystem particles = new ParticleSystem();

    private final float[] trailX = new float[TRAIL_LENGTH];
    private final float[] trailY = new float[TRAIL_LENGTH];
    private int trailCount;
    private int trailHead;
    private PowerVisual trailVisual;
    /** Última consulta del tiro del balón (para no buscar el país en cada cuadro). */
    private String trailSkillName;

    /** Estado por jugador (índices 1 y 2). */
    private final boolean[] hadAura = new boolean[3];
    private final String[] lastEffect = new String[3];
    private final float[] ringAge = { -1, -1, -1 };
    private final float[] bannerAge = { -1, -1, -1 };
    private final PowerVisual[] activation = new PowerVisual[3];
    private final String[] bannerText = new String[3];
    private final float[] flashAge = { -1, -1, -1 };
    private final Color[] flashColor = new Color[3];

    private final float[] numberX = new float[MAX_NUMBERS];
    private final float[] numberY = new float[MAX_NUMBERS];
    private final float[] numberAge = new float[MAX_NUMBERS];
    private final String[] numberText = new String[MAX_NUMBERS];
    private final Color[] numberColor = new Color[MAX_NUMBERS];
    private final boolean[] numberBig = new boolean[MAX_NUMBERS];
    private int nextNumber;

    private int lastHitSequence;
    private float shakeAge = -1;
    private float averageFrame = 1f / 60f;
    private int frame;

    private final Ellipse2D.Float ellipse = new Ellipse2D.Float();
    private final Line2D.Float line = new Line2D.Float();
    private final Path2D.Float path = new Path2D.Float();
    private final RoundRectangle2D.Float roundRect = new RoundRectangle2D.Float();

    MatchVisuals() {
        reset();
    }

    /** Vacía todo (partículas, estela, letreros, números) al empezar o terminar un partido. */
    void reset() {
        particles.clear();
        particles.setBudget(ParticleSystem.MAX_PARTICLES);
        trailCount = 0;
        trailVisual = null;
        trailSkillName = null;
        for (int id = 0; id < 3; id++) {
            hadAura[id] = false;
            lastEffect[id] = null;
            ringAge[id] = -1;
            bannerAge[id] = -1;
            flashAge[id] = -1;
        }
        for (int i = 0; i < MAX_NUMBERS; i++) {
            numberAge[i] = -1;
        }
        lastHitSequence = 0;
        shakeAge = -1;
    }

    /**
     * Toma el estado actual del partido como punto de partida, sin animarlo: el aura, el efecto y
     * el último golpe que ya estaban (por ejemplo, en un partido abierto de un archivo) no lanzan
     * el anillo, el "puf" ni el número flotante. Se llama después de {@link #reset}.
     */
    void syncWith(HeadSoccer domain) {
        if (domain.getCurrentMatch() == null) {
            return;
        }
        lastHitSequence = domain.getLastHitSequence();
        for (int id = 1; id <= 2; id++) {
            hadAura[id] = domain.playerHasAura(id);
            lastEffect[id] = domain.getPlayerEffectName(id);
        }
    }

    /** Detecta los cambios del cuadro, suelta partículas y avanza las animaciones (no en pausa). */
    void update(HeadSoccer domain, float dt) {
        if (domain.getCurrentMatch() == null || domain.isMatchPaused()) {
            return;
        }
        frame++;
        adaptBudget(dt);
        for (int id = 1; id <= 2; id++) {
            detectActivation(domain, id);
            detectEffectChange(domain, id);
            spawnEffectParticles(domain, id);
        }
        updateTrail(domain);
        detectHit(domain);
        for (int id = 1; id <= 2; id++) {
            ringAge[id] = advance(ringAge[id], dt, RING_TIME);
            bannerAge[id] = advance(bannerAge[id], dt, BANNER_TIME);
            flashAge[id] = advance(flashAge[id], dt, FLASH_TIME);
        }
        for (int i = 0; i < MAX_NUMBERS; i++) {
            numberAge[i] = advance(numberAge[i], dt, NUMBER_TIME);
        }
        shakeAge = advance(shakeAge, dt, SHAKE_TIME);
        particles.update(dt);
    }

    /** @return la edad + dt, o -1 si la animación no está activa o ya terminó */
    private static float advance(float age, float dt, float duration) {
        if (age < 0) {
            return -1;
        }
        float next = age + dt;
        return next > duration ? -1 : next;
    }

    /** Si el juego va lento (promedio de cuadro alto), reduce las partículas; si se recupera, las devuelve. */
    private void adaptBudget(float dt) {
        averageFrame = averageFrame * 0.95f + dt * 0.05f;
        if (averageFrame > SLOW_FRAME) {
            particles.setBudget(REDUCED_BUDGET);
        } else if (averageFrame < FAST_FRAME) {
            particles.setBudget(ParticleSystem.MAX_PARTICLES);
        }
    }

    // ---------- Activación del poder ----------

    private void detectActivation(HeadSoccer domain, int id) {
        boolean hasAura = domain.playerHasAura(id);
        if (hasAura && !hadAura[id]) {
            PowerVisual visual = PowerVisual.byCountry(domain.getPlayerCountry(id));
            if (visual != null) {
                activation[id] = visual;
                bannerText[id] = "¡" + domain.getPlayerSkillName(id).toUpperCase(Locale.ROOT) + "!";
                ringAge[id] = 0;
                bannerAge[id] = 0;
            }
        }
        hadAura[id] = hasAura;
    }

    // ---------- Efectos sobre el rival ----------

    private void detectEffectChange(HeadSoccer domain, int id) {
        String effect = domain.getPlayerEffectName(id);
        String previous = lastEffect[id];
        boolean changed = effect == null ? previous != null : !effect.equals(previous);
        if (changed && (HeadSoccer.EFFECT_SHRUNK.equals(effect) || HeadSoccer.EFFECT_SHRUNK.equals(previous))) {
            puff(domain.getPlayerBounds(id));
        }
        lastEffect[id] = effect;
    }

    /** "Puf" de humo alrededor del cuerpo (al encogerse y al volver a su tamaño). */
    private void puff(Rectangle body) {
        float cx = (float) body.getCenterX();
        float cy = (float) body.getCenterY();
        for (int i = 0; i < 16; i++) {
            double angle = i * Math.PI / 8;
            float speed = 60 + 50 * FxPalette.hash(frame * 31 + i);
            particles.spawn(ParticleSystem.Type.SMOKE, cx, cy, (float) Math.cos(angle) * speed,
                    (float) Math.sin(angle) * speed, 0.55f, 7, SMOKE);
        }
    }

    private void spawnEffectParticles(HeadSoccer domain, int id) {
        String effect = domain.getPlayerEffectName(id);
        if (effect == null) {
            return;
        }
        Rectangle body = domain.getPlayerBounds(id);
        float r1 = FxPalette.hash(frame * 17 + id);
        float r2 = FxPalette.hash(frame * 29 + id * 3);
        if (HeadSoccer.EFFECT_PUSH.equals(effect) && domain.isPlayerGrounded(id)) {
            float back = domain.getPlayerVelocityX(id) > 0 ? -1 : 1;
            particles.spawn(ParticleSystem.Type.SMOKE, body.x + body.width * r1, body.y + body.height,
                    back * (40 + 60 * r2), -30 - 30 * r1, 0.45f, 4, DUST);
        } else if (HeadSoccer.EFFECT_BURNED.equals(effect)) {
            if (frame % 3 == 0) {
                particles.spawn(ParticleSystem.Type.SMOKE, body.x + body.width * r1, body.y + body.height * 0.3f,
                        (r2 - 0.5f) * 20, -40, 0.8f, 4, DARK_SMOKE);
            }
            if (frame % 2 == 0) {
                particles.spawn(ParticleSystem.Type.FLAME, body.x + body.width * r2, body.y + body.height * (0.4f + 0.5f * r1),
                        0, -20, 0.35f, 3, BURN_COLOR);
            }
        } else if (HeadSoccer.EFFECT_ELECTROCUTED.equals(effect) && frame % 3 == 0) {
            double angle = r1 * 2 * Math.PI;
            float x = (float) (body.getCenterX() + Math.cos(angle) * body.width * 0.5);
            float y = (float) (body.getCenterY() + Math.sin(angle) * body.height * 0.5);
            particles.spawn(ParticleSystem.Type.SPARK, x, y, (float) Math.cos(angle) * 120,
                    (float) Math.sin(angle) * 120 - 60, 0.3f, 2, SPARK_BLUE);
        }
    }

    // ---------- Estela del balón ----------

    private void updateTrail(HeadSoccer domain) {
        String skill = domain.getBallPowerShotSkillName();
        if (skill == null) {
            trailCount = 0;
            trailVisual = null;
            trailSkillName = null;
            return;
        }
        if (!skill.equals(trailSkillName)) {
            trailSkillName = skill;
            trailVisual = PowerVisual.bySkillName(skill);
            trailCount = 0;
        }
        if (trailVisual == null || trailVisual == PowerVisual.UNITED_STATES) {
            // Ilusión: nada que distinga al balón real de los falsos.
            trailCount = 0;
            return;
        }
        Rectangle ball = domain.getBallBounds();
        float x = (float) ball.getCenterX();
        float y = (float) ball.getCenterY();
        float radius = ball.width / 2f;
        trailHead = (trailHead + 1) % TRAIL_LENGTH;
        trailX[trailHead] = x;
        trailY[trailHead] = y;
        trailCount = Math.min(TRAIL_LENGTH, trailCount + 1);
        spawnTrailParticles(domain, x, y, radius);
    }

    private void spawnTrailParticles(HeadSoccer domain, float x, float y, float radius) {
        float r1 = FxPalette.hash(frame * 13 + 1);
        float r2 = FxPalette.hash(frame * 13 + 2);
        switch (trailVisual) {
            case SOUTH_KOREA:
                particles.spawn(ParticleSystem.Type.FROST, x, y + (r1 - 0.5f) * radius, (r2 - 0.5f) * 30, 0, 0.35f,
                        2.2f, trailVisual.getSecondary());
                break;
            case CAMEROON:
                for (int i = 0; i < 2; i++) {
                    double angle = FxPalette.hash(frame * 7 + i) * 2 * Math.PI;
                    particles.spawn(ParticleSystem.Type.SPARK, x, y, (float) Math.cos(angle) * 160,
                            (float) Math.sin(angle) * 160, 0.25f, 2, i == 0 ? trailVisual.getPrimary()
                                    : trailVisual.getSecondary());
                }
                break;
            case NIGERIA:
                Rectangle field = domain.getStadiumBounds();
                if (y + radius >= field.y + field.height - 3) {
                    for (int i = 0; i < 3; i++) {
                        particles.spawn(ParticleSystem.Type.SMOKE, x + (FxPalette.hash(frame * 5 + i) - 0.5f) * radius * 2,
                                y + radius, (r1 - 0.5f) * 80, -40 - 40 * r2, 0.5f, 4, DUST);
                    }
                }
                break;
            case GERMANY:
                particles.spawn(ParticleSystem.Type.FLAME, x + (r1 - 0.5f) * radius, y + (r2 - 0.5f) * radius,
                        0, -10, 0.3f, radius * 0.5f, trailVisual.getPrimary());
                particles.spawn(ParticleSystem.Type.FLAME, x, y, 0, -20, 0.22f, radius * 0.35f, FIRE_YELLOW);
                if (frame % 2 == 0) {
                    particles.spawn(ParticleSystem.Type.SMOKE, x, y, (r1 - 0.5f) * 20, -30, 0.7f, radius * 0.4f,
                            DARK_SMOKE);
                }
                break;
            case COLOMBIA:
                Color color = frame % 3 == 0 ? trailVisual.getPrimary()
                        : frame % 3 == 1 ? trailVisual.getSecondary() : trailVisual.getAccent();
                particles.spawn(ParticleSystem.Type.STAR, x + (r1 - 0.5f) * radius * 2, y + (r2 - 0.5f) * radius * 2,
                        (r1 - 0.5f) * 40, (r2 - 0.5f) * 40, 0.5f, 4, color);
                break;
            default:
                // País nuevo sin estela propia todavía: chispitas de su color secundario.
                particles.spawn(ParticleSystem.Type.FROST, x, y, (r1 - 0.5f) * 40, (r2 - 0.5f) * 40, 0.4f, 2.2f,
                        trailVisual.getSecondary());
        }
    }

    /** Estela detrás del balón (se dibuja antes que el balón). */
    void drawTrail(Graphics2D g2, HeadSoccer domain) {
        if (trailVisual == null || trailCount < 2) {
            return;
        }
        Rectangle ball = domain.getBallBounds();
        float radius = ball.width / 2f;
        double t = FxPalette.seconds(System.nanoTime());
        Stroke old = g2.getStroke();
        for (int i = trailCount - 1; i >= 0; i--) {
            int index = (trailHead - i + TRAIL_LENGTH) % TRAIL_LENGTH;
            float k = 1 - i / (float) TRAIL_LENGTH; // 1 en la posición actual, baja hacia atrás
            float x = trailX[index];
            float y = trailY[index];
            switch (trailVisual) {
                case SOUTH_KOREA:
                    // Cometa: círculos que se achican y aclaran hacia atrás.
                    fillCircle(g2, x, y, radius * (0.4f + 0.8f * k), FxPalette.alpha(trailVisual.getPrimary(), Math.round(150 * k)));
                    fillCircle(g2, x, y, radius * (0.25f + 0.5f * k), FxPalette.alpha(trailVisual.getSecondary(), Math.round(200 * k)));
                    break;
                case CAMEROON:
                    fillCircle(g2, x, y, radius * 0.7f * k, FxPalette.alpha(trailVisual.getSecondary(), Math.round(120 * k)));
                    break;
                case NIGERIA:
                    // Espiral: un punto que gira alrededor del recorrido.
                    double angle = i * 0.9 + t * 14;
                    float px = (float) (x + Math.cos(angle) * radius * 1.1f);
                    float py = (float) (y + Math.sin(angle) * radius * 1.1f);
                    fillCircle(g2, px, py, 2 + 3.5f * k, FxPalette.alpha(trailVisual.getPrimary(), Math.round(230 * k)));
                    fillCircle(g2, x, y, radius * 0.5f * k, FxPalette.alpha(trailVisual.getSecondary(), Math.round(60 * k)));
                    break;
                case GERMANY:
                    fillCircle(g2, x, y, radius * (0.5f + 0.6f * k), FxPalette.alpha(trailVisual.getSecondary(), Math.round(130 * k)));
                    fillCircle(g2, x, y, radius * (0.3f + 0.45f * k), FxPalette.alpha(trailVisual.getPrimary(), Math.round(170 * k)));
                    break;
                case COLOMBIA:
                    if (i < trailCount - 1) {
                        int prev = (index - 1 + TRAIL_LENGTH) % TRAIL_LENGTH;
                        g2.setStroke(TRAIL_STROKE);
                        tricolorSegment(g2, trailX[prev], trailY[prev], x, y, radius * 0.55f, k);
                    }
                    break;
                default:
                    // País nuevo: cometa simple de sus dos colores.
                    fillCircle(g2, x, y, radius * (0.4f + 0.7f * k), FxPalette.alpha(trailVisual.getPrimary(), Math.round(140 * k)));
                    fillCircle(g2, x, y, radius * (0.2f + 0.5f * k), FxPalette.alpha(trailVisual.getSecondary(), Math.round(190 * k)));
            }
        }
        if (trailVisual == PowerVisual.CAMEROON) {
            drawBallBolts(g2, (float) ball.getCenterX(), (float) ball.getCenterY(), radius);
        }
        g2.setStroke(old);
    }

    /** Colombia: tres franjas paralelas (amarilla, azul y roja) entre dos puntos de la estela. */
    private void tricolorSegment(Graphics2D g2, float x1, float y1, float x2, float y2, float spacing, float k) {
        Color[] colors = trailColors();
        for (int stripe = 0; stripe < 3; stripe++) {
            float offset = (stripe - 1) * spacing;
            g2.setColor(FxPalette.alpha(colors[stripe], Math.round(220 * k)));
            line.setLine(x1, y1 + offset, x2, y2 + offset);
            g2.draw(line);
        }
    }

    private final Color[] colombiaColors = new Color[3];

    private Color[] trailColors() {
        colombiaColors[0] = trailVisual.getPrimary();
        colombiaColors[1] = trailVisual.getSecondary();
        colombiaColors[2] = trailVisual.getAccent();
        return colombiaColors;
    }

    /** Camerún: rayos quebrados que salen del balón y cambian cada ~60 ms. */
    private void drawBallBolts(Graphics2D g2, float x, float y, float radius) {
        int bucket = (int) (System.nanoTime() / 60_000_000L);
        for (int b = 0; b < 3; b++) {
            int seed = bucket * 41 + b * 5;
            double angle = FxPalette.hash(seed) * 2 * Math.PI;
            float dx = (float) Math.cos(angle);
            float dy = (float) Math.sin(angle);
            AuraPainter.jaggedLine(path, x + dx * radius * 0.8f, y + dy * radius * 0.8f, dx, dy, radius * 1.6f, 4, seed);
            g2.setStroke(BOLT_GLOW);
            g2.setColor(FxPalette.alpha(trailVisual.getSecondary(), 210));
            g2.draw(path);
            g2.setStroke(BOLT_CORE);
            g2.setColor(trailVisual.getPrimary());
            g2.draw(path);
        }
    }

    // ---------- Golpes ----------

    private void detectHit(HeadSoccer domain) {
        int sequence = domain.getLastHitSequence();
        if (sequence < lastHitSequence) {
            lastHitSequence = sequence; // partido nuevo
        }
        if (sequence == lastHitSequence) {
            return;
        }
        lastHitSequence = sequence;
        int target = domain.getLastHitTargetId();
        if (target < 1 || target > 2) {
            return;
        }
        String kind = domain.getLastHitKind();
        boolean powerShot = HeadSoccer.HIT_POWER_SHOT.equals(kind);
        Color color = KICK_COLOR;
        if (powerShot) {
            PowerVisual shooter = PowerVisual.byCountry(domain.getPlayerCountry(target == 1 ? 2 : 1));
            color = shooter != null ? readable(shooter) : Theme.POWER;
        } else if (HeadSoccer.HIT_BURN.equals(kind)) {
            color = BURN_COLOR;
        }
        Rectangle body = domain.getPlayerBounds(target);
        int slot = nextNumber;
        nextNumber = (nextNumber + 1) % MAX_NUMBERS;
        numberX[slot] = (float) body.getCenterX();
        numberY[slot] = body.y - 6;
        numberAge[slot] = 0;
        numberText[slot] = "-" + domain.getLastHitDamage();
        numberColor[slot] = color;
        numberBig[slot] = powerShot;
        flashAge[target] = 0;
        flashColor[target] = HeadSoccer.HIT_BURN.equals(kind) ? Color.RED : color;
        if (powerShot) {
            shakeAge = 0;
            for (int i = 0; i < 10; i++) {
                double angle = i * Math.PI / 5;
                particles.spawn(ParticleSystem.Type.SPARK, (float) body.getCenterX(), (float) body.getCenterY(),
                        (float) Math.cos(angle) * 220, (float) Math.sin(angle) * 220 - 80, 0.4f, 2, color);
            }
        }
    }

    /**
     * @return el color del país que mejor se lee sobre el estadio: el principal, salvo que sea muy
     *         oscuro (azul marino de Estados Unidos, azul de Corea), en cuyo caso el secundario
     */
    private static Color readable(PowerVisual visual) {
        Color primary = visual.getPrimary();
        double luminance = (0.299 * primary.getRed() + 0.587 * primary.getGreen() + 0.114 * primary.getBlue()) / 255;
        return luminance < 0.4 ? visual.getSecondary() : primary;
    }

    /** @return desplazamiento horizontal de la sacudida (0 si no hay) */
    double shakeX() {
        return shakeAge < 0 ? 0 : SHAKE_PIXELS * (1 - shakeAge / SHAKE_TIME) * Math.sin(shakeAge * 95);
    }

    /** @return desplazamiento vertical de la sacudida (0 si no hay) */
    double shakeY() {
        return shakeAge < 0 ? 0 : SHAKE_PIXELS * (1 - shakeAge / SHAKE_TIME) * Math.cos(shakeAge * 77);
    }

    // ---------- Dibujo ----------

    /** Lo que va debajo de los jugadores: el anillo expansivo de la activación. */
    void drawUnderPlayers(Graphics2D g2, HeadSoccer domain) {
        Stroke old = g2.getStroke();
        for (int id = 1; id <= 2; id++) {
            if (ringAge[id] < 0 || activation[id] == null) {
                continue;
            }
            float k = ringAge[id] / RING_TIME;
            Rectangle body = domain.getPlayerBounds(id);
            float r = body.height * (0.5f + 1.3f * k);
            g2.setStroke(RING_STROKE);
            g2.setColor(FxPalette.alpha(activation[id].getPrimary(), Math.round(255 * (1 - k))));
            ellipse.setFrame(body.getCenterX() - r, body.getCenterY() - r, r * 2, r * 2);
            g2.draw(ellipse);
        }
        g2.setStroke(old);
    }

    /** Lo que va encima de todo: partículas, destellos, letreros y números flotantes. */
    void drawOver(Graphics2D g2, HeadSoccer domain) {
        particles.draw(g2);
        for (int id = 1; id <= 2; id++) {
            if (flashAge[id] >= 0) {
                float k = flashAge[id] / FLASH_TIME;
                Rectangle body = domain.getPlayerBounds(id);
                float grow = body.width * 0.25f * k;
                g2.setColor(FxPalette.alpha(flashColor[id], Math.round(170 * (1 - k))));
                ellipse.setFrame(body.x - grow, body.y - grow, body.width + 2 * grow, body.height + 2 * grow);
                g2.fill(ellipse);
            }
        }
        for (int id = 1; id <= 2; id++) {
            if (bannerAge[id] >= 0 && activation[id] != null) {
                drawBanner(g2, domain.getPlayerBounds(id), activation[id], bannerText[id], bannerAge[id]);
            }
        }
        for (int i = 0; i < MAX_NUMBERS; i++) {
            if (numberAge[i] >= 0) {
                drawNumber(g2, i);
            }
        }
    }

    /** Letrero con el ícono y "¡TIRO!" sobre el jugador: entra con un pequeño rebote y se desvanece. */
    private void drawBanner(Graphics2D g2, Rectangle body, PowerVisual visual, String text, float age) {
        float pop = Math.min(1, age / BANNER_POP_TIME);
        float scale = 0.6f + 0.4f * pop + (pop < 1 ? 0 : 0.08f * (float) Math.max(0, Math.sin((age - BANNER_POP_TIME) * 20) * (1 - age / BANNER_TIME)));
        float fade = age > BANNER_TIME - 0.2f ? (BANNER_TIME - age) / 0.2f : 1;
        Graphics2D g = (Graphics2D) g2.create();
        g.setFont(BANNER_FONT);
        FontMetrics metrics = g.getFontMetrics();
        int icon = 22;
        int pad = 6;
        int width = pad + icon + pad + metrics.stringWidth(text) + pad;
        int height = Math.max(icon, metrics.getHeight()) + pad;
        float cx = (float) body.getCenterX();
        float bottom = body.y - 14;
        g.translate(cx, bottom);
        g.scale(scale, scale);
        roundRect.setRoundRect(-width / 2f, -height, width, height, height, height);
        g.setColor(FxPalette.alpha(BANNER_BACK, Math.round(BANNER_BACK.getAlpha() * fade)));
        g.fill(roundRect);
        g.setColor(FxPalette.alpha(visual.getPrimary(), Math.round(255 * fade)));
        g.setStroke(BOLT_CORE);
        g.draw(roundRect);
        BufferedImage iconImage = PowerIcons.icon(visual, icon);
        g.setComposite(java.awt.AlphaComposite.SrcOver.derive(Math.max(0, Math.min(1, fade))));
        g.drawImage(iconImage, Math.round(-width / 2f + pad), Math.round(-height + pad / 2f), null);
        int textX = Math.round(-width / 2f + pad + icon + pad);
        int baseline = Math.round(-height / 2f + metrics.getAscent() / 2f - 1);
        g.setColor(TEXT_SHADOW);
        g.drawString(text, textX + 1, baseline + 1);
        g.setColor(visual.getPrimary());
        g.drawString(text, textX, baseline);
        g.dispose();
    }

    /** Número flotante del daño: sube y se desvanece. */
    private void drawNumber(Graphics2D g2, int i) {
        float k = numberAge[i] / NUMBER_TIME;
        g2.setFont(numberBig[i] ? NUMBER_FONT_BIG : NUMBER_FONT);
        FontMetrics metrics = g2.getFontMetrics();
        int x = Math.round(numberX[i] - metrics.stringWidth(numberText[i]) / 2f);
        int y = Math.round(numberY[i] - NUMBER_RISE * k);
        int alpha = Math.round(255 * (1 - k * k));
        g2.setColor(FxPalette.alpha(TEXT_SHADOW, alpha));
        g2.drawString(numberText[i], x + 2, y + 2);
        g2.setColor(FxPalette.alpha(numberColor[i], alpha));
        g2.drawString(numberText[i], x, y);
    }

    private void fillCircle(Graphics2D g2, float x, float y, float r, Color color) {
        g2.setColor(color);
        ellipse.setFrame(x - r, y - r, r * 2, r * 2);
        g2.fill(ellipse);
    }

    /** @return cuántas partículas hay (para pruebas y diagnóstico) */
    int particleCount() {
        return particles.size();
    }
}
