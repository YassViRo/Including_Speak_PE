package com.example.includingspeakpe.models;

public class EnviarCodigoRequest {
    private String correo;

    public EnviarCodigoRequest(String correo) {
        this.correo = correo;
    }

    public String getCorreo() {
        return correo;
    }

    public void setCorreo(String correo) {
        this.correo = correo;
    }
}