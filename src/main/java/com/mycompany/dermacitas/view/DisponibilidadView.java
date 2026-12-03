package com.mycompany.dermacitas.view;

import com.mycompany.dermacitas.controller.CitaController;
import com.mycompany.dermacitas.model.HorarioDisponible;
import com.mycompany.dermacitas.model.Usuario;
import com.mycompany.dermacitas.view.components.Card;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import com.toedter.calendar.JDateChooser;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

/**
 * Availability screen for CU-09; does not expose patient identities.
 *
 * <p>
 * A filter card (date + service) drives a results card that renders each
 * availability block with a semantic availability pill.
 * </p>
 */
public class DisponibilidadView extends JPanel {
    private final Usuario usuario;
    private final CitaController controller = new CitaController();
    private final JDateChooser date = SwingStyle.dateChooser(LocalDate.now().plusDays(1));
    private final JComboBox<Choice> service = new JComboBox<>();
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[] { "Dermatólogo", "Consultorio", "Hora", "Estado" }, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(tableModel);
    private final JLabel summary = SwingStyle.caption(" ");

    /** Builds the availability screen. */
    public DisponibilidadView(Usuario usuario) {
        super(new BorderLayout(0, SwingStyle.GAP));
        this.usuario = usuario;
        add(SwingStyle.pageHeader("Disponibilidad",
                "Consulte los bloques libres por fecha y servicio."),
                BorderLayout.NORTH);
        add(filterCard(), BorderLayout.CENTER);

        cargarServicios();
        // The grid starts empty: run the mapped CU-09 query once the service
        // list exists, as the mockup of Fig. 22 shows the blocks immediately.
        // The initial load stays silent so it does not interrupt the user.
        cargar(false);
        SwingStyle.apply(this);
    }

    private Card filterCard() {
        Card card = new Card();
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEADING, 10, 0));
        filters.setOpaque(false);
        filters.add(new JLabel("Fecha"));
        filters.add(date);
        filters.add(new JLabel("Servicio"));
        filters.add(service);
        JButton search = SwingStyle.primaryButton("Consultar disponibilidad");
        search.addActionListener(event -> cargar(true));
        filters.add(search);

        JPanel head = new JPanel(new BorderLayout(12, 0));
        head.setOpaque(false);
        head.add(SwingStyle.sectionTitle("Bloques de atención"), BorderLayout.WEST);
        head.add(filters, BorderLayout.EAST);

        card.add(head, BorderLayout.NORTH);
        card.add(SwingStyle.scroll(table), BorderLayout.CENTER);

        summary.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
        card.add(summary, BorderLayout.SOUTH);
        return card;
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
            int free = 0;
            for (HorarioDisponible block : blocks) {
                tableModel.addRow(new Object[] {
                        "Derm. " + block.idDermatologo(), "Cons. " + block.idConsultorio(),
                        block.horaInicio(),
                        block.disponible() ? "Disponible" : "Ocupado"
                });
                if (block.disponible()) {
                    free++;
                }
            }
            summary.setText(blocks.size() + " bloque(s) · " + free + " disponible(s)");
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
