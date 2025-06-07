package com.example.includingspeakpe.models;

public class ComparativaTipoUsuarioResponse {
    public String tipo_usuario; // "sordo" o "oyente"
    public int total_uso;

    public ComparativaTipoUsuarioResponse(String tipo_usuario, int total_uso) {
        this.tipo_usuario = tipo_usuario;
        this.total_uso = total_uso;
    }

    public String getTipo_usuario() {
        return tipo_usuario;
    }

    public void setTipo_usuario(String tipo_usuario) {
        this.tipo_usuario = tipo_usuario;
    }

    public int getTotal_uso() {
        return total_uso;
    }

    public void setTotal_uso(int total_uso) {
        this.total_uso = total_uso;
    }
}