package com.mycompany.dermacitas.model;

import java.time.LocalDate;

/** Personal data associated with a patient or system account. */
public record Persona(
        int id,
        String tipoDocumento,
        String numeroDocumento,
        String nombres,
        String apellidos,
        LocalDate fechaNacimiento,
        String telefono,
        String correo,
        String direccion) {
}
