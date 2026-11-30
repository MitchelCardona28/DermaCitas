package com.mycompany.dermacitas.controller;

import com.mycompany.dermacitas.dao.UsuarioDAO;
import com.mycompany.dermacitas.model.Persona;
import com.mycompany.dermacitas.model.Usuario;
import com.mycompany.dermacitas.model.UsuarioResumen;
import com.mycompany.dermacitas.security.PasswordHasher;
import com.mycompany.dermacitas.security.Role;
import java.sql.SQLException;
import java.util.List;

/** Controller for administrator-only staff account management CU-03. */
public class UsuarioController {
    private final UsuarioDAO usuarioDAO = new UsuarioDAO();

    public List<UsuarioResumen> listar(Usuario actor) throws SQLException {
        requireAdministrator(actor);
        return usuarioDAO.listarPersonal();
    }

    public int crear(Usuario actor, Persona persona, String username,
                     String roleName, char[] temporaryPassword) throws SQLException {
        requireAdministrator(actor);
        if (persona.tipoDocumento() == null || persona.tipoDocumento().isBlank()
                || persona.numeroDocumento() == null || persona.numeroDocumento().isBlank()
                || persona.nombres() == null || persona.nombres().isBlank()
                || persona.apellidos() == null || persona.apellidos().isBlank()
                || username == null || username.isBlank()) {
            throw new IllegalArgumentException("Complete los campos obligatorios");
        }
        if (!PasswordHasher.isStrong(new String(temporaryPassword))) {
            throw new IllegalArgumentException(
                    "La contraseña temporal debe tener 8 caracteres, mayúscula, minúscula y número");
        }
        return usuarioDAO.crearPersonal(persona, username.trim(), roleName,
                temporaryPassword, actor.getId());
    }

    public void cambiarEstado(Usuario actor, int idUsuario, String estado)
            throws SQLException {
        requireAdministrator(actor);
        usuarioDAO.cambiarEstadoPersonal(idUsuario, estado, actor.getId());
    }

    public void actualizar(Usuario actor, int idUsuario, String username,
                           String roleName, String names, String surnames)
            throws SQLException {
        requireAdministrator(actor);
        if (username == null || username.isBlank()
                || names == null || names.isBlank()
                || surnames == null || surnames.isBlank()) {
            throw new IllegalArgumentException("Complete los campos obligatorios");
        }
        usuarioDAO.actualizarPersonal(idUsuario, username, roleName,
                names, surnames, actor.getId());
    }

    private void requireAdministrator(Usuario actor) {
        if (actor.getRole() != Role.ADMINISTRADOR) {
            throw new SecurityException("Solo el Administrador puede gestionar personal");
        }
    }
}
