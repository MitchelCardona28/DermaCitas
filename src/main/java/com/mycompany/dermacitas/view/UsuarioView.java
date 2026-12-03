package com.mycompany.dermacitas.view;

import com.mycompany.dermacitas.controller.UsuarioController;
import com.mycompany.dermacitas.model.Persona;
import com.mycompany.dermacitas.model.Usuario;
import com.mycompany.dermacitas.model.UsuarioResumen;
import com.mycompany.dermacitas.util.TemporaryPasswordGenerator;
import com.mycompany.dermacitas.view.components.Card;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.sql.SQLException;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/**
 * User administration view for CU-03.
 *
 * <p>
 * Table card with status pills and a toolbar of account actions; forms use
 * the shared two-column grid with muted field labels (RNF-08).
 * </p>
 */
public class UsuarioView extends JPanel {
    private final Usuario usuario;
    private final UsuarioController controller = new UsuarioController();
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[] { "ID", "Usuario", "Rol", "Nombres", "Apellidos", "Estado" }, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final javax.swing.JTable table = new javax.swing.JTable(tableModel);
    private final JLabel summary = SwingStyle.caption(" ");

    /** Builds the user administration screen. */
    public UsuarioView(Usuario usuario) {
        super(new BorderLayout(0, SwingStyle.GAP));
        this.usuario = usuario;
        add(SwingStyle.pageHeader("Cuentas de personal",
                "Cree, edite y desactive cuentas de recepción y auditoría."),
                BorderLayout.NORTH);
        add(tableCard(), BorderLayout.CENTER);
        cargar();
        SwingStyle.apply(this);
    }

    private Card tableCard() {
        Card card = new Card();
        JPanel head = new JPanel(new BorderLayout(12, 0));
        head.setOpaque(false);
        head.add(SwingStyle.sectionTitle("Cuentas"), BorderLayout.WEST);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.TRAILING, 8, 0));
        controls.setOpaque(false);
        JButton create = SwingStyle.primaryButton("Crear cuenta");
        create.addActionListener(event -> createAccount());
        JButton edit = SwingStyle.secondaryButton("Editar");
        edit.addActionListener(event -> editAccount());
        JButton toggle = SwingStyle.dangerButton("Activar / desactivar");
        toggle.addActionListener(event -> toggleAccount());
        JButton refresh = SwingStyle.secondaryButton("Actualizar");
        refresh.addActionListener(event -> cargar());
        controls.add(create);
        controls.add(edit);
        controls.add(toggle);
        controls.add(refresh);
        head.add(controls, BorderLayout.EAST);

        card.add(head, BorderLayout.NORTH);
        card.add(SwingStyle.scroll(table), BorderLayout.CENTER);
        table.getColumnModel().getColumn(5).setCellRenderer(SwingStyle.statusRenderer());

        summary.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
        card.add(summary, BorderLayout.SOUTH);
        return card;
    }

    private void createAccount() {
        JTextField document = new JTextField();
        JTextField names = new JTextField();
        JTextField surnames = new JTextField();
        JTextField username = new JTextField();
        JComboBox<String> role = new JComboBox<>(new String[] { "Recepcionista", "Auditor" });
        SwingStyle.placeholder(document, "Número de cédula");
        SwingStyle.placeholder(names, "Nombres");
        SwingStyle.placeholder(surnames, "Apellidos");
        SwingStyle.placeholder(username, "Nombre de usuario");
        JPanel form = SwingStyle.form();
        int row = 0;
        row = SwingStyle.addField(form, row, "Documento CC", document);
        row = SwingStyle.addField(form, row, "Nombres", names);
        row = SwingStyle.addField(form, row, "Apellidos", surnames);
        row = SwingStyle.addField(form, row, "Usuario", username);
        SwingStyle.addField(form, row, "Rol", role);
        if (JOptionPane.showConfirmDialog(this, form, "Nueva cuenta de personal",
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
            return;
        }
        char[] temporary = TemporaryPasswordGenerator.generate();
        String temporaryText = new String(temporary);
        try {
            Persona person = new Persona(0, "CC", document.getText().trim(),
                    names.getText().trim(), surnames.getText().trim(),
                    null, null, null, null);
            int id = controller.crear(usuario, person, username.getText(),
                    (String) role.getSelectedItem(), temporary);
            JOptionPane.showMessageDialog(this,
                    "Cuenta " + id + " creada. Contraseña temporal:\n" + temporaryText
                            + "\nEntréguela al usuario por el canal definido por la clínica.");
            cargar();
        } catch (SQLException | IllegalArgumentException | SecurityException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage(),
                    "No fue posible crear la cuenta", JOptionPane.WARNING_MESSAGE);
        } finally {
            java.util.Arrays.fill(temporary, '\0');
        }
    }

    private void toggleAccount() {
        int selected = table.getSelectedRow();
        if (selected < 0) {
            JOptionPane.showMessageDialog(this, "Seleccione una cuenta.");
            return;
        }
        int row = table.convertRowIndexToModel(selected);
        int id = (Integer) tableModel.getValueAt(row, 0);
        String current = (String) tableModel.getValueAt(row, 5);
        String next = current.equals("ACTIVO") ? "INACTIVO" : "ACTIVO";
        int confirm = JOptionPane.showConfirmDialog(this,
                "¿Cambiar el estado de la cuenta a " + next + "?",
                "Confirmar", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            controller.cambiarEstado(usuario, id, next);
            cargar();
        } catch (SQLException | IllegalArgumentException | SecurityException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage(),
                    "No fue posible actualizar la cuenta", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void editAccount() {
        int selected = table.getSelectedRow();
        if (selected < 0) {
            JOptionPane.showMessageDialog(this, "Seleccione una cuenta.");
            return;
        }
        int row = table.convertRowIndexToModel(selected);
        int id = (Integer) tableModel.getValueAt(row, 0);
        JTextField username = new JTextField(
                (String) tableModel.getValueAt(row, 1));
        JComboBox<String> role = new JComboBox<>(
                new String[] { "Recepcionista", "Auditor" });
        role.setSelectedItem(tableModel.getValueAt(row, 2));
        JTextField names = new JTextField(
                (String) tableModel.getValueAt(row, 3));
        JTextField surnames = new JTextField(
                (String) tableModel.getValueAt(row, 4));
        JPanel form = SwingStyle.form();
        int rowIndex = 0;
        rowIndex = SwingStyle.addField(form, rowIndex, "Usuario", username);
        rowIndex = SwingStyle.addField(form, rowIndex, "Rol", role);
        rowIndex = SwingStyle.addField(form, rowIndex, "Nombres", names);
        SwingStyle.addField(form, rowIndex, "Apellidos", surnames);
        if (JOptionPane.showConfirmDialog(this, form,
                "Editar cuenta", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            controller.actualizar(usuario, id, username.getText(),
                    (String) role.getSelectedItem(), names.getText(),
                    surnames.getText());
            cargar();
        } catch (SQLException | IllegalArgumentException | SecurityException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage(),
                    "No fue posible actualizar la cuenta", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void cargar() {
        try {
            tableModel.setRowCount(0);
            List<UsuarioResumen> accounts = controller.listar(usuario);
            for (UsuarioResumen account : accounts) {
                tableModel.addRow(new Object[] {
                        account.id(), account.nombreUsuario(), account.rol(),
                        account.nombres(), account.apellidos(), account.estado()
                });
            }
            summary.setText(accounts.size() + " cuenta(s) de personal");
        } catch (SQLException | SecurityException exception) {
            JOptionPane.showMessageDialog(this,
                    "No fue posible consultar las cuentas de personal.",
                    "Error de conexión", JOptionPane.ERROR_MESSAGE);
        }
    }
}
