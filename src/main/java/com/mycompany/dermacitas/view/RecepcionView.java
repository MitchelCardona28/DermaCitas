package com.mycompany.dermacitas.view;

import com.mycompany.dermacitas.controller.CitaController;
import com.mycompany.dermacitas.controller.PacienteController;
import com.mycompany.dermacitas.model.Cita;
import com.mycompany.dermacitas.model.Persona;
import com.mycompany.dermacitas.model.Usuario;
import com.mycompany.dermacitas.security.Role;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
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

/** Reception workbench for CU-15 and RF-17. */
public class RecepcionView extends JPanel {
    private final Usuario usuario;
    private final PacienteController pacienteController = new PacienteController();
    private final CitaController citaController = new CitaController();
    private final JComboBox<String> documentType =
            new JComboBox<>(new String[]{"CC", "TI", "CE", "PA"});
    private final JTextField documentNumber = new JTextField(16);
    private final JLabel patientLabel = new JLabel("Busque un paciente por documento.");
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[]{"ID", "Paciente ID", "Dermatólogo ID", "Servicio ID",
                "Consultorio ID", "Fecha", "Hora", "Estado"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(tableModel);

    public RecepcionView(Usuario usuario) {
        super(new BorderLayout(8, 8));
        if (usuario.getRole() != Role.ADMINISTRADOR
                && usuario.getRole() != Role.RECEPCIONISTA) {
            throw new SecurityException("Vista exclusiva de recepción");
        }
        this.usuario = usuario;
        JPanel search = new JPanel(new FlowLayout(FlowLayout.LEADING));
        search.add(new JLabel("Documento"));
        search.add(documentType);
        search.add(documentNumber);
        JButton find = new JButton("Buscar");
        find.addActionListener(event -> buscar());
        search.add(find);
        search.add(patientLabel);
        add(search, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEADING));
        JButton checkIn = new JButton("Registrar ingreso");
        checkIn.addActionListener(event -> registrarIngreso());
        actions.add(checkIn);
        add(actions, BorderLayout.SOUTH);
        SwingStyle.placeholder(documentNumber, "Número de documento");
        SwingStyle.apply(this);
    }

    private void buscar() {
        try {
            Persona persona = pacienteController.consultar(
                    usuario, (String) documentType.getSelectedItem(),
                    documentNumber.getText().trim());
            if (persona == null) {
                patientLabel.setText("Paciente no encontrado.");
                tableModel.setRowCount(0);
                return;
            }
            patientLabel.setText(persona.nombres() + " " + persona.apellidos());
            List<Cita> citas = citaController.historialPaciente(usuario,
                    persona.tipoDocumento(), persona.numeroDocumento());
            tableModel.setRowCount(0);
            for (Cita cita : citas) {
                tableModel.addRow(new Object[]{
                    cita.id(), cita.idPaciente(), cita.idDermatologo(),
                    cita.idServicio(), cita.idConsultorio(), cita.fecha(),
                    cita.horaInicio(), cita.estado()
                });
            }
        } catch (SQLException | IllegalArgumentException | SecurityException exception) {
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
                "Confirmar ingreso", JOptionPane.YES_NO_OPTION)
                != JOptionPane.YES_OPTION) {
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
