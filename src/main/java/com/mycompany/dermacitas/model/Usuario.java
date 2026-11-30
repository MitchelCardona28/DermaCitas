package com.mycompany.dermacitas.model;

import com.mycompany.dermacitas.security.Role;

/** Authenticated system account. */
public class Usuario {
    private int id;
    private int idPersona;
    private Role role;
    private String username;
    private String state;

    public Usuario() {
    }

    public Usuario(int id, int idPersona, Role role, String username, String state) {
        this.id = id;
        this.idPersona = idPersona;
        this.role = role;
        this.username = username;
        this.state = state;
    }

    public int getId() {
        return id;
    }

    public int getIdPersona() {
        return idPersona;
    }

    public Role getRole() {
        return role;
    }

    public String getUsername() {
        return username;
    }

    public String getState() {
        return state;
    }
}
