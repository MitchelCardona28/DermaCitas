package com.mycompany.dermacitas.dao;

import com.mycompany.dermacitas.config.ConnectionFactory;
import com.mycompany.dermacitas.model.RegistroBitacora;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Insert-only audit-log DAO. */
public class BitacoraDAO {
    public List<RegistroBitacora> consultar(Integer idUsuario, LocalDate desde,
                                             LocalDate hasta) throws SQLException {
        StringBuilder sql = new StringBuilder("""
                SELECT b.id_bitacora, u.nombre_usuario, b.fecha_hora, b.accion,
                       b.entidad, b.id_registro_afectado, b.detalle
                FROM bitacora b JOIN usuario u ON u.id_usuario = b.id_usuario
                WHERE 1 = 1
                """);
        if (idUsuario != null) {
            sql.append(" AND b.id_usuario = ?");
        }
        if (desde != null) {
            sql.append(" AND b.fecha_hora >= ?");
        }
        if (hasta != null) {
            sql.append(" AND b.fecha_hora < DATE_ADD(?, INTERVAL 1 DAY)");
        }
        sql.append(" ORDER BY b.fecha_hora DESC");
        try (Connection connection = ConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            int parameter = 1;
            if (idUsuario != null) {
                statement.setInt(parameter++, idUsuario);
            }
            if (desde != null) {
                statement.setDate(parameter++, java.sql.Date.valueOf(desde));
            }
            if (hasta != null) {
                statement.setDate(parameter++, java.sql.Date.valueOf(hasta));
            }
            try (ResultSet result = statement.executeQuery()) {
                List<RegistroBitacora> entries = new ArrayList<>();
                while (result.next()) {
                    int affected = result.getInt("id_registro_afectado");
                    Integer affectedId = result.wasNull() ? null : affected;
                    Timestamp timestamp = result.getTimestamp("fecha_hora");
                    entries.add(new RegistroBitacora(
                            result.getInt("id_bitacora"),
                            result.getString("nombre_usuario"),
                            timestamp.toLocalDateTime(),
                            result.getString("accion"),
                            result.getString("entidad"),
                            affectedId,
                            result.getString("detalle")));
                }
                return entries;
            }
        }
    }

    public void insert(Connection connection, int idUsuario, String action,
                       String entity, Integer affectedId, String detail)
            throws SQLException {
        String sql = """
                INSERT INTO bitacora
                (id_usuario, fecha_hora, accion, entidad, id_registro_afectado, detalle)
                VALUES (?, NOW(), ?, ?, ?, ?)
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idUsuario);
            statement.setString(2, action);
            statement.setString(3, entity);
            if (affectedId == null) {
                statement.setNull(4, java.sql.Types.INTEGER);
            } else {
                statement.setInt(4, affectedId);
            }
            statement.setString(5, detail);
            statement.executeUpdate();
        }
    }

    public void insert(int idUsuario, String action, String entity,
                       Integer affectedId, String detail) throws SQLException {
        try (Connection connection = ConnectionFactory.getConnection()) {
            insert(connection, idUsuario, action, entity, affectedId, detail);
        }
    }
}
