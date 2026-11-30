package com.mycompany.dermacitas.dao;

import com.mycompany.dermacitas.config.ConnectionFactory;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/** Insert-only audit-log DAO. */
public class BitacoraDAO {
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
