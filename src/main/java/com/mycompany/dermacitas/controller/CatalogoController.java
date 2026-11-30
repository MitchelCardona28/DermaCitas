package com.mycompany.dermacitas.controller;

import com.mycompany.dermacitas.dao.CatalogoDAO;
import com.mycompany.dermacitas.model.Usuario;
import com.mycompany.dermacitas.security.Role;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

/** Administrator controller for specialty/service catalogs CU-06. */
public class CatalogoController {
    private final CatalogoDAO catalogoDAO = new CatalogoDAO();

    public List<Object[]> especialidades(Usuario actor) throws SQLException {
        requireAdmin(actor);
        return catalogoDAO.listarEspecialidades();
    }

    public List<Object[]> servicios(Usuario actor) throws SQLException {
        requireAdmin(actor);
        return catalogoDAO.listarServicios();
    }

    public void crearEspecialidad(Usuario actor, String name, String description)
            throws SQLException {
        requireAdmin(actor);
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("El nombre es obligatorio");
        }
        catalogoDAO.crearEspecialidad(name, description, actor.getId());
    }

    public void actualizarEspecialidad(Usuario actor, int id, String name,
                                       String description) throws SQLException {
        requireAdmin(actor);
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("El nombre es obligatorio");
        }
        catalogoDAO.actualizarEspecialidad(id, name, description, actor.getId());
    }

    public void cambiarEstadoEspecialidad(Usuario actor, int id, String state)
            throws SQLException {
        requireAdmin(actor);
        catalogoDAO.cambiarEstadoEspecialidad(id, state, actor.getId());
    }

    public void crearServicio(Usuario actor, int specialtyId, String name,
                              int minutes, BigDecimal price, String description)
            throws SQLException {
        requireAdmin(actor);
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("El nombre es obligatorio");
        }
        catalogoDAO.crearServicio(specialtyId, name, minutes,
                price, description, actor.getId());
    }

    public void actualizarServicio(Usuario actor, int id, int specialtyId,
                                  String name, int minutes, BigDecimal price,
                                  String description) throws SQLException {
        requireAdmin(actor);
        catalogoDAO.actualizarServicio(id, specialtyId, name,
                minutes, price, description, actor.getId());
    }

    public void cambiarEstadoServicio(Usuario actor, int idServicio, String state)
            throws SQLException {
        requireAdmin(actor);
        catalogoDAO.cambiarEstadoServicio(idServicio, state, actor.getId());
    }

    private void requireAdmin(Usuario actor) {
        if (actor.getRole() != Role.ADMINISTRADOR) {
            throw new SecurityException("Solo el Administrador gestiona catálogos");
        }
    }
}
