package com.mycompany.dermacitas.controller;

import com.mycompany.dermacitas.dao.BitacoraDAO;
import com.mycompany.dermacitas.model.RegistroBitacora;
import com.mycompany.dermacitas.model.Usuario;
import com.mycompany.dermacitas.security.Role;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/** Read-only audit controller for CU-23. */
public class BitacoraController {
    private final BitacoraDAO bitacoraDAO = new BitacoraDAO();

    public List<RegistroBitacora> consultar(Usuario actor, Integer idUsuario,
                                             LocalDate desde, LocalDate hasta)
            throws SQLException {
        if (actor.getRole() != Role.ADMINISTRADOR && actor.getRole() != Role.AUDITOR) {
            throw new SecurityException(
                    "La bitácora está disponible solo para Administrador o Auditor");
        }
        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            throw new IllegalArgumentException("La fecha inicial no puede superar la final");
        }
        return bitacoraDAO.consultar(idUsuario, desde, hasta);
    }
}
