package com.mycompany.dermacitas.view.chart;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JComponent;

/**
 * Lightweight {@link Graphics2D} chart base shared by bar and pie charts.
 *
 * <p>
 * Holds the series and delegates drawing to subclasses. Charts are pure
 * Swing components (no external dependency) and repaint immediately when the
 * data is replaced, which keeps the audit reports responsive (RNF-06).
 * </p>
 */
public abstract class ChartPanel extends JComponent {

    /** A single named data point. */
    public record Point(String label, double value, Color color) {
    }

    private List<Point> points = new ArrayList<>();
    private String emptyMessage = "Sin datos para mostrar";

    /** Creates an empty chart. */
    protected ChartPanel() {
        setOpaque(false);
        setPreferredSize(new Dimension(360, 240));
    }

    /** Replaces the chart data and repaints. */
    public void setData(List<Point> data) {
        this.points = data == null ? new ArrayList<>() : new ArrayList<>(data);
        repaint();
    }

    /** Replaces the message shown when there is no data. */
    public void setEmptyMessage(String message) {
        this.emptyMessage = message;
    }

    /** Read-only copy of the current data. */
    protected List<Point> data() {
        return points;
    }

    /** Largest value across the data set. */
    protected double maxValue() {
        double max = 0;
        for (Point point : points) {
            max = Math.max(max, point.value());
        }
        return max;
    }

    /** Sum of all values. */
    protected double totalValue() {
        double total = 0;
        for (Point point : points) {
            total += Math.max(0, point.value());
        }
        return total;
    }

    @Override
    protected final void paintComponent(Graphics graphics) {
        Graphics2D g2 = (Graphics2D) graphics.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            if (points.isEmpty() || totalValue() <= 0) {
                drawEmpty(g2);
            } else {
                drawChart(g2);
            }
        } finally {
            g2.dispose();
        }
    }

    /** Paints the chart with a ready anti-aliased graphics context. */
    protected abstract void drawChart(Graphics2D g2);

    private void drawEmpty(Graphics2D g2) {
        g2.setColor(new Color(148, 163, 184));
        g2.setFont(com.mycompany.dermacitas.view.SwingStyle.SMALL);
        int width = g2.getFontMetrics().stringWidth(emptyMessage);
        g2.drawString(emptyMessage, (getWidth() - width) / 2, getHeight() / 2);
    }
}
