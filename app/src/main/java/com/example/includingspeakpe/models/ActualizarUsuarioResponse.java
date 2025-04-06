package com.example.includingspeakpe.models;

import com.google.gson.annotations.SerializedName;

import retrofit2.http.Header;

public class ActualizarUsuarioResponse {

    @SerializedName("mensaje")
    private String mensaje;

    @SerializedName("exito")
    private boolean exito;

    @SerializedName("usuario")
    private Usuario usuario;

    public String getMensaje() { return mensaje; }
    public void setMensaje(String mensaje) { this.mensaje = mensaje; }

    public boolean isExito() { return exito; }
    public void setExito(boolean exito) { this.exito = exito; }

    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }
}