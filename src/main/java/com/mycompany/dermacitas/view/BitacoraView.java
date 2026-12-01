package com.mycompany.dermacitas.view;

import com.mycompany.dermacitas.controller.BitacoraController;
import com.mycompany.dermacitas.model.RegistroBitacora;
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
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/** Read-only operations log screen for CU-23. */
public class BitacoraView extends JPanel {
    private final Usuario usuario;
    private final BitacoraController controller = new BitacoraController();
    private final JTextField userId = new JTextField(5);
    private final JTextField from = new JTextField(10);
    private final JTextField to = new JTextField(10);
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[]{"ID", "Usuario", "Fecha/hora", "Acción", "Entidad",
                "Registro", "Detalle"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    public BitacoraView(Usuario usuario) {
        super(new BorderLayout(8, 8));
        this.usuario = usuario;
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEADING));
        filters.add(new JLabel("Usuario ID"));
        filters.add(userId);
        filters.add(new JLabel("Desde"));
        filters.add(from);
        filters.add(new JLabel("Hasta"));
        filters.add(to);
        JButton search = new JButton("Consultar");
        search.addActionListener(event -> cargar());
        filters.add(search);
        add(filters, BorderLayout.NORTH);
        add(new JScrollPane(new JTable(tableModel)), BorderLayout.CENTER);
        SwingStyle.placeholder(userId, "ID");
        SwingStyle.placeholder(from, "AAAA-MM-DD");
        SwingStyle.placeholder(to, "AAAA-MM-DD");
        SwingStyle.apply(this);
    }

    private void cargar() {
        try {
            Integer filterUser = userId.getText().isBlank()
                    ? null : Integer.valueOf(userId.getText().trim());
            LocalDate start = from.getText().isBlank()
                    ? null : LocalDate.parse(from.getText().trim());
            LocalDate end = to.getText().isBlank()
                    ? null : LocalDate.parse(to.getText().trim());
            List<RegistroBitacora> entries = controller.consultar(
                    usuario, filterUser, start, end);
            tableModel.setRowCount(0);
            for (RegistroBitacora entry : entries) {
                tableModel.addRow(new Object[]{
                    entry.id(), entry.usuario(), entry.fechaHora(), entry.accion(),
                    entry.entidad(), entry.registroAfectado(), entry.detalle()
                });
            }
        } catch (IllegalArgumentException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage(),
                    "Validación", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException exception) {
            JOptionPane.showMessageDialog(this,
                    "No fue posible consultar la bitácora.",
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
