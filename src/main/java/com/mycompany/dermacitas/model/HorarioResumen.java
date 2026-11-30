package com.mycompany.dermacitas.model;

import java.time.LocalTime;

/** Clinic schedule row for CU-08. */
public record HorarioResumen(
        int id,
        String consultorio,
        String dermatologo,
        int diaSemana,
        LocalTime horaInicio,
        LocalTime horaFin,
        String estado) {
}
