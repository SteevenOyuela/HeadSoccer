package presentation;

import domain.HeadSoccer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;

/**
 * Dibuja el balón según su tipo: el clásico blanco con pentágonos, el de baloncesto naranja con
 * sus costuras o la bomba negra con mecha, que parpadea en rojo y muestra la cuenta cuando está
 * por explotar. Gira según lo que avanza, como si rodara.
 */
public class BallSprite {

    // Colores de la escena de juego (vivos, fuera de la paleta corporativa).
    private static final Color SOCCER_LIGHT = Color.WHITE;
    private static final Color SOCCER_SHADOW = new Color(0xCBD5E1);
    private static final Color SOCCER_PATCH = new Color(0x111827);
    private static final Color BASKET_LIGHT = new Color(0xFDBA74);
    private static final Color BASKET_BASE = new Color(0xEA580C);
    private static final Color BASKET_SHADOW = new Color(0x9A3412);
    private static final Color BASKET_SEAM = new Color(0x1C1917);
    private static final Color BOMB_LIGHT = new Color(0x6B7280);
    private static final Color BOMB_BASE = new Color(0x1F2937);
    private static final Color BOMB_SHADOW = new Color(0x030712);
    private static final Color BOMB_ALERT = new Color(239, 68, 68, 170);
    private static final Color FUSE = new Color(0xA16207);
    private static final Color SPARK = new Color(0xFDE047);
    private static final Color SPARK_CORE = new Color(0xF97316);
    private static final Color POWER_GLOW = new Color(251, 191, 36, 110);
    private static final Color OUTLINE = new Color(0x0F172A);
    private static final Color SHADOW = new Color(0, 0, 0, 60);
    private static final Color COUNTDOWN = Color.WHITE;

    /** Segundos finales en los que la bomba parpadea y muestra la cuenta. */
    private static final float BOMB_WARNING_TIME = 3.0f;

    private int diameter;
    private float rotationAngle;
    private float lastPosX = Float.NaN;

    /** @param diameter tamaño inicial; se ajusta a la caja del dominio con {@link #setDiameter} */
    public BallSprite(int diameter) {
        this.diameter = diameter;
    }

    public void setDiameter(int diameter) {
        this.diameter = diameter;
    }

    /** Olvida la última posición (en cada saque) para que el balón no "gire" al teletransportarse. */
    public void resetRotation() {
        rotationAngle = 0;
        lastPosX = Float.NaN;
    }

    /**
     * Dibuja el balón con su caja en ({@code posX}, {@code posY}).
     * @param ballType       uno de {@link HeadSoccer#BALL_TYPES}
     * @param hasActivePower el balón lleva un poder activo (halo dorado)
     * @param bombTimer      segundos para que explote la bomba, o negativo si no es una bomba
     */
    public void draw(Graphics2D g, float posX, float posY, String ballType, boolean hasActivePower, float bombTimer) {
        updateRotation(posX);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Ellipse2D ball = new Ellipse2D.Float(posX, posY, diameter, diameter);

        g2.setColor(SHADOW);
        g2.fill(new Ellipse2D.Float(posX + diameter * 0.1f, posY + diameter * 0.82f, diameter * 0.8f, diameter * 0.24f));
        if (hasActivePower) {
            float glow = diameter * 0.35f;
            g2.setColor(POWER_GLOW);
            g2.fill(new Ellipse2D.Float(posX - glow, posY - glow, diameter + 2 * glow, diameter + 2 * glow));
        }

        if (HeadSoccer.BALL_BASKET.equals(ballType)) {
            drawBasket(g2, ball);
        } else if (HeadSoccer.BALL_BOMB.equals(ballType)) {
            drawBomb(g2, ball, bombTimer);
        } else {
            drawSoccer(g2, ball);
        }
        g2.dispose();
    }

    /** El ángulo avanza lo que recorre el balón dividido por su radio (rodar sin deslizar). */
    private void updateRotation(float posX) {
        // Un salto grande (el saque tras un gol) no cuenta como rodar.
        if (!Float.isNaN(lastPosX) && diameter > 0 && Math.abs(posX - lastPosX) < diameter * 2) {
            rotationAngle += (posX - lastPosX) / (diameter / 2f);
        }
        lastPosX = posX;
    }

    private void drawSoccer(Graphics2D g2, Ellipse2D ball) {
        fillSphere(g2, ball, SOCCER_LIGHT, SOCCER_LIGHT, SOCCER_SHADOW);
        Shape oldClip = g2.getClip();
        g2.clip(ball);
        float cx = (float) ball.getCenterX();
        float cy = (float) ball.getCenterY();
        float r = diameter / 2f;
        g2.setColor(SOCCER_PATCH);
        g2.fill(pentagon(cx, cy, r * 0.36f, rotationAngle));
        for (int i = 0; i < 5; i++) {
            double a = rotationAngle + i * 2 * Math.PI / 5 - Math.PI / 2;
            float px = (float) (cx + Math.cos(a) * r * 0.95);
            float py = (float) (cy + Math.sin(a) * r * 0.95);
            g2.fill(pentagon(px, py, r * 0.3f, rotationAngle + (float) Math.PI));
        }
        g2.setClip(oldClip);
        outline(g2, ball);
    }

    private void drawBasket(Graphics2D g2, Ellipse2D ball) {
        fillSphere(g2, ball, BASKET_LIGHT, BASKET_BASE, BASKET_SHADOW);
        Shape oldClip = g2.getClip();
        g2.clip(ball);
        Graphics2D seams = (Graphics2D) g2.create();
        seams.rotate(rotationAngle, ball.getCenterX(), ball.getCenterY());
        seams.setColor(BASKET_SEAM);
        seams.setStroke(new BasicStroke(Math.max(1.2f, diameter * 0.05f)));
        float x = (float) ball.getX();
        float y = (float) ball.getY();
        float cx = (float) ball.getCenterX();
        float cy = (float) ball.getCenterY();
        seams.draw(new Line2D.Float(cx, y, cx, y + diameter));
        seams.draw(new Line2D.Float(x, cy, x + diameter, cy));
        seams.draw(new Arc2D.Float(x - diameter * 0.55f, y, diameter, diameter, -60, 120, Arc2D.OPEN));
        seams.draw(new Arc2D.Float(x + diameter * 0.55f, y, diameter, diameter, 120, 120, Arc2D.OPEN));
        seams.dispose();
        g2.setClip(oldClip);
        outline(g2, ball);
    }

    /** Bomba con mecha encendida; en los últimos segundos parpadea cada vez más rápido. */
    private void drawBomb(Graphics2D g2, Ellipse2D ball, float bombTimer) {
        fillSphere(g2, ball, BOMB_LIGHT, BOMB_BASE, BOMB_SHADOW);
        boolean warning = bombTimer >= 0 && bombTimer <= BOMB_WARNING_TIME;
        if (warning) {
            double blinkRate = 4 + (BOMB_WARNING_TIME - bombTimer) * 4;
            if (Math.sin(bombTimer * blinkRate * Math.PI) > 0) {
                g2.setColor(BOMB_ALERT);
                g2.fill(ball);
            }
        }
        outline(g2, ball);

        // Mecha: sale de arriba y se curva, con una chispa en la punta.
        float cx = (float) ball.getCenterX();
        float top = (float) ball.getY();
        Path2D fuse = new Path2D.Float();
        fuse.moveTo(cx, top + 2);
        fuse.quadTo(cx + diameter * 0.15f, top - diameter * 0.25f, cx + diameter * 0.35f, top - diameter * 0.2f);
        g2.setColor(FUSE);
        g2.setStroke(new BasicStroke(Math.max(2f, diameter * 0.08f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(fuse);
        if (bombTimer >= 0) {
            float sparkX = cx + diameter * 0.35f;
            float sparkY = top - diameter * 0.2f;
            float spark = diameter * (0.16f + 0.06f * (float) Math.abs(Math.sin(bombTimer * 12)));
            g2.setColor(SPARK);
            g2.fill(new Ellipse2D.Float(sparkX - spark, sparkY - spark, spark * 2, spark * 2));
            g2.setColor(SPARK_CORE);
            g2.fill(new Ellipse2D.Float(sparkX - spark / 2, sparkY - spark / 2, spark, spark));
        }
        if (warning) {
            String count = String.valueOf((int) Math.ceil(bombTimer));
            g2.setFont(Theme.BODY_BOLD.deriveFont(Font.BOLD, Math.max(10f, diameter * 0.6f)));
            FontMetrics metrics = g2.getFontMetrics();
            g2.setColor(COUNTDOWN);
            g2.drawString(count, cx - metrics.stringWidth(count) / 2f,
                    (float) ball.getCenterY() + metrics.getAscent() / 2.8f);
        }
    }

    /** Esfera con relieve: luz arriba a la izquierda. */
    private void fillSphere(Graphics2D g2, Ellipse2D ball, Color light, Color base, Color shadow) {
        Point2D focus = new Point2D.Float((float) (ball.getX() + diameter * 0.32), (float) (ball.getY() + diameter * 0.28));
        g2.setPaint(new RadialGradientPaint(focus, diameter * 0.8f, new float[] { 0f, 0.5f, 1f },
                new Color[] { light, base, shadow }));
        g2.fill(ball);
    }

    private void outline(Graphics2D g2, Ellipse2D ball) {
        g2.setColor(OUTLINE);
        g2.setStroke(new BasicStroke(Math.max(1.2f, diameter * 0.06f)));
        g2.draw(ball);
    }

    private static Shape pentagon(float cx, float cy, float radius, float angle) {
        Path2D path = new Path2D.Float();
        for (int i = 0; i < 5; i++) {
            double a = angle + i * 2 * Math.PI / 5 - Math.PI / 2;
            float x = (float) (cx + Math.cos(a) * radius);
            float y = (float) (cy + Math.sin(a) * radius);
            if (i == 0) {
                path.moveTo(x, y);
            } else {
                path.lineTo(x, y);
            }
        }
        path.closePath();
        return path;
    }

    public int getDiameter() {
        return diameter;
    }

    public float getRotationAngle() {
        return rotationAngle;
    }
}
