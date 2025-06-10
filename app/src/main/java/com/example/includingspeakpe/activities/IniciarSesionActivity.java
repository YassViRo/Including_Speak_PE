package com.example.includingspeakpe.activities;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.includingspeakpe.R;
import com.example.includingspeakpe.api.ApiClient;
import com.example.includingspeakpe.models.LoginRequest;
import com.example.includingspeakpe.models.LoginResponse;
import com.example.includingspeakpe.models.SesionRequest;
import com.example.includingspeakpe.models.SesionResponse;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class IniciarSesionActivity extends AppCompatActivity {
    private static final String TAG = "IniciarSesionActivity";
    private EditText txtCorreo, txtContrasena;
    private Button btnIniciarSesion;
    private TextView txtRegistrarse;

    private TextView txtRecuperarContrasena;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        try {
            super.onCreate(savedInstanceState);
            setContentView(R.layout.activity_iniciar_sesion);
            initializeViews();
            setupListeners();
            checkExistingSession();
        } catch (Exception e) {
            Log.e(TAG, "Error en onCreate: " + e.getMessage());
            Toast.makeText(this, "Error al iniciar la aplicación", Toast.LENGTH_SHORT).show();
        }
    }

    private void initializeViews() {
        txtCorreo = findViewById(R.id.txtCorreo);
        txtContrasena = findViewById(R.id.txtContrasena);
        btnIniciarSesion = findViewById(R.id.btnIniciarSesion);
        txtRegistrarse = findViewById(R.id.txtRegistrarse);
        txtRecuperarContrasena = findViewById(R.id.txtRecuperarContrasena);
    }

    private void setupListeners() {
        btnIniciarSesion.setOnClickListener(v -> iniciarSesion());
        txtRegistrarse.setOnClickListener(v ->
                startActivity(new Intent(IniciarSesionActivity.this, RegistrarseActivity.class))
        );
        txtRecuperarContrasena.setOnClickListener(v -> {
            Intent intent = new Intent(IniciarSesionActivity.this,
                    RecuperarPasswordActivity.class);
            startActivity(intent);
        });
    }

    private void checkExistingSession() {
        try {
            SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
            String token = prefs.getString("token", null);
            String tipoUsuario = prefs.getString("tipo_usuario", null);

            // Verificar si el token o tipoUsuario son nulos o vacíos, y eliminar los datos si es así
            if (token == null || tipoUsuario == null || token.isEmpty() || tipoUsuario.isEmpty()) {
                Log.d(TAG, "No se encontró sesión activa o la sesión es inválida. Eliminando datos.");

                // Eliminar los datos de sesión en SharedPreferences
                SharedPreferences.Editor editor = prefs.edit();
                editor.remove("token");
                editor.remove("userId");
                editor.remove("nombre");
                editor.remove("imagen");
                editor.remove("tipo_usuario");
                editor.remove("token_expiration");
                editor.apply();  // Guardar los cambios

            } else {
                // Si la sesión es válida, redirigir según el tipo de usuario
                Log.d(TAG, "Sesión detectada. Redirigiendo...");
                redirectBasedOnUserType(tipoUsuario);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error en checkExistingSession: " + e.getMessage());
            // En caso de error, eliminar los datos de sesión como medida de seguridad
            SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
            SharedPreferences.Editor editor = prefs.edit();
            editor.clear(); // Eliminar todos los datos de SharedPreferences
            editor.apply();

            // Notificar al usuario sobre el error
            Toast.makeText(this, "Error al verificar sesión. La aplicación se cerrará.", Toast.LENGTH_SHORT).show();
            finish(); // Finalizar la actividad si hubo un error crítico
        }
    }



    private void iniciarSesion() {
        String correo = txtCorreo.getText().toString().trim();
        String contrasena = txtContrasena.getText().toString().trim();

        if (correo.isEmpty() || contrasena.isEmpty()) {
            Toast.makeText(this, "Por favor, complete todos los campos", Toast.LENGTH_SHORT).show();
            return;
        }

        btnIniciarSesion.setEnabled(false);

        LoginRequest loginRequest = new LoginRequest(correo, contrasena);

        ApiClient.getApiService().login(loginRequest).enqueue(new Callback<LoginResponse>() {
            @Override
            public void onResponse(Call<LoginResponse> call, Response<LoginResponse> response) {
                btnIniciarSesion.setEnabled(true);

                try {
                    if (response.isSuccessful() && response.body() != null) {
                        LoginResponse loginResponse = response.body();
                        if (loginResponse.getAccessToken() != null) {
                            Log.d(TAG, "Login exitoso para usuario tipo: " + loginResponse.getTipo_usuario());
                            saveUserData(loginResponse);
                        } else {
                            Toast.makeText(IniciarSesionActivity.this,
                                    "Error: Usuario no encontrado", Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        String errorBody = response.errorBody() != null ?
                                response.errorBody().string() : "Error desconocido";
                        Log.e(TAG, "Error en respuesta: " + errorBody);
                        Toast.makeText(IniciarSesionActivity.this,
                                "Usuario no encontrado", Toast.LENGTH_SHORT).show();
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Error procesando respuesta: " + e.getMessage());
                    Toast.makeText(IniciarSesionActivity.this,
                            "Error al procesar la respuesta", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<LoginResponse> call, Throwable t) {
                Log.e(TAG, "Error de conexión: " + t.getMessage());
                btnIniciarSesion.setEnabled(true);
                Toast.makeText(IniciarSesionActivity.this,
                        "Error de conexión: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }


    private void saveUserData(LoginResponse loginResponse) {
        try {
            if (loginResponse == null) {
                throw new IllegalArgumentException("LoginResponse es null");
            }

            SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
            SharedPreferences.Editor editor = prefs.edit();

            // Guardar el tiempo de expiración (actual + 7 días en milisegundos)
            long expirationTime = System.currentTimeMillis() + (7 * 24 * 60 * 60 * 1000);

            editor.putString("token", loginResponse.getAccessToken());
            editor.putInt("userId", loginResponse.getIdUsuario());
            editor.putString("nombre", loginResponse.getNombre());
            editor.putString("imagen", loginResponse.getImagen());
            editor.putString("tipo_usuario", loginResponse.getTipo_usuario());
            editor.putLong("token_expiration", expirationTime);
            editor.apply();

            Log.d(TAG, "Datos de usuario guardados correctamente");

            // Verificar si el usuario es administrador (tipo 'A')
            if ("A".equals(loginResponse.getTipo_usuario())) {
                // Si es administrador, no creamos una sesión
                Log.d(TAG, "Usuario administrador, no se crea sesión.");
                // Redirigir sin crear sesión
                redirectBasedOnUserType(loginResponse.getTipo_usuario());
                return;
            }

            // === Crear sesión ===
            TimeZone tz = TimeZone.getTimeZone("America/Lima");
            SimpleDateFormat sdfFecha = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            SimpleDateFormat sdfHora = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());
            sdfFecha.setTimeZone(tz);
            sdfHora.setTimeZone(tz);

            String fechaInicio = sdfFecha.format(new Date());
            String horaInicio = sdfHora.format(new Date());
            int valoracion = 0;

            SesionRequest sesionRequest = new SesionRequest(fechaInicio, horaInicio, valoracion);
            String token = loginResponse.getAccessToken();

            ApiClient.getApiService().crearSesion("Bearer " + token, sesionRequest)
                    .enqueue(new retrofit2.Callback<SesionResponse>() {
                        @Override
                        public void onResponse(Call<SesionResponse> call, Response<SesionResponse> response) {
                            if (response.isSuccessful() && response.body() != null && response.body().isExito()) {
                                int idSesion = response.body().getId_sesion();
                                // Guardar idSesion en SharedPreferences para usarlo al cerrar sesión
                                SharedPreferences.Editor editor = getSharedPreferences("UserPrefs", MODE_PRIVATE).edit();
                                editor.putInt("id_sesion", idSesion);
                                editor.apply();
                                Log.d("IniciarSesion", "Sesión creada con ID: " + idSesion);
                            } else {
                                Log.e("IniciarSesion", "No se pudo crear la sesión al iniciar");
                            }
                            // Redirige después de intentar crear sesión
                            redirectBasedOnUserType(loginResponse.getTipo_usuario());
                        }

                        @Override
                        public void onFailure(Call<SesionResponse> call, Throwable t) {
                            Log.e("IniciarSesion", "Error al crear sesión: " + t.getMessage());
                            // Redirige aunque falle, para no trabar al usuario
                            redirectBasedOnUserType(loginResponse.getTipo_usuario());
                        }
                    });

        } catch (Exception e) {
            Log.e(TAG, "Error guardando datos: " + e.getMessage());
            Toast.makeText(this, "Error al guardar datos: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }




    private void redirectBasedOnUserType(String tipoUsuario) {
        try {
            Intent intent;
            if ("A".equals(tipoUsuario)) {
                Log.d(TAG, "Redirigiendo a MenuReportesActivity");
                intent = new Intent(this, MenuReportesActivity.class);
            } else {
                Log.d(TAG, "Redirigiendo a MenuPrincipalActivity");
                intent = new Intent(this, MenuPrincipalActivity.class);
            }

            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        } catch (Exception e) {
            Log.e(TAG, "Error en redirección: " + e.getMessage());
            Toast.makeText(this, "Error al redireccionar: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        btnIniciarSesion.setEnabled(true);
    }
}