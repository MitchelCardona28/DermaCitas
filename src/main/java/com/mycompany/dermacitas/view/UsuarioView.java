package com.mycompany.dermacitas.view;

import com.mycompany.dermacitas.controller.UsuarioController;
import com.mycompany.dermacitas.model.Persona;
import com.mycompany.dermacitas.model.Usuario;
import com.mycompany.dermacitas.model.UsuarioResumen;
import com.mycompany.dermacitas.security.Role;
import com.mycompany.dermacitas.util.TemporaryPasswordGenerator;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.sql.SQLException;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/** User administration view for CU-03. */
public class UsuarioView extends JPanel {
    private final Usuario usuario;
    private final UsuarioController controller = new UsuarioController();
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[]{"ID", "Usuario", "Rol", "Nombres", "Apellidos", "Estado"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(tableModel);

    public UsuarioView(Usuario usuario) {
        super(new BorderLayout(8, 8));
        this.usuario = usuario;
        add(new JLabel("Gestión de cuentas de Recepción y Auditoría"), BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(buildControls(), BorderLayout.SOUTH);
        cargar();
    }

    private JPanel buildControls() {
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEADING));
        JButton create = new JButton("Crear cuenta");
        create.addActionListener(event -> createAccount());
        JButton toggle = new JButton("Activar / desactivar");
        toggle.addActionListener(event -> toggleAccount());
        JButton edit = new JButton("Editar cuenta");
        edit.addActionListener(event -> editAccount());
        JButton refresh = new JButton("Actualizar");
        refresh.addActionListener(event -> cargar());
        controls.add(create);
        controls.add(toggle);
        controls.add(edit);
        controls.add(refresh);
        return controls;
    }

    private void createAccount() {
        JTextField document = new JTextField();
        JTextField names = new JTextField();
        JTextField surnames = new JTextField();
        JTextField username = new JTextField();
        JComboBox<String> role = new JComboBox<>(new String[]{"Recepcionista", "Auditor"});
        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        form.add(new JLabel("Documento CC"));
        form.add(document);
        form.add(new JLabel("Nombres"));
        form.add(names);
        form.add(new JLabel("Apellidos"));
        form.add(surnames);
        form.add(new JLabel("Usuario"));
        form.add(username);
        form.add(new JLabel("Rol"));
        form.add(role);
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
                new String[]{"Recepcionista", "Auditor"});
        role.setSelectedItem(tableModel.getValueAt(row, 2));
        JTextField names = new JTextField(
                (String) tableModel.getValueAt(row, 3));
        JTextField surnames = new JTextField(
                (String) tableModel.getValueAt(row, 4));
        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        form.add(new JLabel("Usuario"));
        form.add(username);
        form.add(new JLabel("Rol"));
        form.add(role);
        form.add(new JLabel("Nombres"));
        form.add(names);
        form.add(new JLabel("Apellidos"));
        form.add(surnames);
        if (JOptionPane.showConfirmDialog(this, form,
                "Editar cuenta", JOptionPane.OK_CANCEL_OPTION)
                != JOptionPane.OK_OPTION) {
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
                tableModel.addRow(new Object[]{
                    account.id(), account.nombreUsuario(), account.rol(),
                    account.nombres(), account.apellidos(), account.estado()
                });
            }
        } catch (SQLException | SecurityException exception) {
            JOptionPane.showMessageDialog(this,
                    "No fue posible consultar las cuentas de personal.",
                    "Error de conexión", JOptionPane.ERROR_MESSAGE);
        }
    }
}
