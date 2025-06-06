package com.example.includingspeakpe.activities;

import android.content.Intent;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.widget.VideoView;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.includingspeakpe.R;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.Locale;
import java.util.Queue;

import android.net.Uri;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

public class TraducirVozSenas extends AppCompatActivity {
    private static final int REQ_CODE_SPEECH_INPUT = 100;
    private VideoView videoView;
    private Button btnMicrofono;
    private TextView fraseText;

    private Queue<String> videosPorReproducir = new LinkedList<>();
    private String fraseReconocidaCompleta = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_traducir_voz_senas);

        videoView = findViewById(R.id.video_view);
        btnMicrofono = findViewById(R.id.btn_microfono);
        fraseText = findViewById(R.id.frase_text);

        btnMicrofono.setOnClickListener(v -> iniciarReconocimientoVoz());
        videoView.setOnCompletionListener(mp -> reproducirSiguienteEnCola());
    }

    private void iniciarReconocimientoVoz() {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-ES");
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Habla ahora...");
        try {
            startActivityForResult(intent, REQ_CODE_SPEECH_INPUT);
        } catch (Exception e) {
            fraseText.setText("No se puede iniciar el reconocimiento de voz.");
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_CODE_SPEECH_INPUT && resultCode == RESULT_OK && data != null) {
            ArrayList<String> result = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (result != null && !result.isEmpty()) {
                String texto = result.get(0).toUpperCase(Locale.ROOT);
                String[] palabras = texto.replace("-", " ")
                        .replaceAll("[^A-ZÑÁÉÍÓÚ ]", "")
                        .split("\\s+");

                videosPorReproducir.clear();
                StringBuilder fraseReconocida = new StringBuilder();
                for (String palabra : palabras) {
                    if (!palabra.trim().isEmpty()) {
                        String nombreArchivo = "CLASES/" + palabra + ".mp4";
                        try {
                            getAssets().open(nombreArchivo).close();
                            videosPorReproducir.add(palabra.trim());
                            if (fraseReconocida.length() > 0) fraseReconocida.append(" ");
                            fraseReconocida.append(palabra.trim());
                        } catch (Exception ignored) { }
                    }
                }
                fraseReconocidaCompleta = fraseReconocida.length() > 0 ? fraseReconocida.toString() : "No se encontraron señas.";
                fraseText.setText(fraseReconocidaCompleta);
                reproducirSiguienteEnCola();
            }
        }
    }

    private void reproducirSiguienteEnCola() {
        if (videosPorReproducir.isEmpty()) {
            fraseText.setText("Listo. Pulsa Hablar para otra traducción.");
            videoView.stopPlayback();
            return;
        }
        String palabra = videosPorReproducir.poll();
        // NO pongas fraseText.setText("Seña: " + palabra); // <-- Esto lo quitas
        reproducirVideoParaPalabra(palabra);
    }

    private void reproducirVideoParaPalabra(String palabra) {
        String nombreArchivo = "CLASES/" + palabra + ".mp4";
        try {
            InputStream is = getAssets().open(nombreArchivo);

            File tempFile = File.createTempFile("temp_", ".mp4", getCacheDir());
            FileOutputStream fos = new FileOutputStream(tempFile);
            byte[] buffer = new byte[4096];
            int length;
            while ((length = is.read(buffer)) > 0) {
                fos.write(buffer, 0, length);
            }
            fos.close();
            is.close();

            videoView.setVideoURI(Uri.fromFile(tempFile));
            videoView.start();

        } catch (Exception e) {
            videoView.stopPlayback();
            videoView.postDelayed(this::reproducirSiguienteEnCola, 800);
        }
    }
}
