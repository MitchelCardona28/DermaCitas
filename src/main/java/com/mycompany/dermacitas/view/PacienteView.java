package com.mycompany.dermacitas.view;

import com.mycompany.dermacitas.controller.PacienteController;
import com.mycompany.dermacitas.model.Persona;
import com.mycompany.dermacitas.model.Usuario;
import com.mycompany.dermacitas.security.Role;
import com.mycompany.dermacitas.util.TemporaryPasswordGenerator;
import com.mycompany.dermacitas.view.components.Card;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;

/**
 * Patient registration and personal-data screen for CU-04/CU-05.
 *
 * <p>
 * Two-column responsive layout: registration on the left (Admin/Reception
 * only, RF-05) and lookup/edition on the right (RF-06). The patient role sees
 * only its own contact card (RNF-03).
 * </p>
 */
public class PacienteView extends JPanel {
    private final Usuario usuario;
    private final PacienteController controller = new PacienteController();

    /** Builds the patient screen. */
    public PacienteView(Usuario usuario) {
        super(new BorderLayout(0, SwingStyle.GAP));
        this.usuario = usuario;
        boolean staff = usuario.getRole() == Role.ADMINISTRADOR
                || usuario.getRole() == Role.RECEPCIONISTA;
        add(SwingStyle.pageHeader(
                usuario.getRole() == Role.PACIENTE ? "Mis datos" : "Pacientes",
                usuario.getRole() == Role.PACIENTE
                        ? "Actualice su información de contacto."
                        : "Registre pacientes y consulte sus datos personales."),
                BorderLayout.NORTH);

        JPanel body = new JPanel(new GridLayout(1, staff ? 2 : 1,
                SwingStyle.GAP, SwingStyle.GAP));
        body.setOpaque(false);
        if (staff) {
            body.add(scrollable(registeredCard(buildRegistration())));
        }
        body.add(scrollable(registeredCard(buildLookup())));
        add(body, BorderLayout.CENTER);
        SwingStyle.apply(this);
    }

    private JScrollPane scrollable(Card card) {
        JScrollPane pane = new JScrollPane(card);
        pane.setBorder(BorderFactory.createEmptyBorder());
        pane.setOpaque(false);
        pane.getViewport().setOpaque(false);
        pane.getVerticalScrollBar().setUnitIncrement(16);
        return pane;
    }

    private Card registeredCard(JPanel form) {
        Card card = new Card();
        card.setBorder(BorderFactory.createEmptyBorder(20, 22, 20, 22));
        card.add(form, BorderLayout.NORTH);
        return card;
    }

    private JPanel buildLookup() {
        JPanel column = new JPanel(new BorderLayout(0, 12));
        column.setOpaque(false);
        JPanel heading = new JPanel(new BorderLayout());
        heading.setOpaque(false);
        heading.add(SwingStyle.sectionTitle("Consultar / editar"), BorderLayout.NORTH);
        JLabel caption = SwingStyle.caption(usuario.getRole() == Role.PACIENTE
                ? "Ingrese su documento para cargar sus datos."
                : "Busque por documento para editar el contacto.");
        caption.setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));
        heading.add(caption, BorderLayout.CENTER);

        JComboBox<String> type = new JComboBox<>(new String[] { "CC", "TI", "CE", "PA" });
        JTextField number = new JTextField(16);
        JTextField names = new JTextField(22);
        JTextField surnames = new JTextField(22);
        JTextField phone = new JTextField(16);
        JTextField email = new JTextField(22);
        JTextField address = new JTextField(22);
        SwingStyle.placeholder(number, "Número de documento");
        SwingStyle.placeholder(phone, "Ej. 3001234567");
        SwingStyle.placeholder(email, "correo@dominio.com");
        SwingStyle.placeholder(address, "Dirección de residencia");

        JPanel form = SwingStyle.form();
        int row = 0;
        row = SwingStyle.addField(form, row, "Tipo de documento", type);
        row = SwingStyle.addField(form, row, "Número de documento", number);
        row = SwingStyle.addField(form, row, "Nombres", names);
        row = SwingStyle.addField(form, row, "Apellidos", surnames);
        row = SwingStyle.addField(form, row, "Teléfono", phone);
        row = SwingStyle.addField(form, row, "Correo", email);
        row = SwingStyle.addField(form, row, "Dirección", address);

        JButton search = SwingStyle.secondaryButton("Buscar");
        JButton update = SwingStyle.primaryButton("Guardar contacto");
        SwingStyle.addFullRow(form, row, SwingStyle.actionRow(search, update));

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
                names.setText(orEmpty(person.nombres()));
                surnames.setText(orEmpty(person.apellidos()));
                phone.setText(orEmpty(person.telefono()));
                email.setText(orEmpty(person.correo()));
                address.setText(orEmpty(person.direccion()));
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

        column.add(heading, BorderLayout.NORTH);
        column.add(form, BorderLayout.CENTER);
        return column;
    }

    private JPanel buildRegistration() {
        JPanel column = new JPanel(new BorderLayout(0, 10));
        column.setOpaque(false);
        JPanel heading = new JPanel(new BorderLayout());
        heading.setOpaque(false);
        heading.add(SwingStyle.sectionTitle("Registrar paciente"), BorderLayout.NORTH);
        JLabel caption = SwingStyle.captionBlock(
                "Crea la persona, el paciente y la cuenta con contraseña temporal.", 300);
        caption.setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));
        heading.add(caption, BorderLayout.CENTER);

        JComboBox<String> type = new JComboBox<>(new String[] { "CC", "TI", "CE", "PA" });
        JTextField number = new JTextField(16);
        JTextField names = new JTextField(22);
        JTextField surnames = new JTextField(22);
        JTextField birthDate = new JTextField(14);
        JTextField phone = new JTextField(16);
        JTextField email = new JTextField(22);
        JTextField address = new JTextField(22);
        JTextField username = new JTextField(16);
        SwingStyle.placeholder(number, "Número de documento");
        SwingStyle.placeholder(birthDate, "AAAA-MM-DD");
        SwingStyle.placeholder(phone, "Ej. 3001234567");
        SwingStyle.placeholder(email, "correo@dominio.com");
        SwingStyle.placeholder(address, "Dirección de residencia");
        SwingStyle.placeholder(username, "Nombre de usuario");

        JPanel form = SwingStyle.form();
        int row = 0;
        row = SwingStyle.addField(form, row, "Tipo de documento", type);
        row = SwingStyle.addField(form, row, "Número de documento", number);
        row = SwingStyle.addField(form, row, "Nombres", names);
        row = SwingStyle.addField(form, row, "Apellidos", surnames);
        row = SwingStyle.addField(form, row, "Fecha nacimiento", birthDate);
        row = SwingStyle.addField(form, row, "Teléfono", phone);
        row = SwingStyle.addField(form, row, "Correo", email);
        row = SwingStyle.addField(form, row, "Dirección", address);
        row = SwingStyle.addField(form, row, "Nombre de usuario", username);

        JButton register = SwingStyle.primaryButton("Registrar paciente");
        SwingStyle.addFullRow(form, row, SwingStyle.actionRow(register));
        register.addActionListener(event -> {
            char[] temporaryPassword = TemporaryPasswordGenerator.generate();
            String temporaryText = new String(temporaryPassword);
            try {
                LocalDate birth = birthDate.getText().isBlank()
                        ? null
                        : LocalDate.parse(birthDate.getText().trim());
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

        column.add(heading, BorderLayout.NORTH);
        column.add(form, BorderLayout.CENTER);
        return column;
    }

    private void show(String message, int type) {
        JOptionPane.showMessageDialog(this, message, "DermaCitas", type);
    }

    /**
     * Returns {@code value} or an empty string when it is {@code null}.
     *
     * <p>
     * {@code telefono}, {@code correo} and {@code direccion} are nullable in
     * {@code persona}; {@link JTextField#setText(String)} rejects {@code null},
     * so loading a patient without contact data must not throw.
     * </p>
     *
     * @param value nullable text from the record
     * @return the text or {@code ""}
     */
    private static String orEmpty(String value) {
        return value == null ? "" : value;
    }
}
