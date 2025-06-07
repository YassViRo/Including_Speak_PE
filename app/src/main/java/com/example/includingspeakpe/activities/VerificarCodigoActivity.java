package com.example.includingspeakpe.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.includingspeakpe.R;
import com.example.includingspeakpe.api.ApiClient;
import com.example.includingspeakpe.models.ApiResponse;
import com.example.includingspeakpe.models.RegistroRequest;
import com.example.includingspeakpe.models.RegistroResponse;
import com.example.includingspeakpe.models.VerificarCodigoRequest;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class VerificarCodigoActivity extends AppCompatActivity {
    private EditText txtCodigo;
    private Button btnVerificar;
    private String correo;
    private String nombres;
    private String apellidos;
    private String contrasena;
    private String genero;
    private String fechaNacimiento;
    private String discapacidadAuditiva;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_verificar_codigo);

        // Get registration data from intent
        correo = getIntent().getStringExtra("correo");
        nombres = getIntent().getStringExtra("nombres");
        apellidos = getIntent().getStringExtra("apellidos");
        contrasena = getIntent().getStringExtra("contrasena");
        genero = getIntent().getStringExtra("genero");
        fechaNacimiento = getIntent().getStringExtra("fechaNacimiento");
        discapacidadAuditiva = getIntent().getStringExtra("discapacidadAuditiva");

        initializeViews();
        setupListeners();
    }

    private void initializeViews() {
        txtCodigo = findViewById(R.id.txtCodigo);
        btnVerificar = findViewById(R.id.btnVerificar);
    }

    private void setupListeners() {
        btnVerificar.setOnClickListener(v -> verificarCodigo());
    }

    private void verificarCodigo() {
        String codigo = txtCodigo.getText().toString().trim();
        if (codigo.isEmpty()) {
            Toast.makeText(this, "Ingrese el código", Toast.LENGTH_SHORT).show();
            return;
        }

        VerificarCodigoRequest request = new VerificarCodigoRequest(correo, codigo);
        ApiClient.getApiService().verificarCodigo(request).enqueue(new Callback<ApiResponse>() {
            @Override
            public void onResponse(Call<ApiResponse> call, Response<ApiResponse> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isExito()) {
                    // Proceed with registration
                    completarRegistro();
                } else {
                    Toast.makeText(VerificarCodigoActivity.this,
                            "Código inválido", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<ApiResponse> call, Throwable t) {
                Toast.makeText(VerificarCodigoActivity.this,
                        "Error de conexión", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void completarRegistro() {
        RegistroRequest registroRequest = new RegistroRequest(
                nombres, apellidos, correo, contrasena,
                genero, fechaNacimiento, discapacidadAuditiva
        );

        ApiClient.getApiService().registro(registroRequest).enqueue(new Callback<RegistroResponse>() {
            @Override
            public void onResponse(Call<RegistroResponse> call, Response<RegistroResponse> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isExito()) {
                    Toast.makeText(VerificarCodigoActivity.this,
                            "Registro exitoso", Toast.LENGTH_SHORT).show();
                    Intent intent = new Intent(VerificarCodigoActivity.this,
                            IniciarSesionActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK |
                            Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                } else {
                    Toast.makeText(VerificarCodigoActivity.this,
                            "Error en el registro", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<RegistroResponse> call, Throwable t) {
                Toast.makeText(VerificarCodigoActivity.this,
                        "Error de conexión", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
