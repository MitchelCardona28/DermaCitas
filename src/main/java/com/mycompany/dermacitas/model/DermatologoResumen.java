package com.mycompany.dermacitas.model;

/** Dermatologist row for CU-07. */
public record DermatologoResumen(
        int id,
        String nombres,
        String apellidos,
        String especialidad,
        String registroMedico,
        String estado) {
}
