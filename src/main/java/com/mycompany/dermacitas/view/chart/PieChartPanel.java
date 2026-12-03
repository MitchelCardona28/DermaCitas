package com.mycompany.dermacitas.view.chart;

import com.mycompany.dermacitas.view.SwingStyle;
import java.awt.BasicStroke;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.text.DecimalFormat;
import java.util.List;

/**
 * Donut/pie chart used for state distribution in reports (Fig. 26).
 *
 * <p>
 * Draws each slice from the piece list with a thin surface-colored gap to
 * separate segments, plus a legend on the right side for readability.
 * </p>
 */
public class PieChartPanel extends ChartPanel {

    private static final DecimalFormat PERCENT = new DecimalFormat("0%");

    @Override
    protected void drawChart(Graphics2D g2) {
        List<Point> points = data();
        double total = totalValue();
        // Reserve about half the width for the legend; the donut never takes
        // the whole canvas so the labels stay readable in narrow cards.
        int maxDiameter = Math.min(getHeight() - 24,
                Math.max(60, (int) (getWidth() * 0.46)));
        int size = Math.max(60, maxDiameter);
        int x = 12;
        int y = (getHeight() - size) / 2;
        double start = 90;

        g2.setStroke(new BasicStroke(2f));
        for (Point point : points) {
            double extent = 360 * (Math.max(0, point.value()) / total);
            g2.setColor(point.color());
            g2.fill(new Arc2D.Double(x, y, size, size, start, -extent, Arc2D.PIE));
            g2.setColor(SwingStyle.SURFACE);
            g2.draw(new Arc2D.Double(x, y, size, size, start, -extent, Arc2D.PIE));
            start -= extent;
        }

        int hole = (int) (size * 0.55);
        g2.setColor(SwingStyle.SURFACE);
        g2.fill(new Ellipse2D.Double(x + (size - hole) / 2.0,
                y + (size - hole) / 2.0, hole, hole));

        g2.setColor(SwingStyle.TEXT);
        g2.setFont(SwingStyle.H2);
        String totalText = new DecimalFormat("#,##0").format(total);
        FontMetrics metrics = g2.getFontMetrics();
        g2.drawString(totalText, x + (size - metrics.stringWidth(totalText)) / 2,
                y + size / 2 + metrics.getAscent() / 2 - 4);
        g2.setColor(SwingStyle.TEXT_MUTED);
        g2.setFont(SwingStyle.SMALL);
        String caption = "Total";
        metrics = g2.getFontMetrics();
        g2.drawString(caption, x + (size - metrics.stringWidth(caption)) / 2,
                y + size / 2 + metrics.getAscent() / 2 + 14);

        drawLegend(g2, points, total, x + size + 18,
                Math.max(4, (getHeight() - points.size() * LEGEND_LINE) / 2),
                getWidth() - (x + size + 18) - 10);
    }

    private static final int LEGEND_LINE = 40;

    private void drawLegend(Graphics2D g2, List<Point> points, double total,
            int legendX, int legendY, int legendWidth) {
        g2.setFont(SwingStyle.SMALL);
        int top = Math.max(4, legendY);
        for (int i = 0; i < points.size(); i++) {
            Point point = points.get(i);
            int y = top + i * LEGEND_LINE;
            if (y > getHeight() - 20) {
                break;
            }
            g2.setColor(point.color());
            g2.fillRoundRect(legendX, y + 3, 10, 10, 4, 4);

            // Name on the first line, figures underneath: the label keeps its
            // full width and is only truncated when the card is very narrow.
            g2.setColor(SwingStyle.TEXT);
            g2.setFont(SwingStyle.SMALL);
            String label = titleCase(point.label() == null ? "" : point.label());
            g2.drawString(fit(g2, label, legendWidth - 18), legendX + 16, y + 12);

            g2.setColor(SwingStyle.TEXT_MUTED);
            g2.setFont(SwingStyle.SMALL);
            String figures = new DecimalFormat("#,##0").format(point.value())
                    + "  ·  " + PERCENT.format(total <= 0 ? 0 : point.value() / total);
            g2.drawString(figures, legendX + 16, y + 28);
        }
    }

    private static String titleCase(String value) {
        if (value.isEmpty()) {
            return value;
        }
        // "NO_ASISTIDA" becomes "No asistida" and "PROGRAMADA" becomes
        // "Programada", which reads better and fits the legend column.
        String normalized = value.replace('_', ' ').toLowerCase(java.util.Locale.ROOT);
        return Character.toUpperCase(normalized.charAt(0)) + normalized.substring(1);
    }

    private static String fit(Graphics2D g2, String text, int width) {
        FontMetrics metrics = g2.getFontMetrics();
        if (metrics.stringWidth(text) <= width) {
            return text;
        }
        StringBuilder trimmed = new StringBuilder();
        for (char character : text.toCharArray()) {
            if (metrics.stringWidth(trimmed.toString() + character + "…") > width) {
                break;
            }
            trimmed.append(character);
        }
        return trimmed + "…";
    }
}
