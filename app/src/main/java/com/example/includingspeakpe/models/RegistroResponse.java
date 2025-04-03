package com.example.includingspeakpe.models;

import com.google.gson.annotations.SerializedName;

public class RegistroResponse {
    @SerializedName("mensaje")
    private String mensaje;

    @SerializedName("exito")
    private boolean exito;

    @SerializedName("usuario_id")
    private int usuarioId;

    public String getMensaje() { return mensaje; }
    public void setMensaje(String mensaje) { this.mensaje = mensaje; }

    public boolean isExito() { return exito; }
    public void setExito(boolean exito) { this.exito = exito; }

    public int getUsuarioId() { return usuarioId; }
    public void setUsuarioId(int usuarioId) { this.usuarioId = usuarioId; }
}