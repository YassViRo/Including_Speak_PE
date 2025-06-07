package com.example.includingspeakpe.models;

import com.google.gson.annotations.SerializedName;

public class ReporteTipoTraduccionResponse {
    @SerializedName("tipo_traduccion")
    public String tipo_traduccion;

    @SerializedName("total")
    public int total;

    public ReporteTipoTraduccionResponse() {}

    public String getTipo_traduccion() {
        return tipo_traduccion;
    }

    public void setTipo_traduccion(String tipo_traduccion) {
        this.tipo_traduccion = tipo_traduccion;
    }

    public int getTotal() {
        return total;
    }

    public void setTotal(int total) {
        this.total = total;
    }
}
