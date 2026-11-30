package com.mycompany.dermacitas.controller;

import com.mycompany.dermacitas.dao.PacienteDAO;
import com.mycompany.dermacitas.model.Persona;
import com.mycompany.dermacitas.model.Usuario;
import com.mycompany.dermacitas.security.PasswordHasher;
import com.mycompany.dermacitas.security.Role;
import java.sql.SQLException;

/** Controller for patient use cases CU-04 and CU-05. */
public class PacienteController {
    private final PacienteDAO pacienteDAO = new PacienteDAO();

    public int registrar(Usuario actor, Persona persona, String username,
                         char[] temporaryPassword) throws SQLException {
        require(actor, Role.ADMINISTRADOR, Role.RECEPCIONISTA);
        validate(persona);
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("El nombre de usuario es obligatorio");
        }
        if (!PasswordHasher.isStrong(new String(temporaryPassword))) {
            throw new IllegalArgumentException(
                    "La contraseña temporal debe tener 8 caracteres, mayúscula, minúscula y número");
        }
        return pacienteDAO.register(persona, username.trim(),
                temporaryPassword, actor.getId());
    }

    public Persona consultar(Usuario actor, String type, String number)
            throws SQLException {
        if (actor.getRole() == Role.PACIENTE) {
            Persona own = pacienteDAO.findByPersonId(actor.getIdPersona());
            if (own == null || !own.tipoDocumento().equals(type)
                    || !own.numeroDocumento().equals(number)) {
                throw new SecurityException("El paciente solo puede consultar sus propios datos");
            }
            return own;
        }
        require(actor, Role.ADMINISTRADOR, Role.RECEPCIONISTA);
        return pacienteDAO.findByDocument(type, number);
    }

    public void actualizarContacto(Usuario actor, Persona persona)
            throws SQLException {
        if (actor.getRole() == Role.PACIENTE
                && actor.getIdPersona() != persona.id()) {
            throw new SecurityException("El paciente solo puede modificar sus propios datos");
        }
        require(actor, Role.ADMINISTRADOR, Role.RECEPCIONISTA, Role.PACIENTE);
        if (persona.correo() != null && !persona.correo().isBlank()
                && !persona.correo().matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new IllegalArgumentException("El correo electrónico no es válido");
        }
        pacienteDAO.updateContact(persona, actor.getId());
    }

    private void validate(Persona persona) {
        if (persona.tipoDocumento() == null || persona.tipoDocumento().isBlank()
                || persona.numeroDocumento() == null || persona.numeroDocumento().isBlank()
                || persona.nombres() == null || persona.nombres().isBlank()
                || persona.apellidos() == null || persona.apellidos().isBlank()) {
            throw new IllegalArgumentException(
                    "Tipo/número de documento, nombres y apellidos son obligatorios");
        }
        if (!java.util.Set.of("CC", "TI", "CE", "PA")
                .contains(persona.tipoDocumento())) {
            throw new IllegalArgumentException("Tipo de documento no válido");
        }
    }

    private void require(Usuario actor, Role... allowed) {
        for (Role role : allowed) {
            if (actor.getRole() == role) {
                return;
            }
        }
        throw new SecurityException("Operación no permitida para el rol " + actor.getRole());
    }
}
