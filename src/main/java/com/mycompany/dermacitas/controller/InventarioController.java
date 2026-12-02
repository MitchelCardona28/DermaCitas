package com.mycompany.dermacitas.controller;

import com.mycompany.dermacitas.dao.InventarioDAO;
import com.mycompany.dermacitas.model.Producto;
import com.mycompany.dermacitas.model.Usuario;
import com.mycompany.dermacitas.security.Role;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

/** Controller for CU-16 to CU-20. */
public class InventarioController {
    private final InventarioDAO inventarioDAO = new InventarioDAO();

    /**
     * Lists the current inventory for CU-20.
     *
     * @param actor authenticated user; only roles allowed by RF-22 may read
     * @return current products with stock, minimum and category
     * @throws SQLException    if the query fails
     * @throws SecurityException if the role cannot read the inventory
     */
    public List<Producto> productos(Usuario actor) throws SQLException {
        requireReadAccess(actor);
        return inventarioDAO.listarProductos();
    }

    public int registrarMovimiento(Usuario actor, int idProducto,
                                   String tipo, int cantidad, String motivo)
            throws SQLException {
        if (actor.getRole() != Role.ADMINISTRADOR
                && actor.getRole() != Role.RECEPCIONISTA) {
            throw new SecurityException("El rol no puede modificar el inventario");
        }
        if (motivo == null || motivo.trim().isEmpty()) {
            throw new IllegalArgumentException("El motivo es obligatorio");
        }
        return inventarioDAO.move(idProducto, actor.getId(), tipo,
                cantidad, motivo.trim());
    }

    public List<Object[]> categorias(Usuario actor) throws SQLException {
        requireAdmin(actor);
        return inventarioDAO.listarCategorias();
    }

    public List<Object[]> movimientos(Usuario actor, int productId)
            throws SQLException {
        requireReadAccess(actor);
        return inventarioDAO.listarMovimientos(productId);
    }

    public List<Object[]> alertasActivas(Usuario actor) throws SQLException {
        requireReadAccess(actor);
        return inventarioDAO.listarAlertasActivas();
    }

    public void crearProducto(Usuario actor, int categoryId, String code,
                              String name, String description, String unit,
                              int minimum, BigDecimal price) throws SQLException {
        requireAdmin(actor);
        validarProducto(code, name, unit, minimum, price);
        inventarioDAO.crearProducto(categoryId, code, name, description,
                unit, minimum, price, actor.getId());
    }

    public void actualizarProducto(Usuario actor, int productId, int categoryId,
                                  String code, String name, String description,
                                  String unit, int minimum, BigDecimal price)
            throws SQLException {
        requireAdmin(actor);
        validarProducto(code, name, unit, minimum, price);
        inventarioDAO.actualizarProducto(productId, categoryId, code, name,
                description, unit, minimum, price, actor.getId());
    }

    public void cambiarEstadoProducto(Usuario actor, int productId, String state)
            throws SQLException {
        requireAdmin(actor);
        inventarioDAO.cambiarEstadoProducto(productId, state, actor.getId());
    }

    public void crearCategoria(Usuario actor, String name, String description)
            throws SQLException {
        requireAdmin(actor);
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("El nombre de categoría es obligatorio");
        }
        inventarioDAO.crearCategoria(name, description, actor.getId());
    }

    private void requireAdmin(Usuario actor) {
        if (actor.getRole() != Role.ADMINISTRADOR) {
            throw new SecurityException("Solo el Administrador administra el catálogo");
        }
    }

    private void validarProducto(String code, String name, String unit,
                                 int minimum, BigDecimal price) {
        if (code == null || code.isBlank() || name == null || name.isBlank()
                || unit == null || unit.isBlank() || minimum < 0
                || price == null || price.signum() < 0) {
            throw new IllegalArgumentException("Revise los campos del producto");
        }
    }

    private void requireReadAccess(Usuario actor) {
        if (actor.getRole() != Role.ADMINISTRADOR
                && actor.getRole() != Role.RECEPCIONISTA
                && actor.getRole() != Role.AUDITOR) {
            throw new SecurityException("El rol no puede consultar el inventario");
        }
    }
}
