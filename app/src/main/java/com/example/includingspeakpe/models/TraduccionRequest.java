package com.example.includingspeakpe.models;

public class TraduccionRequest {
    private int id_sesion;
    private String tipo_traduccion;
    private String fecha;
    private String hora;
    private String texto_entrada;
    private String texto_salida;

    public TraduccionRequest(int id_sesion, String tipo_traduccion, String fecha, String hora, String texto_entrada, String texto_salida) {
        this.id_sesion = id_sesion;
        this.tipo_traduccion = tipo_traduccion;
        this.fecha = fecha;
        this.hora = hora;
        this.texto_entrada = texto_entrada;
        this.texto_salida = texto_salida;
    }

    public int getId_sesion() {
        return id_sesion;
    }

    public void setId_sesion(int id_sesion) {
        this.id_sesion = id_sesion;
    }

    public String getTipo_traduccion() {
        return tipo_traduccion;
    }

    public void setTipo_traduccion(String tipo_traduccion) {
        this.tipo_traduccion = tipo_traduccion;
    }

    public String getFecha() {
        return fecha;
    }

    public void setFecha(String fecha) {
        this.fecha = fecha;
    }

    public String getHora() {
        return hora;
    }

    public void setHora(String hora) {
        this.hora = hora;
    }

    public String getTexto_entrada() {
        return texto_entrada;
    }

    public void setTexto_entrada(String texto_entrada) {
        this.texto_entrada = texto_entrada;
    }

    public String getTexto_salida() {
        return texto_salida;
    }

    public void setTexto_salida(String texto_salida) {
        this.texto_salida = texto_salida;
    }
}

