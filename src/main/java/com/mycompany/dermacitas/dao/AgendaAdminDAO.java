package com.mycompany.dermacitas.dao;

import com.mycompany.dermacitas.config.ConnectionFactory;
import com.mycompany.dermacitas.model.DermatologoResumen;
import com.mycompany.dermacitas.model.HorarioResumen;
import com.mycompany.dermacitas.model.Persona;
import com.mycompany.dermacitas.security.PasswordHasher;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Persistence for dermatologist, office and schedule administration CU-07/CU-08. */
public class AgendaAdminDAO {
    private final BitacoraDAO bitacoraDAO = new BitacoraDAO();

    public List<DermatologoResumen> listarDermatologos() throws SQLException {
        String sql = """
                SELECT d.id_dermatologo, p.nombres, p.apellidos,
                       e.nombre AS especialidad, d.registro_medico, d.estado
                FROM dermatologo d
                JOIN persona p ON p.id_persona = d.id_persona
                JOIN especialidad e ON e.id_especialidad = d.id_especialidad
                ORDER BY p.apellidos, p.nombres
                """;
        try (Connection connection = ConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            List<DermatologoResumen> rows = new ArrayList<>();
            while (result.next()) {
                rows.add(new DermatologoResumen(
                        result.getInt("id_dermatologo"),
                        result.getString("nombres"),
                        result.getString("apellidos"),
                        result.getString("especialidad"),
                        result.getString("registro_medico"),
                        result.getString("estado")));
            }
            return rows;
        }
    }

    public List<HorarioResumen> listarHorarios() throws SQLException {
        String sql = """
                SELECT h.id_horario, c.nombre AS consultorio,
                       CONCAT(p.nombres, ' ', p.apellidos) AS dermatologo,
                       h.dia_semana, h.hora_inicio, h.hora_fin, h.estado
                FROM horario_atencion h
                JOIN consultorio c ON c.id_consultorio = h.id_consultorio
                JOIN dermatologo d ON d.id_dermatologo = h.id_dermatologo
                JOIN persona p ON p.id_persona = d.id_persona
                ORDER BY h.dia_semana, h.hora_inicio
                """;
        try (Connection connection = ConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            List<HorarioResumen> rows = new ArrayList<>();
            while (result.next()) {
                rows.add(new HorarioResumen(
                        result.getInt("id_horario"),
                        result.getString("consultorio"),
                        result.getString("dermatologo"),
                        result.getInt("dia_semana"),
                        result.getTime("hora_inicio").toLocalTime(),
                        result.getTime("hora_fin").toLocalTime(),
                        result.getString("estado")));
            }
            return rows;
        }
    }

    public List<Object[]> listarEspecialidades() throws SQLException {
        String sql = "SELECT id_especialidad, nombre FROM especialidad "
                + "WHERE estado = 'ACTIVO' ORDER BY nombre";
        try (Connection connection = ConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            List<Object[]> rows = new ArrayList<>();
            while (result.next()) {
                rows.add(new Object[]{result.getInt(1), result.getString(2)});
            }
            return rows;
        }
    }

    public List<Object[]> listarConsultorios() throws SQLException {
        String sql = "SELECT id_consultorio, nombre FROM consultorio "
                + "WHERE estado = 'ACTIVO' ORDER BY nombre";
        try (Connection connection = ConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            List<Object[]> rows = new ArrayList<>();
            while (result.next()) {
                rows.add(new Object[]{result.getInt(1), result.getString(2)});
            }
            return rows;
        }
    }

    public void crearDermatologo(Persona persona, int specialtyId,
                                String medicalRegistration, String username,
                                char[] temporaryPassword, int actorId)
            throws SQLException {
        String passwordHash = PasswordHasher.hash(temporaryPassword);
        try (Connection connection = ConnectionFactory.getConnection()) {
            connection.setAutoCommit(false);
            try {
                int personId = insertPersona(connection, persona);
                int doctorId;
                try (PreparedStatement statement = connection.prepareStatement(
                        "INSERT INTO dermatologo "
                        + "(id_persona, id_especialidad, registro_medico, estado) "
                        + "SELECT ?, id_especialidad, ?, 'ACTIVO' FROM especialidad "
                        + "WHERE id_especialidad = ? AND estado = 'ACTIVO'",
                        PreparedStatement.RETURN_GENERATED_KEYS)) {
                    statement.setInt(1, personId);
                    statement.setString(2, medicalRegistration.trim());
                    statement.setInt(3, specialtyId);
                    if (statement.executeUpdate() != 1) {
                        throw new IllegalArgumentException(
                                "La especialidad no existe o está inactiva");
                    }
                    try (ResultSet keys = statement.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("No se generó el dermatólogo");
                        }
                        doctorId = keys.getInt(1);
                    }
                }
                try (PreparedStatement statement = connection.prepareStatement("""
                        INSERT INTO usuario
                        (id_persona, id_rol, nombre_usuario, contrasena_hash, estado)
                        SELECT ?, id_rol, ?, ?, 'ACTIVO'
                        FROM rol WHERE nombre = 'Dermatólogo'
                        """)) {
                    statement.setInt(1, personId);
                    statement.setString(2, username.trim());
                    statement.setString(3, passwordHash);
                    if (statement.executeUpdate() != 1) {
                        throw new SQLException("No se encontró el rol Dermatólogo");
                    }
                }
                bitacoraDAO.insert(connection, actorId, "CREAR",
                        "dermatologo", doctorId, "Dermatólogo registrado");
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(true);
            }
        } finally {
            Arrays.fill(temporaryPassword, '\0');
        }
    }

    public void darDeBajaDermatologo(int doctorId, int actorId)
            throws SQLException {
        try (Connection connection = ConnectionFactory.getConnection()) {
            connection.setAutoCommit(false);
            try {
                int personId;
                try (PreparedStatement statement = connection.prepareStatement(
                        "SELECT id_persona FROM dermatologo "
                        + "WHERE id_dermatologo = ? AND estado = 'ACTIVO' FOR UPDATE")) {
                    statement.setInt(1, doctorId);
                    try (ResultSet result = statement.executeQuery()) {
                        if (!result.next()) {
                            throw new IllegalArgumentException(
                                    "Dermatólogo no encontrado o ya inactivo");
                        }
                        personId = result.getInt(1);
                    }
                }
                try (PreparedStatement statement = connection.prepareStatement(
                        "UPDATE dermatologo SET estado = 'INACTIVO' "
                        + "WHERE id_dermatologo = ?")) {
                    statement.setInt(1, doctorId);
                    statement.executeUpdate();
                }
                try (PreparedStatement statement = connection.prepareStatement("""
                        UPDATE usuario SET estado = 'INACTIVO'
                        WHERE id_persona = ?
                          AND id_rol = (SELECT id_rol FROM rol WHERE nombre = 'Dermatólogo')
                        """)) {
                    statement.setInt(1, personId);
                    if (statement.executeUpdate() != 1) {
                        throw new SQLException(
                                "No se encontró la cuenta de usuario del dermatólogo");
                    }
                }
                bitacoraDAO.insert(connection, actorId, "MODIFICAR",
                        "dermatologo", doctorId,
                        "Baja lógica y cuenta de usuario desactivada");
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    public void crearConsultorio(String name, String location, int actorId)
            throws SQLException {
        try (Connection connection = ConnectionFactory.getConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO consultorio (nombre, ubicacion, estado) "
                    + "VALUES (?, ?, 'ACTIVO')",
                    PreparedStatement.RETURN_GENERATED_KEYS)) {
                statement.setString(1, name.trim());
                statement.setString(2, location);
                statement.executeUpdate();
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new SQLException("No se generó el consultorio");
                    }
                    bitacoraDAO.insert(connection, actorId, "CREAR",
                            "consultorio", keys.getInt(1), "Consultorio creado");
                }
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    public void crearHorario(int doctorId, int officeId, int weekday,
                             LocalTime start, LocalTime end, int actorId)
            throws SQLException {
        if (weekday < 1 || weekday > 7 || start == null || end == null
                || !end.isAfter(start)) {
            throw new IllegalArgumentException("Día u horas del horario no válidos");
        }
        try (Connection connection = ConnectionFactory.getConnection()) {
            connection.setAutoCommit(false);
            try {
                lockActiveResource(connection,
                        "SELECT id_dermatologo FROM dermatologo "
                        + "WHERE id_dermatologo = ? AND estado = 'ACTIVO'",
                        doctorId, "El dermatólogo no existe o está inactivo");
                lockActiveResource(connection,
                        "SELECT id_consultorio FROM consultorio "
                        + "WHERE id_consultorio = ? AND estado = 'ACTIVO'",
                        officeId, "El consultorio no existe o está inactivo");
                String overlap = """
                        SELECT 1 FROM horario_atencion
                        WHERE estado = 'ACTIVO' AND dia_semana = ?
                          AND (id_dermatologo = ? OR id_consultorio = ?)
                          AND ? < hora_fin AND ? > hora_inicio
                        FOR UPDATE
                        """;
                try (PreparedStatement statement = connection.prepareStatement(overlap)) {
                    statement.setInt(1, weekday);
                    statement.setInt(2, doctorId);
                    statement.setInt(3, officeId);
                    statement.setTime(4, Time.valueOf(start));
                    statement.setTime(5, Time.valueOf(end));
                    try (ResultSet result = statement.executeQuery()) {
                        if (result.next()) {
                            throw new IllegalArgumentException(
                                    "El dermatólogo o consultorio ya tiene un horario solapado");
                        }
                    }
                }
                int id;
                try (PreparedStatement statement = connection.prepareStatement(
                        "INSERT INTO horario_atencion "
                        + "(id_dermatologo, id_consultorio, dia_semana, hora_inicio, hora_fin, estado) "
                        + "VALUES (?, ?, ?, ?, ?, 'ACTIVO')",
                        PreparedStatement.RETURN_GENERATED_KEYS)) {
                    statement.setInt(1, doctorId);
                    statement.setInt(2, officeId);
                    statement.setInt(3, weekday);
                    statement.setTime(4, Time.valueOf(start));
                    statement.setTime(5, Time.valueOf(end));
                    statement.executeUpdate();
                    try (ResultSet keys = statement.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("No se generó el horario");
                        }
                        id = keys.getInt(1);
                    }
                }
                bitacoraDAO.insert(connection, actorId, "CREAR",
                        "horario_atencion", id, "Horario creado");
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    public void cambiarEstadoHorario(int scheduleId, String state, int actorId)
            throws SQLException {
        if (!"ACTIVO".equals(state) && !"INACTIVO".equals(state)) {
            throw new IllegalArgumentException("Estado de horario inválido");
        }
        try (Connection connection = ConnectionFactory.getConnection()) {
            connection.setAutoCommit(false);
            try {
                int doctorId;
                int officeId;
                int weekday;
                LocalTime start;
                LocalTime end;
                try (PreparedStatement statement = connection.prepareStatement(
                        "SELECT id_dermatologo, id_consultorio, dia_semana, "
                        + "hora_inicio, hora_fin FROM horario_atencion "
                        + "WHERE id_horario = ? FOR UPDATE")) {
                    statement.setInt(1, scheduleId);
                    try (ResultSet result = statement.executeQuery()) {
                        if (!result.next()) {
                            throw new IllegalArgumentException("Horario no encontrado");
                        }
                        doctorId = result.getInt("id_dermatologo");
                        officeId = result.getInt("id_consultorio");
                        weekday = result.getInt("dia_semana");
                        start = result.getTime("hora_inicio").toLocalTime();
                        end = result.getTime("hora_fin").toLocalTime();
                    }
                }
                if ("ACTIVO".equals(state)) {
                    lockActiveResource(connection,
                            "SELECT id_dermatologo FROM dermatologo "
                            + "WHERE id_dermatologo = ? AND estado = 'ACTIVO'",
                            doctorId, "El dermatólogo no existe o está inactivo");
                    lockActiveResource(connection,
                            "SELECT id_consultorio FROM consultorio "
                            + "WHERE id_consultorio = ? AND estado = 'ACTIVO'",
                            officeId, "El consultorio no existe o está inactivo");
                    String overlap = """
                            SELECT 1 FROM horario_atencion
                            WHERE estado = 'ACTIVO' AND dia_semana = ?
                              AND (id_dermatologo = ? OR id_consultorio = ?)
                              AND ? < hora_fin AND ? > hora_inicio
                              AND id_horario <> ?
                            FOR UPDATE
                            """;
                    try (PreparedStatement statement = connection.prepareStatement(overlap)) {
                        statement.setInt(1, weekday);
                        statement.setInt(2, doctorId);
                        statement.setInt(3, officeId);
                        statement.setTime(4, Time.valueOf(start));
                        statement.setTime(5, Time.valueOf(end));
                        statement.setInt(6, scheduleId);
                        try (ResultSet result = statement.executeQuery()) {
                            if (result.next()) {
                                throw new IllegalArgumentException(
                                        "El dermatólogo o consultorio ya tiene un horario solapado");
                            }
                        }
                    }
                }
                try (PreparedStatement statement = connection.prepareStatement(
                        "UPDATE horario_atencion SET estado = ? WHERE id_horario = ?")) {
                    statement.setString(1, state);
                    statement.setInt(2, scheduleId);
                    statement.executeUpdate();
                }
                bitacoraDAO.insert(connection, actorId, "MODIFICAR",
                        "horario_atencion", scheduleId,
                        "Estado del horario cambiado a " + state);
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    private void lockActiveResource(Connection connection, String sql, int id,
                                    String message) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                sql + " FOR UPDATE")) {
            statement.setInt(1, id);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new IllegalArgumentException(message);
                }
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
}
