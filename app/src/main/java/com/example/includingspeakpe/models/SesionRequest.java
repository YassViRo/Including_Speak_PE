package com.example.includingspeakpe.models;

public class SesionRequest {
    private String fecha_inicio;
    private String hora_inicio;
    private int valoracion;

    public SesionRequest(String fecha_inicio, String hora_inicio, int valoracion) {
        this.fecha_inicio = fecha_inicio;
        this.hora_inicio = hora_inicio;
        this.valoracion = valoracion;
    }

    public String getFecha_inicio() {
        return fecha_inicio;
    }

    public void setFecha_inicio(String fecha_inicio) {
        this.fecha_inicio = fecha_inicio;
    }

    public String getHora_inicio() {
        return hora_inicio;
    }

    public void setHora_inicio(String hora_inicio) {
        this.hora_inicio = hora_inicio;
    }

    public int getValoracion() {
        return valoracion;
    }

    public void setValoracion(int valoracion) {
        this.valoracion = valoracion;
    }
}