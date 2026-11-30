package com.mycompany.dermacitas.model;

import java.time.LocalDateTime;

/** Read-only audit entry summary. */
public record RegistroBitacora(
        int id,
        String usuario,
        LocalDateTime fechaHora,
        String accion,
        String entidad,
        Integer registroAfectado,
        String detalle) {
}
