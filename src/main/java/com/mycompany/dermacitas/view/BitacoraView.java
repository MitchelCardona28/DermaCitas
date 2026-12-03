package com.mycompany.dermacitas.view;

import com.mycompany.dermacitas.controller.BitacoraController;
import com.mycompany.dermacitas.model.RegistroBitacora;
import com.mycompany.dermacitas.model.Usuario;
import com.mycompany.dermacitas.view.components.Card;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/**
 * Read-only operations log screen for CU-23.
 *
 * <p>
 * Audit-oriented layout: a filter card (user, date range) above a
 * scrollable table with generous row height and monospaced datetime, keeping
 * the log legible for the Auditor role (RNF-12).
 * </p>
 */
public class BitacoraView extends JPanel {
    private final Usuario usuario;
    private final BitacoraController controller = new BitacoraController();
    private final JTextField userId = new JTextField(5);
    private final JTextField from = new JTextField(10);
    private final JTextField to = new JTextField(10);
    private final JLabel summary = SwingStyle.caption(" ");
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[] { "ID", "Usuario", "Fecha/hora", "Acción", "Entidad",
                    "Registro", "Detalle" },
            0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    /** Builds the audit log screen. */
    public BitacoraView(Usuario usuario) {
        super(new BorderLayout(0, SwingStyle.GAP));
        this.usuario = usuario;
        add(SwingStyle.pageHeader("Bitácora de operaciones",
                "Registro de solo inserción de operaciones críticas."),
                BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(0, SwingStyle.GAP));
        body.setOpaque(false);
        body.add(filterCard(), BorderLayout.NORTH);
        body.add(logCard(), BorderLayout.CENTER);
        add(body, BorderLayout.CENTER);

        SwingStyle.placeholder(userId, "ID");
        SwingStyle.placeholder(from, "AAAA-MM-DD");
        SwingStyle.placeholder(to, "AAAA-MM-DD");
        SwingStyle.apply(this);
    }

    private Card filterCard() {
        Card card = new Card();
        card.setBorder(BorderFactory.createEmptyBorder(14, 20, 14, 20));
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEADING, 10, 0));
        filters.setOpaque(false);
        filters.add(new JLabel("Usuario ID"));
        filters.add(userId);
        filters.add(new JLabel("Desde"));
        filters.add(from);
        filters.add(new JLabel("Hasta"));
        filters.add(to);
        JButton search = SwingStyle.primaryButton("Consultar");
        search.addActionListener(event -> cargar());
        filters.add(search);
        card.add(filters, BorderLayout.WEST);
        return card;
    }

    private Card logCard() {
        Card card = new Card();
        JTable table = new JTable(tableModel);
        card.add(SwingStyle.scroll(table), BorderLayout.CENTER);
        summary.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
        card.add(summary, BorderLayout.SOUTH);
        return card;
    }

    private void cargar() {
        try {
            Integer filterUser = userId.getText().isBlank()
                    ? null
                    : Integer.valueOf(userId.getText().trim());
            LocalDate start = parseOptionalDate(from.getText());
            LocalDate end = parseOptionalDate(to.getText());
            List<RegistroBitacora> entries = controller.consultar(
                    usuario, filterUser, start, end);
            tableModel.setRowCount(0);
            for (RegistroBitacora entry : entries) {
                tableModel.addRow(new Object[] {
                        entry.id(), entry.usuario(), entry.fechaHora(), entry.accion(),
                        entry.entidad(), entry.registroAfectado(), entry.detalle()
                });
            }
            summary.setText(entries.size() + " registro(s) en la bitácora");
        } catch (IllegalArgumentException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage(),
                    "Validación", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException exception) {
            JOptionPane.showMessageDialog(this,
                    "No fue posible consultar la bitácora.",
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Parses an optional {@code AAAA-MM-DD} filter, translating the technical
     * parser error into a user-facing message (RNF-08).
     *
     * @param text filter text; blank means no filter
     * @return the date or {@code null} when the field is blank
     */
    private static LocalDate parseOptionalDate(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(text.trim());
        } catch (java.time.format.DateTimeParseException exception) {
            throw new IllegalArgumentException(
                    "Las fechas deben tener el formato AAAA-MM-DD.", exception);
        }
    }
}
