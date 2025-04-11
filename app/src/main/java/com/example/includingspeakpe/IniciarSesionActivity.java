package com.example.includingspeakpe;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.includingspeakpe.activities.MenuPrincipalActivity;
import com.example.includingspeakpe.activities.MenuReportesActivity;
import com.example.includingspeakpe.api.ApiClient;
import com.example.includingspeakpe.models.LoginRequest;
import com.example.includingspeakpe.models.LoginResponse;

import java.io.IOException;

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

            if (token != null && tipoUsuario != null) {
                redirectBasedOnUserType(tipoUsuario);
            }
        } catch (Exception e) {
            Log.e(TAG, "Error en checkExistingSession: " + e.getMessage());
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
                                    "Error: Token de acceso no válido", Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        String errorBody = response.errorBody() != null ?
                                response.errorBody().string() : "Error desconocido";
                        Log.e(TAG, "Error en respuesta: " + errorBody);
                        Toast.makeText(IniciarSesionActivity.this,
                                "Error: " + errorBody, Toast.LENGTH_SHORT).show();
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
            redirectBasedOnUserType(loginResponse.getTipo_usuario());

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