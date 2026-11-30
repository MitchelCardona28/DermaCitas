package com.mycompany.dermacitas.model;

/** Safe account summary for administrator user management. */
public record UsuarioResumen(
        int id,
        String nombreUsuario,
        String rol,
        String nombres,
        String apellidos,
        String estado) {
}
