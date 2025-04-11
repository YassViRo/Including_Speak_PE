package com.example.includingspeakpe.models;

import com.google.gson.annotations.SerializedName;

public class RegistroRequest {
    @SerializedName("nombres")
    private String nombres;

    @SerializedName("apellidos")
    private String apellidos;

    @SerializedName("email")
    private String email;

    @SerializedName("contrasena")
    private String contrasena;

    @SerializedName("genero")
    private String genero;

    @SerializedName("fecha_nacimiento")
    private String fechaNacimiento;

    @SerializedName("discapacidad_auditiva")
    private String discapacidadAuditiva;

    public RegistroRequest(String nombres, String apellidos, String email,
                           String contrasena, String genero, String fechaNacimiento, String discapacidadAuditiva) {
        this.nombres = nombres;
        this.apellidos = apellidos;
        this.email = email;
        this.contrasena = contrasena;
        this.genero = genero;
        this.fechaNacimiento = fechaNacimiento;
        this.discapacidadAuditiva = discapacidadAuditiva;
    }

    public String getNombres() {
        return nombres;
    }

    public void setNombres(String nombres) {
        this.nombres = nombres;
    }

    public String getApellidos() {
        return apellidos;
    }

    public void setApellidos(String apellidos) {
        this.apellidos = apellidos;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getContrasena() {
        return contrasena;
    }

    public void setContrasena(String contrasena) {
        this.contrasena = contrasena;
    }

    public String getGenero() {
        return genero;
    }

    public void setGenero(String genero) {
        this.genero = genero;
    }

    public String getFechaNacimiento() {
        return fechaNacimiento;
    }

    public void setFechaNacimiento(String fechaNacimiento) {
        this.fechaNacimiento = fechaNacimiento;
    }

    public String getDiscapacidadAuditiva() {
        return discapacidadAuditiva;
    }

    public void setDiscapacidadAuditiva(String discapacidadAuditiva) {
        this.discapacidadAuditiva = discapacidadAuditiva;
    }
}