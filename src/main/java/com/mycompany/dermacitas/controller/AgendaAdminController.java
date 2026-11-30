package com.mycompany.dermacitas.controller;

import com.mycompany.dermacitas.dao.AgendaAdminDAO;
import com.mycompany.dermacitas.model.DermatologoResumen;
import com.mycompany.dermacitas.model.HorarioResumen;
import com.mycompany.dermacitas.model.Persona;
import com.mycompany.dermacitas.model.Usuario;
import com.mycompany.dermacitas.security.PasswordHasher;
import com.mycompany.dermacitas.security.Role;
import java.sql.SQLException;
import java.time.LocalTime;
import java.util.List;

/** Administrator controller for dermatologist and schedule management CU-07/CU-08. */
public class AgendaAdminController {
    private final AgendaAdminDAO dao = new AgendaAdminDAO();

    public List<DermatologoResumen> dermatologos(Usuario actor)
            throws SQLException {
        requireAdmin(actor);
        return dao.listarDermatologos();
    }

    public List<HorarioResumen> horarios(Usuario actor) throws SQLException {
        requireAdmin(actor);
        return dao.listarHorarios();
    }

    public List<Object[]> especialidades(Usuario actor) throws SQLException {
        requireAdmin(actor);
        return dao.listarEspecialidades();
    }

    public List<Object[]> consultorios(Usuario actor) throws SQLException {
        requireAdmin(actor);
        return dao.listarConsultorios();
    }

    public void crearDermatologo(Usuario actor, Persona persona,
                                 int specialtyId, String registration,
                                 String username, char[] temporaryPassword)
            throws SQLException {
        requireAdmin(actor);
        if (persona.numeroDocumento() == null || persona.numeroDocumento().isBlank()
                || persona.nombres() == null || persona.nombres().isBlank()
                || persona.apellidos() == null || persona.apellidos().isBlank()
                || registration == null || registration.isBlank()
                || username == null || username.isBlank()) {
            throw new IllegalArgumentException("Complete los campos obligatorios");
        }
        if (!PasswordHasher.isStrong(new String(temporaryPassword))) {
            throw new IllegalArgumentException(
                    "La contraseña temporal debe tener mayúscula, minúscula, número y 8 caracteres");
        }
        dao.crearDermatologo(persona, specialtyId, registration,
                username, temporaryPassword, actor.getId());
    }

    public void darDeBaja(Usuario actor, int idDermatologo) throws SQLException {
        requireAdmin(actor);
        dao.darDeBajaDermatologo(idDermatologo, actor.getId());
    }

    public void crearConsultorio(Usuario actor, String name, String location)
            throws SQLException {
        requireAdmin(actor);
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("El nombre de consultorio es obligatorio");
        }
        dao.crearConsultorio(name, location, actor.getId());
    }

    public void crearHorario(Usuario actor, int doctorId, int officeId,
                             int weekday, LocalTime start, LocalTime end)
            throws SQLException {
        requireAdmin(actor);
        dao.crearHorario(doctorId, officeId, weekday, start, end, actor.getId());
    }

    public void cambiarEstadoHorario(Usuario actor, int scheduleId, String state)
            throws SQLException {
        requireAdmin(actor);
        dao.cambiarEstadoHorario(scheduleId, state, actor.getId());
    }

    private void requireAdmin(Usuario actor) {
        if (actor.getRole() != Role.ADMINISTRADOR) {
            throw new SecurityException(
                    "Solo el Administrador gestiona dermatólogos y horarios");
        }
    }
}
