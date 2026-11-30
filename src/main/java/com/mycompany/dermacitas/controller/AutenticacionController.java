package com.mycompany.dermacitas.controller;

import com.mycompany.dermacitas.dao.UsuarioDAO;
import com.mycompany.dermacitas.model.Usuario;
import com.mycompany.dermacitas.security.PasswordHasher;
import java.sql.SQLException;

/** Controller for CU-01 and CU-02. */
public class AutenticacionController {
    private final UsuarioDAO usuarioDAO = new UsuarioDAO();

    public Usuario login(String username, char[] password)
            throws SQLException, IllegalArgumentException {
        Usuario usuario = usuarioDAO.authenticate(username);
        if (usuario == null) {
            throw new IllegalArgumentException("Credenciales inválidas");
        }
        if (!"ACTIVO".equals(usuario.getState())) {
            throw new IllegalArgumentException("La cuenta está inactiva");
        }
        String hash = usuarioDAO.findPasswordHash(usuario.getId());
        if (!PasswordHasher.matches(password, hash)) {
            throw new IllegalArgumentException("Credenciales inválidas");
        }
        usuarioDAO.updateLastAccess(usuario.getId());
        return usuario;
    }

    public void changePassword(Usuario usuario, char[] current,
                               char[] replacement, char[] confirmation)
            throws SQLException, IllegalArgumentException {
        String currentHash = usuarioDAO.findPasswordHash(usuario.getId());
        if (!PasswordHasher.matches(current, currentHash)) {
            throw new IllegalArgumentException("La contraseña actual no coincide");
        }
        String replacementText = new String(replacement);
        if (!java.util.Arrays.equals(replacement, confirmation)) {
            throw new IllegalArgumentException("La nueva contraseña y su confirmación no coinciden");
        }
        if (!PasswordHasher.isStrong(replacementText)) {
            throw new IllegalArgumentException(
                    "La nueva contraseña debe tener al menos 8 caracteres, mayúscula, minúscula y número");
        }
        usuarioDAO.changePassword(usuario.getId(), PasswordHasher.hash(replacement));
    }
}
