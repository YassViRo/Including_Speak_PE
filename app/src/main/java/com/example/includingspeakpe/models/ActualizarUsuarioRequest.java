package com.example.includingspeakpe.models;

import com.google.gson.annotations.SerializedName;

public class ActualizarUsuarioRequest {
    @SerializedName("nombres")
    private String nombres;

    @SerializedName("apellidos")
    private String apellidos;

    @SerializedName("email")
    private String email;

    @SerializedName("genero")
    private String genero;

    @SerializedName("fecha_nacimiento")
    private String fechaNacimiento;

    @SerializedName("imagen")
    private String imagen;

    public ActualizarUsuarioRequest(String nombres, String apellidos, String email,
                                    String genero, String fechaNacimiento, String imagen) {
        this.nombres = nombres;
        this.apellidos = apellidos;
        this.email = email;
        this.genero = genero;
        this.fechaNacimiento = fechaNacimiento;
        this.imagen = imagen;
    }

    // Getters
    public String getNombres() { return nombres; }
    public String getApellidos() { return apellidos; }
    public String getEmail() { return email; }
    public String getGenero() { return genero; }
    public String getFechaNacimiento() { return fechaNacimiento; }
    public String getImagen() { return imagen; }

    // Setters
    public void setNombres(String nombres) { this.nombres = nombres; }
    public void setApellidos(String apellidos) { this.apellidos = apellidos; }
    public void setEmail(String email) { this.email = email; }
    public void setGenero(String genero) { this.genero = genero; }
    public void setFechaNacimiento(String fechaNacimiento) { this.fechaNacimiento = fechaNacimiento; }
    public void setImagen(String imagen) { this.imagen = imagen; }
}