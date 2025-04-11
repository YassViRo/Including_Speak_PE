package com.example.includingspeakpe.models;

public class CambiarPasswordRequest {
    private String correo;
    private String nueva_password;  // Changed from nueva_contrasena to match Flask endpoint

    public CambiarPasswordRequest(String correo, String nueva_password) {
        this.correo = correo;
        this.nueva_password = nueva_password;
    }

    public String getCorreo() {
        return correo;
    }

    public void setCorreo(String correo) {
        this.correo = correo;
    }

    public String getNueva_password() {  // Changed getter name
        return nueva_password;
    }

    public void setNueva_password(String nueva_password) {  // Changed setter name
        this.nueva_password = nueva_password;
    }
}