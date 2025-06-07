package com.example.includingspeakpe.models;

public class ReporteValoracionDiaResponse {
    public String fecha_inicio;
    public float promedio_dia;
    public int total_sesiones;

    public String getFechaFormateada() {
        // Si la fecha viene como "2025-06-07", ya lo tienes bien
        if (fecha_inicio == null) return "";
        if (fecha_inicio.length() == 10 && fecha_inicio.charAt(4) == '-') {
            // Formato esperado: "2025-06-07"
            String[] partes = fecha_inicio.split("-");
            if (partes.length == 3) return partes[2]; // solo el día
            return fecha_inicio;
        }
        // Si viene como "Sat, 07 Jun 2025 00:00:00 GMT"
        // Buscamos el número del día con regex
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\b(\\d{2})\\b").matcher(fecha_inicio);
        if (m.find()) return m.group(1);
        return fecha_inicio;
    }


    public String getFecha_inicio() {
        return fecha_inicio;
    }

    public void setFecha_inicio(String fecha_inicio) {
        this.fecha_inicio = fecha_inicio;
    }

    public float getPromedio_dia() {
        return promedio_dia;
    }

    public void setPromedio_dia(float promedio_dia) {
        this.promedio_dia = promedio_dia;
    }

    public int getTotal_sesiones() {
        return total_sesiones;
    }

    public void setTotal_sesiones(int total_sesiones) {
        this.total_sesiones = total_sesiones;
    }
}
