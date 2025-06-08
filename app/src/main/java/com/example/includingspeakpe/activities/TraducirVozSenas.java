package com.example.includingspeakpe.activities;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import android.widget.Toast;
import android.widget.VideoView;
import android.widget.Button;
import android.widget.TextView;
import java.text.Normalizer;

import androidx.appcompat.app.AppCompatActivity;

import com.example.includingspeakpe.R;
import com.example.includingspeakpe.api.ApiClient;
import com.example.includingspeakpe.models.ApiResponse;
import com.example.includingspeakpe.models.TraduccionRequest;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedList;
import java.util.Locale;
import java.util.Queue;

import android.net.Uri;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.TimeZone;

import androidx.cardview.widget.CardView;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class TraducirVozSenas extends AppCompatActivity {
    private static final int REQ_CODE_SPEECH_INPUT = 100;
    private VideoView videoView;

    private TextView labelPalabraActual;

    private CardView cardMicrofono, cardCancelar, cardRegresar;


    private TextView fraseText;

    private Queue<String> videosPorReproducir = new LinkedList<>();
    private String fraseReconocidaCompleta = "";


    private final Runnable limpiarMensajeRunnable = () -> fraseText.setText("");


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_traducir_voz_senas);

        videoView = findViewById(R.id.video_view);
        cardMicrofono = findViewById(R.id.card_microfono);
        fraseText = findViewById(R.id.frase_text);
        cardRegresar = findViewById(R.id.card_regresar);
        cardCancelar = findViewById(R.id.card_cancelar);

        cardRegresar.setOnClickListener(v -> finish());
        cardRegresar.setVisibility(View.VISIBLE);   // Por defecto visible

        labelPalabraActual = findViewById(R.id.label_palabra_actual);

        cardMicrofono.setOnClickListener(v -> iniciarReconocimientoVoz());
        videoView.setOnCompletionListener(mp -> reproducirSiguienteEnCola());
        cardCancelar.setOnClickListener(v -> cancelarTraduccion());
        cardCancelar.setVisibility(View.GONE);       // Por defecto oculto

        // (Ya no necesitas btn_atras arriba)
    }

    public static String quitarTildes(String input) {
        String normalized = Normalizer.normalize(input, Normalizer.Form.NFD);
        return normalized.replaceAll("[\\p{InCombiningDiacriticalMarks}]", "");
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

    private void cancelarTraduccion() {
        videosPorReproducir.clear();
        videoView.stopPlayback();
        videoView.setBackgroundColor(0xFF000000); // Fondo negro
        fraseText.setText("Traducción cancelada.");
        cardCancelar.setVisibility(View.GONE);    // Oculta cancelar
        cardRegresar.setVisibility(View.VISIBLE); // Muestra regresar
        fraseText.postDelayed(limpiarMensajeRunnable, 3000); // 3 segundos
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
                        String palabraSinTilde = quitarTildes(palabra.trim());
                        String nombreArchivo = "CLASES/" + palabraSinTilde + ".mp4";
                        try {
                            getAssets().open(nombreArchivo).close();
                            videosPorReproducir.add(palabraSinTilde);
                            if (fraseReconocida.length() > 0) fraseReconocida.append(" ");
                            fraseReconocida.append(palabra.trim());
                        } catch (Exception ignored) { }
                    }
                }
                fraseReconocidaCompleta = fraseReconocida.length() > 0 ? fraseReconocida.toString() : "No se encontraron señas.";
                fraseText.setText(fraseReconocidaCompleta);

                registrarTraduccion(
                        "voz_a_senas",
                        fraseReconocidaCompleta,  // textoEntrada: lo que el usuario dijo
                        fraseReconocidaCompleta   // textoSalida: la traducción (puedes personalizar si cambias la salida)
                );

                cardCancelar.setVisibility(videosPorReproducir.isEmpty() ? View.GONE : View.VISIBLE);
                cardRegresar.setVisibility(videosPorReproducir.isEmpty() ? View.VISIBLE : View.GONE);

                reproducirSiguienteEnCola();
            }
        }
    }


    private void reproducirSiguienteEnCola() {
        if (videosPorReproducir.isEmpty()) {
            labelPalabraActual.setVisibility(View.GONE);
            if (fraseReconocidaCompleta.equals("No se encontraron señas.") || fraseReconocidaCompleta.trim().isEmpty()) {
                fraseText.setText("Palabra/Frase no encontrada");
            } else {
                fraseText.setText("¡Traducción completada con éxito!");
            }
            videoView.stopPlayback();
            videoView.setBackgroundColor(0xFF000000); // Fondo negro
            cardCancelar.setVisibility(View.GONE);    // Oculta cancelar
            cardRegresar.setVisibility(View.VISIBLE); // Muestra regresar
            fraseText.postDelayed(limpiarMensajeRunnable, 3000); // Opcional
            return;
        }
        cardCancelar.setVisibility(View.VISIBLE);      // Mostrar mientras haya videos
        cardRegresar.setVisibility(View.GONE);         // Oculta regresar mientras traduce
        String palabra = videosPorReproducir.poll();
        videoView.setBackgroundColor(0x00000000);      // Quitar fondo negro
        reproducirVideoParaPalabra(palabra);
    }

    private void reproducirVideoParaPalabra(String palabra) {
        String nombreArchivo = "CLASES/" + palabra + ".mp4";
        try {

            InputStream is = getAssets().open(nombreArchivo);

            labelPalabraActual.setText(palabra);
            labelPalabraActual.setVisibility(View.VISIBLE);

            File tempFile = File.createTempFile("temp_", ".mp4", getCacheDir());
            FileOutputStream fos = new FileOutputStream(tempFile);
            byte[] buffer = new byte[4096];
            int length;
            while ((length = is.read(buffer)) > 0) {
                fos.write(buffer, 0, length);
            }
            fos.close();
            is.close();

            videoView.setBackgroundColor(0x00000000); // Quitar fondo negro
            videoView.setVideoURI(Uri.fromFile(tempFile));
            videoView.start();

        } catch (Exception e) {
            videoView.stopPlayback();
            videoView.setBackgroundColor(0xFF000000); // Fondo negro si falla
            videoView.postDelayed(this::reproducirSiguienteEnCola, 800);
        }
    }

    private void registrarTraduccion(String tipo, String textoEntrada, String textoSalida) {
        SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        int idSesion = prefs.getInt("id_sesion", -1);
        String token = prefs.getString("token", null);

        if (idSesion == -1 || token == null) {
            Toast.makeText(this, "Sesión inválida", Toast.LENGTH_SHORT).show();
            return;
        }

        // Fecha y hora actual
        TimeZone tz = TimeZone.getTimeZone("America/Lima");
        SimpleDateFormat sdfFecha = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        SimpleDateFormat sdfHora = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());
        sdfFecha.setTimeZone(tz);
        sdfHora.setTimeZone(tz);
        String fecha = sdfFecha.format(new Date());
        String hora = sdfHora.format(new Date());

        TraduccionRequest request = new TraduccionRequest(
                idSesion, tipo, fecha, hora, textoEntrada, textoSalida
        );

        ApiClient.getApiService().crearTraduccion("Bearer " + token, request)
                .enqueue(new Callback<ApiResponse>() {
                    @Override
                    public void onResponse(Call<ApiResponse> call, Response<ApiResponse> response) {
                        if (response.isSuccessful()) {
                            Log.d("Traduccion", "Traducción registrada correctamente");
                        } else {
                            Log.e("Traduccion", "Error al registrar traducción");
                        }
                    }

                    @Override
                    public void onFailure(Call<ApiResponse> call, Throwable t) {
                        Log.e("Traduccion", "Error de conexión: " + t.getMessage());
                    }
                });
    }

}
