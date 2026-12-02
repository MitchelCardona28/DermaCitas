package com.mycompany.dermacitas.view.chart;

import com.mycompany.dermacitas.view.SwingStyle;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;
import java.text.DecimalFormat;
import java.util.List;

/**
 * Styled bar chart for aggregated reports (CU-21, CU-22).
 *
 * <p>
 * Renders horizontal rounded bars with value labels and delicate grid
 * lines, using the application palette by series index.
 * </p>
 */
public class BarChartPanel extends ChartPanel {

    private static final int PADDING = 12;
    private static final int VALUE_WIDTH = 40;
    private static final int MAX_AXIS_WIDTH = 140;
    private static final DecimalFormat NUMBER = new DecimalFormat("#,##0");

    private boolean horizontal = true;

    /** Creates a vertical grouped bar chart. */
    public BarChartPanel() {
    }

    /** Creates a bar chart; {@code horizontal} switches orientation. */
    public BarChartPanel(boolean horizontal) {
        this.horizontal = horizontal;
    }

    @Override
    protected void drawChart(Graphics2D g2) {
        if (horizontal) {
            drawHorizontal(g2);
        } else {
            drawVertical(g2);
        }
    }

    private void drawHorizontal(Graphics2D g2) {
        List<Point> points = data();
        double max = maxValue();
        int available = getHeight() - PADDING * 2;
        // Cap the row height and center the group vertically: spreading two or
        // three rows over a tall card would leave the bars far apart.
        int rowHeight = Math.min(34, Math.max(26,
                available / Math.max(points.size(), 1)));
        int blockHeight = rowHeight * points.size();
        int top = PADDING + Math.max(0, (available - blockHeight) / 2);
        // Label column takes up to 40% of the width (capped), leaving a track
        // plus a right column so the value never overlaps the bar.
        int axisWidth = Math.max(60, Math.min(MAX_AXIS_WIDTH,
                (int) (getWidth() * 0.40)));
        int chartLeft = PADDING + axisWidth;
        int chartWidth = Math.max(40, getWidth() - chartLeft - PADDING - VALUE_WIDTH);

        for (int i = 0; i < points.size(); i++) {
            Point point = points.get(i);
            int barHeight = Math.min(20, Math.max(10, rowHeight - 12));
            int barTop = top + i * rowHeight + (rowHeight - barHeight) / 2;
            int baseline = barTop + (barHeight + g2.getFontMetrics(SwingStyle.SMALL).getAscent()) / 2 - 3;

            g2.setColor(SwingStyle.TEXT_MUTED);
            g2.setFont(SwingStyle.SMALL);
            String label = point.label() == null ? "" : point.label();
            g2.drawString(ellipsize(g2, label, axisWidth - 10), PADDING, baseline);

            // Subtle full-width track to give the bar a readable baseline.
            g2.setColor(new Color(241, 245, 249));
            g2.fill(new RoundRectangle2D.Float(chartLeft, barTop, chartWidth,
                    barHeight, 8, 8));

            double ratio = max <= 0 ? 0 : point.value() / max;
            int barWidth = Math.max(6, (int) Math.round(chartWidth * ratio));
            g2.setColor(point.color());
            g2.fill(new RoundRectangle2D.Float(chartLeft, barTop, barWidth,
                    barHeight, 8, 8));

            g2.setColor(SwingStyle.TEXT);
            g2.setFont(SwingStyle.SMALL_BOLD);
            g2.drawString(NUMBER.format(point.value()),
                    chartLeft + chartWidth + 10, baseline);
        }
    }

    private void drawVertical(Graphics2D g2) {
        List<Point> points = data();
        double max = maxValue();
        int bottom = getHeight() - 28;
        int top = PADDING;
        int left = PADDING + 24;
        int chartWidth = Math.max(40, getWidth() - left - PADDING);
        int chartHeight = bottom - top;
        int slot = chartWidth / Math.max(points.size(), 1);

        g2.setStroke(new BasicStroke(1f));
        for (int line = 0; line <= 4; line++) {
            int y = bottom - chartHeight * line / 4;
            g2.setColor(new Color(236, 241, 245));
            g2.drawLine(left, y, left + chartWidth, y);
            g2.setColor(SwingStyle.TEXT_MUTED);
            g2.setFont(SwingStyle.SMALL);
            g2.drawString(NUMBER.format(max * line / 4), PADDING, y + 4);
        }

        for (int i = 0; i < points.size(); i++) {
            Point point = points.get(i);
            int barWidth = Math.max(10, (int) (slot * 0.55));
            int x = left + i * slot + (slot - barWidth) / 2;
            int height = (int) Math.round(chartHeight * (max <= 0 ? 0
                    : point.value() / max));
            g2.setColor(point.color());
            g2.fill(new RoundRectangle2D.Float(x, bottom - height, barWidth,
                    Math.max(4, height), 8, 8));
            g2.setColor(SwingStyle.TEXT);
            g2.setFont(SwingStyle.SMALL_BOLD);
            String value = NUMBER.format(point.value());
            g2.drawString(value, x + (barWidth - g2.getFontMetrics()
                    .stringWidth(value)) / 2, bottom - height - 6);

            g2.setColor(SwingStyle.TEXT_MUTED);
            g2.setFont(SwingStyle.SMALL);
            String label = ellipsize(g2, point.label() == null ? "" : point.label(),
                    slot - 6);
            int labelWidth = g2.getFontMetrics().stringWidth(label);
            g2.drawString(label, x + (barWidth - labelWidth) / 2, bottom + 18);
        }
    }

    private String ellipsize(Graphics2D g2, String text, int width) {
        FontMetrics metrics = g2.getFontMetrics();
        if (metrics.stringWidth(text) <= width) {
            return text;
        }
        String ellipsis = "…";
        String result = text;
        while (result.length() > 1
                && metrics.stringWidth(result + ellipsis) > width) {
            result = result.substring(0, result.length() - 1);
        }
        return result + ellipsis;
    }

    /** Switches orientation and repaints. */
    public void setHorizontal(boolean horizontal) {
        this.horizontal = horizontal;
        repaint();
    }
}
