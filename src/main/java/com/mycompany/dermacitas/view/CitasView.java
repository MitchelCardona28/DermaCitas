package com.mycompany.dermacitas.view;

import com.mycompany.dermacitas.controller.CitaController;
import com.mycompany.dermacitas.model.Cita;
import com.mycompany.dermacitas.model.Usuario;
import com.mycompany.dermacitas.security.Role;
import com.toedter.calendar.JDateChooser;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.text.ParseException;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SpinnerDateModel;
import javax.swing.table.DefaultTableModel;

/** Appointment screen for CU-09 to CU-15. */
public class CitasView extends JPanel {
    private final Usuario usuario;
    private final CitaController controller = new CitaController();
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[]{"ID", "Paciente ID", "Dermatólogo ID", "Servicio ID",
                "Consultorio ID", "Fecha", "Hora", "Estado"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(tableModel);
    private final JDateChooser dateField = SwingStyle.dateChooser(LocalDate.now());
    private final JTextField patientField = new JTextField(5);
    private final JComboBox<Choice> dermatologistField = new JComboBox<>();
    private final JComboBox<Choice> serviceField = new JComboBox<>();
    private final JComboBox<Choice> officeField = new JComboBox<>();
    private final JSpinner timeField = createTimeSpinner(LocalTime.of(9, 0));

    public CitasView(Usuario usuario) {
        super(new BorderLayout(8, 8));
        this.usuario = usuario;
        add(SwingStyle.title(titleForRole()), BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(buildControls(), BorderLayout.SOUTH);
        if (usuario.getRole() != Role.PACIENTE) {
            patientField.setToolTipText("Id del paciente");
        }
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

    private String titleForRole() {
        return switch (usuario.getRole()) {
            case DERMATOLOGO -> "Agenda diaria del dermatólogo";
            case PACIENTE -> "Mis citas";
            case AUDITOR -> "Disponibilidad y agenda agregada";
            default -> "Agenda de citas";
        };
    }

    private JPanel buildControls() {
        JPanel root = new JPanel(new BorderLayout(4, 4));
        JPanel query = new JPanel(new FlowLayout(FlowLayout.LEADING));
        query.add(new JLabel("Fecha"));
        query.add(dateField);
        JButton refresh = new JButton("Consultar");
        refresh.addActionListener(event -> cargar());
        query.add(refresh);
        root.add(query, BorderLayout.NORTH);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEADING));
        if (canBook()) {
            if (usuario.getRole() != Role.PACIENTE) {
                actions.add(new JLabel("Paciente ID"));
                actions.add(patientField);
            }
            actions.add(new JLabel("Dermatólogo"));
            actions.add(dermatologistField);
            actions.add(new JLabel("Servicio"));
            actions.add(serviceField);
            actions.add(new JLabel("Consultorio"));
            actions.add(officeField);
            actions.add(new JLabel("Hora"));
            actions.add(timeField);
            JButton book = new JButton("Agendar");
            book.addActionListener(event -> agendar());
            actions.add(book);

            if (usuario.getRole() == Role.ADMINISTRADOR
                    || usuario.getRole() == Role.RECEPCIONISTA) {
                JButton cancel = new JButton("Cancelar seleccionada");
                cancel.addActionListener(event -> cancelar());
                actions.add(cancel);
                JButton reschedule = new JButton("Reprogramar seleccionada");
                reschedule.addActionListener(event -> reprogramar());
                actions.add(reschedule);
                JButton checkIn = new JButton("Registrar ingreso");
                checkIn.addActionListener(event -> cambiarEstado("ASISTIDA"));
                actions.add(checkIn);
                JButton noShow = new JButton("No asistió");
                noShow.addActionListener(event -> cambiarEstado("NO_ASISTIDA"));
                actions.add(noShow);
            }
        }
        if (usuario.getRole() == Role.DERMATOLOGO
                || usuario.getRole() == Role.ADMINISTRADOR) {
            actions.add(new JLabel("Resultado de atención"));
            JButton attended = new JButton("Atendida");
            attended.addActionListener(event -> cambiarEstado("ATENDIDA"));
            actions.add(attended);
            JButton notAttended = new JButton("No atendida");
            notAttended.addActionListener(event -> cambiarEstado("NO_ATENDIDA"));
            actions.add(notAttended);
        }
        if (usuario.getRole() == Role.PACIENTE) {
            JButton cancel = new JButton("Cancelar seleccionada");
            cancel.addActionListener(event -> cancelar());
            actions.add(cancel);
            JButton reschedule = new JButton("Reprogramar seleccionada");
            reschedule.addActionListener(event -> reprogramar());
            actions.add(reschedule);
        }
        root.add(new JScrollPane(actions), BorderLayout.CENTER);
        return root;
    }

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
                tableModel.addRow(new Object[]{
                    cita.id(), cita.idPaciente(), cita.idDermatologo(),
                    cita.idServicio(), cita.idConsultorio(), cita.fecha(),
                    cita.horaInicio(), cita.estado()
                });
            }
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
        JPanel form = new JPanel(new java.awt.GridLayout(0, 2, 12, 12));
        form.setBorder(javax.swing.BorderFactory.createEmptyBorder(16, 16, 16, 16));
        form.add(new JLabel("Nueva fecha"));
        form.add(date);
        form.add(new JLabel("Nueva hora"));
        form.add(time);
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
