package com.mycompany.dermacitas.view;

import com.mycompany.dermacitas.controller.CitaController;
import com.mycompany.dermacitas.model.Cita;
import com.mycompany.dermacitas.model.Usuario;
import com.mycompany.dermacitas.security.Role;
import com.mycompany.dermacitas.view.components.Card;
import com.toedter.calendar.JDateChooser;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.sql.SQLException;
import java.text.ParseException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SpinnerDateModel;
import javax.swing.table.DefaultTableModel;

/**
 * Appointment screen for CU-09 to CU-15.
 *
 * <p>
 * Two-column layout: the agenda/history table on the left with a status
 * pill column, and a side card on the right that groups the appointment form
 * and the state transitions permitted to the role (RF-02, RN-06).
 * </p>
 */
public class CitasView extends JPanel {
    private final Usuario usuario;
    private final CitaController controller = new CitaController();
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
    private final JDateChooser dateField = SwingStyle.dateChooser(LocalDate.now());
    private final JTextField patientField = new JTextField(10);
    private final JComboBox<Choice> dermatologistField = new JComboBox<>();
    private final JComboBox<Choice> serviceField = new JComboBox<>();
    private final JComboBox<Choice> officeField = new JComboBox<>();
    private final JSpinner timeField = createTimeSpinner(LocalTime.of(9, 0));
    private final JLabel summary = SwingStyle.caption(" ");

    /** Builds the appointment screen. */
    public CitasView(Usuario usuario) {
        super(new BorderLayout(0, SwingStyle.GAP));
        this.usuario = usuario;
        patientField.putClientProperty("JTextField.placeholderText", "ID del paciente");
        SwingStyle.placeholder(patientField, "ID del paciente");

        add(SwingStyle.pageHeader(titleForRole(), subtitleForRole()),
                BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(SwingStyle.GAP, 0));
        body.setOpaque(false);
        body.add(agendaCard(), BorderLayout.CENTER);
        if (canBook() || usuario.getRole() == Role.DERMATOLOGO) {
            JPanel side = sidePanel();
            // A fixed-width side card must keep its natural height: west/east
            // regions keep their preferred size, so it can never be squeezed.
            side.setPreferredSize(new Dimension(340, side.getPreferredSize().height));
            body.add(side, BorderLayout.EAST);
        }
        add(body, BorderLayout.CENTER);

        // Only roles allowed to book (RF-11) may load the booking catalogs;
        // otherwise the role guard in CitaController rejects the query and the
        // user would see an authorization error just for opening the screen.
        if (canBook()) {
            cargarOpciones();
        }
        cargar();
        SwingStyle.apply(this);
    }

    private boolean canBook() {
        return usuario.getRole() == Role.ADMINISTRADOR
                || usuario.getRole() == Role.RECEPCIONISTA
                || usuario.getRole() == Role.PACIENTE;
    }

    private boolean canManageAgenda() {
        return usuario.getRole() == Role.ADMINISTRADOR
                || usuario.getRole() == Role.RECEPCIONISTA;
    }

    private String titleForRole() {
        return switch (usuario.getRole()) {
            case DERMATOLOGO -> "Agenda diaria del dermatólogo";
            case PACIENTE -> "Mis citas";
            case AUDITOR -> "Disponibilidad y agenda agregada";
            default -> "Agenda de citas";
        };
    }

    private String subtitleForRole() {
        return switch (usuario.getRole()) {
            case DERMATOLOGO -> "Citas del día: registre el resultado de la atención.";
            case PACIENTE -> "Consulte sus citas, agende, reprograme o cancele.";
            case AUDITOR -> "Vista agregada sin datos personales.";
            default -> "Consulte la agenda del día y gestione las citas.";
        };
    }

    /* ------------------------------------------------------------------ */
    /* Layout */
    /* ------------------------------------------------------------------ */

    private Card agendaCard() {
        Card card = new Card();
        JPanel head = new JPanel(new BorderLayout(12, 0));
        head.setOpaque(false);
        head.add(SwingStyle.sectionTitle(usuario.getRole() == Role.PACIENTE
                ? "Historial y próximas citas" : "Agenda"), BorderLayout.WEST);

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.TRAILING, 8, 0));
        filters.setOpaque(false);
        // The patient asks for the complete own history (CU-13), not for one
        // day: a date filter that is silently ignored would mislead the user
        // (RNF-08), so it is only shown to the roles that really filter.
        if (usuario.getRole() != Role.PACIENTE) {
            filters.add(new JLabel("Fecha"));
            dateField.setPreferredSize(new Dimension(130, 34));
            filters.add(dateField);
        }
        JButton refresh = SwingStyle.secondaryButton("Consultar");
        refresh.addActionListener(event -> cargar());
        filters.add(refresh);
        head.add(filters, BorderLayout.EAST);

        card.add(head, BorderLayout.NORTH);
        card.add(SwingStyle.scroll(table), BorderLayout.CENTER);
        // Status pills need room for the longest state (NO_ASISTIDA); the rest
        // of the columns stay compact so the agenda fits without truncation.
        int[] widths = {40, 52, 74, 52, 52, 96, 56, 118};
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
            table.getColumnModel().getColumn(i).setMinWidth(36);
        }
        table.getColumnModel().getColumn(7).setCellRenderer(SwingStyle.statusRenderer());

        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
        footer.add(summary, BorderLayout.WEST);
        card.add(footer, BorderLayout.SOUTH);
        return card;
    }

    private Card sidePanel() {
        Card card = new Card();
        com.mycompany.dermacitas.view.components.ScrollableColumn column =
                new com.mycompany.dermacitas.view.components.ScrollableColumn(null);
        column.setLayout(new BoxLayout(column, BoxLayout.Y_AXIS));

        column.add(SwingStyle.sectionTitle(
                usuario.getRole() == Role.DERMATOLOGO
                        ? "Resultado de atención"
                        : "Nueva cita"));
        column.add(SwingStyle.strut(4));
        column.add(SwingStyle.captionBlock(usuario.getRole() == Role.DERMATOLOGO
                ? "Seleccione una cita y marque el resultado."
                : "Complete los datos para agendar.", 260));
        column.add(SwingStyle.strut(14));

        card.setMinimumSize(new Dimension(300, 0));

        if (canBook()) {
            column.add(bookingForm());
            column.add(SwingStyle.strut(10));
            column.add(SwingStyle.divider());
            column.add(SwingStyle.strut(14));
        }

        column.add(SwingStyle.sectionTitle("Cambiar estado"));
        column.add(SwingStyle.strut(10));
        column.add(stateActions());

        // Left-align everything in the vertical box; otherwise BoxLayout
        // centers each child horizontally and clips the wider ones.
        for (Component child : column.getComponents()) {
            if (child instanceof JComponent component) {
                component.setAlignmentX(0f);
                if (component instanceof JPanel || component instanceof JButton) {
                    component.setMaximumSize(new Dimension(Integer.MAX_VALUE,
                            component.getPreferredSize().height + 8));
                }
            }
        }
        JScrollPane sideScroll = new JScrollPane(column);
        sideScroll.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 6));
        sideScroll.setOpaque(false);
        sideScroll.getViewport().setOpaque(false);
        sideScroll.setHorizontalScrollBarPolicy(
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        sideScroll.getVerticalScrollBar().setUnitIncrement(16);
        card.add(sideScroll, BorderLayout.CENTER);
        return card;
    }

    private JPanel bookingForm() {
        JPanel form = SwingStyle.form();
        int row = 0;
        if (usuario.getRole() != Role.PACIENTE) {
            row = SwingStyle.addField(form, row, "Paciente", patientField);
        }
        row = SwingStyle.addField(form, row, "Dermatólogo", dermatologistField);
        row = SwingStyle.addField(form, row, "Servicio", serviceField);
        row = SwingStyle.addField(form, row, "Consultorio", officeField);
        row = SwingStyle.addField(form, row, "Hora", timeField);
        JButton book = SwingStyle.primaryButton("Agendar cita");
        book.addActionListener(event -> agendar());
        SwingStyle.addFullRow(form, row, book);
        return form;
    }

    private JPanel stateActions() {
        JPanel actions = new JPanel(new java.awt.GridLayout(0, 1, 0, 8));
        actions.setOpaque(false);
        if (canManageAgenda()) {
            actions.add(stateButton("Registrar ingreso", "ASISTIDA", false));
            actions.add(stateButton("Marcar No asistida", "NO_ASISTIDA", true));
            actions.add(cancelAction());
            actions.add(rescheduleAction());
        }
        if (usuario.getRole() == Role.DERMATOLOGO
                || usuario.getRole() == Role.ADMINISTRADOR) {
            actions.add(stateButton("Atendida", "ATENDIDA", false));
            actions.add(stateButton("No atendida", "NO_ATENDIDA", true));
        }
        if (usuario.getRole() == Role.PACIENTE) {
            actions.add(rescheduleAction());
            actions.add(cancelAction());
        }
        if (actions.getComponentCount() == 0) {
            actions.add(SwingStyle.caption("Sin acciones disponibles para su rol."));
        }
        return actions;
    }

    private JButton stateButton(String text, String state, boolean danger) {
        JButton button = danger
                ? SwingStyle.dangerButton(text)
                : SwingStyle.secondaryButton(text);
        button.addActionListener(event -> cambiarEstado(state));
        return button;
    }

    private JButton cancelAction() {
        JButton cancel = SwingStyle.dangerButton("Cancelar cita");
        cancel.addActionListener(event -> cancelar());
        return cancel;
    }

    private JButton rescheduleAction() {
        JButton reschedule = SwingStyle.secondaryButton("Reprogramar cita");
        reschedule.addActionListener(event -> reprogramar());
        return reschedule;
    }

    /* ------------------------------------------------------------------ */
    /* Data loading */
    /* ------------------------------------------------------------------ */

    private void cargar() {
        try {
            tableModel.setRowCount(0);
            List<Cita> citas;
            if (usuario.getRole() == Role.PACIENTE) {
                citas = controller.misCitas(usuario);
            } else {
                citas = controller.agendaDiaria(usuario, parseDate(), null);
            }
            for (Cita cita : citas) {
                tableModel.addRow(new Object[] {
                        cita.id(), cita.idPaciente(), cita.idDermatologo(),
                        cita.idServicio(), cita.idConsultorio(), cita.fecha(),
                        cita.horaInicio(), cita.estado()
                });
            }
            summary.setText(citas.size() + " cita(s) encontradas");
        } catch (IllegalArgumentException exception) {
            message(exception.getMessage(), JOptionPane.WARNING_MESSAGE);
        } catch (SQLException | SecurityException exception) {
            message("No fue posible consultar citas. Revise la conexión y permisos.",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private void cargarOpciones() {
        try {
            addOptions(dermatologistField, controller.dermatologosActivos(usuario));
            addOptions(serviceField, controller.serviciosActivos(usuario));
            addOptions(officeField, controller.consultoriosActivos(usuario));
        } catch (SQLException | SecurityException exception) {
            message("No fue posible cargar los catálogos de agendamiento.",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private void addOptions(JComboBox<Choice> combo, List<Object[]> rows) {
        combo.removeAllItems();
        for (Object[] row : rows) {
            combo.addItem(new Choice((Integer) row[0], (String) row[1]));
        }
    }

    /* ------------------------------------------------------------------ */
    /* Actions */
    /* ------------------------------------------------------------------ */

    private void agendar() {
        try {
            Choice dermatologist = (Choice) dermatologistField.getSelectedItem();
            Choice service = (Choice) serviceField.getSelectedItem();
            Choice office = (Choice) officeField.getSelectedItem();
            if (dermatologist == null || service == null || office == null) {
                throw new IllegalArgumentException(
                        "No hay profesionales, servicios o consultorios activos");
            }
            LocalDate date = parseDate();
            LocalTime time = selectedTime(timeField);
            Cita cita;
            if (usuario.getRole() == Role.PACIENTE) {
                cita = controller.agendarParaMi(usuario, dermatologist.id(),
                        service.id(), office.id(), date, time);
            } else {
                int patientId = Integer.parseInt(patientField.getText().trim());
                cita = controller.agendar(usuario, patientId, dermatologist.id(),
                        service.id(), office.id(), date, time);
            }
            message("Cita " + cita.id() + " registrada.", JOptionPane.INFORMATION_MESSAGE);
            cargar();
        } catch (NumberFormatException exception) {
            message("Los identificadores deben ser números enteros.",
                    JOptionPane.WARNING_MESSAGE);
        } catch (IllegalArgumentException exception) {
            message(exception.getMessage(), JOptionPane.WARNING_MESSAGE);
        } catch (SQLException exception) {
            message("No fue posible guardar la cita. Revise la conexión.",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private void cancelar() {
        Integer idCita = selectedId();
        if (idCita == null) {
            return;
        }
        String motivo = JOptionPane.showInputDialog(this,
                "Motivo de cancelación (obligatorio):");
        if (motivo == null) {
            return;
        }
        if (motivo.isBlank()) {
            message("El motivo de cancelación es obligatorio.",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (JOptionPane.showConfirmDialog(this,
                "¿Cancelar la cita seleccionada?", "Confirmar cancelación",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            controller.cancelar(usuario, idCita, motivo);
            cargar();
        } catch (SQLException exception) {
            message(connectionError("cancelar la cita"), JOptionPane.ERROR_MESSAGE);
        } catch (IllegalArgumentException | SecurityException exception) {
            message(exception.getMessage(), JOptionPane.WARNING_MESSAGE);
        }
    }

    private void reprogramar() {
        Integer idCita = selectedId();
        if (idCita == null) {
            return;
        }
        LocalDate currentDate;
        try {
            currentDate = SwingStyle.selectedDate(dateField);
        } catch (IllegalArgumentException exception) {
            message(exception.getMessage(), JOptionPane.WARNING_MESSAGE);
            return;
        }
        JDateChooser date = SwingStyle.dateChooser(currentDate);
        JSpinner time = createTimeSpinner(selectedTime(timeField));
        JPanel form = SwingStyle.form();
        form.setBorder(BorderFactory.createEmptyBorder(8, 4, 0, 4));
        int row = SwingStyle.addField(form, 0, "Nueva fecha", date);
        SwingStyle.addField(form, row, "Nueva hora", time);
        if (JOptionPane.showConfirmDialog(this, form, "Reprogramar",
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            controller.reprogramar(usuario, idCita,
                    SwingStyle.selectedDate(date), selectedTime(time));
            cargar();
        } catch (SQLException exception) {
            message(connectionError("reprogramar la cita"), JOptionPane.ERROR_MESSAGE);
        } catch (IllegalArgumentException | SecurityException exception) {
            message(exception.getMessage(), JOptionPane.WARNING_MESSAGE);
        }
    }

    private void cambiarEstado(String estado) {
        Integer idCita = selectedId();
        if (idCita == null) {
            return;
        }
        try {
            if (estado.equals("ASISTIDA")) {
                controller.registrarIngreso(usuario, idCita);
            } else {
                controller.registrarEstado(usuario, idCita, estado);
            }
            cargar();
        } catch (SQLException exception) {
            message(connectionError("actualizar el estado de la cita"),
                    JOptionPane.ERROR_MESSAGE);
        } catch (IllegalArgumentException | SecurityException exception) {
            message(exception.getMessage(), JOptionPane.WARNING_MESSAGE);
        }
    }

    private Integer selectedId() {
        int selected = table.getSelectedRow();
        if (selected < 0) {
            message("Seleccione una cita.", JOptionPane.WARNING_MESSAGE);
            return null;
        }
        return (Integer) tableModel.getValueAt(table.convertRowIndexToModel(selected), 0);
    }

    private LocalDate parseDate() {
        return SwingStyle.selectedDate(dateField);
    }

    private static JSpinner createTimeSpinner(LocalTime initialTime) {
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, initialTime.getHour());
        calendar.set(Calendar.MINUTE, initialTime.getMinute());
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        JSpinner spinner = new JSpinner(new SpinnerDateModel(
                calendar.getTime(), null, null, Calendar.MINUTE));
        spinner.setEditor(new JSpinner.DateEditor(spinner, "HH:mm"));
        return spinner;
    }

    private LocalTime selectedTime(JSpinner spinner) {
        try {
            spinner.commitEdit();
        } catch (ParseException exception) {
            throw new IllegalArgumentException(
                    "La hora debe tener formato HH:mm", exception);
        }
        Calendar calendar = Calendar.getInstance();
        calendar.setTime((Date) spinner.getValue());
        return LocalTime.of(calendar.get(Calendar.HOUR_OF_DAY),
                calendar.get(Calendar.MINUTE));
    }

    private void message(String text, int type) {
        JOptionPane.showMessageDialog(this, text, "DermaCitas", type);
    }

    private String connectionError(String action) {
        return "No fue posible " + action
                + ". Verifique la conexión con la base de datos e intente de nuevo.";
    }

    private record Choice(int id, String label) {
        @Override
        public String toString() {
            return label;
        }
    }
}
