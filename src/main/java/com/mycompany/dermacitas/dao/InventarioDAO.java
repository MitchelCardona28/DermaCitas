package com.mycompany.dermacitas.dao;

import com.mycompany.dermacitas.config.ConnectionFactory;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/** Atomic inventory movements for CU-17 and CU-18. */
public class InventarioDAO {
    private final BitacoraDAO bitacoraDAO = new BitacoraDAO();

    public int move(int idProducto, int idUsuario, String type,
                    int quantity, String reason) throws SQLException {
        if (quantity <= 0) {
            throw new IllegalArgumentException("La cantidad debe ser mayor que cero");
        }
        if (!"ENTRADA".equals(type) && !"SALIDA".equals(type)) {
            throw new IllegalArgumentException("Tipo de movimiento inválido");
        }
        try (Connection connection = ConnectionFactory.getConnection()) {
            connection.setAutoCommit(false);
            try {
                int stock = lockStock(connection, idProducto);
                int newStock = "ENTRADA".equals(type)
                        ? stock + quantity
                        : stock - quantity;
                if (newStock < 0) {
                    throw new IllegalArgumentException(
                            "La salida supera el stock disponible: " + stock);
                }
                updateStock(connection, idProducto, newStock);
                insertMovement(connection, idProducto, idUsuario, type, quantity, reason);
                bitacoraDAO.insert(connection, idUsuario, "MOVER",
                        "producto", idProducto,
                        type + " de inventario por " + quantity);
                if (isAtOrBelowMinimum(connection, idProducto, newStock)) {
                    insertAlert(connection, idProducto, newStock);
                }
                connection.commit();
                return newStock;
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    private int lockStock(Connection connection, int idProducto) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT stock_actual FROM producto WHERE id_producto = ? FOR UPDATE")) {
            statement.setInt(1, idProducto);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new IllegalArgumentException("El producto no existe");
                }
                return result.getInt(1);
            }
        }
    }

    private void updateStock(Connection connection, int idProducto, int stock)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE producto SET stock_actual = ? WHERE id_producto = ?")) {
            statement.setInt(1, stock);
            statement.setInt(2, idProducto);
            statement.executeUpdate();
        }
    }

    private void insertMovement(Connection connection, int idProducto,
                                int idUsuario, String type, int quantity,
                                String reason) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO movimiento_inventario "
                + "(id_producto, id_usuario, tipo, cantidad, fecha_hora, motivo) "
                + "VALUES (?, ?, ?, ?, NOW(), ?)")) {
            statement.setInt(1, idProducto);
            statement.setInt(2, idUsuario);
            statement.setString(3, type);
            statement.setInt(4, quantity);
            statement.setString(5, reason);
            statement.executeUpdate();
        }
    }

    private boolean isAtOrBelowMinimum(Connection connection, int idProducto,
                                       int stock) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT 1 FROM producto "
                + "WHERE id_producto = ? AND stock_actual <= stock_minimo")) {
            statement.setInt(1, idProducto);
            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        }
    }

    private void insertAlert(Connection connection, int idProducto, int stock)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO alerta_stock "
                + "(id_producto, fecha_generacion, stock_registrado, estado) "
                + "VALUES (?, NOW(), ?, 'ACTIVA')")) {
            statement.setInt(1, idProducto);
            statement.setInt(2, stock);
            statement.executeUpdate();
        }
    }
}
