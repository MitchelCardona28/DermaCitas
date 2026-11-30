package com.mycompany.dermacitas.dao;

import com.mycompany.dermacitas.config.ConnectionFactory;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** JDBC persistence for specialty and service catalogs CU-06. */
public class CatalogoDAO {
    private final BitacoraDAO bitacoraDAO = new BitacoraDAO();

    public List<Object[]> listarEspecialidades() throws SQLException {
        String sql = "SELECT id_especialidad, nombre, descripcion, estado "
                + "FROM especialidad ORDER BY nombre";
        try (Connection connection = ConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            List<Object[]> rows = new ArrayList<>();
            while (result.next()) {
                rows.add(new Object[]{result.getInt(1), result.getString(2),
                    result.getString(3), result.getString(4)});
            }
            return rows;
        }
    }

    public List<Object[]> listarServicios() throws SQLException {
        String sql = """
                SELECT s.id_servicio, e.nombre AS especialidad, s.nombre,
                       s.duracion_min, s.precio, s.estado, s.descripcion
                FROM servicio s JOIN especialidad e
                  ON e.id_especialidad = s.id_especialidad
                ORDER BY e.nombre, s.nombre
                """;
        try (Connection connection = ConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            List<Object[]> rows = new ArrayList<>();
            while (result.next()) {
                rows.add(new Object[]{result.getInt("id_servicio"),
                    result.getString("especialidad"), result.getString("nombre"),
                    result.getInt("duracion_min"), result.getBigDecimal("precio"),
                    result.getString("estado"), result.getString("descripcion")});
            }
            return rows;
        }
    }

    public void crearEspecialidad(String name, String description, int actorId)
            throws SQLException {
        try (Connection connection = ConnectionFactory.getConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO especialidad (nombre, descripcion, estado) "
                    + "VALUES (?, ?, 'ACTIVO')",
                    PreparedStatement.RETURN_GENERATED_KEYS)) {
                statement.setString(1, name.trim());
                statement.setString(2, description);
                statement.executeUpdate();
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new SQLException("No se generó la especialidad");
                    }
                    bitacoraDAO.insert(connection, actorId, "CREAR",
                            "especialidad", keys.getInt(1), "Especialidad creada");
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

    public void actualizarEspecialidad(int id, String name, String description,
                                       int actorId) throws SQLException {
        try (Connection connection = ConnectionFactory.getConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE especialidad SET nombre = ?, descripcion = ? "
                    + "WHERE id_especialidad = ?")) {
                statement.setString(1, name.trim());
                statement.setString(2, description);
                statement.setInt(3, id);
                if (statement.executeUpdate() != 1) {
                    throw new IllegalArgumentException("Especialidad no encontrada");
                }
                bitacoraDAO.insert(connection, actorId, "MODIFICAR",
                        "especialidad", id, "Datos de especialidad actualizados");
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    public void cambiarEstadoEspecialidad(int id, String state, int actorId)
            throws SQLException {
        if (!"ACTIVO".equals(state) && !"INACTIVO".equals(state)) {
            throw new IllegalArgumentException("Estado de especialidad inválido");
        }
        try (Connection connection = ConnectionFactory.getConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE especialidad SET estado = ? WHERE id_especialidad = ?")) {
                statement.setString(1, state);
                statement.setInt(2, id);
                if (statement.executeUpdate() != 1) {
                    throw new IllegalArgumentException("Especialidad no encontrada");
                }
                bitacoraDAO.insert(connection, actorId, "MODIFICAR",
                        "especialidad", id, "Estado cambiado a " + state);
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    public void crearServicio(int specialtyId, String name, int minutes,
                              BigDecimal price, String description, int actorId)
            throws SQLException {
        if (minutes <= 0 || price.signum() < 0) {
            throw new IllegalArgumentException(
                    "Duración debe ser positiva y precio no negativo");
        }
        try (Connection connection = ConnectionFactory.getConnection()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement duplicate = connection.prepareStatement(
                        "SELECT 1 FROM servicio WHERE LOWER(nombre) = LOWER(?)")) {
                    duplicate.setString(1, name.trim());
                    try (ResultSet result = duplicate.executeQuery()) {
                        if (result.next()) {
                            throw new IllegalArgumentException(
                                    "Ya existe un servicio con ese nombre");
                        }
                    }
                }
                String sql = """
                        INSERT INTO servicio
                        (id_especialidad, nombre, descripcion, duracion_min, precio, estado)
                        SELECT e.id_especialidad, ?, ?, ?, ?, 'ACTIVO'
                        FROM especialidad e
                        WHERE e.id_especialidad = ? AND e.estado = 'ACTIVO'
                        """;
                try (PreparedStatement statement = connection.prepareStatement(
                        sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
                    statement.setString(1, name.trim());
                    statement.setString(2, description);
                    statement.setInt(3, minutes);
                    statement.setBigDecimal(4, price);
                    statement.setInt(5, specialtyId);
                    if (statement.executeUpdate() != 1) {
                        throw new IllegalArgumentException(
                                "La especialidad no existe o está inactiva");
                    }
                    try (ResultSet keys = statement.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("No se generó el servicio");
                        }
                        bitacoraDAO.insert(connection, actorId, "CREAR",
                                "servicio", keys.getInt(1), "Servicio creado");
                    }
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

    public void actualizarServicio(int id, int specialtyId, String name,
                                   int minutes, BigDecimal price,
                                   String description, int actorId)
            throws SQLException {
        if (minutes <= 0 || price == null || price.signum() < 0
                || name == null || name.isBlank()) {
            throw new IllegalArgumentException(
                    "Nombre obligatorio, duración positiva y precio no negativo");
        }
        String sql = """
                UPDATE servicio s
                JOIN especialidad e ON e.id_especialidad = ?
                SET s.id_especialidad = e.id_especialidad, s.nombre = ?,
                    s.duracion_min = ?, s.precio = ?, s.descripcion = ?
                WHERE s.id_servicio = ? AND e.estado = 'ACTIVO'
                """;
        try (Connection connection = ConnectionFactory.getConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setInt(1, specialtyId);
                statement.setString(2, name.trim());
                statement.setInt(3, minutes);
                statement.setBigDecimal(4, price);
                statement.setString(5, description);
                statement.setInt(6, id);
                if (statement.executeUpdate() != 1) {
                    throw new IllegalArgumentException(
                            "Servicio no encontrado o especialidad inactiva");
                }
                bitacoraDAO.insert(connection, actorId, "MODIFICAR",
                        "servicio", id, "Datos del servicio actualizados");
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    public void cambiarEstadoServicio(int idServicio, String state, int actorId)
            throws SQLException {
        if (!"ACTIVO".equals(state) && !"INACTIVO".equals(state)) {
            throw new IllegalArgumentException("Estado de servicio inválido");
        }
        try (Connection connection = ConnectionFactory.getConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE servicio SET estado = ? WHERE id_servicio = ?")) {
                statement.setString(1, state);
                statement.setInt(2, idServicio);
                if (statement.executeUpdate() != 1) {
                    throw new IllegalArgumentException("Servicio no encontrado");
                }
                bitacoraDAO.insert(connection, actorId, "MODIFICAR",
                        "servicio", idServicio, "Estado cambiado a " + state);
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }
}
