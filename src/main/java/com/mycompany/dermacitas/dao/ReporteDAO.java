package com.mycompany.dermacitas.dao;

import com.mycompany.dermacitas.config.ConnectionFactory;
import com.mycompany.dermacitas.model.ReporteCitas;
import com.mycompany.dermacitas.model.ReporteInventario;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Aggregate report queries for CU-21 and CU-22. */
public class ReporteDAO {
    public List<ReporteCitas> citas(LocalDate desde, LocalDate hasta,
                                    Integer idDermatologo) throws SQLException {
        String sql = """
                SELECT CONCAT(dp.nombres, ' ', dp.apellidos) AS dermatologo,
                       c.estado, COUNT(*) AS total
                FROM cita c
                JOIN dermatologo d ON d.id_dermatologo = c.id_dermatologo
                JOIN persona dp ON dp.id_persona = d.id_persona
                WHERE c.fecha >= ? AND c.fecha <= ?
                """ + (idDermatologo == null ? "" : " AND c.id_dermatologo = ? ")
                + " GROUP BY d.id_dermatologo, dp.nombres, dp.apellidos, c.estado"
                + " ORDER BY dp.apellidos, c.estado";
        try (Connection connection = ConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setDate(1, java.sql.Date.valueOf(desde));
            statement.setDate(2, java.sql.Date.valueOf(hasta));
            if (idDermatologo != null) {
                statement.setInt(3, idDermatologo);
            }
            try (ResultSet result = statement.executeQuery()) {
                List<ReporteCitas> rows = new ArrayList<>();
                while (result.next()) {
                    rows.add(new ReporteCitas(
                            result.getString("dermatologo"),
                            result.getString("estado"),
                            result.getLong("total")));
                }
                return rows;
            }
        }
    }

    public List<ReporteInventario> inventario(LocalDate desde, LocalDate hasta)
            throws SQLException {
        String sql = """
                SELECT p.nombre AS producto,
                       COALESCE(SUM(CASE WHEN m.tipo = 'ENTRADA'
                           THEN m.cantidad ELSE 0 END), 0) AS entradas,
                       COALESCE(SUM(CASE WHEN m.tipo = 'SALIDA'
                           THEN m.cantidad ELSE 0 END), 0) AS salidas,
                       p.stock_actual
                FROM producto p
                LEFT JOIN movimiento_inventario m
                  ON m.id_producto = p.id_producto
                 AND m.fecha_hora >= ?
                 AND m.fecha_hora < DATE_ADD(?, INTERVAL 1 DAY)
                GROUP BY p.id_producto, p.nombre, p.stock_actual
                ORDER BY p.nombre
                """;
        try (Connection connection = ConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setDate(1, java.sql.Date.valueOf(desde));
            statement.setDate(2, java.sql.Date.valueOf(hasta));
            try (ResultSet result = statement.executeQuery()) {
                List<ReporteInventario> rows = new ArrayList<>();
                while (result.next()) {
                    rows.add(new ReporteInventario(
                            result.getString("producto"),
                            result.getLong("entradas"),
                            result.getLong("salidas"),
                            result.getInt("stock_actual")));
                }
                return rows;
            }
        }
    }
}
