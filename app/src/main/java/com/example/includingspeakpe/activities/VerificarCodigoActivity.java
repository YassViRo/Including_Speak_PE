package com.example.includingspeakpe.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.includingspeakpe.R;
import com.example.includingspeakpe.api.ApiClient;
import com.example.includingspeakpe.models.ApiResponse;
import com.example.includingspeakpe.models.EnviarCodigoRequest;
import com.example.includingspeakpe.models.RegistroRequest;
import com.example.includingspeakpe.models.RegistroResponse;
import com.example.includingspeakpe.models.VerificarCodigoRequest;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class VerificarCodigoActivity extends AppCompatActivity {
    private EditText txtCodigo;
    private Button btnVerificar, btnReenviarCodigo;
    private ImageView icAtras;
    private TextView txtCorreoDestino;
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
        mostrarCorreoDestino();
    }

    private void initializeViews() {
        txtCodigo = findViewById(R.id.txtCodigo);
        btnVerificar = findViewById(R.id.btnVerificar);
        btnReenviarCodigo = findViewById(R.id.btnReenviarCodigo);
        icAtras = findViewById(R.id.ic_atras);
        txtCorreoDestino = findViewById(R.id.txtCorreoDestino);
    }

    private void setupListeners() {
        btnVerificar.setOnClickListener(v -> verificarCodigo());

        btnReenviarCodigo.setOnClickListener(v -> reenviarCodigo());

        icAtras.setOnClickListener(v -> volverARegistro());
    }

    private void mostrarCorreoDestino() {
        if (correo != null) {
            txtCorreoDestino.setText("Correo electrónico: " + correo);
        }
    }

    private void volverARegistro() {
        // Crear intent para volver al registro con todos los datos
        Intent intent = new Intent(this, RegistrarseActivity.class);
        intent.putExtra("nombres", nombres);
        intent.putExtra("apellidos", apellidos);
        intent.putExtra("correo", correo);
        intent.putExtra("contrasena", contrasena);
        intent.putExtra("genero", genero);
        intent.putExtra("fechaNacimiento", fechaNacimiento);
        intent.putExtra("discapacidadAuditiva", discapacidadAuditiva);
        intent.putExtra("volver_de_verificacion", true); // Flag para indicar que viene de verificación
        startActivity(intent);
        finish();
    }

    private void reenviarCodigo() {
        btnReenviarCodigo.setEnabled(false);
        btnReenviarCodigo.setText("Enviando...");

        EnviarCodigoRequest codigoRequest = new EnviarCodigoRequest(correo);
        ApiClient.getApiService().enviarCodigoRegistro(codigoRequest)
                .enqueue(new Callback<ApiResponse>() {
                    @Override
                    public void onResponse(Call<ApiResponse> call, Response<ApiResponse> response) {
                        btnReenviarCodigo.setEnabled(true);
                        btnReenviarCodigo.setText("Volver a enviar código");

                        if (response.isSuccessful() && response.body() != null && response.body().isExito()) {
                            Toast.makeText(VerificarCodigoActivity.this,
                                    "Código reenviado exitosamente", Toast.LENGTH_SHORT).show();
                        } else {
                            Toast.makeText(VerificarCodigoActivity.this,
                                    "Error al reenviar código", Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<ApiResponse> call, Throwable t) {
                        btnReenviarCodigo.setEnabled(true);
                        btnReenviarCodigo.setText("Volver a enviar código");
                        Toast.makeText(VerificarCodigoActivity.this,
                                "Error de conexión: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void verificarCodigo() {
        String codigo = txtCodigo.getText().toString().trim();
        if (codigo.isEmpty()) {
            Toast.makeText(this, "Ingrese el código", Toast.LENGTH_SHORT).show();
            return;
        }

        if (codigo.length() != 6) {
            Toast.makeText(this, "El código debe tener 6 dígitos", Toast.LENGTH_SHORT).show();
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
                            "Código inválido o expirado", Toast.LENGTH_SHORT).show();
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
        // Crear el request con todos los datos requeridos
        RegistroRequest registroRequest = new RegistroRequest(
                nombres,
                apellidos,
                correo,
                contrasena,
                genero,
                fechaNacimiento,
                discapacidadAuditiva
        );

        // Log para debug (puedes removerlo después)
        System.out.println("Datos de registro enviados:");
        System.out.println("Nombres: " + nombres);
        System.out.println("Apellidos: " + apellidos);
        System.out.println("Email: " + correo);
        System.out.println("Genero: " + genero);
        System.out.println("Fecha nacimiento: " + fechaNacimiento);
        System.out.println("Discapacidad auditiva: " + discapacidadAuditiva);

        ApiClient.getApiService().registro(registroRequest).enqueue(new Callback<RegistroResponse>() {
            @Override
            public void onResponse(Call<RegistroResponse> call, Response<RegistroResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    RegistroResponse registroResponse = response.body();
                    if (registroResponse.isExito()) {
                        Toast.makeText(VerificarCodigoActivity.this,
                                "Registro exitoso", Toast.LENGTH_SHORT).show();
                        Intent intent = new Intent(VerificarCodigoActivity.this,
                                IniciarSesionActivity.class);
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK |
                                Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                    } else {
                        // Mostrar el mensaje de error detallado
                        String errorMsg = registroResponse.getMensaje() != null ?
                                registroResponse.getMensaje() : "Error en el registro";
                        Toast.makeText(VerificarCodigoActivity.this, errorMsg, Toast.LENGTH_SHORT).show();
                    }
                } else {
                    // Manejar el caso en el que la respuesta no sea exitosa
                    String errorMsg = "Error en la respuesta de la API";
                    if (response.errorBody() != null) {
                        try {
                            errorMsg = response.errorBody().string();
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }
                    Toast.makeText(VerificarCodigoActivity.this, errorMsg, Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<RegistroResponse> call, Throwable t) {
                // Mostrar el error de conexión
                Toast.makeText(VerificarCodigoActivity.this,
                        "Error de conexión: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }
}