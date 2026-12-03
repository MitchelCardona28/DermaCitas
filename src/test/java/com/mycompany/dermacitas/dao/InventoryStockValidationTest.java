package com.mycompany.dermacitas.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class InventoryStockValidationTest {
    @Test
    void acceptsValidEntriesAndOutputs() {
        assertEquals(18, InventarioDAO.calculateNewStock(10, 8, "ENTRADA"));
        assertEquals(2, InventarioDAO.calculateNewStock(10, 8, "SALIDA"));
    }

    @Test
    void rejectsNegativeStockAndNonPositiveQuantity() {
        assertThrows(IllegalStateException.class,
                () -> InventarioDAO.calculateNewStock(-1, 1, "ENTRADA"));
        assertThrows(IllegalArgumentException.class,
                () -> InventarioDAO.calculateNewStock(10, 0, "SALIDA"));
    }

    @Test
    void rejectsOutputsAboveAvailableStock() {
        assertThrows(IllegalArgumentException.class,
                () -> InventarioDAO.calculateNewStock(5, 6, "SALIDA"));
    }

    @Test
    void rejectsEntryOverflow() {
        assertThrows(IllegalArgumentException.class,
                () -> InventarioDAO.calculateNewStock(Integer.MAX_VALUE, 1, "ENTRADA"));
    }
}
