package com.mycompany.dermacitas.view;

import com.mycompany.dermacitas.controller.PacienteController;
import com.mycompany.dermacitas.model.Persona;
import com.mycompany.dermacitas.model.Usuario;
import com.mycompany.dermacitas.security.Role;
import com.mycompany.dermacitas.util.TemporaryPasswordGenerator;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;

/** Patient registration and personal-data screen for CU-04/CU-05. */
public class PacienteView extends JPanel {
    private final Usuario usuario;
    private final PacienteController controller = new PacienteController();

    public PacienteView(Usuario usuario) {
        super(new java.awt.BorderLayout());
        this.usuario = usuario;
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Consultar / editar", buildLookup());
        if (usuario.getRole() == Role.ADMINISTRADOR
                || usuario.getRole() == Role.RECEPCIONISTA) {
            tabs.addTab("Registrar paciente", buildRegistration());
        }
        add(tabs, java.awt.BorderLayout.CENTER);
    }

    private JPanel buildLookup() {
        JPanel panel = new JPanel(new GridBagLayout());
        JComboBox<String> type = new JComboBox<>(new String[]{"CC", "TI", "CE", "PA"});
        JTextField number = new JTextField(18);
        JTextField names = new JTextField(22);
        JTextField surnames = new JTextField(22);
        JTextField phone = new JTextField(18);
        JTextField email = new JTextField(22);
        JTextField address = new JTextField(22);
        JButton search = new JButton("Buscar");
        JButton update = new JButton("Guardar contacto");
        int row = 0;
        row = addField(panel, row, "Tipo de documento", type);
        row = addField(panel, row, "Número de documento", number);
        row = addField(panel, row, "Nombres", names);
        row = addField(panel, row, "Apellidos", surnames);
        row = addField(panel, row, "Teléfono", phone);
        row = addField(panel, row, "Correo", email);
        row = addField(panel, row, "Dirección", address);
        GridBagConstraints c = constraints(1, row++);
        panel.add(search, c);
        c = constraints(1, row);
        panel.add(update, c);

        search.addActionListener(event -> {
            try {
                Persona person = controller.consultar(usuario,
                        (String) type.getSelectedItem(), number.getText().trim());
                if (person == null) {
                    show("No se encontró el paciente.", JOptionPane.INFORMATION_MESSAGE);
                    return;
                }
                type.setSelectedItem(person.tipoDocumento());
                number.setText(person.numeroDocumento());
                names.setText(person.nombres());
                surnames.setText(person.apellidos());
                phone.setText(person.telefono());
                email.setText(person.correo());
                address.setText(person.direccion());
                number.setEditable(usuario.getRole() != Role.PACIENTE);
                names.setEditable(false);
                surnames.setEditable(false);
            } catch (SQLException | IllegalArgumentException | SecurityException exception) {
                show(exception.getMessage(), JOptionPane.WARNING_MESSAGE);
            }
        });
        update.addActionListener(event -> {
            try {
                Persona person = new Persona(0,
                        (String) type.getSelectedItem(), number.getText().trim(),
                        names.getText().trim(), surnames.getText().trim(), null,
                        phone.getText().trim(), email.getText().trim(),
                        address.getText().trim());
                Persona current = controller.consultar(usuario,
                        person.tipoDocumento(), person.numeroDocumento());
                if (current == null) {
                    show("Busque un paciente antes de guardar.", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                controller.actualizarContacto(usuario, new Persona(current.id(),
                        current.tipoDocumento(), current.numeroDocumento(),
                        current.nombres(), current.apellidos(), current.fechaNacimiento(),
                        person.telefono(), person.correo(), person.direccion()));
                show("Datos de contacto actualizados.", JOptionPane.INFORMATION_MESSAGE);
            } catch (SQLException | IllegalArgumentException | SecurityException exception) {
                show(exception.getMessage(), JOptionPane.WARNING_MESSAGE);
            }
        });
        return panel;
    }

    private JPanel buildRegistration() {
        JPanel panel = new JPanel(new GridBagLayout());
        JComboBox<String> type = new JComboBox<>(new String[]{"CC", "TI", "CE", "PA"});
        JTextField number = new JTextField(18);
        JTextField names = new JTextField(22);
        JTextField surnames = new JTextField(22);
        JTextField birthDate = new JTextField(12);
        JTextField phone = new JTextField(18);
        JTextField email = new JTextField(22);
        JTextField address = new JTextField(22);
        JTextField username = new JTextField(18);
        int row = 0;
        row = addField(panel, row, "Tipo de documento", type);
        row = addField(panel, row, "Número de documento", number);
        row = addField(panel, row, "Nombres", names);
        row = addField(panel, row, "Apellidos", surnames);
        row = addField(panel, row, "Fecha nacimiento (AAAA-MM-DD)", birthDate);
        row = addField(panel, row, "Teléfono", phone);
        row = addField(panel, row, "Correo", email);
        row = addField(panel, row, "Dirección", address);
        row = addField(panel, row, "Nombre de usuario", username);
        JButton register = new JButton("Registrar paciente");
        GridBagConstraints c = constraints(1, row);
        panel.add(register, c);
        register.addActionListener(event -> {
            char[] temporaryPassword = TemporaryPasswordGenerator.generate();
            String temporaryText = new String(temporaryPassword);
            try {
                LocalDate birth = birthDate.getText().isBlank()
                        ? null : LocalDate.parse(birthDate.getText().trim());
                Persona person = new Persona(0, (String) type.getSelectedItem(),
                        number.getText().trim(), names.getText().trim(),
                        surnames.getText().trim(), birth, phone.getText().trim(),
                        email.getText().trim(), address.getText().trim());
                int id = controller.registrar(usuario, person,
                        username.getText().trim(), temporaryPassword);
                show("Paciente registrado (ID " + id + "). Entregue esta contraseña temporal "
                        + "al paciente por el canal definido por la clínica:\n"
                        + temporaryText,
                        JOptionPane.INFORMATION_MESSAGE);
            } catch (DateTimeParseException exception) {
                show("La fecha debe tener formato AAAA-MM-DD.",
                        JOptionPane.WARNING_MESSAGE);
            } catch (SQLException | IllegalArgumentException | SecurityException exception) {
                show(exception.getMessage(), JOptionPane.WARNING_MESSAGE);
            } finally {
                java.util.Arrays.fill(temporaryPassword, '\0');
            }
        });
        return panel;
    }

    private int addField(JPanel panel, int row, String label,
                         java.awt.Component field) {
        panel.add(new JLabel(label), constraints(0, row));
        panel.add(field, constraints(1, row));
        return row + 1;
    }

    private GridBagConstraints constraints(int x, int y) {
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = x;
        constraints.gridy = y;
        constraints.insets = new Insets(5, 8, 5, 8);
        constraints.anchor = GridBagConstraints.WEST;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        return constraints;
    }

    private void show(String message, int type) {
        JOptionPane.showMessageDialog(this, message, "DermaCitas", type);
    }
}
