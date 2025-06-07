package com.example.includingspeakpe;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.includingspeakpe.api.ApiClient;
import com.example.includingspeakpe.models.ApiResponse;
import com.example.includingspeakpe.models.EnviarCodigoRequest;
import com.example.includingspeakpe.models.RegistroRequest;
import com.example.includingspeakpe.models.RegistroResponse;

import java.io.IOException;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class RegistrarseActivity extends AppCompatActivity {

    private EditText txtNombres, txtApellidos, txtCorreo, txtContrasena, txtConfirmarContrasena;
    private EditText txtDia, txtMes, txtAnio;
    private Spinner spnGenero;
    private TextView txtEnlaceIniciarSesion;
    private Button btnRegistrar;
    private ImageView imgBack;

    private RadioGroup rgDiscapacidad;
    private RadioButton rbSi, rbNo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_registrarse);

        initializeViews();
        setupSpinner();
        setupListeners();
        setupDateValidation();
    }

    private void initializeViews() {
        txtNombres = findViewById(R.id.txtNombres);
        txtApellidos = findViewById(R.id.txtApellidos);
        txtCorreo = findViewById(R.id.txtCorreo);
        txtContrasena = findViewById(R.id.txtContrasena);
        txtConfirmarContrasena = findViewById(R.id.txtConfirmarContrasena);
        txtDia = findViewById(R.id.txtDia);
        txtMes = findViewById(R.id.txtMes);
        txtAnio = findViewById(R.id.txtAnio);
        spnGenero = findViewById(R.id.spnGenero);
        btnRegistrar = findViewById(R.id.btnRegistrar);
        imgBack = findViewById(R.id.imgBack);
        txtEnlaceIniciarSesion = findViewById(R.id.txtEnlaceIniciarSesion);
        rgDiscapacidad = findViewById(R.id.rgDiscapacidad);
        rbSi = findViewById(R.id.rbSi);
        rbNo = findViewById(R.id.rbNo);
    }

    private void setupDateValidation() {
        txtDia.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                if (!s.toString().isEmpty()) {
                    int dia = Integer.parseInt(s.toString());
                    if (dia < 1 || dia > 31) {
                        txtDia.setError("Día inválido");
                    }
                }
            }
        });

        txtMes.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                if (!s.toString().isEmpty()) {
                    int mes = Integer.parseInt(s.toString());
                    if (mes < 1 || mes > 12) {
                        txtMes.setError("Mes inválido");
                    }
                }
            }
        });

        txtAnio.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                if (!s.toString().isEmpty()) {
                    int anio = Integer.parseInt(s.toString());
                    if (anio < 1900 || anio > 2024) {
                        txtAnio.setError("Año inválido");
                    }
                }
            }
        });
    }

    private void setupSpinner() {
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                this,
                R.array.opciones_genero,
                R.layout.spinner_item_black // <-- Aquí va tu layout personalizado
        );
        adapter.setDropDownViewResource(R.layout.spinner_item_black); // <-- Para el desplegable
        spnGenero.setAdapter(adapter);
    }

    private void setupListeners() {
        btnRegistrar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                registrarUsuario();
            }
        });

        imgBack.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(RegistrarseActivity.this, IniciarSesionActivity.class);
                startActivity(intent);
                finish();
            }
        });

        txtEnlaceIniciarSesion.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(RegistrarseActivity.this, IniciarSesionActivity.class);
                startActivity(intent);
            }
        });
    }

    private void registrarUsuario() {
        String nombres = txtNombres.getText().toString().trim();
        String apellidos = txtApellidos.getText().toString().trim();
        String correo = txtCorreo.getText().toString().trim();
        String contrasena = txtContrasena.getText().toString();
        String confirmarContrasena = txtConfirmarContrasena.getText().toString();
        String genero = spnGenero.getSelectedItem().toString();
        String discapacidadAuditiva = rbSi.isChecked() ? "S" : "N";

        // Obtener y validar la fecha
        String dia = txtDia.getText().toString();
        String mes = txtMes.getText().toString();
        String anio = txtAnio.getText().toString();

        if (nombres.isEmpty() || apellidos.isEmpty() || correo.isEmpty() ||
                contrasena.isEmpty() || confirmarContrasena.isEmpty() ||
                dia.isEmpty() || mes.isEmpty() || anio.isEmpty()) {
            Toast.makeText(this, "Todos los campos son obligatorios", Toast.LENGTH_SHORT).show();
            return;
        }

        // Validar fecha
        int diaNum, mesNum, anioNum;
        try {
            diaNum = Integer.parseInt(dia);
            mesNum = Integer.parseInt(mes);
            anioNum = Integer.parseInt(anio);
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Fecha inválida", Toast.LENGTH_SHORT).show();
            return;
        }

        if (diaNum < 1 || diaNum > 31 || mesNum < 1 || mesNum > 12 ||
                anioNum < 1900 || anioNum > 2024) {
            Toast.makeText(this, "Fecha inválida", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!contrasena.equals(confirmarContrasena)) {
            Toast.makeText(this, "Las contraseñas no coinciden", Toast.LENGTH_SHORT).show();
            return;
        }

        // Formatear la fecha como YYYY-MM-DD
        String fechaNacimiento = String.format("%04d-%02d-%02d", anioNum, mesNum, diaNum);

        // Enviar código de verificación
        EnviarCodigoRequest codigoRequest = new EnviarCodigoRequest(correo);
        ApiClient.getApiService().enviarCodigoRegistro(codigoRequest)
                .enqueue(new Callback<ApiResponse>() {
                    @Override
                    public void onResponse(Call<ApiResponse> call, Response<ApiResponse> response) {
                        if (response.isSuccessful() && response.body() != null && response.body().isExito()) {
                            // Abrir VerificarCodigoActivity
                            Intent intent = new Intent(RegistrarseActivity.this, VerificarCodigoActivity.class);
                            intent.putExtra("correo", correo);
                            intent.putExtra("nombres", nombres);
                            intent.putExtra("apellidos", apellidos);
                            intent.putExtra("contrasena", contrasena);
                            intent.putExtra("genero", String.valueOf(genero.charAt(0)));
                            intent.putExtra("fechaNacimiento", fechaNacimiento);
                            intent.putExtra("discapacidadAuditiva", discapacidadAuditiva);
                            startActivity(intent);
                        } else {
                            Toast.makeText(RegistrarseActivity.this,
                                    "Error al enviar código de verificación",
                                    Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<ApiResponse> call, Throwable t) {
                        Toast.makeText(RegistrarseActivity.this,
                                "Error de conexión: " + t.getMessage(),
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }
}