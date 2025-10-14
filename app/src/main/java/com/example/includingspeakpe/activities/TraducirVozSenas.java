package com.example.includingspeakpe.activities;

// Importaciones necesarias para el reconocimiento de voz, manejo de archivos, fechas, base de datos, etc.
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.util.Log;
import android.view.View;
import android.widget.Toast;
import android.widget.VideoView;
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
import java.util.TimeZone;
import java.io.InputStream;
import java.io.File;
import java.io.FileOutputStream;

import androidx.cardview.widget.CardView;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class TraducirVozSenas extends AppCompatActivity {

    // Código de solicitud para el reconocimiento de voz
    private static final int REQ_CODE_SPEECH_INPUT = 100;

    // === Vistas de la UI ===
    private VideoView videoView; // Muestra los videos de señas
    private TextView labelPalabraActual; // Muestra la palabra que se está reproduciendo actualmente
    private CardView cardMicrofono, cardCancelar, cardRegresar; // Botones de control (micro, cancelar, regresar)
    private TextView fraseText; // Muestra la frase reconocida completa

    // === Variables de control de la lógica ===
    private Queue<String> videosPorReproducir = new LinkedList<>(); // Cola de videos a reproducir
    private String fraseReconocidaCompleta = ""; // Frase completa reconocida de la voz
    private CardView cardVerPalabras;



    // Runnable para limpiar el mensaje después de un tiempo
    private final Runnable limpiarMensajeRunnable = () -> fraseText.setText("");

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_traducir_voz_senas);

        // === Inicialización de vistas ===
        videoView = findViewById(R.id.video_view);
        cardMicrofono = findViewById(R.id.card_microfono);
        fraseText = findViewById(R.id.frase_text);
        cardRegresar = findViewById(R.id.card_regresar);
        cardCancelar = findViewById(R.id.card_cancelar);
        labelPalabraActual = findViewById(R.id.label_palabra_actual);

        // Configurar los listeners de los botones
        cardRegresar.setOnClickListener(v -> finish());
        cardMicrofono.setOnClickListener(v -> iniciarReconocimientoVoz());
        cardCancelar.setOnClickListener(v -> cancelarTraduccion());

        // Configurar visibilidades iniciales
        cardRegresar.setVisibility(View.VISIBLE);
        cardCancelar.setVisibility(View.GONE);

        cardVerPalabras = findViewById(R.id.card_ver_palabras);
        cardVerPalabras.setOnClickListener(v -> mostrarListaDePalabras());

        // Configurar el comportamiento cuando un video termina
        videoView.setOnCompletionListener(mp -> reproducirSiguienteEnCola());
    }
    private void mostrarListaDePalabras() {
        try {
            String[] archivos = getAssets().list("CLASES");
            ArrayList<String> palabras = new ArrayList<>();
            if (archivos != null) {
                for (String archivo : archivos) {
                    if (archivo.endsWith(".mp4")) {
                        String nombre = archivo.substring(0, archivo.length() - 4); // quitar ".mp4"
                        palabras.add(nombre);
                    }
                }
            }
            if (palabras.isEmpty()) palabras.add("No hay palabras.");

            // Agrupar por primera letra
            java.util.Map<Character, ArrayList<String>> mapaLetras = new java.util.TreeMap<>();
            for (String palabra : palabras) {
                if (palabra.isEmpty()) continue;
                char c = Character.toUpperCase(palabra.charAt(0));
                if (!Character.isLetter(c)) c = '#'; // No letra
                if (!mapaLetras.containsKey(c)) mapaLetras.put(c, new ArrayList<>());
                mapaLetras.get(c).add(palabra);
            }

            // Mostrar primer diálogo: letras disponibles
            final String[] letras = new String[mapaLetras.size()];
            int i = 0;
            for (Character c : mapaLetras.keySet()) {
                letras[i++] = String.valueOf(c);
            }

            // Para poder llamar al mismo método desde dentro
            TraducirVozSenas activity = this;

            new androidx.appcompat.app.AlertDialog.Builder(this)
                    .setTitle("Mostrar palabras que inician con...")
                    .setItems(letras, (dialog, which) -> {
                        String letraSeleccionada = letras[which];
                        ArrayList<String> palabrasDeLetra = mapaLetras.get(letraSeleccionada.charAt(0));
                        if (palabrasDeLetra == null) palabrasDeLetra = new ArrayList<>();
                        java.util.Collections.sort(palabrasDeLetra);

                        new androidx.appcompat.app.AlertDialog.Builder(activity)
                                .setTitle("Palabras con la letra '" + letraSeleccionada + "'")
                                .setItems(palabrasDeLetra.toArray(new String[0]), null)
                                .setPositiveButton("Cerrar", null)
                                .setNegativeButton("Regresar", (d, w) -> activity.mostrarListaDePalabras())
                                .show();
                    })
                    .setPositiveButton("Cerrar", null)
                    .show();

        } catch (Exception e) {
            Toast.makeText(this, "No se pudieron cargar las palabras.", Toast.LENGTH_SHORT).show();
        }
    }


    // Función que elimina acentos/tildes de los textos reconocidos para hacer coincidir con los archivos de los videos
    public static String quitarTildes(String input) {
        String normalized = Normalizer.normalize(input, Normalizer.Form.NFD);
        return normalized.replaceAll("[\\p{InCombiningDiacriticalMarks}]", "");
    }

    // === Iniciar el reconocimiento de voz ===
    private void iniciarReconocimientoVoz() {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-ES"); // Español de España
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Habla ahora...");
        try {
            startActivityForResult(intent, REQ_CODE_SPEECH_INPUT);
        } catch (Exception e) {
            fraseText.setText("No se puede iniciar el reconocimiento de voz.");
        }
    }

    // === Cancelar traducción (borra la cola y resetea pantalla) ===
    private void cancelarTraduccion() {
        videosPorReproducir.clear();
        videoView.stopPlayback();
        videoView.setBackgroundColor(0xFF000000); // Fondo negro
        fraseText.setText("Traducción cancelada.");
        cardCancelar.setVisibility(View.GONE);
        cardRegresar.setVisibility(View.VISIBLE);
        fraseText.postDelayed(limpiarMensajeRunnable, 3000);
    }

    // === Recibir resultado del reconocimiento de voz ===
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_CODE_SPEECH_INPUT && resultCode == RESULT_OK && data != null) {
            ArrayList<String> result = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (result != null && !result.isEmpty()) {
                String texto = result.get(0).toUpperCase(Locale.ROOT);
                // Limpiamos el texto de caracteres especiales y dividimos en palabras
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
                            // Verificamos si existe el video correspondiente en los assets
                            getAssets().open(nombreArchivo).close();
                            videosPorReproducir.add(palabraSinTilde);
                            if (fraseReconocida.length() > 0) fraseReconocida.append(" ");
                            fraseReconocida.append(palabra.trim());
                        } catch (Exception ignored) {}
                    }
                }

                // Si encontramos palabras válidas las mostramos, si no, mostramos mensaje de error
                fraseReconocidaCompleta = fraseReconocida.length() > 0 ? fraseReconocida.toString() : "No se encontraron señas.";
                fraseText.setText(fraseReconocidaCompleta);

                // Registramos la traducción (envía a la API)
                registrarTraduccion("voz_a_senas", fraseReconocidaCompleta, fraseReconocidaCompleta);

                // Actualizamos botones según si hay videos que reproducir
                cardCancelar.setVisibility(videosPorReproducir.isEmpty() ? View.GONE : View.VISIBLE);
                cardRegresar.setVisibility(videosPorReproducir.isEmpty() ? View.VISIBLE : View.GONE);

                // Comenzamos la reproducción
                reproducirSiguienteEnCola();
            }
        }
    }

    // === Lógica para reproducir los videos de forma secuencial ===
    // === Lógica para reproducir los videos de forma secuencial ===
    private void reproducirSiguienteEnCola() {
        if (videosPorReproducir.isEmpty()) {
            labelPalabraActual.setVisibility(View.GONE);
            if (fraseReconocidaCompleta.equals("No se encontraron señas.") || fraseReconocidaCompleta.trim().isEmpty()) {
                fraseText.setText("Palabra no encontrada");
            } else {
                fraseText.setText("¡Traducción completada con éxito!");
            }
            videoView.stopPlayback();
            videoView.setBackgroundColor(0xFF000000);

            // Ocultar y mostrar botones al finalizar
            runOnUiThread(() -> {
                cardCancelar.setVisibility(View.GONE); // Ocultar el botón "Cancelar" después de terminar
                cardRegresar.setVisibility(View.VISIBLE); // Mostrar "Regresar"
                // Hacer visibles los botones de inicio y ver palabras después de la reproducción
                cardMicrofono.setVisibility(View.VISIBLE);   // Mostrar "Presiona aquí para..."
                cardVerPalabras.setVisibility(View.VISIBLE); // Mostrar "Ver palabras"
            });

            fraseText.postDelayed(limpiarMensajeRunnable, 3000);
            return;
        }

        // Ocultar los botones mientras el video se reproduce
        runOnUiThread(() -> {
            cardCancelar.setVisibility(View.VISIBLE); // Mostrar "Cancelar"
            cardRegresar.setVisibility(View.GONE);   // Ocultar "Regresar"
            cardVerPalabras.setVisibility(View.GONE); // Ocultar "Ver palabras"
            cardMicrofono.setVisibility(View.GONE);   // Ocultar "Presiona aquí para..."
        });

        String palabra = videosPorReproducir.poll();
        videoView.setBackgroundColor(0x00000000); // Fondo transparente
        reproducirVideoParaPalabra(palabra);
    }



    // === Método que carga y reproduce el video desde los assets ===
    private void reproducirVideoParaPalabra(String palabra) {
        String nombreArchivo = "CLASES/" + palabra + ".mp4";
        try {
            InputStream is = getAssets().open(nombreArchivo);

            labelPalabraActual.setText(palabra);
            labelPalabraActual.setVisibility(View.VISIBLE);

            // Copiamos el archivo temporalmente para poder reproducirlo con VideoView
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
            videoView.setBackgroundColor(0xFF000000); // Si falla reproducimos fondo negro
            videoView.postDelayed(this::reproducirSiguienteEnCola, 800); // Continuamos con el siguiente video
        }
    }

    // === Enviar traducción al servidor para guardar el historial ===
    private void registrarTraduccion(String tipo, String textoEntrada, String textoSalida) {
        SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        int idSesion = prefs.getInt("id_sesion", -1);
        String token = prefs.getString("token", null);

        if (idSesion == -1 || token == null) {
            Toast.makeText(this, "Sesión inválida", Toast.LENGTH_SHORT).show();
            return;
        }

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