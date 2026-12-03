package com.mycompany.dermacitas.controller;

import com.mycompany.dermacitas.config.ConnectionFactory;
import com.mycompany.dermacitas.dao.CitaDAO;
import com.mycompany.dermacitas.dao.PacienteDAO;
import com.mycompany.dermacitas.model.Cita;
import com.mycompany.dermacitas.model.HorarioDisponible;
import com.mycompany.dermacitas.model.Usuario;
import com.mycompany.dermacitas.security.Role;
import com.mycompany.dermacitas.util.AppointmentNoticePolicy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/** Controller for CU-10 to CU-15. */
public class CitaController {
    private final CitaDAO citaDAO = new CitaDAO();
    private final PacienteDAO pacienteDAO = new PacienteDAO();

    public Cita agendar(Usuario actor, int idPaciente, int idDermatologo,
                        int idServicio, int idConsultorio,
                        LocalDate fecha, LocalTime hora) throws SQLException {
        require(actor, Role.ADMINISTRADOR, Role.RECEPCIONISTA, Role.PACIENTE);
        if (actor.getRole() == Role.PACIENTE
                && !ownsPatient(actor, idPaciente)) {
            throw new SecurityException("El paciente solo puede agendar sus propias citas");
        }
        return citaDAO.schedule(idPaciente, idDermatologo, idServicio,
                idConsultorio, actor.getId(), fecha, hora);
    }

    public Cita agendarParaMi(Usuario actor, int idDermatologo,
                              int idServicio, int idConsultorio,
                              LocalDate fecha, LocalTime hora) throws SQLException {
        require(actor, Role.PACIENTE);
        return citaDAO.schedule(pacienteId(actor), idDermatologo, idServicio,
                idConsultorio, actor.getId(), fecha, hora);
    }

    public List<Cita> agendaDiaria(Usuario actor, LocalDate fecha,
                                   Integer idDermatologo) throws SQLException {
        require(actor, Role.ADMINISTRADOR, Role.RECEPCIONISTA, Role.DERMATOLOGO);
        if (actor.getRole() == Role.DERMATOLOGO) {
            idDermatologo = dermatologoId(actor);
        }
        return citaDAO.listDaily(fecha, idDermatologo);
    }

    public List<Cita> misCitas(Usuario actor) throws SQLException {
        require(actor, Role.PACIENTE);
        int patientId = pacienteId(actor);
        return citaDAO.listForPatient(patientId);
    }

    public List<Cita> historialPaciente(Usuario actor, String tipoDocumento,
                                        String numeroDocumento) throws SQLException {
        require(actor, Role.ADMINISTRADOR, Role.RECEPCIONISTA);
        var persona = pacienteDAO.findByDocument(tipoDocumento, numeroDocumento);
        if (persona == null) {
            return List.of();
        }
        return citaDAO.listForPerson(persona.id());
    }

    public List<HorarioDisponible> disponibilidad(Usuario actor, LocalDate fecha,
                                                  int idServicio) throws SQLException {
        require(actor, Role.ADMINISTRADOR, Role.RECEPCIONISTA,
                Role.DERMATOLOGO, Role.PACIENTE, Role.AUDITOR);
        if (fecha.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("La fecha debe ser actual o futura");
        }
        return citaDAO.disponibilidad(fecha, idServicio);
    }

    public List<Object[]> dermatologosActivos(Usuario actor) throws SQLException {
        require(actor, Role.ADMINISTRADOR, Role.RECEPCIONISTA, Role.PACIENTE);
        return citaDAO.listarDermatologosActivos();
    }

    public List<Object[]> serviciosActivos(Usuario actor) throws SQLException {
        require(actor, Role.ADMINISTRADOR, Role.RECEPCIONISTA,
                Role.PACIENTE, Role.DERMATOLOGO, Role.AUDITOR);
        return citaDAO.listarServiciosActivos();
    }

    public List<Object[]> consultoriosActivos(Usuario actor) throws SQLException {
        require(actor, Role.ADMINISTRADOR, Role.RECEPCIONISTA, Role.PACIENTE);
        return citaDAO.listarConsultoriosActivos();
    }

    public void reprogramar(Usuario actor, int idCita, LocalDate fecha,
                            LocalTime hora) throws SQLException {
        require(actor, Role.ADMINISTRADOR, Role.RECEPCIONISTA, Role.PACIENTE);
        if (actor.getRole() == Role.PACIENTE) {
            requireOwnership(actor, idCita);
        }
        int minimumHours = actor.getRole() == Role.PACIENTE
                ? AppointmentNoticePolicy.RESCHEDULING_HOURS : 0;
        citaDAO.reprogramar(idCita, fecha, hora, actor.getId(), minimumHours);
    }

    public void cancelar(Usuario actor, int idCita, String motivo)
            throws SQLException {
        require(actor, Role.ADMINISTRADOR, Role.RECEPCIONISTA, Role.PACIENTE);
        if (actor.getRole() == Role.PACIENTE) {
            requireOwnership(actor, idCita);
        }
        int minimumHours = actor.getRole() == Role.PACIENTE
                ? AppointmentNoticePolicy.CANCELLATION_HOURS : 0;
        citaDAO.cancelar(idCita, motivo, actor.getId(), minimumHours);
    }

    public void registrarEstado(Usuario actor, int idCita, String estado)
            throws SQLException {
        if (actor.getRole() == Role.ADMINISTRADOR) {
            if (!java.util.Set.of(
                    "ASISTIDA", "NO_ASISTIDA", "ATENDIDA", "NO_ATENDIDA")
                    .contains(estado)) {
                throw new SecurityException("Estado de cita no permitido");
            }
        } else if (actor.getRole() == Role.RECEPCIONISTA) {
            if (!java.util.Set.of("ASISTIDA", "NO_ASISTIDA").contains(estado)) {
                throw new SecurityException(
                        "Recepción solo puede registrar Asistida o No Asistida");
            }
        } else if (actor.getRole() == Role.DERMATOLOGO) {
            if (!java.util.Set.of("ATENDIDA", "NO_ATENDIDA").contains(estado)) {
                throw new SecurityException(
                        "Dermatólogo solo puede registrar Atendida o No Atendida");
            }
            // Ownership is verified again inside the transaction (RN-11, RNF-05)
            citaDAO.registrarAtencion(idCita, estado, dermatologoId(actor),
                    actor.getId());
            return;
        } else {
            throw new SecurityException("Operación no permitida para el rol "
                    + actor.getRole());
        }
        citaDAO.cambiarEstado(idCita, estado, actor.getId());
    }

    public void registrarIngreso(Usuario actor, int idCita) throws SQLException {
        if (actor.getRole() != Role.RECEPCIONISTA
                && actor.getRole() != Role.ADMINISTRADOR) {
            throw new SecurityException(
                    "Solo Recepción o el Administrador pueden registrar ingresos");
        }
        citaDAO.registrarIngreso(idCita, actor.getId());
    }

    private void require(Usuario actor, Role... allowed) {
        for (Role role : allowed) {
            if (actor.getRole() == role) {
                return;
            }
        }
        throw new SecurityException("Operación no permitida para el rol " + actor.getRole());
    }

    private boolean ownsPatient(Usuario actor, int idPaciente) throws SQLException {
        String sql = "SELECT 1 FROM paciente WHERE id_paciente = ? AND id_persona = ?";
        try (Connection connection = ConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idPaciente);
            statement.setInt(2, actor.getIdPersona());
            try (java.sql.ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        }
    }

    private int pacienteId(Usuario actor) throws SQLException {
        return findRelatedId("SELECT id_paciente FROM paciente "
                + "WHERE id_persona = ? AND estado = 'ACTIVO'",
                actor.getIdPersona(), "La cuenta no tiene un paciente activo");
    }

    private int dermatologoId(Usuario actor) throws SQLException {
        return findRelatedId("SELECT id_dermatologo FROM dermatologo "
                + "WHERE id_persona = ? AND estado = 'ACTIVO'",
                actor.getIdPersona(), "La cuenta no tiene un dermatólogo activo");
    }

    private int findRelatedId(String sql, int personId, String error)
            throws SQLException {
        try (Connection connection = ConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, personId);
            try (java.sql.ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new SecurityException(error);
                }
                return result.getInt(1);
            }
        }
    }

    private void requireOwnership(Usuario actor, int idCita) throws SQLException {
        if (!citaDAO.belongsToPatient(idCita, pacienteId(actor))) {
            throw new SecurityException("El paciente solo puede modificar sus propias citas");
        }
    }
}
