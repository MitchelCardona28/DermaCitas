package com.mycompany.dermacitas.view;

import com.mycompany.dermacitas.controller.ReporteController;
import com.mycompany.dermacitas.model.ReporteCitas;
import com.mycompany.dermacitas.model.ReporteInventario;
import com.mycompany.dermacitas.model.Usuario;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/** Aggregated reports screen for CU-21 and CU-22. */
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

    public ReportesView(Usuario usuario) {
        super(new BorderLayout(8, 8));
        this.usuario = usuario;
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEADING));
        filters.add(new JLabel("Desde (AAAA-MM-DD)"));
        filters.add(from);
        filters.add(new JLabel("Hasta"));
        filters.add(to);
        JButton generate = new JButton("Generar reportes");
        generate.addActionListener(event -> cargar());
        filters.add(generate);
        add(filters, BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Ocupación de citas", new JScrollPane(new JTable(appointments)));
        tabs.addTab("Inventario", new JScrollPane(new JTable(inventory)));
        add(tabs, BorderLayout.CENTER);
        SwingStyle.placeholder(from, "AAAA-MM-DD");
        SwingStyle.placeholder(to, "AAAA-MM-DD");
        SwingStyle.apply(this);
    }

    private void cargar() {
        try {
            LocalDate start = LocalDate.parse(from.getText().trim());
            LocalDate end = LocalDate.parse(to.getText().trim());
            appointments.setRowCount(0);
            List<ReporteCitas> appointmentRows = controller.citas(
                    usuario, start, end, null);
            for (ReporteCitas row : appointmentRows) {
                appointments.addRow(new Object[]{
                    row.dermatologo(), row.estado(), row.total()
                });
            }
            inventory.setRowCount(0);
            List<ReporteInventario> inventoryRows = controller.inventario(
                    usuario, start, end);
            for (ReporteInventario row : inventoryRows) {
                inventory.addRow(new Object[]{
                    row.producto(), row.entradas(), row.salidas(), row.stockActual()
                });
            }
        } catch (IllegalArgumentException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage(),
                    "Validación", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException exception) {
            JOptionPane.showMessageDialog(this,
                    "No fue posible generar los reportes. Revise la conexión.",
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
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
