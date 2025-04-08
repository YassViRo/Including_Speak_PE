package com.example.includingspeakpe.models;

import com.google.gson.annotations.SerializedName;

public class LoginResponse {
    @SerializedName("access_token")
    private String accessToken;
    @SerializedName("id_usuario")
    private int idUsuario;
    private String nombre;
    private String imagen;

    private String tipo_usuario;

    public LoginResponse(String accessToken, int idUsuario, String nombre, String imagen, String tipo_usuario) {
        this.accessToken = accessToken;
        this.idUsuario = idUsuario;
        this.nombre = nombre;
        this.imagen = imagen;
        this.tipo_usuario = tipo_usuario;
    }

    public String getAccessToken() {
        return accessToken;
    }

    public void setAccessToken(String accessToken) {
        this.accessToken = accessToken;
    }

    public int getIdUsuario() {
        return idUsuario;
    }

    public void setIdUsuario(int idUsuario) {
        this.idUsuario = idUsuario;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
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
}