package com.mycompany.dermacitas.dao;

import com.mycompany.dermacitas.config.ConnectionFactory;
import com.mycompany.dermacitas.model.Persona;
import com.mycompany.dermacitas.security.PasswordHasher;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/** Persistence for patient registration and personal data use cases CU-04/05. */
public class PacienteDAO {
    private final BitacoraDAO bitacoraDAO = new BitacoraDAO();

    public int register(Persona persona, String username, char[] temporaryPassword,
                        int idUsuarioRegistra) throws SQLException {
        String hash = PasswordHasher.hash(temporaryPassword);
        try (Connection connection = ConnectionFactory.getConnection()) {
            connection.setAutoCommit(false);
            try {
                int idPersona = insertPersona(connection, persona);
                int idPaciente = insertPaciente(connection, idPersona);
                int idUsuario = insertUser(connection, idPersona, username, hash);
                bitacoraDAO.insert(connection, idUsuarioRegistra, "CREAR",
                        "paciente", idPaciente, "Paciente y cuenta registrados");
                connection.commit();
                return idPaciente;
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(true);
            }
        } finally {
            java.util.Arrays.fill(temporaryPassword, '\0');
        }
    }

    public Persona findByDocument(String type, String number) throws SQLException {
        String sql = """
                SELECT p.id_persona, p.tipo_documento, p.numero_documento,
                       p.nombres, p.apellidos, p.fecha_nacimiento,
                       p.telefono, p.correo, p.direccion
                FROM persona p
                JOIN paciente pa ON pa.id_persona = p.id_persona
                WHERE p.tipo_documento = ? AND p.numero_documento = ?
                  AND pa.estado = 'ACTIVO'
                """;
        try (Connection connection = ConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, type);
            statement.setString(2, number);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? mapPersona(result) : null;
            }
        }
    }

    public Persona findByPersonId(int idPersona) throws SQLException {
        String sql = """
                SELECT p.id_persona, p.tipo_documento, p.numero_documento,
                       p.nombres, p.apellidos, p.fecha_nacimiento,
                       p.telefono, p.correo, p.direccion
                FROM persona p
                JOIN paciente pa ON pa.id_persona = p.id_persona
                WHERE p.id_persona = ? AND pa.estado = 'ACTIVO'
                """;
        try (Connection connection = ConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idPersona);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? mapPersona(result) : null;
            }
        }
    }

    public void updateContact(Persona persona, int idUsuario) throws SQLException {
        String sql = """
                UPDATE persona
                SET telefono = ?, correo = ?, direccion = ?
                WHERE id_persona = ?
                """;
        try (Connection connection = ConnectionFactory.getConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setString(1, persona.telefono());
                statement.setString(2, persona.correo());
                statement.setString(3, persona.direccion());
                statement.setInt(4, persona.id());
                if (statement.executeUpdate() != 1) {
                    throw new IllegalArgumentException("La persona ya no está disponible");
                }
                bitacoraDAO.insert(connection, idUsuario, "MODIFICAR",
                        "persona", persona.id(), "Datos de contacto actualizados");
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(true);
            }
        }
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

    private int insertPaciente(Connection connection, int idPersona)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO paciente (id_persona, fecha_registro, estado) "
                + "VALUES (?, CURRENT_DATE, 'ACTIVO')",
                PreparedStatement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, idPersona);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("No se generó el paciente");
                }
                return keys.getInt(1);
            }
        }
    }

    private int insertUser(Connection connection, int idPersona,
                           String username, String passwordHash)
            throws SQLException {
        String sql = """
                INSERT INTO usuario
                (id_persona, id_rol, nombre_usuario, contrasena_hash, estado)
                SELECT ?, id_rol, ?, ?, 'ACTIVO'
                FROM rol WHERE nombre = 'Paciente'
                """;
        try (PreparedStatement statement = connection.prepareStatement(
                sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, idPersona);
            statement.setString(2, username);
            statement.setString(3, passwordHash);
            if (statement.executeUpdate() != 1) {
                throw new SQLException("No se encontró el rol Paciente");
            }
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("No se generó la cuenta de usuario");
                }
                return keys.getInt(1);
            }
        }
    }

    private Persona mapPersona(ResultSet result) throws SQLException {
        Date birth = result.getDate("fecha_nacimiento");
        return new Persona(
                result.getInt("id_persona"),
                result.getString("tipo_documento"),
                result.getString("numero_documento"),
                result.getString("nombres"),
                result.getString("apellidos"),
                birth == null ? null : birth.toLocalDate(),
                result.getString("telefono"),
                result.getString("correo"),
                result.getString("direccion"));
    }
}
