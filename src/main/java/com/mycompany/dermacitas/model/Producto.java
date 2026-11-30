package com.mycompany.dermacitas.model;

import java.math.BigDecimal;

/** Inventory product data presented by CU-16 and CU-20. */
public record Producto(
        int id,
        String codigo,
        String nombre,
        String categoria,
        int stockActual,
        int stockMinimo,
        BigDecimal precio,
        String estado,
        String descripcion,
        String unidadMedida) {
}
