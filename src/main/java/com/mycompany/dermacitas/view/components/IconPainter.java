package com.mycompany.dermacitas.view.components;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.Icon;

/**
 * Minimal vector icon set drawn with {@link Graphics2D}.
 *
 * <p>
 * Keeps the sidebar visual without adding an icon dependency; each glyph is
 * a simple stroked path centered in a square canvas so it aligns with text.
 * </p>
 */
public final class IconPainter implements Icon {

    /** Supported glyphs. */
    public enum Glyph {
        HOME, CALENDAR, CLOCK, PATIENT, LOCK, INVENTORY, REPORT, LOG, USER,
        DOCTOR, DOOR, KO
    }

    private final Glyph glyph;
    private final Color color;
    private final int size;
    private final float stroke;

    /** Creates an icon for the given glyph. */
    public IconPainter(Glyph glyph, Color color, int size) {
        this.glyph = glyph;
        this.color = color;
        this.size = size;
        this.stroke = Math.max(1.5f, size / 10f);
    }

    @Override
    public void paintIcon(java.awt.Component component, Graphics graphics,
            int x, int y) {
        Graphics2D g2 = (Graphics2D) graphics.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.translate(x, y);
            float scale = size / 24f;
            g2.scale(scale, scale);
            g2.setColor(color);
            g2.setStroke(new BasicStroke(stroke / scale,
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            draw(g2);
        } finally {
            g2.dispose();
        }
    }

    private void draw(Graphics2D g2) {
        switch (glyph) {
            case HOME -> {
                g2.drawPolyline(new int[] { 3, 12, 21 }, new int[] { 11, 3, 11 }, 3);
                g2.drawRect(5, 11, 14, 10);
                g2.drawRect(10, 15, 4, 6);
            }
            case CALENDAR -> {
                g2.draw(new java.awt.geom.RoundRectangle2D.Float(3, 5, 18, 16, 3, 3));
                g2.drawLine(3, 10, 21, 10);
                g2.drawLine(8, 3, 8, 7);
                g2.drawLine(16, 3, 16, 7);
            }
            case CLOCK -> {
                g2.drawOval(3, 3, 18, 18);
                g2.drawLine(12, 7, 12, 12);
                g2.drawLine(12, 12, 16, 14);
            }
            case PATIENT -> {
                g2.drawOval(8, 3, 8, 8);
                g2.drawArc(4, 13, 16, 12, 0, 180);
            }
            case USER -> {
                g2.drawOval(8, 3, 8, 8);
                g2.drawArc(4, 13, 16, 12, 0, 180);
                g2.drawLine(18, 8, 22, 8);
                g2.drawLine(20, 6, 20, 10);
            }
            case LOCK -> {
                g2.draw(new java.awt.geom.RoundRectangle2D.Float(5, 10, 14, 11, 3, 3));
                g2.drawArc(8, 4, 8, 10, 0, 180);
                g2.drawLine(12, 14, 12, 17);
            }
            case INVENTORY -> {
                g2.draw(new java.awt.geom.RoundRectangle2D.Float(3, 7, 18, 13, 2, 2));
                g2.drawLine(3, 11, 21, 11);
                g2.drawLine(9, 7, 9, 4);
                g2.drawLine(15, 7, 15, 4);
                g2.drawLine(9, 4, 15, 4);
            }
            case REPORT -> {
                g2.drawLine(4, 20, 20, 20);
                g2.drawRect(6, 11, 3, 9);
                g2.drawRect(11, 6, 3, 14);
                g2.drawRect(16, 14, 3, 6);
            }
            case LOG -> {
                g2.draw(new java.awt.geom.RoundRectangle2D.Float(5, 3, 14, 18, 2, 2));
                g2.drawLine(9, 8, 15, 8);
                g2.drawLine(9, 12, 15, 12);
                g2.drawLine(9, 16, 13, 16);
            }
            case DOCTOR -> {
                g2.drawOval(7, 3, 10, 10);
                g2.drawArc(3, 14, 18, 12, 0, 180);
                g2.drawLine(12, 18, 12, 21);
                g2.drawLine(10, 16, 14, 16);
            }
            case DOOR -> {
                g2.drawRect(5, 3, 12, 18);
                g2.drawOval(14, 12, 2, 2);
            }
            case KO -> {
                g2.drawOval(3, 3, 18, 18);
                g2.drawLine(9, 9, 15, 15);
                g2.drawLine(15, 9, 9, 15);
            }
        }
    }

    @Override
    public int getIconWidth() {
        return size;
    }

    @Override
    public int getIconHeight() {
        return size;
    }
}
