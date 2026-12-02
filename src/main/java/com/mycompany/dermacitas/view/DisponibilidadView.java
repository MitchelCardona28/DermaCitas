package com.mycompany.dermacitas.view;

import com.mycompany.dermacitas.controller.CitaController;
import com.mycompany.dermacitas.model.HorarioDisponible;
import com.mycompany.dermacitas.model.Usuario;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import com.toedter.calendar.JDateChooser;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

/** Availability screen for CU-09; does not expose patient identities. */
public class DisponibilidadView extends JPanel {
    private final Usuario usuario;
    private final CitaController controller = new CitaController();
    private final JDateChooser date =
            SwingStyle.dateChooser(LocalDate.now().plusDays(1));
    private final JComboBox<Choice> service = new JComboBox<>();
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[]{"Dermatólogo ID", "Consultorio ID", "Hora", "Estado"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(tableModel);

    public DisponibilidadView(Usuario usuario) {
        super(new BorderLayout(8, 8));
        this.usuario = usuario;
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEADING));
        filters.add(new JLabel("Fecha"));
        filters.add(date);
        filters.add(new JLabel("Servicio"));
        filters.add(service);
        JButton search = new JButton("Consultar");
        search.addActionListener(event -> cargar(true));
        filters.add(search);
        add(filters, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        cargarServicios();
        // The grid starts empty: run the mapped CU-09 query once the service
        // list exists, as the mockup of Fig. 22 shows the blocks immediately.
        // The initial load stays silent so it does not interrupt the user.
        cargar(false);
        SwingStyle.apply(this);
    }

    private void cargar(boolean notifyEmpty) {
        try {
            LocalDate day = SwingStyle.selectedDate(date);
            Choice selected = (Choice) service.getSelectedItem();
            if (selected == null) {
                if (notifyEmpty) {
                    throw new IllegalArgumentException("Seleccione un servicio activo.");
                }
                return;
            }
            List<HorarioDisponible> blocks = controller.disponibilidad(
                    usuario, day, selected.id());
            tableModel.setRowCount(0);
            for (HorarioDisponible block : blocks) {
                tableModel.addRow(new Object[]{
                    block.idDermatologo(), block.idConsultorio(),
                    block.horaInicio(),
                    block.disponible() ? "Disponible" : "Ocupado"
                });
            }
            if (blocks.isEmpty() && notifyEmpty) {
                JOptionPane.showMessageDialog(this,
                        "No hay horarios configurados para el servicio y la fecha.",
                        "Disponibilidad", JOptionPane.INFORMATION_MESSAGE);
            }
        } catch (IllegalArgumentException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage(),
                    "Validación", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException exception) {
            JOptionPane.showMessageDialog(this,
                    "No fue posible consultar disponibilidad.",
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void cargarServicios() {
        try {
            for (Object[] row : controller.serviciosActivos(usuario)) {
                service.addItem(new Choice((Integer) row[0], (String) row[1]));
            }
        } catch (SQLException | SecurityException exception) {
            JOptionPane.showMessageDialog(this,
                    "No fue posible cargar los servicios activos.",
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private record Choice(int id, String label) {
        @Override
        public String toString() {
            return label;
        }
    }
}
