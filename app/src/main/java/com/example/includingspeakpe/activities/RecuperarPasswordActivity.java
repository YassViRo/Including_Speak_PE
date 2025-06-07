package com.example.includingspeakpe.activities;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.util.Patterns;

import androidx.appcompat.app.AppCompatActivity;

import com.example.includingspeakpe.R;
import com.example.includingspeakpe.api.ApiClient;
import com.example.includingspeakpe.models.EnviarCodigoRequest;
import com.example.includingspeakpe.models.VerificarCodigoRequest;
import com.example.includingspeakpe.models.CambiarPasswordRequest;
import com.example.includingspeakpe.models.ApiResponse;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class RecuperarPasswordActivity extends AppCompatActivity {
    private EditText txtCorreo, txtCodigo, txtNuevaContrasena, txtConfirmarContrasena;
    private Button btnEnviarCodigo, btnCambiarContrasena;
    private ImageView imgBack;
    private LinearLayout layoutEmail, layoutPassword;
    private TextView txtCodigoVerificacion;
    private boolean codigoVerificado = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_recuperar_password);

        initializeViews();
        setupListeners();
        setupInitialState();
    }

    private void setupInitialState() {
        txtCodigoVerificacion.setVisibility(View.GONE);
        txtCodigo.setVisibility(View.GONE);
        layoutPassword.setVisibility(View.GONE);
        btnCambiarContrasena.setEnabled(false);
    }

    private void initializeViews() {
        txtCorreo = findViewById(R.id.txtCorreo);
        txtCodigo = findViewById(R.id.txtCodigo);
        txtNuevaContrasena = findViewById(R.id.txtNuevaContrasena);
        txtConfirmarContrasena = findViewById(R.id.txtConfirmarContrasena);
        btnEnviarCodigo = findViewById(R.id.btnEnviarCodigo);
        btnCambiarContrasena = findViewById(R.id.btnCambiarContrasena);
        imgBack = findViewById(R.id.imgBack);
        layoutEmail = findViewById(R.id.layoutEmail);
        layoutPassword = findViewById(R.id.layoutPassword);
        txtCodigoVerificacion = findViewById(R.id.txtCodigoVerificacion);
    }

    private void setupListeners() {
        btnEnviarCodigo.setOnClickListener(v -> {
            if (btnEnviarCodigo.getText().toString().equals("Enviar código")) {
                enviarCodigoVerificacion();
            } else {
                verificarCodigo();
            }
        });

        btnCambiarContrasena.setOnClickListener(v -> cambiarContrasena());
        imgBack.setOnClickListener(v -> finish());
    }

    private boolean validarCorreo(String correo) {
        if (correo.isEmpty()) {
            txtCorreo.setError("Ingrese su correo electrónico");
            return false;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(correo).matches()) {
            txtCorreo.setError("Ingrese un correo electrónico válido");
            return false;
        }
        return true;
    }

    private void enviarCodigoVerificacion() {
        String correo = txtCorreo.getText().toString().trim();
        if (!validarCorreo(correo)) {
            return;
        }

        btnEnviarCodigo.setEnabled(false);
        EnviarCodigoRequest request = new EnviarCodigoRequest(correo);

        ApiClient.getApiService().enviarCodigoRegistro(request).enqueue(new Callback<ApiResponse>() {
            @Override
            public void onResponse(Call<ApiResponse> call, Response<ApiResponse> response) {
                btnEnviarCodigo.setEnabled(true);
                if (response.isSuccessful() && response.body() != null && response.body().isExito()) {
                    mostrarCamposCodigo();
                    Toast.makeText(RecuperarPasswordActivity.this,
                            "Código enviado a su correo", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(RecuperarPasswordActivity.this,
                            "Error al enviar código", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<ApiResponse> call, Throwable t) {
                btnEnviarCodigo.setEnabled(true);
                Toast.makeText(RecuperarPasswordActivity.this,
                        "Error de conexión", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void mostrarCamposCodigo() {
        txtCodigoVerificacion.setVisibility(View.VISIBLE);
        txtCodigo.setVisibility(View.VISIBLE);
        txtCorreo.setEnabled(false);
        btnEnviarCodigo.setText("Verificar código");
    }

    private void verificarCodigo() {
        String correo = txtCorreo.getText().toString().trim();
        String codigo = txtCodigo.getText().toString().trim();

        if (codigo.isEmpty()) {
            txtCodigo.setError("Ingrese el código de verificación");
            return;
        }

        btnEnviarCodigo.setEnabled(false);
        VerificarCodigoRequest request = new VerificarCodigoRequest(correo, codigo);

        ApiClient.getApiService().verificarCodigo(request).enqueue(new Callback<ApiResponse>() {
            @Override
            public void onResponse(Call<ApiResponse> call, Response<ApiResponse> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isExito()) {
                    codigoVerificado = true;
                    mostrarCamposPassword();
                    Toast.makeText(RecuperarPasswordActivity.this,
                            "Código verificado correctamente", Toast.LENGTH_SHORT).show();
                } else {
                    btnEnviarCodigo.setEnabled(true);
                    Toast.makeText(RecuperarPasswordActivity.this,
                            "Código inválido", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<ApiResponse> call, Throwable t) {
                btnEnviarCodigo.setEnabled(true);
                Toast.makeText(RecuperarPasswordActivity.this,
                        "Error de conexión", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void mostrarCamposPassword() {
        txtCodigoVerificacion.setVisibility(View.GONE);
        txtCodigo.setVisibility(View.GONE);
        btnEnviarCodigo.setVisibility(View.GONE);
        layoutPassword.setVisibility(View.VISIBLE);
        btnCambiarContrasena.setEnabled(true);
    }

    private void cambiarContrasena() {
        if (!codigoVerificado) {
            Toast.makeText(this, "Debe verificar el código primero", Toast.LENGTH_SHORT).show();
            return;
        }

        String correo = txtCorreo.getText().toString().trim();
        String nuevaContrasena = txtNuevaContrasena.getText().toString();
        String confirmarContrasena = txtConfirmarContrasena.getText().toString();

        if (nuevaContrasena.isEmpty()) {
            txtNuevaContrasena.setError("Ingrese la nueva contraseña");
            return;
        }

        if (confirmarContrasena.isEmpty()) {
            txtConfirmarContrasena.setError("Confirme la nueva contraseña");
            return;
        }

        if (!nuevaContrasena.equals(confirmarContrasena)) {
            txtConfirmarContrasena.setError("Las contraseñas no coinciden");
            return;
        }

        btnCambiarContrasena.setEnabled(false);
        CambiarPasswordRequest request = new CambiarPasswordRequest(correo, nuevaContrasena);

        ApiClient.getApiService().cambiarPassword(request).enqueue(new Callback<ApiResponse>() {
            @Override
            public void onResponse(Call<ApiResponse> call, Response<ApiResponse> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isExito()) {
                    Toast.makeText(RecuperarPasswordActivity.this,
                            "Contraseña actualizada exitosamente", Toast.LENGTH_SHORT).show();
                    finish();
                } else {
                    btnCambiarContrasena.setEnabled(true);
                    Toast.makeText(RecuperarPasswordActivity.this,
                            "Error al actualizar contraseña", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<ApiResponse> call, Throwable t) {
                btnCambiarContrasena.setEnabled(true);
                Toast.makeText(RecuperarPasswordActivity.this,
                        "Error de conexión", Toast.LENGTH_SHORT).show();
            }
        });
    }
}