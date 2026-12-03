package com.mycompany.dermacitas.view.components;

import com.mycompany.dermacitas.view.SwingStyle;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.RoundRectangle2D;
import javax.swing.BorderFactory;
import javax.swing.JPanel;

/**
 * Rounded surface that groups related data (cards, panels, KPIs).
 *
 * <p>
 * Paint is clipped to a rounded rectangle so children never overflow the
 * corners. A subtle shadow and hairline border provide depth without noise.
 * </p>
 */
public class Card extends JPanel {

    private static final int DEFAULT_RADIUS = 14;

    private final int radius;
    private final Color surface;
    private final boolean elevated;

    /** Creates an elevated white card with the default padding. */
    public Card() {
        this(SwingStyle.SURFACE, DEFAULT_RADIUS, true);
    }

    /** Creates a card with an explicit surface, radius and padding. */
    public Card(Color surface, int radius, boolean elevated) {
        super(new java.awt.BorderLayout(SwingStyle.GAP, 12));
        this.surface = surface;
        this.radius = radius;
        this.elevated = elevated;
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
    }

    /** Creates a card that is a clickable navigation target. */
    public static Card interactive() {
        Card card = new Card();
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return card;
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        paintCardSurface(graphics);
        super.paintComponent(graphics);
    }

    /**
     * Clips children to the rounded surface and then draws the border on top.
     * Without the clip, an opaque child (table viewport, panel) would paint over
     * the rounded corners and make the card look like a plain rectangle.
     */
    @Override
    protected void paintChildren(Graphics graphics) {
        Graphics2D g2 = (Graphics2D) graphics.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.clip(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(),
                    radius, radius));
            super.paintChildren(g2);
        } finally {
            g2.dispose();
        }
        paintCardBorder(graphics);
    }

    /** Paints the elevated surface only; call it when overriding paint order. */
    protected final void paintCardSurface(Graphics graphics) {
        Graphics2D g2 = (Graphics2D) graphics.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            Shape shape = new RoundRectangle2D.Float(
                    0, 0, getWidth() - 1f, getHeight() - 1f, radius, radius);
            if (elevated) {
                g2.setComposite(AlphaComposite.getInstance(
                        AlphaComposite.SRC_OVER, 0.06f));
                g2.setColor(new Color(15, 23, 42));
                g2.fill(new RoundRectangle2D.Float(
                        0.5f, 2f, getWidth() - 1f, getHeight() - 1.5f,
                        radius, radius));
                g2.setComposite(AlphaComposite.SrcOver);
            }
            g2.setColor(surface);
            g2.fill(shape);
        } finally {
            g2.dispose();
        }
    }

    /** Paints the hairline border on top of children so it is never erased. */
    private void paintCardBorder(Graphics graphics) {
        Graphics2D g2 = (Graphics2D) graphics.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(SwingStyle.BORDER);
            g2.draw(new RoundRectangle2D.Float(0, 0, getWidth() - 1f,
                    getHeight() - 1f, radius, radius));
        } finally {
            g2.dispose();
        }
    }

    @Override
    public boolean isOpaque() {
        return false;
    }
}
