package com.example.includingspeakpe.models;

import com.google.gson.annotations.SerializedName;

public class ReporteMesTraduccionesResponse {
    @SerializedName("anio")
    public int anio;

    @SerializedName("mes")
    public int mes;

    @SerializedName("total")
    public int total;

    // Constructor vacío, getters y setters
    public ReporteMesTraduccionesResponse() {}

    public String getMesTexto() {
        // Transforma de número a texto
        String[] meses = {"Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
                "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"};
        String nombreMes = (mes >= 1 && mes <= 12) ? meses[mes - 1] : "Mes " + mes;
        return nombreMes + " " + anio;
    }

    public int getAnio() {
        return anio;
    }

    public void setAnio(int anio) {
        this.anio = anio;
    }

    public int getMes() {
        return mes;
    }

    public void setMes(int mes) {
        this.mes = mes;
    }

    public int getTotal() {
        return total;
    }

    public void setTotal(int total) {
        this.total = total;
    }

    public String getMesSoloTexto() {
        String[] meses = {"Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
                "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"};
        return (mes >= 1 && mes <= 12) ? meses[mes - 1] : "Mes " + mes;
    }

}
