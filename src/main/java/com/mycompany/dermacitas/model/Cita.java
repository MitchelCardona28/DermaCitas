package com.mycompany.dermacitas.model;

import java.time.LocalDate;
import java.time.LocalTime;

/** Appointment entity used by CU-10 to CU-15. */
public record Cita(
        int id,
        int idPaciente,
        int idDermatologo,
        int idServicio,
        int idConsultorio,
        LocalDate fecha,
        LocalTime horaInicio,
        String estado) {
}
