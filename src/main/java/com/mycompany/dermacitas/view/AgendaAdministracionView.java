package com.mycompany.dermacitas.view;

import com.mycompany.dermacitas.controller.AgendaAdminController;
import com.mycompany.dermacitas.model.DermatologoResumen;
import com.mycompany.dermacitas.model.HorarioResumen;
import com.mycompany.dermacitas.model.Persona;
import com.mycompany.dermacitas.model.Usuario;
import com.mycompany.dermacitas.util.TemporaryPasswordGenerator;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.sql.SQLException;
import java.time.LocalTime;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/** Dermatologist, consultory and schedule administration for CU-07/CU-08. */
public class AgendaAdministracionView extends JPanel {
    private final Usuario usuario;
    private final AgendaAdminController controller = new AgendaAdminController();
    private final DefaultTableModel doctorsModel = model(
            "ID", "Nombres", "Apellidos", "Especialidad", "Registro médico", "Estado");
    private final DefaultTableModel scheduleModel = model(
            "ID", "Consultorio", "Dermatólogo", "Día", "Inicio", "Fin", "Estado");
    private final JTable doctorTable = new JTable(doctorsModel);
    private final JTable scheduleTable = new JTable(scheduleModel);

    public AgendaAdministracionView(Usuario usuario) {
        super(new BorderLayout());
        this.usuario = usuario;
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Dermatólogos", doctorPanel());
        tabs.addTab("Consultorios y horarios", schedulePanel());
        add(tabs, BorderLayout.CENTER);
        cargar();
        SwingStyle.apply(this);
    }

    private JPanel doctorPanel() {
        JPanel panel = new JPanel(new BorderLayout(6, 6));
        panel.add(new JScrollPane(doctorTable), BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEADING));
        JButton add = new JButton("Registrar especialista");
        add.addActionListener(event -> crearDermatologo());
        JButton disable = new JButton("Dar de baja");
        disable.addActionListener(event -> darDeBaja());
        JButton refresh = new JButton("Actualizar");
        refresh.addActionListener(event -> cargar());
        actions.add(add);
        actions.add(disable);
        actions.add(refresh);
        panel.add(actions, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel schedulePanel() {
        JPanel panel = new JPanel(new BorderLayout(6, 6));
        panel.add(new JScrollPane(scheduleTable), BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEADING));
        JButton office = new JButton("Nuevo consultorio");
        office.addActionListener(event -> crearConsultorio());
        JButton schedule = new JButton("Nuevo horario");
        schedule.addActionListener(event -> crearHorario());
        JButton toggleSchedule = new JButton("Activar / desactivar horario");
        toggleSchedule.addActionListener(event -> cambiarEstadoHorario());
        JButton refresh = new JButton("Actualizar");
        refresh.addActionListener(event -> cargar());
        actions.add(office);
        actions.add(schedule);
        actions.add(toggleSchedule);
        actions.add(refresh);
        panel.add(actions, BorderLayout.SOUTH);
        return panel;
    }

    private void crearDermatologo() {
        JTextField document = new JTextField();
        JTextField names = new JTextField();
        JTextField surnames = new JTextField();
        JTextField registration = new JTextField();
        JTextField username = new JTextField();
        JComboBox<Choice> specialty = new JComboBox<>();
        try {
            for (Object[] row : controller.especialidades(usuario)) {
                specialty.addItem(new Choice((Integer) row[0], (String) row[1]));
            }
        } catch (SQLException exception) {
            showError(exception);
            return;
        }
        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        addField(form, "Documento CC", document);
        addField(form, "Nombres", names);
        addField(form, "Apellidos", surnames);
        addField(form, "Especialidad", specialty);
        addField(form, "Registro médico", registration);
        addField(form, "Usuario", username);
        if (JOptionPane.showConfirmDialog(this, form,
                "Registrar dermatólogo", JOptionPane.OK_CANCEL_OPTION)
                != JOptionPane.OK_OPTION) {
            return;
        }
        char[] temporary = TemporaryPasswordGenerator.generate();
        String temporaryText = new String(temporary);
        try {
            Choice selected = (Choice) specialty.getSelectedItem();
            if (selected == null) {
                throw new IllegalArgumentException("No hay especialidades activas");
            }
            Persona person = new Persona(0, "CC", document.getText().trim(),
                    names.getText().trim(), surnames.getText().trim(),
                    null, null, null, null);
            controller.crearDermatologo(usuario, person, selected.id(),
                    registration.getText(), username.getText(), temporary);
            JOptionPane.showMessageDialog(this,
                    "Dermatólogo registrado. Contraseña temporal:\n" + temporaryText);
            cargar();
        } catch (SQLException | IllegalArgumentException | SecurityException exception) {
            showError(exception);
        } finally {
            java.util.Arrays.fill(temporary, '\0');
        }
    }

    private void darDeBaja() {
        int selected = doctorTable.getSelectedRow();
        if (selected < 0) {
            JOptionPane.showMessageDialog(this, "Seleccione un dermatólogo.");
            return;
        }
        int row = doctorTable.convertRowIndexToModel(selected);
        int id = (Integer) doctorsModel.getValueAt(row, 0);
        if (JOptionPane.showConfirmDialog(this,
                "Dar de baja al dermatólogo y desactivar su cuenta?",
                "Confirmar baja", JOptionPane.YES_NO_OPTION)
                != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            controller.darDeBaja(usuario, id);
            cargar();
        } catch (SQLException | IllegalArgumentException | SecurityException exception) {
            showError(exception);
        }
    }

    private void crearConsultorio() {
        JTextField name = new JTextField();
        JTextField location = new JTextField();
        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        addField(form, "Nombre", name);
        addField(form, "Ubicación", location);
        if (JOptionPane.showConfirmDialog(this, form,
                "Nuevo consultorio", JOptionPane.OK_CANCEL_OPTION)
                != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            controller.crearConsultorio(usuario, name.getText(), location.getText());
            cargar();
        } catch (SQLException | IllegalArgumentException | SecurityException exception) {
            showError(exception);
        }
    }

    private void crearHorario() {
        JComboBox<Choice> doctor = new JComboBox<>();
        JComboBox<Choice> office = new JComboBox<>();
        JComboBox<Choice> weekday = new JComboBox<>(new Choice[]{
            new Choice(1, "Domingo"), new Choice(2, "Lunes"),
            new Choice(3, "Martes"), new Choice(4, "Miércoles"),
            new Choice(5, "Jueves"), new Choice(6, "Viernes"),
            new Choice(7, "Sábado")
        });
        try {
            for (DermatologoResumen row : controller.dermatologos(usuario)) {
                if ("ACTIVO".equals(row.estado())) {
                    doctor.addItem(new Choice(row.id(),
                            row.nombres() + " " + row.apellidos()));
                }
            }
            for (Object[] row : controller.consultorios(usuario)) {
                office.addItem(new Choice((Integer) row[0], (String) row[1]));
            }
        } catch (SQLException exception) {
            showError(exception);
            return;
        }
        JTextField start = new JTextField("08:00");
        JTextField end = new JTextField("17:00");
        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        addField(form, "Dermatólogo", doctor);
        addField(form, "Consultorio", office);
        addField(form, "Día", weekday);
        addField(form, "Hora inicio (HH:mm)", start);
        addField(form, "Hora fin (HH:mm)", end);
        if (JOptionPane.showConfirmDialog(this, form,
                "Nuevo horario de atención", JOptionPane.OK_CANCEL_OPTION)
                != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            Choice selectedDoctor = (Choice) doctor.getSelectedItem();
            Choice selectedOffice = (Choice) office.getSelectedItem();
            Choice selectedDay = (Choice) weekday.getSelectedItem();
            if (selectedDoctor == null || selectedOffice == null) {
                throw new IllegalArgumentException(
                        "Debe existir dermatólogo activo y consultorio");
            }
            controller.crearHorario(usuario, selectedDoctor.id(),
                    selectedOffice.id(), selectedDay.id(),
                    LocalTime.parse(start.getText().trim()),
                    LocalTime.parse(end.getText().trim()));
            cargar();
        } catch (SQLException | IllegalArgumentException | SecurityException exception) {
            showError(exception);
        }
    }

    private void cambiarEstadoHorario() {
        int selected = scheduleTable.getSelectedRow();
        if (selected < 0) {
            JOptionPane.showMessageDialog(this, "Seleccione un horario.");
            return;
        }
        int row = scheduleTable.convertRowIndexToModel(selected);
        int scheduleId = (Integer) scheduleModel.getValueAt(row, 0);
        String currentState = (String) scheduleModel.getValueAt(row, 6);
        String nextState = "ACTIVO".equals(currentState) ? "INACTIVO" : "ACTIVO";
        try {
            controller.cambiarEstadoHorario(usuario, scheduleId, nextState);
            cargar();
        } catch (SQLException | IllegalArgumentException | SecurityException exception) {
            showError(exception);
        }
    }

    private void cargar() {
        try {
            doctorsModel.setRowCount(0);
            for (DermatologoResumen row : controller.dermatologos(usuario)) {
                doctorsModel.addRow(new Object[]{
                    row.id(), row.nombres(), row.apellidos(), row.especialidad(),
                    row.registroMedico(), row.estado()
                });
            }
            scheduleModel.setRowCount(0);
            for (HorarioResumen row : controller.horarios(usuario)) {
                scheduleModel.addRow(new Object[]{
                    row.id(), row.consultorio(), row.dermatologo(), weekdayName(row.diaSemana()),
                    row.horaInicio(), row.horaFin(), row.estado()
                });
            }
        } catch (SQLException | SecurityException exception) {
            showError(exception);
        }
    }

    private String weekdayName(int day) {
        return switch (day) {
            case 1 -> "Domingo";
            case 2 -> "Lunes";
            case 3 -> "Martes";
            case 4 -> "Miércoles";
            case 5 -> "Jueves";
            case 6 -> "Viernes";
            case 7 -> "Sábado";
            default -> Integer.toString(day);
        };
    }

    private void addField(JPanel panel, String label, java.awt.Component field) {
        panel.add(new JLabel(label));
        panel.add(field);
    }

    private void showError(Exception exception) {
        JOptionPane.showMessageDialog(this, exception.getMessage(),
                "DermaCitas", JOptionPane.WARNING_MESSAGE);
    }

    private static DefaultTableModel model(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private record Choice(int id, String label) {
        @Override
        public String toString() {
            return label + " (ID " + id + ")";
        }
    }
}
