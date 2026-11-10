package presentation;

import domain.HeadSoccer;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.util.Arrays;

/**
 * Dibuja a un jugador con las imágenes de su personaje ({@link CharacterSkin}). La pose sale del
 * estado del dominio, con esta prioridad: aturdido, pateando, en el aire, corriendo (alterna dos
 * imágenes cada {@value #RUN_FRAME_MS} ms) y quieto. Las imágenes miran a la derecha; si el
 * jugador mira a la izquierda se voltean. Conserva la sombra en el suelo, las estrellas de
 * aturdido y el tinte de congelado (solo sobre los píxeles del personaje).
 * <p>Con el poder activo dibuja DETRÁS el aura de su país ({@link AuraPainter}); la de Estados
 * Unidos son dos copias fantasma del propio personaje, que se dibujan aquí.
 * <p>Efectos de los tiros de poder: Empuje → pose de salto y líneas de velocidad; Inconsciente →
 * pose de aturdido, gira lento en el aire y estrellas; Electrocutado → parpadeo azul/blanco y
 * rayos por el contorno; Quemado → parpadeo rojo/naranja y llamitas; Confusión → "?" orbitando
 * la cabeza (ver {@link EffectPainter}). Encogido no necesita nada: la caja ya es más pequeña
 * (el humo al encogerse lo suelta {@link MatchVisuals}).
 */
public class CharacterSprite {

    private static final Color GROUND_SHADOW = new Color(0, 0, 0, 70);
    private static final Color STAR = new Color(0xFDE047);
    private static final Color FROZEN_TINT = new Color(125, 211, 252, 120);
    private static final Color FALLBACK_FILL = new Color(0xCBD5E1);
    private static final Color FALLBACK_BORDER = new Color(0x334155);

    /** Velocidad horizontal (px/s) a partir de la cual el personaje se ve corriendo. */
    private static final float RUN_SPEED_THRESHOLD = 30f;
    /** Duración de cada imagen de la carrera, medida con el reloj real (no por cuadros). */
    private static final long RUN_FRAME_MS = 120;
    private static final long RUN_FRAME_NANOS = RUN_FRAME_MS * 1_000_000L;
    /** Giro de las estrellas de aturdido (radianes por segundo). */
    private static final double STAR_SPIN = 7.2;
    /** Copias fantasma del aura de Estados Unidos: separación (px) y transparencia. */
    private static final float GHOST_OFFSET = 9f;
    private static final Composite GHOST_NEAR = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.5f);
    private static final Composite GHOST_FAR = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.32f);
    /** Giro del personaje inconsciente en el aire (radianes por segundo). */
    private static final double UNCONSCIOUS_SPIN = 2.2;
    /** Parpadeo de los tintes de efecto: cambios de color por segundo. */
    private static final double EFFECT_FLICKER_PER_SECOND = 8.0;
    private static final Color ELECTRIC_BLUE = new Color(59, 130, 246, 150);
    private static final Color ELECTRIC_WHITE = new Color(255, 255, 255, 150);
    private static final Color BURN_RED = new Color(220, 38, 38, 140);
    private static final Color BURN_ORANGE = new Color(249, 115, 22, 140);

    /** Personaje a dibujar; null si el id no tiene imágenes (se dibuja un círculo con el nombre). */
    private final CharacterSkin skin;
    /** Poses ya escaladas al último tamaño dibujado; se rehacen si cambia el tamaño. */
    private final BufferedImage[] scaledFrames = new BufferedImage[CharacterSkin.Pose.values().length];
    private int scaledWidth;
    private int scaledHeight;
    private BufferedImage tintBuffer;

    public CharacterSprite(CharacterSkin skin) {
        this.skin = skin;
    }

    /**
     * Dibuja al personaje dentro de su caja de colisión, que ya viene escalada por el dominio.
     * La imagen cabe en la caja conservando la proporción, centrada en x y con el guayo apoyado
     * en el borde inferior.
     * @param scale      tamaño relativo del personaje (1.0 normal); ajusta las estrellas
     * @param aura       país cuyo aura de poder activo se dibuja detrás; null si no tiene aura
     * @param effectName efecto de tiro de poder que sufre (uno de los {@code HeadSoccer.EFFECT_*});
     *                   null si ninguno
     */
    public void draw(Graphics2D g, Rectangle box, float scale, boolean facingRight, boolean isStunned,
            boolean isFrozen, boolean isKicking, boolean isGrounded, float velocityX, PowerVisual aura,
            String effectName) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        drawGroundShadow(g2, box);

        long now = System.nanoTime();
        boolean unconscious = HeadSoccer.EFFECT_UNCONSCIOUS.equals(effectName);
        CharacterSkin.Pose pose = poseFor(isStunned || unconscious, isKicking, isGrounded, velocityX, now);
        if (!isStunned && HeadSoccer.EFFECT_PUSH.equals(effectName)) {
            // Empujado: va por el aire sin control, con la pose de salto.
            pose = CharacterSkin.Pose.JUMP;
        }
        BufferedImage frame = frameFor(pose);
        Rectangle target = frame != null ? CharacterImages.fit(frame.getWidth(), frame.getHeight(), box, true) : box;
        if (aura != null) {
            // Antes de la imagen: el aura queda detrás y no tapa la cara.
            AuraPainter.draw(g2, aura, target, now);
        }
        EffectPainter.drawBehind(g2, effectName, target, velocityX, now);
        Rectangle headArea;
        if (frame == null) {
            headArea = drawFallback(g2, box);
        } else {
            // Se escala a los píxeles reales del dispositivo (la cancha puede venir agrandada por
            // la ventana maximizada o por la escala de pantalla), así no se ve borroso.
            double deviceScale = deviceScale(g2);
            BufferedImage image = scaledFrame(pose, frame,
                    Math.max(1, (int) Math.round(target.width * deviceScale)),
                    Math.max(1, (int) Math.round(target.height * deviceScale)));
            Color tint = isFrozen ? FROZEN_TINT : effectTint(effectName, now);
            if (tint != null) {
                image = tinted(image, tint);
            }
            if (aura == PowerVisual.UNITED_STATES) {
                drawGhosts(g2, image, target, !facingRight, scale, now);
            }
            if (unconscious && !isGrounded) {
                // Inconsciente en el aire: gira lento sobre su centro.
                Graphics2D spun = (Graphics2D) g2.create();
                spun.rotate(FxPalette.seconds(now) * UNCONSCIOUS_SPIN % (2 * Math.PI),
                        target.getCenterX(), target.getCenterY());
                CharacterImages.draw(spun, image, target, !facingRight);
                spun.dispose();
            } else {
                CharacterImages.draw(g2, image, target, !facingRight);
            }
            headArea = target;
        }
        if (isStunned || unconscious) {
            drawStunStars(g2, headArea, scale);
        }
        EffectPainter.drawFront(g2, effectName, target, headArea, scale, now);
        g2.dispose();
    }

    /**
     * Aura de Estados Unidos: dos copias fantasma translúcidas del personaje, una a cada lado, que
     * oscilan (detrás de la imagen real).
     */
    private static void drawGhosts(Graphics2D g2, BufferedImage image, Rectangle target, boolean mirrored,
            float scale, long nanoTime) {
        double t = FxPalette.seconds(nanoTime);
        Composite old = g2.getComposite();
        for (int side = -1; side <= 1; side += 2) {
            float swing = (float) Math.sin(t * 3.2 + (side > 0 ? 0 : Math.PI));
            int dx = Math.round(side * (GHOST_OFFSET + 6 * swing) * scale);
            int dy = Math.round((float) Math.cos(t * 2.7 + side) * 3 * scale);
            g2.setComposite(side < 0 ? GHOST_NEAR : GHOST_FAR);
            Rectangle ghost = new Rectangle(target.x + dx, target.y + dy, target.width, target.height);
            CharacterImages.draw(g2, image, ghost, mirrored);
        }
        g2.setComposite(old);
    }

    /**
     * @return tinte del efecto en este instante (parpadea alternando dos colores
     *         {@value #EFFECT_FLICKER_PER_SECOND} veces por segundo), o null si el efecto no tiñe
     */
    static Color effectTint(String effectName, long nanoTime) {
        boolean first = (long) (nanoTime / 1e9 * EFFECT_FLICKER_PER_SECOND) % 2 == 0;
        if (HeadSoccer.EFFECT_ELECTROCUTED.equals(effectName)) {
            return first ? ELECTRIC_BLUE : ELECTRIC_WHITE;
        }
        if (HeadSoccer.EFFECT_BURNED.equals(effectName)) {
            return first ? BURN_RED : BURN_ORANGE;
        }
        return null;
    }

    /** @return cuántos píxeles del dispositivo mide un píxel lógico con la transformación actual */
    private static double deviceScale(Graphics2D g2) {
        AffineTransform transform = g2.getTransform();
        double scale = Math.hypot(transform.getScaleX(), transform.getShearY());
        return scale > 0 ? scale : 1;
    }

    /** Pose según el estado del dominio; la carrera alterna sus dos imágenes con el reloj real. */
    static CharacterSkin.Pose poseFor(boolean isStunned, boolean isKicking, boolean isGrounded,
            float velocityX, long nanoTime) {
        if (isStunned) {
            return CharacterSkin.Pose.STUNNED;
        }
        if (isKicking) {
            return CharacterSkin.Pose.KICK;
        }
        if (!isGrounded) {
            return CharacterSkin.Pose.JUMP;
        }
        if (Math.abs(velocityX) > RUN_SPEED_THRESHOLD) {
            return (nanoTime / RUN_FRAME_NANOS) % 2 == 0 ? CharacterSkin.Pose.RUN_1 : CharacterSkin.Pose.RUN_2;
        }
        return CharacterSkin.Pose.IDLE;
    }

    /** @return la imagen de la pose; si falta, la idle; null si no hay imágenes */
    private BufferedImage frameFor(CharacterSkin.Pose pose) {
        if (skin == null) {
            return null;
        }
        BufferedImage[] frames = CharacterImages.frames(skin);
        BufferedImage frame = frames[pose.ordinal()];
        return frame != null ? frame : frames[CharacterSkin.Pose.IDLE.ordinal()];
    }

    private BufferedImage scaledFrame(CharacterSkin.Pose pose, BufferedImage frame, int width, int height) {
        if (width != scaledWidth || height != scaledHeight) {
            Arrays.fill(scaledFrames, null);
            scaledWidth = width;
            scaledHeight = height;
        }
        int index = pose.ordinal();
        if (scaledFrames[index] == null) {
            scaledFrames[index] = CharacterImages.scale(frame, width, height);
        }
        return scaledFrames[index];
    }

    /** Copia la imagen en un búfer y pinta el tinte solo donde hay personaje (SRC_ATOP). */
    private BufferedImage tinted(BufferedImage image, Color tint) {
        if (tintBuffer == null || tintBuffer.getWidth() != image.getWidth()
                || tintBuffer.getHeight() != image.getHeight()) {
            tintBuffer = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_ARGB);
        }
        Graphics2D g2 = tintBuffer.createGraphics();
        g2.setComposite(AlphaComposite.Src);
        g2.drawImage(image, 0, 0, null);
        g2.setComposite(AlphaComposite.SrcAtop);
        g2.setColor(tint);
        g2.fillRect(0, 0, image.getWidth(), image.getHeight());
        g2.dispose();
        return tintBuffer;
    }

    private static void drawGroundShadow(Graphics2D g2, Rectangle box) {
        g2.setColor(GROUND_SHADOW);
        g2.fill(new Ellipse2D.Float(box.x + box.width * 0.1f, box.y + box.height - 5, box.width * 0.8f, 10));
    }

    /** Sin imágenes: un círculo con el nombre del personaje, del ancho de la caja y apoyado abajo. */
    private Rectangle drawFallback(Graphics2D g2, Rectangle box) {
        int diameter = Math.min(box.width, box.height);
        Rectangle circle = new Rectangle(box.x + (box.width - diameter) / 2, box.y + box.height - diameter,
                diameter, diameter);
        g2.setColor(FALLBACK_FILL);
        g2.fillOval(circle.x, circle.y, diameter, diameter);
        g2.setColor(FALLBACK_BORDER);
        g2.drawOval(circle.x, circle.y, diameter, diameter);
        String name = skin != null ? skin.getDisplayName() : "?";
        g2.setFont(Theme.LABEL);
        FontMetrics metrics = g2.getFontMetrics();
        g2.drawString(name, circle.x + (diameter - metrics.stringWidth(name)) / 2,
                circle.y + (diameter + metrics.getAscent()) / 2 - 2);
        return circle;
    }

    /** Tres estrellas girando sobre la cabeza mientras el personaje está aturdido. */
    private static void drawStunStars(Graphics2D g2, Rectangle head, float scale) {
        float d = head.width;
        double angle = System.nanoTime() / 1_000_000_000.0 * STAR_SPIN;
        g2.setColor(STAR);
        for (int i = 0; i < 3; i++) {
            double a = angle + i * 2 * Math.PI / 3;
            float sx = (float) (head.getCenterX() + Math.cos(a) * d * 0.45);
            float sy = (float) (head.y - 6 * scale + Math.sin(a) * d * 0.1);
            g2.fill(star(sx, sy, 5 * scale));
        }
    }

    private static Shape star(float cx, float cy, float radius) {
        Path2D path = new Path2D.Float();
        for (int i = 0; i < 10; i++) {
            double r = i % 2 == 0 ? radius : radius * 0.45;
            double a = -Math.PI / 2 + i * Math.PI / 5;
            float x = (float) (cx + Math.cos(a) * r);
            float y = (float) (cy + Math.sin(a) * r);
            if (i == 0) {
                path.moveTo(x, y);
            } else {
                path.lineTo(x, y);
            }
        }
        path.closePath();
        return path;
    }
}
