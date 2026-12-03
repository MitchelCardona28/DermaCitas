package com.mycompany.dermacitas.view;

import com.mycompany.dermacitas.controller.CitaController;
import com.mycompany.dermacitas.controller.PacienteController;
import com.mycompany.dermacitas.model.Cita;
import com.mycompany.dermacitas.model.Persona;
import com.mycompany.dermacitas.model.Usuario;
import com.mycompany.dermacitas.security.Role;
import com.mycompany.dermacitas.view.components.Card;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.sql.SQLException;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/**
 * Reception workbench for CU-15 and RF-17.
 *
 * <p>
 * Single screen that combines document search, patient identity, the
 * appointment history and the check-in action (target: registration in under a
 * minute, RNF-07).
 * </p>
 */
public class RecepcionView extends JPanel {
    private final Usuario usuario;
    private final PacienteController pacienteController = new PacienteController();
    private final CitaController citaController = new CitaController();
    private final JComboBox<String> documentType = new JComboBox<>(new String[] { "CC", "TI", "CE", "PA" });
    private final JTextField documentNumber = new JTextField(18);
    private final JLabel patientLabel = new JLabel("Busque un paciente por documento.");
    private final JLabel patientDetail = SwingStyle.caption(" ");
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[] { "ID", "Pac.", "Derm.", "Serv.", "Cons.",
                    "Fecha", "Hora", "Estado" },
            0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(tableModel);

    /** Builds the reception screen. */
    public RecepcionView(Usuario usuario) {
        super(new BorderLayout(0, SwingStyle.GAP));
        if (usuario.getRole() != Role.ADMINISTRADOR
                && usuario.getRole() != Role.RECEPCIONISTA) {
            throw new SecurityException("Vista exclusiva de recepción");
        }
        this.usuario = usuario;
        add(SwingStyle.pageHeader("Panel de recepción",
                "Busque por documento, registre el ingreso y consulte el historial."),
                BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(0, SwingStyle.GAP));
        body.setOpaque(false);
        body.add(searchCard(), BorderLayout.NORTH);
        body.add(historyCard(), BorderLayout.CENTER);
        add(body, BorderLayout.CENTER);

        SwingStyle.placeholder(documentNumber, "Número de documento");
        SwingStyle.apply(this);
    }

    private Card searchCard() {
        Card card = new Card();
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);

        GridBagConstraints c = new GridBagConstraints();
        c.gridy = 0;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(0, 0, 6, 12);
        form.add(fieldLabel("Tipo"), c);
        c.gridx = 1;
        c.insets = new Insets(0, 0, 6, 20);
        form.add(documentType, c);
        c.gridx = 2;
        c.insets = new Insets(0, 0, 6, 12);
        form.add(fieldLabel("Documento"), c);
        c.gridx = 3;
        c.insets = new Insets(0, 0, 6, 12);
        form.add(documentNumber, c);
        c.gridx = 4;
        c.insets = new Insets(0, 0, 6, 0);
        JButton find = SwingStyle.primaryButton("Buscar");
        find.addActionListener(event -> buscar());
        form.add(find, c);

        patientLabel.setFont(SwingStyle.H2);
        patientLabel.setForeground(SwingStyle.TEXT);
        patientDetail.setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));

        JPanel identity = new JPanel(new BorderLayout());
        identity.setOpaque(false);
        identity.add(patientLabel, BorderLayout.NORTH);
        identity.add(patientDetail, BorderLayout.CENTER);

        JPanel head = new JPanel(new BorderLayout(16, 0));
        head.setOpaque(false);
        head.add(form, BorderLayout.WEST);
        head.add(identity, BorderLayout.CENTER);
        card.add(head, BorderLayout.CENTER);
        return card;
    }

    private Card historyCard() {
        Card card = new Card();
        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(SwingStyle.sectionTitle("Historial de citas"), BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.TRAILING, 8, 0));
        actions.setOpaque(false);
        JButton checkIn = SwingStyle.primaryButton("Registrar ingreso");
        checkIn.addActionListener(event -> registrarIngreso());
        actions.add(checkIn);
        head.add(actions, BorderLayout.EAST);

        card.add(head, BorderLayout.NORTH);
        card.add(SwingStyle.scroll(table), BorderLayout.CENTER);
        int[] widths = {40, 52, 74, 52, 52, 96, 56, 118};
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
            table.getColumnModel().getColumn(i).setMinWidth(36);
        }
        table.getColumnModel().getColumn(7).setCellRenderer(SwingStyle.statusRenderer());
        return card;
    }

    private JLabel fieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(SwingStyle.SMALL_BOLD);
        label.setForeground(SwingStyle.TEXT_MUTED);
        return label;
    }

    private void buscar() {
        String number = documentNumber.getText().trim();
        if (number.isEmpty()) {
            // RNF-08: validate before querying instead of sending an empty
            // document to the controller.
            JOptionPane.showMessageDialog(this, "Ingrese el número de documento.",
                    "Validación", JOptionPane.WARNING_MESSAGE);
            documentNumber.requestFocusInWindow();
            return;
        }
        try {
            Persona persona = pacienteController.consultar(
                    usuario, (String) documentType.getSelectedItem(), number);
            if (persona == null) {
                patientLabel.setText("Paciente no encontrado.");
                patientDetail.setText(" ");
                tableModel.setRowCount(0);
                return;
            }
            patientLabel.setText(persona.nombres() + " " + persona.apellidos());
            patientDetail.setText(persona.tipoDocumento() + " "
                    + persona.numeroDocumento()
                    + (persona.telefono() == null ? "" : "  ·  " + persona.telefono()));
            List<Cita> citas = citaController.historialPaciente(usuario,
                    persona.tipoDocumento(), persona.numeroDocumento());
            tableModel.setRowCount(0);
            for (Cita cita : citas) {
                tableModel.addRow(new Object[] {
                        cita.id(), cita.idPaciente(), cita.idDermatologo(),
                        cita.idServicio(), cita.idConsultorio(), cita.fecha(),
                        cita.horaInicio(), cita.estado()
                });
            }
        } catch (SQLException exception) {
            // RNF-09: a connection failure is reported as such, without
            // closing the window and without leaking the raw SQL message.
            JOptionPane.showMessageDialog(this,
                    "No fue posible consultar al paciente. Verifique la conexión "
                            + "con la base de datos e intente de nuevo.",
                    "Error de conexión", JOptionPane.ERROR_MESSAGE);
        } catch (IllegalArgumentException | SecurityException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage(),
                    "Búsqueda", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void registrarIngreso() {
        int selected = table.getSelectedRow();
        if (selected < 0) {
            JOptionPane.showMessageDialog(this, "Seleccione una cita.");
            return;
        }
        int idCita = (Integer) tableModel.getValueAt(
                table.convertRowIndexToModel(selected), 0);
        if (JOptionPane.showConfirmDialog(this,
                "¿Registrar ingreso para la cita seleccionada?",
                "Confirmar ingreso", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            citaController.registrarIngreso(usuario, idCita);
            JOptionPane.showMessageDialog(this, "Ingreso registrado.");
            buscar();
        } catch (SQLException | IllegalArgumentException | SecurityException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage(),
                    "No fue posible registrar el ingreso", JOptionPane.WARNING_MESSAGE);
        }
    }
}
