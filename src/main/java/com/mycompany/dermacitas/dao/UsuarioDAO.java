package com.mycompany.dermacitas.dao;

import com.mycompany.dermacitas.config.ConnectionFactory;
import com.mycompany.dermacitas.config.TransactionManager;
import com.mycompany.dermacitas.model.Persona;
import com.mycompany.dermacitas.model.Usuario;
import com.mycompany.dermacitas.model.UsuarioResumen;
import com.mycompany.dermacitas.security.Role;
import com.mycompany.dermacitas.security.PasswordHasher;
import java.sql.Date;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** DAO for CU-01 authentication and CU-03 user management. */
public class UsuarioDAO {
    private final BitacoraDAO bitacoraDAO = new BitacoraDAO();

    public List<UsuarioResumen> listarPersonal() throws SQLException {
        String sql = """
                SELECT u.id_usuario, u.nombre_usuario, r.nombre AS rol,
                       p.nombres, p.apellidos, u.estado
                FROM usuario u
                JOIN rol r ON r.id_rol = u.id_rol
                JOIN persona p ON p.id_persona = u.id_persona
                WHERE r.nombre IN ('Recepcionista', 'Auditor')
                ORDER BY p.apellidos, p.nombres
                """;
        try (Connection connection = ConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            List<UsuarioResumen> accounts = new ArrayList<>();
            while (result.next()) {
                accounts.add(new UsuarioResumen(
                        result.getInt("id_usuario"),
                        result.getString("nombre_usuario"),
                        result.getString("rol"),
                        result.getString("nombres"),
                        result.getString("apellidos"),
                        result.getString("estado")));
            }
            return accounts;
        }
    }

    public int crearPersonal(Persona persona, String username, String roleName,
                             char[] temporaryPassword, int actorId)
            throws SQLException {
        if (!"Recepcionista".equals(roleName) && !"Auditor".equals(roleName)) {
            throw new IllegalArgumentException("Rol de personal no permitido");
        }
        String passwordHash = PasswordHasher.hash(temporaryPassword);
        try {
            return TransactionManager.inTransaction("crear cuenta de personal",
                    connection -> {
                int idPersona = insertPersona(connection, persona);
                String sql = """
                        INSERT INTO usuario
                        (id_persona, id_rol, nombre_usuario, contrasena_hash, estado)
                        SELECT ?, id_rol, ?, ?, 'ACTIVO'
                        FROM rol WHERE nombre = ?
                        """;
                int idUsuario;
                try (PreparedStatement statement = connection.prepareStatement(
                        sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
                    statement.setInt(1, idPersona);
                    statement.setString(2, username);
                    statement.setString(3, passwordHash);
                    statement.setString(4, roleName);
                    if (statement.executeUpdate() != 1) {
                        throw new SQLException("No se encontró el rol solicitado");
                    }
                    try (ResultSet keys = statement.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("No se generó la cuenta de usuario");
                        }
                        idUsuario = keys.getInt(1);
                    }
                }
                bitacoraDAO.insert(connection, actorId, "CREAR",
                        "usuario", idUsuario, "Cuenta de personal creada");
                return idUsuario;
            });
        } finally {
            java.util.Arrays.fill(temporaryPassword, '\0');
        }
    }

    public void cambiarEstadoPersonal(int idUsuario, String estado, int actorId)
            throws SQLException {
        if (!"ACTIVO".equals(estado) && !"INACTIVO".equals(estado)) {
            throw new IllegalArgumentException("Estado de cuenta no válido");
        }
        String sql = """
                UPDATE usuario
                SET estado = ?
                WHERE id_usuario = ?
                  AND id_rol IN (
                    SELECT id_rol FROM rol WHERE nombre IN ('Recepcionista', 'Auditor')
                  )
                """;
        TransactionManager.runAtomically("cambiar estado de cuenta de personal",
                connection -> {
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, estado);
                statement.setInt(2, idUsuario);
                if (statement.executeUpdate() != 1) {
                    throw new IllegalArgumentException("Cuenta de personal no encontrada");
                }
                bitacoraDAO.insert(connection, actorId, "MODIFICAR",
                        "usuario", idUsuario, "Estado cambiado a " + estado);
            }
            return null;
        });
    }

    public void actualizarPersonal(int idUsuario, String username, String roleName,
                                   String names, String surnames, int actorId)
            throws SQLException {
        if (!"Recepcionista".equals(roleName) && !"Auditor".equals(roleName)) {
            throw new IllegalArgumentException("Rol de personal no permitido");
        }
        TransactionManager.runAtomically("actualizar cuenta de personal",
                connection -> {
            String accountSql = """
                    UPDATE usuario u
                    JOIN rol r ON r.nombre = ?
                    SET u.nombre_usuario = ?, u.id_rol = r.id_rol
                    WHERE u.id_usuario = ?
                      AND u.id_rol IN (
                        SELECT id_rol FROM rol
                        WHERE nombre IN ('Recepcionista', 'Auditor')
                      )
                    """;
            try (PreparedStatement statement = connection.prepareStatement(accountSql)) {
                statement.setString(1, roleName);
                statement.setString(2, username.trim());
                statement.setInt(3, idUsuario);
                if (statement.executeUpdate() != 1) {
                    throw new IllegalArgumentException(
                            "Cuenta de personal no encontrada");
                }
            }
            try (PreparedStatement statement = connection.prepareStatement("""
                    UPDATE persona p
                    JOIN usuario u ON u.id_persona = p.id_persona
                    SET p.nombres = ?, p.apellidos = ?
                    WHERE u.id_usuario = ?
                    """)) {
                statement.setString(1, names.trim());
                statement.setString(2, surnames.trim());
                statement.setInt(3, idUsuario);
                if (statement.executeUpdate() != 1) {
                    throw new SQLException("No se encontró la persona de la cuenta");
                }
            }
            bitacoraDAO.insert(connection, actorId, "MODIFICAR",
                    "usuario", idUsuario, "Cuenta de personal actualizada");
            return null;
        });
    }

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
                return new Usuario(
                        result.getInt("id_usuario"),
                        result.getInt("id_persona"),
                        mapRole(result.getString("nombre")),
                        result.getString("nombre_usuario"),
                        result.getString("estado"));
            }
        }
    }

    /**
     * Maps the {@code rol.nombre} label of the database to the {@link Role}
     * enum.
     *
     * <p>
     * The catalog stores Spanish labels with accents ("Dermatólogo"), while the
     * enum constants are unaccented. The conversion strips accents explicitly
     * instead of only replacing the {@code Ó} of one label, so an unknown or
     * mis-typed role fails with a clear message instead of a raw
     * {@link IllegalArgumentException} from {@link Role#valueOf(String)}.
     * </p>
     *
     * @param roleName label read from {@code rol.nombre}
     * @return the matching role
     * @throws SQLException if the label does not correspond to a known role
     */
    private static Role mapRole(String roleName) throws SQLException {
        if (roleName == null) {
            throw new SQLException("La cuenta tiene un rol nulo");
        }
        String normalized = java.text.Normalizer
                .normalize(roleName.trim(), java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toUpperCase(java.util.Locale.ROOT)
                .replace(' ', '_');
        try {
            return Role.valueOf(normalized);
        } catch (IllegalArgumentException exception) {
            throw new SQLException("Rol desconocido en la cuenta: " + roleName, exception);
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
        TransactionManager.runAtomically("registrar inicio de sesión",
                connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE usuario SET ultimo_acceso = NOW() WHERE id_usuario = ?")) {
                statement.setInt(1, idUsuario);
                statement.executeUpdate();
            }
            bitacoraDAO.insert(connection, idUsuario, "INICIAR_SESION",
                    "usuario", idUsuario, "Inicio de sesión exitoso");
            return null;
        });
    }

    public void changePassword(int idUsuario, String hash) throws SQLException {
        TransactionManager.runAtomically("cambiar contraseña", connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE usuario SET contrasena_hash = ? WHERE id_usuario = ?")) {
                statement.setString(1, hash);
                statement.setInt(2, idUsuario);
                statement.executeUpdate();
            }
            bitacoraDAO.insert(connection, idUsuario, "MODIFICAR",
                    "usuario", idUsuario, "Contraseña actualizada");
            return null;
        });
    }

    private int insertPersona(Connection connection, Persona persona)
            throws SQLException {
        String sql = """
                INSERT INTO persona
                (tipo_documento, numero_documento, nombres, apellidos,
                 fecha_nacimiento, telefono, correo, direccion)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement statement = connection.prepareStatement(
                sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, persona.tipoDocumento());
            statement.setString(2, persona.numeroDocumento());
            statement.setString(3, persona.nombres());
            statement.setString(4, persona.apellidos());
            if (persona.fechaNacimiento() == null) {
                statement.setNull(5, java.sql.Types.DATE);
            } else {
                statement.setDate(5, Date.valueOf(persona.fechaNacimiento()));
            }
            statement.setString(6, persona.telefono());
            statement.setString(7, persona.correo());
            statement.setString(8, persona.direccion());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("No se generó la persona");
                }
                return keys.getInt(1);
            }
        }
    }
}
