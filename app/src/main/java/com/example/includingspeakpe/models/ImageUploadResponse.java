package com.example.includingspeakpe.models;

import com.google.gson.annotations.SerializedName;

public class ImageUploadResponse {
    @SerializedName("mensaje")
    private String mensaje;

    @SerializedName("imagen_url")
    private String imagenUrl;

    @SerializedName("exito")
    private boolean exito;

    public String getMensaje() { return mensaje; }
    public String getImagenUrl() { return imagenUrl; }
    public boolean isExito() { return exito; }
}
