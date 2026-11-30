package com.mycompany.dermacitas.controller;

import com.mycompany.dermacitas.config.ConnectionFactory;
import com.mycompany.dermacitas.dao.CitaDAO;
import com.mycompany.dermacitas.model.Cita;
import com.mycompany.dermacitas.model.Usuario;
import com.mycompany.dermacitas.security.Role;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/** Controller for CU-10 to CU-15. */
public class CitaController {
    private final CitaDAO citaDAO = new CitaDAO();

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

    public List<Cita> agendaDiaria(Usuario actor, LocalDate fecha,
                                   Integer idDermatologo) throws SQLException {
        require(actor, Role.ADMINISTRADOR, Role.RECEPCIONISTA, Role.DERMATOLOGO);
        if (actor.getRole() == Role.DERMATOLOGO && idDermatologo == null) {
            throw new SecurityException("Debe indicarse la agenda del dermatólogo");
        }
        return citaDAO.listDaily(fecha, idDermatologo);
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
            return statement.executeQuery().next();
        }
    }
}
