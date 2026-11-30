package com.mycompany.dermacitas.dao;

import com.mycompany.dermacitas.config.ConnectionFactory;
import com.mycompany.dermacitas.model.Producto;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Atomic inventory movements for CU-17 and CU-18. */
public class InventarioDAO {
    private final BitacoraDAO bitacoraDAO = new BitacoraDAO();

    public List<Producto> listarProductos() throws SQLException {
        String sql = """
                SELECT p.id_producto, p.codigo, p.nombre, c.nombre AS categoria,
                       p.stock_actual, p.stock_minimo, p.precio_unitario, p.estado,
                       p.descripcion, p.unidad_medida
                FROM producto p
                JOIN categoria_producto c ON c.id_categoria = p.id_categoria
                ORDER BY p.nombre
                """;
        try (Connection connection = ConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            List<Producto> productos = new ArrayList<>();
            while (result.next()) {
                productos.add(new Producto(
                        result.getInt("id_producto"),
                        result.getString("codigo"),
                        result.getString("nombre"),
                        result.getString("categoria"),
                        result.getInt("stock_actual"),
                        result.getInt("stock_minimo"),
                        result.getBigDecimal("precio_unitario"),
                        result.getString("estado"),
                        result.getString("descripcion"),
                        result.getString("unidad_medida")));
            }
            return productos;
        }
    }

    public List<Object[]> listarCategorias() throws SQLException {
        String sql = "SELECT id_categoria, nombre FROM categoria_producto "
                + "WHERE estado = 'ACTIVO' ORDER BY nombre";
        try (Connection connection = ConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            List<Object[]> categories = new ArrayList<>();
            while (result.next()) {
                categories.add(new Object[]{result.getInt(1), result.getString(2)});
            }
            return categories;
        }
    }

    public void crearProducto(int categoryId, String code, String name,
                              String description, String unit, int minimum,
                              java.math.BigDecimal price, int userId)
            throws SQLException {
        String sql = """
                INSERT INTO producto
                (id_categoria, codigo, nombre, descripcion, unidad_medida,
                 stock_actual, stock_minimo, precio_unitario, estado)
                VALUES (?, ?, ?, ?, ?, 0, ?, ?, 'ACTIVO')
                """;
        try (Connection connection = ConnectionFactory.getConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement statement = connection.prepareStatement(
                    sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
                statement.setInt(1, categoryId);
                statement.setString(2, code.trim());
                statement.setString(3, name.trim());
                statement.setString(4, description);
                statement.setString(5, unit.trim());
                statement.setInt(6, minimum);
                statement.setBigDecimal(7, price);
                statement.executeUpdate();
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new SQLException("No se generó el producto");
                    }
                    bitacoraDAO.insert(connection, userId, "CREAR",
                            "producto", keys.getInt(1), "Producto creado");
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

    public void actualizarProducto(int productId, int categoryId, String code,
                                   String name, String description, String unit,
                                   int minimum, java.math.BigDecimal price,
                                   int userId) throws SQLException {
        String sql = """
                UPDATE producto
                SET id_categoria = ?, codigo = ?, nombre = ?, descripcion = ?,
                    unidad_medida = ?, stock_minimo = ?, precio_unitario = ?
                WHERE id_producto = ?
                """;
        try (Connection connection = ConnectionFactory.getConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setInt(1, categoryId);
                statement.setString(2, code.trim());
                statement.setString(3, name.trim());
                statement.setString(4, description);
                statement.setString(5, unit.trim());
                statement.setInt(6, minimum);
                statement.setBigDecimal(7, price);
                statement.setInt(8, productId);
                if (statement.executeUpdate() != 1) {
                    throw new IllegalArgumentException("Producto no encontrado");
                }
                bitacoraDAO.insert(connection, userId, "MODIFICAR",
                        "producto", productId, "Datos del producto actualizados");
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    public void cambiarEstadoProducto(int productId, String state, int userId)
            throws SQLException {
        if (!"ACTIVO".equals(state) && !"INACTIVO".equals(state)) {
            throw new IllegalArgumentException("Estado de producto inválido");
        }
        try (Connection connection = ConnectionFactory.getConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE producto SET estado = ? WHERE id_producto = ?")) {
                statement.setString(1, state);
                statement.setInt(2, productId);
                if (statement.executeUpdate() != 1) {
                    throw new IllegalArgumentException("Producto no encontrado");
                }
                bitacoraDAO.insert(connection, userId, "MODIFICAR",
                        "producto", productId, "Estado cambiado a " + state);
                connection.commit();
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    public void crearCategoria(String name, String description, int userId)
            throws SQLException {
        try (Connection connection = ConnectionFactory.getConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO categoria_producto (nombre, descripcion, estado) "
                    + "VALUES (?, ?, 'ACTIVO')",
                    PreparedStatement.RETURN_GENERATED_KEYS)) {
                statement.setString(1, name.trim());
                statement.setString(2, description);
                statement.executeUpdate();
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new SQLException("No se generó la categoría");
                    }
                    bitacoraDAO.insert(connection, userId, "CREAR",
                            "categoria_producto", keys.getInt(1), "Categoría creada");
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

    public List<Object[]> listarMovimientos(int productId) throws SQLException {
        String sql = """
                SELECT m.fecha_hora, p.codigo, p.nombre, m.tipo, m.cantidad,
                       u.nombre_usuario, m.motivo
                FROM movimiento_inventario m
                JOIN producto p ON p.id_producto = m.id_producto
                JOIN usuario u ON u.id_usuario = m.id_usuario
                WHERE m.id_producto = ?
                ORDER BY m.fecha_hora DESC
                """;
        try (Connection connection = ConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, productId);
            try (ResultSet result = statement.executeQuery()) {
                List<Object[]> movements = new ArrayList<>();
                while (result.next()) {
                    movements.add(new Object[]{
                        result.getTimestamp("fecha_hora").toLocalDateTime(),
                        result.getString("codigo"),
                        result.getString("nombre"),
                        result.getString("tipo"),
                        result.getInt("cantidad"),
                        result.getString("nombre_usuario"),
                        result.getString("motivo")
                    });
                }
                return movements;
            }
        }
    }

    public List<Object[]> listarAlertasActivas() throws SQLException {
        String sql = """
                SELECT p.codigo, p.nombre, a.stock_registrado, p.stock_minimo,
                       a.fecha_generacion
                FROM alerta_stock a
                JOIN producto p ON p.id_producto = a.id_producto
                WHERE a.estado = 'ACTIVA'
                ORDER BY a.fecha_generacion DESC
                """;
        try (Connection connection = ConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            List<Object[]> alerts = new ArrayList<>();
            while (result.next()) {
                alerts.add(new Object[]{
                    result.getString("codigo"),
                    result.getString("nombre"),
                    result.getInt("stock_registrado"),
                    result.getInt("stock_minimo"),
                    result.getTimestamp("fecha_generacion").toLocalDateTime()
                });
            }
            return alerts;
        }
    }

    private int lockStock(Connection connection, int idProducto) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT stock_actual FROM producto "
                + "WHERE id_producto = ? AND estado = 'ACTIVO' FOR UPDATE")) {
            statement.setInt(1, idProducto);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new IllegalArgumentException(
                            "El producto no existe o está inactivo");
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

}
