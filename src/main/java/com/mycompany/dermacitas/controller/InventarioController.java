package com.mycompany.dermacitas.controller;

import com.mycompany.dermacitas.dao.InventarioDAO;
import com.mycompany.dermacitas.model.Usuario;
import com.mycompany.dermacitas.security.Role;
import java.sql.SQLException;

/** Controller for CU-17 to CU-20. */
public class InventarioController {
    private final InventarioDAO inventarioDAO = new InventarioDAO();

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
}
