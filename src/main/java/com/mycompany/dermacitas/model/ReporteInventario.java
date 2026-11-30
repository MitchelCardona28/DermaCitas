package com.mycompany.dermacitas.model;

/** Aggregated inventory-report row for CU-22. */
public record ReporteInventario(
        String producto,
        long entradas,
        long salidas,
        int stockActual) {
}
