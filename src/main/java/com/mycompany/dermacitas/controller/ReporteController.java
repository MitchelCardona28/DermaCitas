package com.mycompany.dermacitas.controller;

import com.mycompany.dermacitas.dao.ReporteDAO;
import com.mycompany.dermacitas.model.ReporteCitas;
import com.mycompany.dermacitas.model.ReporteInventario;
import com.mycompany.dermacitas.model.Usuario;
import com.mycompany.dermacitas.security.Role;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/** Controller for aggregated reports CU-21 and CU-22. */
public class ReporteController {
    private final ReporteDAO reporteDAO = new ReporteDAO();

    public List<ReporteCitas> citas(Usuario actor, LocalDate desde,
                                    LocalDate hasta, Integer idDermatologo)
            throws SQLException {
        requireAuthorized(actor);
        validateDates(desde, hasta);
        return reporteDAO.citas(desde, hasta, idDermatologo);
    }

    public List<ReporteInventario> inventario(Usuario actor, LocalDate desde,
                                               LocalDate hasta)
            throws SQLException {
        requireAuthorized(actor);
        validateDates(desde, hasta);
        return reporteDAO.inventario(desde, hasta);
    }

    private void validateDates(LocalDate desde, LocalDate hasta) {
        if (desde == null || hasta == null || desde.isAfter(hasta)) {
            throw new IllegalArgumentException(
                    "Seleccione un rango válido: fecha inicial menor o igual a la final");
        }
    }

    private void requireAuthorized(Usuario actor) {
        if (actor.getRole() != Role.ADMINISTRADOR && actor.getRole() != Role.AUDITOR) {
            throw new SecurityException(
                    "Reportes disponibles solo para Administrador o Auditor");
        }
    }
}
