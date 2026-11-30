package com.fluxguard.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Document(collection = "usuarios")
public class Usuario {

    @Id
    private String id;

    private String nombre;
    private String apellido;

    @Indexed(unique = true)
    private String correo;

    private String passwordHash;
    private LocalDateTime fechaRegistro;

    // Verificación de correo (Brevo). null = cuenta creada antes de la verificación, se considera verificada.
    private Boolean verificado;
    private String tokenVerificacionHash;
    private LocalDateTime tokenExpira;
    private LocalDateTime tokenEnviadoEn;
    // Correo nuevo que el usuario pidió desde su perfil; reemplaza a "correo" cuando abre el enlace que se le envió
    private String correoPendiente;
    // Enlace de "Olvidé mi contraseña": solo se guarda el hash; va aparte del de verificación para que no se pisen
    private String tokenRestablecerHash;
    private LocalDateTime restablecerExpira;
    private LocalDateTime restablecerEnviadoEn;

    private Suscripcion suscripcion;

    // Consentimiento expreso del Aviso de Privacidad: cuándo se aceptó y qué versión del aviso
    private LocalDateTime privacidadAceptadaEn;
    private String versionAvisoPrivacidad;

    public Usuario() {
        this.fechaRegistro = LocalDateTime.now();
    }

    public Usuario(String nombre, String apellido, String correo, String passwordHash) {
        this.nombre = nombre;
        this.apellido = apellido;
        this.correo = correo;
        this.passwordHash = passwordHash;
        this.fechaRegistro = LocalDateTime.now();
        this.verificado = false;
    }

    public boolean estaVerificado() {
        return verificado == null || verificado;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getApellido() {
        return apellido;
    }

    public void setApellido(String apellido) {
        this.apellido = apellido;
    }

    public String getCorreo() {
        return correo;
    }

    public void setCorreo(String correo) {
        this.correo = correo;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public LocalDateTime getFechaRegistro() {
        return fechaRegistro;
    }

    public void setFechaRegistro(LocalDateTime fechaRegistro) {
        this.fechaRegistro = fechaRegistro;
    }

    public Boolean getVerificado() {
        return verificado;
    }

    public void setVerificado(Boolean verificado) {
        this.verificado = verificado;
    }

    public String getTokenVerificacionHash() {
        return tokenVerificacionHash;
    }

    public void setTokenVerificacionHash(String tokenVerificacionHash) {
        this.tokenVerificacionHash = tokenVerificacionHash;
    }

    public LocalDateTime getTokenExpira() {
        return tokenExpira;
    }

    public void setTokenExpira(LocalDateTime tokenExpira) {
        this.tokenExpira = tokenExpira;
    }

    public LocalDateTime getTokenEnviadoEn() {
        return tokenEnviadoEn;
    }

    public void setTokenEnviadoEn(LocalDateTime tokenEnviadoEn) {
        this.tokenEnviadoEn = tokenEnviadoEn;
    }

    public Suscripcion getSuscripcion() {
        return suscripcion;
    }

    public void setSuscripcion(Suscripcion suscripcion) {
        this.suscripcion = suscripcion;
    }

    public LocalDateTime getPrivacidadAceptadaEn() {
        return privacidadAceptadaEn;
    }

    public void setPrivacidadAceptadaEn(LocalDateTime privacidadAceptadaEn) {
        this.privacidadAceptadaEn = privacidadAceptadaEn;
    }

    public String getVersionAvisoPrivacidad() {
        return versionAvisoPrivacidad;
    }

    public void setVersionAvisoPrivacidad(String versionAvisoPrivacidad) {
        this.versionAvisoPrivacidad = versionAvisoPrivacidad;
    }

    public String getCorreoPendiente() {
        return correoPendiente;
    }

    public void setCorreoPendiente(String correoPendiente) {
        this.correoPendiente = correoPendiente;
    }

    public String getTokenRestablecerHash() {
        return tokenRestablecerHash;
    }

    public void setTokenRestablecerHash(String tokenRestablecerHash) {
        this.tokenRestablecerHash = tokenRestablecerHash;
    }

    public LocalDateTime getRestablecerExpira() {
        return restablecerExpira;
    }

    public void setRestablecerExpira(LocalDateTime restablecerExpira) {
        this.restablecerExpira = restablecerExpira;
    }

    public LocalDateTime getRestablecerEnviadoEn() {
        return restablecerEnviadoEn;
    }

    public void setRestablecerEnviadoEn(LocalDateTime restablecerEnviadoEn) {
        this.restablecerEnviadoEn = restablecerEnviadoEn;
    }
}
