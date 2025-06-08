package com.example.includingspeakpe.models;

public class SesionFinRequest {
    private String fecha_fin;
    private String hora_fin;
    private Integer valoracion;

    public SesionFinRequest(String fecha_fin, String hora_fin, Integer valoracion) {
        this.fecha_fin = fecha_fin;
        this.hora_fin = hora_fin;
        this.valoracion = valoracion;
    }

    public String getFecha_fin() {
        return fecha_fin;
    }

    public void setFecha_fin(String fecha_fin) {
        this.fecha_fin = fecha_fin;
    }

    public String getHora_fin() {
        return hora_fin;
    }

    public void setHora_fin(String hora_fin) {
        this.hora_fin = hora_fin;
    }

    public int getValoracion() {
        return valoracion;
    }

    public void setValoracion(Integer valoracion) {
        this.valoracion = valoracion;
    }
}