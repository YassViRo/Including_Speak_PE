package com.example.includingspeakpe.models;

import com.google.gson.annotations.SerializedName;

public class Usuario {
    private int id;
    private String nombres;
    private String apellidos;
    private String email;
    private String genero;

    @SerializedName("fecha_nacimiento")
    private String fechaNacimiento;

    private String imagen;

    @SerializedName("tipo_usuario")
    private String tipo_usuario;

    @SerializedName("discapacidad_auditiva")
    private String discapacidad_auditiva;

    public Usuario(int id, String nombres, String apellidos, String email, String genero, String fechaNacimiento, String imagen, String tipo_usuario, String discapacidad_auditiva) {
        this.id = id;
        this.nombres = nombres;
        this.apellidos = apellidos;
        this.email = email;
        this.genero = genero;
        this.fechaNacimiento = fechaNacimiento;
        this.imagen = imagen;
        this.tipo_usuario = tipo_usuario;
        this.discapacidad_auditiva = discapacidad_auditiva;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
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

    public String getImagen() {
        return imagen;
    }

    public void setImagen(String imagen) {
        this.imagen = imagen;
    }

    public String getTipo_usuario() {
        return tipo_usuario;
    }

    public void setTipo_usuario(String tipo_usuario) {
        this.tipo_usuario = tipo_usuario;
    }

    public String getDiscapacidad_auditiva() {
        return discapacidad_auditiva;
    }

    public void setDiscapacidad_auditiva(String discapacidad_auditiva) {
        this.discapacidad_auditiva = discapacidad_auditiva;
    }
}