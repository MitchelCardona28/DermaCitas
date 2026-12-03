package com.mycompany.dermacitas.dao;

import com.mycompany.dermacitas.config.ConnectionFactory;
import com.mycompany.dermacitas.config.TransactionManager;
import com.mycompany.dermacitas.model.Producto;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Atomic inventory movements for CU-17 and CU-18, alert evaluation for CU-19. */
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
        TransactionManager.runAtomically("crear producto", tx -> {
            try (PreparedStatement statement = tx.prepareStatement(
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
                    bitacoraDAO.insert(tx, userId, "CREAR",
                            "producto", keys.getInt(1), "Producto creado");
                }
            }
            return null;
        });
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
        TransactionManager.runAtomically("actualizar producto", tx -> {
            try (PreparedStatement statement = tx.prepareStatement(sql)) {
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
                bitacoraDAO.insert(tx, userId, "MODIFICAR",
                        "producto", productId, "Datos del producto actualizados");
            }
            return null;
        });
    }

    public void cambiarEstadoProducto(int productId, String state, int userId)
            throws SQLException {
        if (!"ACTIVO".equals(state) && !"INACTIVO".equals(state)) {
            throw new IllegalArgumentException("Estado de producto inválido");
        }
        TransactionManager.runAtomically("cambiar estado de producto", tx -> {
            try (PreparedStatement statement = tx.prepareStatement(
                    "UPDATE producto SET estado = ? WHERE id_producto = ?")) {
                statement.setString(1, state);
                statement.setInt(2, productId);
                if (statement.executeUpdate() != 1) {
                    throw new IllegalArgumentException("Producto no encontrado");
                }
                bitacoraDAO.insert(tx, userId, "MODIFICAR",
                        "producto", productId, "Estado cambiado a " + state);
            }
            return null;
        });
    }

    public void crearCategoria(String name, String description, int userId)
            throws SQLException {
        TransactionManager.runAtomically("crear categoría de producto", tx -> {
            try (PreparedStatement statement = tx.prepareStatement(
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
                    bitacoraDAO.insert(tx, userId, "CREAR",
                            "categoria_producto", keys.getInt(1), "Categoría creada");
                }
            }
            return null;
        });
    }

    public int move(int idProducto, int idUsuario, String type,
                    int quantity, String reason) throws SQLException {
        if (idProducto <= 0 || idUsuario <= 0) {
            throw new IllegalArgumentException("Producto y usuario deben ser válidos");
        }
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("El motivo del movimiento es obligatorio");
        }
        return TransactionManager.inTransaction("movimiento de inventario", tx -> {
            int stock = lockStock(tx, idProducto);
            int newStock = calculateNewStock(stock, quantity, type);
            updateStock(tx, idProducto, newStock);
            insertMovement(tx, idProducto, idUsuario, type,
                    quantity, reason.trim());
            // CU-19 extends CU-18: the alert is evaluated inside the same
            // transaction so stock and alert are committed or rolled back together
            evaluateLowStockAlert(tx, idProducto);
            bitacoraDAO.insert(tx, idUsuario, "MOVER",
                    "producto", idProducto,
                    type + " de inventario por " + quantity);
            return newStock;
        });
    }

    static int calculateNewStock(int currentStock, int quantity, String type) {
        if (currentStock < 0) {
            throw new IllegalStateException("El stock actual no puede ser negativo");
        }
        if (quantity <= 0) {
            throw new IllegalArgumentException("La cantidad debe ser mayor que cero");
        }
        if ("ENTRADA".equals(type)) {
            try {
                return Math.addExact(currentStock, quantity);
            } catch (ArithmeticException exception) {
                throw new IllegalArgumentException(
                        "La entrada excede el stock máximo permitido", exception);
            }
        }
        if ("SALIDA".equals(type)) {
            if (quantity > currentStock) {
                throw new IllegalArgumentException(
                        "La salida supera el stock disponible: " + currentStock);
            }
            return currentStock - quantity;
        }
        throw new IllegalArgumentException("Tipo de movimiento inválido");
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

    /**
     * Creates an active low-stock alert when the stock reached its minimum
     * (RN-10, CU-19).
     *
     * <p>
     * The check runs in the application so the rule holds whether or not the
     * optional {@code trg_alerta_stock} trigger of {@code schema.sql} is
     * installed; the {@code NOT EXISTS} guard keeps both mechanisms idempotent
     * and avoids duplicating an alert that is still active for the product.
     * </p>
     *
     * @param connection transactional connection owned by {@link #move(int, int,
     *                   String, int, String)}
     * @param idProducto product whose stock was just changed
     * @throws SQLException if the alert cannot be inserted
     */
    private void evaluateLowStockAlert(Connection connection, int idProducto)
            throws SQLException {
        String sql = """
                INSERT INTO alerta_stock
                (id_producto, fecha_generacion, stock_registrado)
                SELECT p.id_producto, NOW(), p.stock_actual
                FROM producto p
                WHERE p.id_producto = ?
                  AND p.stock_actual <= p.stock_minimo
                  AND NOT EXISTS (
                      SELECT 1 FROM alerta_stock a
                      WHERE a.id_producto = p.id_producto
                        AND a.estado = 'ACTIVA'
                  )
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, idProducto);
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
