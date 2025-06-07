package com.example.includingspeakpe.models;

import java.util.List;

public class ReporteValoracionesPromedioResponse {
    public float promedio_mes;
    public List<ReporteValoracionDiaResponse> dias;

    public ReporteValoracionesPromedioResponse(float promedio_mes, List<ReporteValoracionDiaResponse> dias) {
        this.promedio_mes = promedio_mes;
        this.dias = dias;
    }

    public float getPromedio_mes() {
        return promedio_mes;
    }

    public void setPromedio_mes(float promedio_mes) {
        this.promedio_mes = promedio_mes;
    }

    public List<ReporteValoracionDiaResponse> getDias() {
        return dias;
    }

    public void setDias(List<ReporteValoracionDiaResponse> dias) {
        this.dias = dias;
    }
}
