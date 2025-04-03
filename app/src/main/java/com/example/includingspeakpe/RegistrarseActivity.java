package com.example.includingspeakpe;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.includingspeakpe.api.ApiClient;
import com.example.includingspeakpe.models.RegistroRequest;
import com.example.includingspeakpe.models.RegistroResponse;

import java.util.Calendar;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class RegistrarseActivity extends AppCompatActivity {

    private EditText txtNombres, txtApellidos, txtCorreo, txtContrasena, txtConfirmarContrasena;
    private Spinner spnGenero;
    private TextView txtFechaNacimiento, txtEnlaceIniciarSesion;
    private Button btnRegistrar;
    private ImageView imgBack;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_registrarse);

        initializeViews();
        setupSpinner();
        setupListeners();
    }

    private void initializeViews() {
        txtNombres = findViewById(R.id.txtNombres);
        txtApellidos = findViewById(R.id.txtApellidos);
        txtCorreo = findViewById(R.id.txtCorreo);
        txtContrasena = findViewById(R.id.txtContrasena);
        txtConfirmarContrasena = findViewById(R.id.txtConfirmarContrasena);
        spnGenero = findViewById(R.id.spnGenero);
        txtFechaNacimiento = findViewById(R.id.txtFechaNacimiento);
        btnRegistrar = findViewById(R.id.btnRegistrar);
        imgBack = findViewById(R.id.imgBack);
        txtEnlaceIniciarSesion = findViewById(R.id.txtEnlaceIniciarSesion);
    }

    private void setupSpinner() {
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                this,
                R.array.opciones_genero,
                android.R.layout.simple_spinner_item
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spnGenero.setAdapter(adapter);
    }

    private void setupListeners() {
        txtFechaNacimiento.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showDatePicker();
            }
        });

        btnRegistrar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                registrarUsuario();
            }
        });

        // Redirigir al hacer clic en la flecha de retroceso
        imgBack.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(RegistrarseActivity.this, IniciarSesionActivity.class);
                startActivity(intent);
                finish(); // Cerrar esta actividad para que no regrese cuando se presione el botón de retroceso
            }
        });

        // Redirigir al hacer clic en el enlace de iniciar sesión
        txtEnlaceIniciarSesion.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(RegistrarseActivity.this, IniciarSesionActivity.class);
                startActivity(intent);
            }
        });
    }

    private void showDatePicker() {
        Calendar calendar = Calendar.getInstance();
        DatePickerDialog datePickerDialog = new DatePickerDialog(
                this,
                new DatePickerDialog.OnDateSetListener() {
                    @Override
                    public void onDateSet(DatePicker view, int year, int month, int dayOfMonth) {
                        String fechaSeleccionada = String.format("%02d/%02d/%d", dayOfMonth, month + 1, year);
                        txtFechaNacimiento.setText(fechaSeleccionada);
                    }
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );
        datePickerDialog.show();
    }

    private void registrarUsuario() {
        String nombres = txtNombres.getText().toString().trim();
        String apellidos = txtApellidos.getText().toString().trim();
        String correo = txtCorreo.getText().toString().trim();
        String contrasena = txtContrasena.getText().toString();
        String confirmarContrasena = txtConfirmarContrasena.getText().toString();
        String genero = spnGenero.getSelectedItem().toString();
        String fechaNacimiento = txtFechaNacimiento.getText().toString();

        if (nombres.isEmpty() || apellidos.isEmpty() || correo.isEmpty() ||
                contrasena.isEmpty() || confirmarContrasena.isEmpty() ||
                fechaNacimiento.equals("DD/MM/AAAA")) {
            Toast.makeText(this, "Todos los campos son obligatorios", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!contrasena.equals(confirmarContrasena)) {
            Toast.makeText(this, "Las contraseñas no coinciden", Toast.LENGTH_SHORT).show();
            return;
        }

        RegistroRequest registroRequest = new RegistroRequest(
                nombres,
                apellidos,
                correo,
                contrasena,
                String.valueOf(genero.charAt(0)),
                fechaNacimiento
        );

        ApiClient.getApiService().registro(registroRequest).enqueue(new Callback<RegistroResponse>() {
            @Override
            public void onResponse(Call<RegistroResponse> call, Response<RegistroResponse> response) {
                if (response.isSuccessful()) {
                    Toast.makeText(RegistrarseActivity.this,
                            "Registro exitoso", Toast.LENGTH_SHORT).show();
                    finish();
                } else {
                    Toast.makeText(RegistrarseActivity.this,
                            "Error al registrar usuario", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<RegistroResponse> call, Throwable t) {
                Toast.makeText(RegistrarseActivity.this,
                        "Error de conexión", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
