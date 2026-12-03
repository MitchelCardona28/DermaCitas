package com.mycompany.dermacitas.view.components;

import com.mycompany.dermacitas.view.SwingStyle;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JLabel;

/**
 * Small rounded pill used to surface states (Activo, Programada, Alerta...).
 *
 * <p>
 * Sized to its text plus horizontal padding, so it can be dropped directly
 * into table cells, cards or toolbars.
 * </p>
 */
public class Badge extends JLabel {

    private final Color foregroundColor;
    private final Color backgroundColor;

    /** Creates a pill with explicit semantic colors. */
    public Badge(String text, Color foreground, Color background) {
        super(text);
        this.foregroundColor = foreground;
        this.backgroundColor = background;
        setFont(SwingStyle.SMALL_BOLD);
        setForeground(foreground);
        setOpaque(false);
    }

    /** Creates a pill using the standard status palette for the value. */
    public static Badge status(String value) {
        String text = value == null ? "" : value;
        return new Badge(text, SwingStyle.statusColor(text),
                SwingStyle.statusBackground(text));
    }

    @Override
    public Dimension getPreferredSize() {
        FontMetrics metrics = getFontMetrics(getFont());
        Insets insets = getInsets();
        int width = metrics.stringWidth(getText()) + 20 + insets.left + insets.right;
        int height = metrics.getHeight() + 6 + insets.top + insets.bottom;
        return new Dimension(width, Math.max(height, 24));
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g2 = (Graphics2D) graphics.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(backgroundColor);
            int height = getHeight() - 1;
            g2.fill(new RoundRectangle2D.Float(0, 0, getWidth() - 1, height,
                    height, height));
        } finally {
            g2.dispose();
        }
        setForeground(foregroundColor);
        super.paintComponent(graphics);
    }
}
