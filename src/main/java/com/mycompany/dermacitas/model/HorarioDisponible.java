package com.mycompany.dermacitas.model;

import java.time.LocalTime;

/** Anonymous availability block for CU-09. */
public record HorarioDisponible(
        int idDermatologo,
        int idConsultorio,
        LocalTime horaInicio,
        boolean disponible) {
}
