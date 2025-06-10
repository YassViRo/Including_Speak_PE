package com.example.includingspeakpe.models;

public class VerificarCorreoRequest {
    private String correo;

    public VerificarCorreoRequest(String correo) {
        this.correo = correo;
    }

    public String getCorreo() {
        return correo;
    }

    public void setCorreo(String correo) {
        this.correo = correo;
    }
}
