package com.example.includingspeakpe.models;

public class SesionesCompletasIncompletasResponse {
    public int completadas;
    public int incompletas;

    public SesionesCompletasIncompletasResponse(int completadas, int incompletas) {
        this.completadas = completadas;
        this.incompletas = incompletas;
    }

    public int getCompletadas() {
        return completadas;
    }

    public void setCompletadas(int completadas) {
        this.completadas = completadas;
    }

    public int getIncompletas() {
        return incompletas;
    }

    public void setIncompletas(int incompletas) {
        this.incompletas = incompletas;
    }
}