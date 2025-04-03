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

    public RegistroRequest(String nombres, String apellidos, String email,
                           String contrasena, String genero, String fechaNacimiento) {
        this.nombres = nombres;
        this.apellidos = apellidos;
        this.email = email;
        this.contrasena = contrasena;
        this.genero = genero;
        this.fechaNacimiento = fechaNacimiento;
    }

    // Getters
    public String getNombres() { return nombres; }
    public String getApellidos() { return apellidos; }
    public String getEmail() { return email; }
    public String getContrasena() { return contrasena; }
    public String getGenero() { return genero; }
    public String getFechaNacimiento() { return fechaNacimiento; }

    // Setters
    public void setNombres(String nombres) { this.nombres = nombres; }
    public void setApellidos(String apellidos) { this.apellidos = apellidos; }
    public void setEmail(String email) { this.email = email; }
    public void setContrasena(String contrasena) { this.contrasena = contrasena; }
    public void setGenero(String genero) { this.genero = genero; }
    public void setFechaNacimiento(String fechaNacimiento) { this.fechaNacimiento = fechaNacimiento; }
}