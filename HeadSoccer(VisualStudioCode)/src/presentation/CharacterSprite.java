package presentation;

import domain.HeadSoccer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.text.Normalizer;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Dibuja a un jugador al estilo emoji: cabeza esférica con relieve (degradado radial, brillo y
 * contorno), banda con los colores de su país y un guayo con el color del jugador. Mira hacia
 * donde avanza y parpadea de vez en cuando.
 */
public class CharacterSprite {

    // Piel tipo emoji: luz, tono base y sombra del degradado radial que da el relieve.
    private static final Color SKIN_LIGHT = new Color(0xFFF3B0);
    private static final Color SKIN_BASE = new Color(0xFACC15);
    private static final Color SKIN_SHADOW = new Color(0xCA8A04);
    private static final Color OUTLINE = new Color(0x713F12);
    private static final Color HIGHLIGHT = new Color(255, 255, 255, 130);
    private static final Color BLUSH = new Color(244, 114, 182, 90);
    private static final Color EYE_WHITE = Color.WHITE;
    private static final Color PUPIL = new Color(0x1C1917);
    private static final Color MOUTH = new Color(0x7C2D12);
    private static final Color TEETH = new Color(0xFFFBEB);
    private static final Color GROUND_SHADOW = new Color(0, 0, 0, 70);
    private static final Color STAR = new Color(0xFDE047);
    private static final Color STUN_TINT = new Color(120, 113, 108, 90);
    private static final Color FROZEN_TINT = new Color(125, 211, 252, 120);
    private static final Color FROZEN_EDGE = new Color(224, 242, 254, 220);

    /** Colores de la banda por país (franjas de arriba hacia abajo). */
    private static final Color[] COLOMBIA = { new Color(0xFCD116), new Color(0x003893), new Color(0xCE1126) };
    private static final Color[] BRASIL = { new Color(0x009C3B), new Color(0xFFDF00), new Color(0x002776) };
    private static final Color[] ARGENTINA = { new Color(0x74ACDF), Color.WHITE, new Color(0x74ACDF) };
    private static final Color[] SPAIN = { new Color(0xAA151B), new Color(0xF1BF00), new Color(0xAA151B) };
    private static final Color[] FRANCE = { new Color(0x0055A4), Color.WHITE, new Color(0xEF4135) };
    private static final Color[] GERMANY = { new Color(0x000000), new Color(0xDD0000), new Color(0xFFCE00) };
    private static final Color[] ITALY = { new Color(0x009246), Color.WHITE, new Color(0xCE2B37) };
    private static final Color[] ENGLAND = { Color.WHITE, new Color(0xCF142B), Color.WHITE };
    private static final Color[] MEXICO = { new Color(0x006847), Color.WHITE, new Color(0xCE1126) };
    private static final Color[] PORTUGAL = { new Color(0x006600), new Color(0xFF0000), new Color(0x990000) };
    private static final Color[] NETHERLANDS = { new Color(0xAE1C28), Color.WHITE, new Color(0x21468B) };
    private static final Color[] BELGIUM = { new Color(0x000000), new Color(0xFAE042), new Color(0xED2939) };
    private static final Color[] URUGUAY = { new Color(0x5CBFEB), Color.WHITE, new Color(0x5CBFEB) };
    private static final Color[] CROATIA = { new Color(0xFF0000), Color.WHITE, new Color(0x171796) };
    private static final Color[] JAPAN = { Color.WHITE, new Color(0xBC002D), Color.WHITE };

    /** Cada cuántos cuadros parpadea y cuántos dura el parpadeo (a 60 FPS: cada 3 s, 0.1 s). */
    private static final int BLINK_PERIOD = 180;
    private static final int BLINK_FRAMES = 6;
    /** Patada: giro del guayo (radianes) y avance de la puntera hacia adelante. */
    private static final double KICK_SWING = 0.6;
    private static final float KICK_REACH = 6f;

    /**
     * Interruptor de dibujo de los jugadores. Mientras sea {@code false}, {@link #draw} no pinta
     * nada (ni en la partida ni en la selección de jugadores), pero todo el código del personaje
     * —incluidas las cintas con los colores de cada país— se conserva. Ponlo en {@code true}
     * para volver a mostrarlos.
     */
    public static final boolean RENDER_ENABLED = false;

    /** Pelo: base oscura y reflejo superior. */
    private static final Color HAIR = new Color(0x2B1B10);
    private static final Color HAIR_LIGHT = new Color(0x4A2E1A);

    private final int playerIndex;
    private int width;
    private int height;
    private boolean facingRight;
    private int animationFrame;

    /**
     * @param playerIndex 1 o 2; el jugador 1 juega a la derecha y empieza mirando a la izquierda,
     *        el 2 juega a la izquierda y empieza mirando a la derecha
     */
    public CharacterSprite(int playerIndex) {
        this.playerIndex = playerIndex;
        this.facingRight = playerIndex == 2;
    }

    public void setFacingRight(boolean facingRight) {
        this.facingRight = facingRight;
    }

    /** Vuelve a la orientación inicial del jugador (hacia la portería rival). */
    public void resetFacing() {
        facingRight = playerIndex == 2;
    }

    /**
     * Dibuja al personaje con su caja de colisión en ({@code posX}, {@code posY}).
     * @param scale tamaño relativo (1.0 normal, 0.5 reducido, 1.5 agrandado)
     */
    public void draw(Graphics2D g, float posX, float posY, String country, float scale,
            boolean isStunned, boolean isFrozen) {
        draw(g, posX, posY, country, scale, isStunned, isFrozen, false);
    }

    /**
     * Igual que el anterior; con {@code isKicking} el guayo se levanta hacia adelante (patada).
     * Con {@code isStunned} la cabeza se oscurece y giran estrellas sobre ella.
     */
    public void draw(Graphics2D g, float posX, float posY, String country, float scale,
            boolean isStunned, boolean isFrozen, boolean isKicking) {
        if (!RENDER_ENABLED) {
            return;
        }
        width = Math.round(HeadSoccer.PLAYER_BASE_WIDTH * scale);
        height = Math.round(HeadSoccer.PLAYER_BASE_HEIGHT * scale);
        animationFrame++;

        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        float diameter = width;
        Ellipse2D head = new Ellipse2D.Float(posX, posY, diameter, diameter);
        int direction = facingRight ? 1 : -1;

        drawGroundShadow(g2, posX, posY);
        if (isKicking) {
            // El guayo gira sobre el tobillo: la puntera sube y avanza hacia donde mira.
            Graphics2D kick = (Graphics2D) g2.create();
            kick.rotate(-direction * KICK_SWING, posX + width / 2f, posY + diameter);
            kick.translate(direction * KICK_REACH * scale, 0);
            drawShoe(kick, posX, posY, diameter, direction, scale);
            kick.dispose();
        } else {
            drawShoe(g2, posX, posY, diameter, direction, scale);
        }
        drawHead(g2, head, scale);
        drawHeadband(g2, head, country);
        drawFace(g2, head, direction, scale);

        if (isStunned) {
            g2.setColor(STUN_TINT);
            g2.fill(head);
            drawStunStars(g2, head);
        }
        if (isFrozen) {
            g2.setColor(FROZEN_TINT);
            g2.fill(head);
            g2.setColor(FROZEN_EDGE);
            g2.setStroke(new BasicStroke(3 * scale));
            g2.draw(head);
        }
        g2.dispose();
    }

    private void drawGroundShadow(Graphics2D g2, float posX, float posY) {
        g2.setColor(GROUND_SHADOW);
        g2.fill(new Ellipse2D.Float(posX + width * 0.1f, posY + height - 5, width * 0.8f, 10));
    }

    /**
     * Guayo en forma de bota bajo la cabeza: talón recto atrás y puntera redondeada hacia donde
     * mira el personaje, en un tono oscuro del color del jugador para separarlo de la cara.
     */
    private void drawShoe(Graphics2D g2, float posX, float posY, float diameter, int direction, float scale) {
        float shoeHeight = height - diameter + 4 * scale;
        float shoeWidth = width * 0.78f;
        float shoeX = posX + (width - shoeWidth) / 2 + direction * width * 0.08f;
        float shoeY = posY + height - shoeHeight;
        float toe = shoeHeight;
        Color base = Theme.BOOT_BLACK;

        Path2D shoe = new Path2D.Float();
        float heelX = direction > 0 ? shoeX : shoeX + shoeWidth;
        float toeX = direction > 0 ? shoeX + shoeWidth : shoeX;
        shoe.moveTo(heelX, shoeY);
        shoe.lineTo(toeX - direction * toe, shoeY);
        shoe.quadTo(toeX, shoeY, toeX, shoeY + shoeHeight * 0.6f);
        shoe.lineTo(toeX, shoeY + shoeHeight);
        shoe.lineTo(heelX, shoeY + shoeHeight);
        shoe.closePath();

        g2.setPaint(new GradientPaint(0, shoeY, Theme.BOOT_BLACK_LIGHT, 0, shoeY + shoeHeight, Theme.BOOT_BLACK));
        g2.fill(shoe);
        // Suela clara
        g2.setColor(Theme.BOOT_SOLE);
        g2.fill(new Rectangle2D.Float(shoeX + 2 * scale, shoeY + shoeHeight - 3 * scale, shoeWidth - 4 * scale, 2 * scale));
        g2.setColor(Theme.BOOT_BLACK);
        g2.setStroke(new BasicStroke(2 * scale, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(shoe);
    }

    /**
     * Cabeza humana con relieve: piel según el jugador, pelo tipo casquete con flequillo,
     * orejas a los lados, brillo especular y contorno. La banda del país se dibuja después
     * en drawHeadband, así que aquí solo se prepara la base.
     */
    private void drawHead(Graphics2D g2, Ellipse2D head, float scale) {
        float d = (float) head.getWidth();
        Color[] skin = playerIndex == 1 ? Theme.SKIN_P1 : Theme.SKIN_P2;

        // --- Orejas (detrás de la cabeza, asoman a los lados) ---
        float earW = d * 0.11f;
        float earH = d * 0.17f;
        float earY = (float) head.getCenterY() - earH * 0.5f;
        g2.setColor(skin[1]);
        g2.fill(new Ellipse2D.Float((float) head.getX() - earW * 0.35f, earY, earW, earH));
        g2.fill(new Ellipse2D.Float((float) head.getX() + d - earW * 0.65f, earY, earW, earH));
        g2.setColor(skin[3]);
        g2.setStroke(new BasicStroke(1.6f * scale, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(new Ellipse2D.Float((float) head.getX() - earW * 0.35f, earY, earW, earH));
        g2.draw(new Ellipse2D.Float((float) head.getX() + d - earW * 0.65f, earY, earW, earH));

        // --- Pelo trasero: casquete que sobresale un poco por encima de la cabeza ---
        Shape oldClip = g2.getClip();
        g2.clip(head);
        g2.setColor(HAIR);
        g2.fill(new Arc2D.Float(
                (float) head.getX() - d * 0.02f, (float) head.getY() - d * 0.06f,
                d * 1.04f, d * 0.95f, 0, 180, Arc2D.PIE));
        g2.setClip(oldClip);

        // --- Esfera de la cara con luz arriba a la izquierda ---
        Point2D light = new Point2D.Float((float) head.getX() + d * 0.32f, (float) head.getY() + d * 0.28f);
        g2.setPaint(new RadialGradientPaint(light, d * 0.8f, new float[] { 0f, 0.55f, 1f },
                new Color[] { skin[0], skin[1], skin[2] }));
        g2.fill(head);

        // --- Flequillo: mechones que caen sobre la frente, recortados a la cabeza ---
        g2.clip(head);
        g2.setColor(HAIR);
        g2.fill(new Ellipse2D.Float(
                (float) head.getX() + d * 0.08f, (float) head.getY() + d * 0.02f,
                d * 0.30f, d * 0.20f));
        g2.fill(new Ellipse2D.Float(
                (float) head.getX() + d * 0.34f, (float) head.getY() + d * 0.00f,
                d * 0.26f, d * 0.18f));
        g2.fill(new Ellipse2D.Float(
                (float) head.getX() + d * 0.58f, (float) head.getY() + d * 0.03f,
                d * 0.24f, d * 0.17f));
        // Reflejo del pelo (un tono más claro arriba)
        g2.setColor(HAIR_LIGHT);
        g2.fill(new Ellipse2D.Float(
                (float) head.getX() + d * 0.20f, (float) head.getY() + d * 0.01f,
                d * 0.22f, d * 0.08f));
        g2.setClip(oldClip);

        // --- Contorno de la cabeza con el tono oscuro de la piel ---
        g2.setColor(skin[3]);
        g2.setStroke(new BasicStroke(2.5f * scale));
        g2.draw(head);
    }

    /** Banda en la frente con los colores del país, recortada a la forma de la cabeza. */
    private void drawHeadband(Graphics2D g2, Ellipse2D head, String country) {
        Color[] stripes = countryColors(country);
        float d = (float) head.getWidth();
        float bandTop = (float) head.getY() + d * 0.14f;
        float stripeHeight = d * 0.06f;

        Shape oldClip = g2.getClip();
        g2.clip(head);
        for (int i = 0; i < stripes.length; i++) {
            g2.setColor(stripes[i]);
            g2.fill(new Rectangle2D.Float((float) head.getX(), bandTop + i * stripeHeight, d, stripeHeight + 0.5f));
        }
        g2.setClip(oldClip);
    }

    /** Ojos, cejas, mejillas y boca, desplazados hacia donde mira el personaje. */
    private void drawFace(Graphics2D g2, Ellipse2D head, int direction, float scale) {
        float d = (float) head.getWidth();
        float cx = (float) head.getCenterX() + direction * d * 0.07f;
        float cy = (float) head.getCenterY();
        float eyeW = d * 0.2f;
        float eyeH = d * 0.24f;
        float eyeY = cy - d * 0.08f;
        // El parpadeo cae al final de cada ciclo para que el personaje aparezca con los ojos abiertos.
        boolean blinking = animationFrame % BLINK_PERIOD >= BLINK_PERIOD - BLINK_FRAMES;

        g2.setColor(BLUSH);
        g2.fill(new Ellipse2D.Float(cx - d * 0.36f, cy + d * 0.08f, d * 0.16f, d * 0.1f));
        g2.fill(new Ellipse2D.Float(cx + d * 0.2f, cy + d * 0.08f, d * 0.16f, d * 0.1f));

        g2.setStroke(new BasicStroke(2.2f * scale, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int side = -1; side <= 1; side += 2) {
            float eyeX = cx + side * d * 0.15f - eyeW / 2;
            if (blinking) {
                g2.setColor(OUTLINE);
                g2.draw(new Line2D.Float(eyeX, eyeY + eyeH / 2, eyeX + eyeW, eyeY + eyeH / 2));
            } else {
                Ellipse2D eye = new Ellipse2D.Float(eyeX, eyeY, eyeW, eyeH);
                g2.setColor(EYE_WHITE);
                g2.fill(eye);
                g2.setColor(OUTLINE);
                g2.draw(eye);
                float pupil = eyeW * 0.5f;
                g2.setColor(PUPIL);
                g2.fill(new Ellipse2D.Float(eyeX + (eyeW - pupil) / 2 + direction * eyeW * 0.2f,
                        eyeY + (eyeH - pupil) / 2 + eyeH * 0.08f, pupil, pupil));
            }
            // Ceja con el extremo interior más bajo: gesto decidido.
            g2.setColor(OUTLINE);
            float browY = eyeY - d * 0.05f;
            g2.draw(new Line2D.Float(eyeX, browY + side * d * 0.03f, eyeX + eyeW, browY - side * d * 0.03f));
        }

        Shape mouth = new Arc2D.Float(cx - d * 0.16f, cy + d * 0.06f, d * 0.32f, d * 0.24f, 180, 180, Arc2D.CHORD);
        g2.setColor(MOUTH);
        g2.fill(mouth);
        Shape oldClip = g2.getClip();
        g2.clip(mouth);
        g2.setColor(TEETH);
        g2.fill(new Rectangle2D.Float(cx - d * 0.16f, cy + d * 0.17f, d * 0.32f, d * 0.05f));
        g2.setClip(oldClip);
        g2.setColor(OUTLINE);
        g2.draw(mouth);
    }

    /** Tres estrellas girando sobre la cabeza mientras el personaje está aturdido. */
    private void drawStunStars(Graphics2D g2, Ellipse2D head) {
        float d = (float) head.getWidth();
        double angle = animationFrame * 0.12;
        for (int i = 0; i < 3; i++) {
            double a = angle + i * 2 * Math.PI / 3;
            float sx = (float) (head.getCenterX() + Math.cos(a) * d * 0.45);
            float sy = (float) (head.getY() - d * 0.08 + Math.sin(a) * d * 0.1);
            g2.setColor(STAR);
            g2.fill(star(sx, sy, d * 0.09f));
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

    /** País → franjas de la banda. Es la única lista de países: el selector la lee de aquí. */
    private static final Map<String, Color[]> COUNTRY_COLORS = new LinkedHashMap<>();
    static {
        COUNTRY_COLORS.put("Colombia", COLOMBIA);
        COUNTRY_COLORS.put("Brasil", BRASIL);
        COUNTRY_COLORS.put("Argentina", ARGENTINA);
        COUNTRY_COLORS.put("México", MEXICO);
        COUNTRY_COLORS.put("Portugal", PORTUGAL);
        COUNTRY_COLORS.put("Países Bajos", NETHERLANDS);
        COUNTRY_COLORS.put("Bélgica", BELGIUM);
        COUNTRY_COLORS.put("Uruguay", URUGUAY);
        COUNTRY_COLORS.put("Croacia", CROATIA);
        COUNTRY_COLORS.put("Japón", JAPAN);
        COUNTRY_COLORS.put("España", SPAIN);
        COUNTRY_COLORS.put("Francia", FRANCE);
        COUNTRY_COLORS.put("Alemania", GERMANY);
        COUNTRY_COLORS.put("Italia", ITALY);
        COUNTRY_COLORS.put("Inglaterra", ENGLAND);
    }

    /** Países disponibles, en el orden en que se muestran en el selector. */
    public static final String[] COUNTRIES = COUNTRY_COLORS.keySet().toArray(new String[0]);

    /**
     * Busca las franjas del país sin distinguir mayúsculas ni tildes ("Mexico" = "México").
     * Si el país no está en la lista, usa tonos del color del jugador.
     */
    private Color[] countryColors(String country) {
        String key = normalize(country);
        for (Map.Entry<String, Color[]> entry : COUNTRY_COLORS.entrySet()) {
            if (normalize(entry.getKey()).equals(key)) {
                return entry.getValue();
            }
        }
        Color own = playerIndex == 1 ? Theme.PLAYER_ONE : Theme.PLAYER_TWO;
        return new Color[] { own.brighter(), own, own.darker() };
    }

    private static String normalize(String text) {
        if (text == null) {
            return "";
        }
        String withoutAccents = Normalizer.normalize(text.trim(), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return withoutAccents.toLowerCase(Locale.ROOT);
    }

    public int getPlayerIndex() {
        return playerIndex;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public boolean isFacingRight() {
        return facingRight;
    }

    public int getAnimationFrame() {
        return animationFrame;
    }
}
