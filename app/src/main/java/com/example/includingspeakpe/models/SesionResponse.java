package com.example.includingspeakpe.models;

public class SesionResponse {
    private boolean exito;
    private int id_sesion;

    public boolean isExito() { return exito; }
    public int getId_sesion() { return id_sesion; }

    public void setExito(boolean exito) {
        this.exito = exito;
    }

    public void setId_sesion(int id_sesion) {
        this.id_sesion = id_sesion;
    }
}