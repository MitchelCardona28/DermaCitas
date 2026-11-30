package com.mycompany.dermacitas.model;

/** Inventory movement entity used by CU-17 to CU-20. */
public record MovimientoInventario(
        int id,
        int idProducto,
        int idUsuario,
        String tipo,
        int cantidad,
        String motivo) {
}
