package com.mycompany.dermacitas.dao;

import com.mycompany.dermacitas.config.ConnectionFactory;
import com.mycompany.dermacitas.model.Cita;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/** JDBC access for appointment use cases CU-10 to CU-15. */
public class CitaDAO {
    private final BitacoraDAO bitacoraDAO = new BitacoraDAO();

    public boolean existsCrossing(Connection connection, int idDermatologo,
                                  int idConsultorio, int idPaciente,
                                  LocalDate date, LocalTime start,
                                  int durationMinutes, Integer excludedId)
            throws SQLException {
        String sql = """
                SELECT 1
                FROM cita c
                JOIN servicio s ON s.id_servicio = c.id_servicio
                WHERE c.estado NOT IN ('CANCELADA', 'NO_ATENDIDA')
                  AND c.fecha = ?
                  AND (? < ADDTIME(c.hora_inicio, SEC_TO_TIME(s.duracion_min * 60))
                       AND ADDTIME(?, SEC_TO_TIME(? * 60)) > c.hora_inicio)
                  AND (c.id_dermatologo = ? OR c.id_consultorio = ? OR c.id_paciente = ?)
                  """ + (excludedId == null ? "" : " AND c.id_cita <> ? ");
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setDate(1, Date.valueOf(date));
            statement.setTime(2, Time.valueOf(start));
            statement.setTime(3, Time.valueOf(start));
            statement.setInt(4, durationMinutes);
            statement.setInt(5, idDermatologo);
            statement.setInt(6, idConsultorio);
            statement.setInt(7, idPaciente);
            if (excludedId != null) {
                statement.setInt(8, excludedId);
            }
            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        }
    }

    public Cita schedule(int idPaciente, int idDermatologo, int idServicio,
                         int idConsultorio, int idUsuario, LocalDate date,
                         LocalTime start) throws SQLException {
        try (Connection connection = ConnectionFactory.getConnection()) {
            connection.setAutoCommit(false);
            try {
                int duration = findDuration(connection, idServicio);
                if (date.isBefore(LocalDate.now())) {
                    throw new IllegalArgumentException("La cita debe tener fecha futura");
                }
                if (existsCrossing(connection, idDermatologo, idConsultorio,
                        idPaciente, date, start, duration, null)) {
                    throw new IllegalArgumentException("Existe un cruce de dermatólogo, consultorio o paciente");
                }
                String insert = """
                        INSERT INTO cita
                        (id_paciente, id_dermatologo, id_servicio, id_consultorio,
                         id_usuario_registra, fecha, hora_inicio, estado)
                        VALUES (?, ?, ?, ?, ?, ?, ?, 'PROGRAMADA')
                        """;
                int id;
                try (PreparedStatement statement = connection.prepareStatement(
                        insert, PreparedStatement.RETURN_GENERATED_KEYS)) {
                    statement.setInt(1, idPaciente);
                    statement.setInt(2, idDermatologo);
                    statement.setInt(3, idServicio);
                    statement.setInt(4, idConsultorio);
                    statement.setInt(5, idUsuario);
                    statement.setDate(6, Date.valueOf(date));
                    statement.setTime(7, Time.valueOf(start));
                    statement.executeUpdate();
                    try (ResultSet keys = statement.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("No se generó el identificador de cita");
                        }
                        id = keys.getInt(1);
                    }
                }
                bitacoraDAO.insert(connection, idUsuario, "CREAR", "cita", id,
                        "Cita registrada en estado PROGRAMADA");
                connection.commit();
                return new Cita(id, idPaciente, idDermatologo, idServicio,
                        idConsultorio, date, start, "PROGRAMADA");
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    public List<Cita> listDaily(LocalDate date, Integer idDermatologo)
            throws SQLException {
        String sql = """
                SELECT id_cita, id_paciente, id_dermatologo, id_servicio,
                       id_consultorio, fecha, hora_inicio, estado
                FROM cita
                WHERE fecha = ?
                """ + (idDermatologo == null ? "" : " AND id_dermatologo = ? ")
                + " ORDER BY hora_inicio";
        try (Connection connection = ConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setDate(1, Date.valueOf(date));
            if (idDermatologo != null) {
                statement.setInt(2, idDermatologo);
            }
            try (ResultSet result = statement.executeQuery()) {
                List<Cita> citas = new ArrayList<>();
                while (result.next()) {
                    citas.add(new Cita(
                            result.getInt("id_cita"),
                            result.getInt("id_paciente"),
                            result.getInt("id_dermatologo"),
                            result.getInt("id_servicio"),
                            result.getInt("id_consultorio"),
                            result.getDate("fecha").toLocalDate(),
                            result.getTime("hora_inicio").toLocalTime(),
                            result.getString("estado")));
                }
                return citas;
            }
        }
    }

    private int findDuration(Connection connection, int idServicio)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT duracion_min FROM servicio WHERE id_servicio = ?")) {
            statement.setInt(1, idServicio);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new IllegalArgumentException("El servicio no existe");
                }
                return result.getInt(1);
            }
        }
    }
}
