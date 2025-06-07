package com.example.includingspeakpe.models;

import com.google.gson.annotations.SerializedName;

public class ReporteHoraActividadResponse {
    @SerializedName("hora_formato")
    public String hora_formato;
    public int total;

    public ReporteHoraActividadResponse(String hora_formato, int total) {
        this.hora_formato = hora_formato;
        this.total = total;
    }

    public String getHora_formato() {
        return hora_formato;
    }

    public void setHora_formato(String hora_formato) {
        this.hora_formato = hora_formato;
    }

    public int getTotal() {
        return total;
    }

    public void setTotal(int total) {
        this.total = total;
    }
}