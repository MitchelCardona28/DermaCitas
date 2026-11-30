package com.mycompany.dermacitas.dao;

import com.mycompany.dermacitas.config.ConnectionFactory;
import com.mycompany.dermacitas.model.Usuario;
import com.mycompany.dermacitas.security.Role;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/** DAO for CU-01 authentication and CU-03 user management. */
public class UsuarioDAO {
    public Usuario authenticate(String username) throws SQLException {
        String sql = """
                SELECT u.id_usuario, u.id_persona, r.nombre, u.nombre_usuario,
                       u.contrasena_hash, u.estado
                FROM usuario u
                JOIN rol r ON r.id_rol = u.id_rol
                WHERE u.nombre_usuario = ?
                """;
        try (Connection connection = ConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, username);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    return null;
                }
                Role role = Role.valueOf(result.getString("nombre").toUpperCase()
                        .replace("Ó", "O"));
                return new Usuario(
                        result.getInt("id_usuario"),
                        result.getInt("id_persona"),
                        role,
                        result.getString("nombre_usuario"),
                        result.getString("estado"));
            }
        }
    }

    public String findPasswordHash(int idUsuario) throws SQLException {
        String sql = "SELECT contrasena_hash FROM usuario WHERE id_usuario = ?";
        try (Connection connection = ConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idUsuario);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? result.getString(1) : null;
            }
        }
    }

    public void updateLastAccess(int idUsuario) throws SQLException {
        String sql = "UPDATE usuario SET ultimo_acceso = NOW() WHERE id_usuario = ?";
        try (Connection connection = ConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idUsuario);
            statement.executeUpdate();
        }
    }

    public void changePassword(int idUsuario, String hash) throws SQLException {
        String sql = "UPDATE usuario SET contrasena_hash = ? WHERE id_usuario = ?";
        try (Connection connection = ConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, hash);
            statement.setInt(2, idUsuario);
            statement.executeUpdate();
        }
    }
}
