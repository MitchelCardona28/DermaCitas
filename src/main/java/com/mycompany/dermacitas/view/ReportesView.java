package com.mycompany.dermacitas.view;

import com.mycompany.dermacitas.controller.ReporteController;
import com.mycompany.dermacitas.model.ReporteCitas;
import com.mycompany.dermacitas.model.ReporteInventario;
import com.mycompany.dermacitas.model.Usuario;
import com.mycompany.dermacitas.view.chart.BarChartPanel;
import com.mycompany.dermacitas.view.chart.ChartPanel;
import com.mycompany.dermacitas.view.chart.PieChartPanel;
import com.mycompany.dermacitas.view.components.Card;
import com.mycompany.dermacitas.view.components.KpiTile;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/**
 * Aggregated reports screen for CU-21 and CU-22.
 *
 * <p>
 * Charts-first layout (Fig. 26): each tab combines KPI tiles, a custom
 * bar chart and a pie chart rendered in the application palette, followed by
 * the detail table. Aggregation with no personal data keeps RN-11 satisfied for
 * the Auditor role.
 * </p>
 */
public class ReportesView extends JPanel {
    private final Usuario usuario;
    private final ReporteController controller = new ReporteController();
    private final JTextField from = new JTextField(
            LocalDate.now().withDayOfMonth(1).toString(), 10);
    private final JTextField to = new JTextField(LocalDate.now().toString(), 10);
    private final DefaultTableModel appointments = model(
            "Dermatólogo", "Estado", "Total");
    private final DefaultTableModel inventory = model(
            "Producto", "Entradas", "Salidas", "Stock actual");

    private final BarChartPanel doctorBars = new BarChartPanel(true);
    private final PieChartPanel statePie = new PieChartPanel();
    private final BarChartPanel stockBars = new BarChartPanel(true);
    private final PieChartPanel movementPie = new PieChartPanel();

    private final KpiTile totalAppointments = new KpiTile("Citas",
            SwingStyle.BRAND, "en el periodo");
    private final KpiTile attendedTile = new KpiTile("Atendidas",
            SwingStyle.SUCCESS, "resultado favorable");
    private final KpiTile cancelledTile = new KpiTile("Canceladas",
            SwingStyle.DANGER, "no efectivas");
    private final KpiTile entriesTile = new KpiTile("Entradas",
            SwingStyle.SUCCESS, "unidades recibidas");
    private final KpiTile exitsTile = new KpiTile("Salidas",
            SwingStyle.DANGER, "unidades consumidas");

    /** Builds the reports screen. */
    public ReportesView(Usuario usuario) {
        super(new BorderLayout(0, SwingStyle.GAP));
        this.usuario = usuario;
        JPanel top = new JPanel(new BorderLayout(0, SwingStyle.GAP));
        top.setOpaque(false);
        top.add(SwingStyle.pageHeader("Reportes",
                usuario.getRole() == com.mycompany.dermacitas.security.Role.AUDITOR
                        ? "Indicadores agregados, sin datos personales."
                        : "Ocupación de citas e inventario por periodo (CU-21, CU-22)."),
                BorderLayout.NORTH);
        top.add(filterCard(), BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Ocupación de citas",
                SwingStyle.tabContent(appointmentsReport()));
        tabs.addTab("Inventario", SwingStyle.tabContent(inventoryReport()));
        add(tabs, BorderLayout.CENTER);

        // The report panels must fill the tab: without an opaque background the
        // frame's black canvas shows through the empty area under the cards.
        SwingStyle.apply(this);
    }

    private Card filterCard() {
        Card card = new Card();
        card.setBorder(BorderFactory.createEmptyBorder(14, 20, 14, 20));
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEADING, 10, 0));
        filters.setOpaque(false);
        filters.add(new JLabel("Desde"));
        filters.add(from);
        filters.add(new JLabel("Hasta"));
        filters.add(to);
        JButton generate = SwingStyle.primaryButton("Generar reportes");
        generate.addActionListener(event -> cargar());
        filters.add(generate);
        card.add(filters, BorderLayout.WEST);
        return card;
    }

    private JPanel appointmentsReport() {
        JPanel kpis = new JPanel(new GridLayout(1, 3, SwingStyle.GAP, 0));
        kpis.setOpaque(false);
        kpis.add(totalAppointments);
        kpis.add(attendedTile);
        kpis.add(cancelledTile);

        JPanel charts = new JPanel(new GridLayout(1, 2, SwingStyle.GAP, 0));
        charts.setOpaque(false);
        charts.add(chartCard("Citas por dermatólogo", doctorBars));
        charts.add(chartCard("Distribución por estado", statePie));

        return reportTab(kpis, charts,
                tableCard("Detalle", new JTable(appointments), 1));
    }

    private JPanel inventoryReport() {
        JPanel kpis = new JPanel(new GridLayout(1, 2, SwingStyle.GAP, 0));
        kpis.setOpaque(false);
        kpis.add(entriesTile);
        kpis.add(exitsTile);

        JPanel charts = new JPanel(new GridLayout(1, 2, SwingStyle.GAP, 0));
        charts.setOpaque(false);
        charts.add(chartCard("Stock actual por producto", stockBars));
        charts.add(chartCard("Entradas vs. salidas", movementPie));

        return reportTab(kpis, charts,
                tableCard("Detalle", new JTable(inventory), -1));
    }

    /**
     * Composes a report tab: KPI tiles on top, charts and detail table sharing
     * the remaining height. Charts and table sit side by side so nothing is
     * pushed below the visible area on smaller windows.
     */
    private JPanel reportTab(JPanel kpis, JPanel charts, Card table) {
        JPanel panel = new JPanel(new BorderLayout(0, SwingStyle.GAP));
        // Opaque so the tab area is always painted with the app background,
        // never leaving the window canvas visible under the cards.
        panel.setOpaque(true);
        panel.setBackground(SwingStyle.BACKGROUND);
        panel.add(kpis, BorderLayout.NORTH);
        panel.add(charts, BorderLayout.WEST);
        panel.add(table, BorderLayout.CENTER);
        charts.setPreferredSize(new java.awt.Dimension(620, 0));
        charts.setMinimumSize(new java.awt.Dimension(460, 180));
        table.setBorder(BorderFactory.createEmptyBorder(0, SwingStyle.GAP, 0, 0));
        return panel;
    }

    private Card chartCard(String title, javax.swing.JComponent chart) {
        Card card = new Card();
        card.add(SwingStyle.sectionTitle(title), BorderLayout.NORTH);
        chart.setPreferredSize(new java.awt.Dimension(320, 170));
        // Keep the minimum small enough that charts + KPIs + table fit inside a
        // regular window; otherwise the table would receive zero height. The
        // width must still fit the longest chart heading without clipping.
        chart.setMinimumSize(new java.awt.Dimension(180, 130));
        card.setMinimumSize(new java.awt.Dimension(270, 210));
        card.add(chart, BorderLayout.CENTER);
        return card;
    }

    private Card tableCard(String title, JTable table, int statusColumn) {
        Card card = new Card();
        card.add(SwingStyle.sectionTitle(title), BorderLayout.NORTH);
        card.add(SwingStyle.scroll(table), BorderLayout.CENTER);
        if (statusColumn >= 0 && statusColumn < table.getColumnCount()) {
            table.getColumnModel().getColumn(statusColumn)
                    .setCellRenderer(SwingStyle.statusRenderer());
            table.getColumnModel().getColumn(statusColumn).setPreferredWidth(140);
        }
        // The table reports full row height as preferred size, which would
        // compete with the charts and push itself out of view. Keep a small
        // preferred height: CardLayout gives this card the remaining space.
        card.setPreferredSize(new java.awt.Dimension(360, 120));
        card.setMinimumSize(new java.awt.Dimension(240, 92));
        // Descriptive first column needs the room: names are truncated otherwise.
        if (table.getColumnCount() > 0) {
            table.getColumnModel().getColumn(0).setPreferredWidth(220);
            table.getColumnModel().getColumn(0).setMinWidth(160);
        }
        if (table.getColumnCount() > 1) {
            table.getColumnModel().getColumn(1).setPreferredWidth(130);
        }
        return card;
    }

    private void cargar() {
        try {
            LocalDate start;
            LocalDate end;
            try {
                start = LocalDate.parse(from.getText().trim());
                end = LocalDate.parse(to.getText().trim());
            } catch (java.time.format.DateTimeParseException exception) {
                // A raw DateTimeParseException message is technical and fills a
                // wide dialog with parser output; RNF-08 requires a clear
                // message instead.
                throw new IllegalArgumentException(
                        "Las fechas deben tener el formato AAAA-MM-DD.", exception);
            }

            appointments.setRowCount(0);
            List<ReporteCitas> appointmentRows = controller.citas(
                    usuario, start, end, null);
            Map<String, Double> byDoctor = new LinkedHashMap<>();
            Map<String, Double> byState = new LinkedHashMap<>();
            for (ReporteCitas row : appointmentRows) {
                appointments.addRow(new Object[] {
                        row.dermatologo(), row.estado(), row.total()
                });
                byDoctor.merge(row.dermatologo(), (double) row.total(), Double::sum);
                byState.merge(row.estado(), (double) row.total(), Double::sum);
            }
            doctorBars.setData(toPoints(byDoctor, SwingStyle.BRAND, false));
            statePie.setData(toPoints(byState, SwingStyle.BRAND, true));
            totalAppointments.setValue(format(sum(byState)));
            attendedTile.setValue(format(byState.getOrDefault("ATENDIDA", 0d)));
            cancelledTile.setValue(format(byState.getOrDefault("CANCELADA", 0d)));

            inventory.setRowCount(0);
            List<ReporteInventario> inventoryRows = controller.inventario(
                    usuario, start, end);
            Map<String, Double> stock = new LinkedHashMap<>();
            long entries = 0;
            long exits = 0;
            for (ReporteInventario row : inventoryRows) {
                inventory.addRow(new Object[] {
                        row.producto(), row.entradas(), row.salidas(), row.stockActual()
                });
                stock.put(row.producto(), (double) row.stockActual());
                entries += row.entradas();
                exits += row.salidas();
            }
            stockBars.setData(toPoints(stock, SwingStyle.ACCENT, false));
            List<ChartPanel.Point> movement = new ArrayList<>();
            movement.add(new ChartPanel.Point("Entradas", entries, SwingStyle.SUCCESS));
            movement.add(new ChartPanel.Point("Salidas", exits, SwingStyle.WARNING));
            movementPie.setData(movement);
            entriesTile.setValue(format(entries));
            exitsTile.setValue(format(exits));
        } catch (IllegalArgumentException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage(),
                    "Validación", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException exception) {
            JOptionPane.showMessageDialog(this,
                    "No fue posible generar los reportes. Revise la conexión.",
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static List<ChartPanel.Point> toPoints(Map<String, Double> values,
            java.awt.Color base,
            boolean palette) {
        List<ChartPanel.Point> points = new ArrayList<>();
        int index = 0;
        for (Map.Entry<String, Double> entry : values.entrySet()) {
            java.awt.Color color = palette
                    ? SwingStyle.chartColor(index)
                    : base;
            points.add(new ChartPanel.Point(shortLabel(entry.getKey()),
                    entry.getValue(), color));
            index++;
        }
        return points;
    }

    /**
     * Compacts a dermatologist name to "Nombre Apellido" so bar/legend labels
     * keep their meaning inside the narrow chart columns.
     */
    private static String shortLabel(String value) {
        if (value == null || value.length() <= 18) {
            return value;
        }
        String[] words = value.trim().split("\\s+");
        if (words.length >= 2) {
            String candidate = words[0] + " " + words[words.length - 1];
            if (candidate.length() <= 20) {
                return candidate;
            }
            return words[0] + " " + words[words.length - 1].charAt(0) + ".";
        }
        return value;
    }

    private static double sum(Map<String, Double> values) {
        return values.values().stream().mapToDouble(Double::doubleValue).sum();
    }

    private static String format(double value) {
        return String.format(java.util.Locale.US, "%,.0f", value);
    }

    private static DefaultTableModel model(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }
}
