package com.fluxguard.dto;

/** Contraseña nueva elegida con el enlace de "Olvidé mi contraseña". */
public class RestablecerRequest {
    private String token;
    private String contrasena;

    public RestablecerRequest() {}

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String getContrasena() {
        return contrasena;
    }

    public void setContrasena(String contrasena) {
        this.contrasena = contrasena;
    }
}
