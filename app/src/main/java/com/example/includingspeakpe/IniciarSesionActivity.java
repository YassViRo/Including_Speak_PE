package com.example.includingspeakpe;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.includingspeakpe.activities.MenuPrincipalActivity;
import com.example.includingspeakpe.api.ApiClient;
import com.example.includingspeakpe.models.LoginRequest;
import com.example.includingspeakpe.models.LoginResponse;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class IniciarSesionActivity extends AppCompatActivity {
    private EditText txtCorreo, txtContrasena;
    private Button btnIniciarSesion;
    private TextView txtRegistrarse;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_iniciar_sesion);

        initializeViews();
        setupListeners();
    }

    private void initializeViews() {
        txtCorreo = findViewById(R.id.txtCorreo);
        txtContrasena = findViewById(R.id.txtContrasena);
        btnIniciarSesion = findViewById(R.id.btnIniciarSesion);
        txtRegistrarse = findViewById(R.id.txtRegistrarse);
    }

    private void setupListeners() {
        btnIniciarSesion.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                iniciarSesion();
            }
        });

        txtRegistrarse.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(IniciarSesionActivity.this, RegistrarseActivity.class));
            }
        });
    }

    private void iniciarSesion() {
        String correo = txtCorreo.getText().toString().trim();
        String contrasena = txtContrasena.getText().toString().trim();

        if (correo.isEmpty() || contrasena.isEmpty()) {
            Toast.makeText(this, "Por favor, complete todos los campos", Toast.LENGTH_SHORT).show();
            return;
        }

        String contrasenaEncriptada = encriptarSHA256(contrasena);
        attemptLogin(correo, contrasenaEncriptada, 3); // 3 intentos
    }

    private void attemptLogin(final String correo, final String contrasena, final int remainingAttempts) {
        if (remainingAttempts <= 0) {
            Toast.makeText(this, "Error al iniciar sesión después de varios intentos", Toast.LENGTH_SHORT).show();
            return;
        }

        LoginRequest loginRequest = new LoginRequest(correo, contrasena);
        ApiClient.getApiService().login(loginRequest).enqueue(new Callback<LoginResponse>() {
            @Override
            public void onResponse(Call<LoginResponse> call, Response<LoginResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    LoginResponse loginResponse = response.body();
                    saveUserData(loginResponse);
                    startActivity(new Intent(IniciarSesionActivity.this, MenuPrincipalActivity.class));
                    finish();
                } else {
                    new Handler().postDelayed(new Runnable() {
                        @Override
                        public void run() {
                            attemptLogin(correo, contrasena, remainingAttempts - 1);
                        }
                    }, 1000);
                }
            }

            @Override
            public void onFailure(Call<LoginResponse> call, Throwable t) {
                Toast.makeText(IniciarSesionActivity.this,
                        "Error al iniciar sesión", Toast.LENGTH_SHORT).show();
            }
        });
    }

    public static String encriptarSHA256(String contrasena) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(contrasena.getBytes());
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                hexString.append(String.format("%02x", b));
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            e.printStackTrace();
            return null;
        }
    }

    private void saveUserData(LoginResponse loginResponse) {
        SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        editor.putString("token", loginResponse.getAccessToken());
        editor.putInt("userId", loginResponse.getIdUsuario());
        editor.putString("nombre", loginResponse.getNombre());
        editor.putString("imagen", loginResponse.getImagen());
        editor.apply();
    }
}