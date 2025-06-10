package com.example.includingspeakpe.activities;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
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

import com.example.includingspeakpe.R;
import com.example.includingspeakpe.api.ApiClient;
import com.example.includingspeakpe.models.ApiResponse;
import com.example.includingspeakpe.models.EnviarCodigoRequest;
import com.example.includingspeakpe.models.VerificarCorreoRequest;

import java.io.IOException;
import java.util.ArrayList;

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

    private Spinner spnDia, spnMes, spnAnio;
    private ArrayAdapter<String> diaAdapter, mesAdapter, anioAdapter;
    private int diasDelMes;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_registrarse);

        initializeViews();
        setupSpinner();
        setupListeners();
        setupDateSpinners();
        setupDateValidation();

        // Verificar si viene de la pantalla de verificación para restaurar datos
        restaurarDatosDeVerificacion();
    }

    private void restaurarDatosDeVerificacion() {
        Intent intent = getIntent();
        boolean volverDeVerificacion = intent.getBooleanExtra("volver_de_verificacion", false);

        if (volverDeVerificacion) {
            // Restaurar todos los datos del formulario
            String nombres = intent.getStringExtra("nombres");
            String apellidos = intent.getStringExtra("apellidos");
            String correo = intent.getStringExtra("correo");
            String contrasena = intent.getStringExtra("contrasena");
            String genero = intent.getStringExtra("genero");
            String fechaNacimiento = intent.getStringExtra("fechaNacimiento");
            String discapacidadAuditiva = intent.getStringExtra("discapacidadAuditiva");

            if (nombres != null) txtNombres.setText(nombres);
            if (apellidos != null) txtApellidos.setText(apellidos);
            if (correo != null) txtCorreo.setText(correo);
            if (contrasena != null) {
                txtContrasena.setText(contrasena);
                txtConfirmarContrasena.setText(contrasena);
            }

            // Restaurar género
            if (genero != null) {
                String[] generos = getResources().getStringArray(R.array.opciones_genero);
                for (int i = 0; i < generos.length; i++) {
                    if (generos[i].startsWith(genero)) {
                        spnGenero.setSelection(i);
                        break;
                    }
                }
            }

            // Restaurar discapacidad auditiva
            if ("S".equals(discapacidadAuditiva)) {
                rbSi.setChecked(true);
            } else if ("N".equals(discapacidadAuditiva)) {
                rbNo.setChecked(true);
            }

            // Restaurar fecha de nacimiento
            if (fechaNacimiento != null) {
                String[] fechaParts = fechaNacimiento.split("-");
                if (fechaParts.length == 3) {
                    // Año
                    String anio = fechaParts[0];
                    for (int i = 0; i < anioAdapter.getCount(); i++) {
                        if (anioAdapter.getItem(i).equals(anio)) {
                            spnAnio.setSelection(i);
                            break;
                        }
                    }

                    // Mes (convertir de número a nombre)
                    int mesNumero = Integer.parseInt(fechaParts[1]);
                    if (mesNumero >= 1 && mesNumero <= 12) {
                        spnMes.setSelection(mesNumero - 1);
                    }

                    // Día
                    String dia = String.valueOf(Integer.parseInt(fechaParts[2]));
                    for (int i = 0; i < diaAdapter.getCount(); i++) {
                        if (diaAdapter.getItem(i).equals(dia)) {
                            spnDia.setSelection(i);
                            break;
                        }
                    }
                }
            }
        }
    }

    private void initializeViews() {
        txtNombres = findViewById(R.id.txtNombres);
        txtApellidos = findViewById(R.id.txtApellidos);
        txtCorreo = findViewById(R.id.txtCorreo);
        txtContrasena = findViewById(R.id.txtContrasena);
        txtConfirmarContrasena = findViewById(R.id.txtConfirmarContrasena);
        spnGenero = findViewById(R.id.spnGenero);
        btnRegistrar = findViewById(R.id.btnRegistrar);
        imgBack = findViewById(R.id.ic_atras);
        txtEnlaceIniciarSesion = findViewById(R.id.txtEnlaceIniciarSesion);
        rgDiscapacidad = findViewById(R.id.rgDiscapacidad);
        rbSi = findViewById(R.id.rbSi);
        rbNo = findViewById(R.id.rbNo);
    }

    private void setupDateValidation() {
        // Verificar si txtDia, txtMes, y txtAnio están correctamente inicializados
        if (txtDia != null) {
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
        }

        if (txtMes != null) {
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
        }

        if (txtAnio != null) {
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
    }

    private void setupDateSpinners() {
        // Spinner de Día (1-31)
        spnDia = findViewById(R.id.spnDia);
        ArrayList<String> dias = new ArrayList<>();
        for (int i = 1; i <= 31; i++) {
            dias.add(String.valueOf(i));
        }
        diaAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, dias);
        diaAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spnDia.setAdapter(diaAdapter);

        // Spinner de Mes (Enero, Febrero, ..., Diciembre)
        spnMes = findViewById(R.id.spnMes);
        ArrayList<String> meses = new ArrayList<>();
        meses.add("Enero");
        meses.add("Febrero");
        meses.add("Marzo");
        meses.add("Abril");
        meses.add("Mayo");
        meses.add("Junio");
        meses.add("Julio");
        meses.add("Agosto");
        meses.add("Septiembre");
        meses.add("Octubre");
        meses.add("Noviembre");
        meses.add("Diciembre");
        mesAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, meses);
        mesAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spnMes.setAdapter(mesAdapter);

        // Spinner de Año (1960-2012)
        spnAnio = findViewById(R.id.spnAnio);
        ArrayList<String> anos = new ArrayList<>();
        for (int i = 1960; i <= 2012; i++) {
            anos.add(String.valueOf(i));
        }
        anioAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, anos);
        anioAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spnAnio.setAdapter(anioAdapter);

        // Listener para actualizar la cantidad de días según el mes y año seleccionados
        spnMes.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parentView, View selectedItemView, int position, long id) {
                if (selectedItemView instanceof TextView) {
                    ((TextView) selectedItemView).setTextColor(Color.BLACK);  // Forzar color negro
                }
                validarDias();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parentView) {}
        });

        spnAnio.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parentView, View selectedItemView, int position, long id) {
                if (selectedItemView instanceof TextView) {
                    ((TextView) selectedItemView).setTextColor(Color.BLACK);  // Forzar color negro
                }
                validarDias();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parentView) {}
        });

        // **Forzar color negro en el Spinner de Día**
        spnDia.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parentView, View selectedItemView, int position, long id) {
                if (selectedItemView instanceof TextView) {
                    ((TextView) selectedItemView).setTextColor(Color.BLACK);  // Forzar color negro
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parentView) {}
        });
    }

    // Método para validar los días de acuerdo al mes y año
    private void validarDias() {
        String mes = spnMes.getSelectedItem().toString();
        int anio = Integer.parseInt(spnAnio.getSelectedItem().toString());

        switch (mes) {
            case "Febrero":
                // Verificar si es bisiesto
                if ((anio % 4 == 0 && anio % 100 != 0) || (anio % 400 == 0)) {
                    diasDelMes = 29; // Bisiesto
                } else {
                    diasDelMes = 28;
                }
                break;
            case "Abril":
            case "Junio":
            case "Septiembre":
            case "Noviembre":
                diasDelMes = 30;
                break;
            default:
                diasDelMes = 31;
        }

        // Actualizar el Spinner de Día
        ArrayList<String> dias = new ArrayList<>();
        for (int i = 1; i <= diasDelMes; i++) {
            dias.add(String.valueOf(i));
        }
        diaAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, dias);
        diaAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spnDia.setAdapter(diaAdapter);
    }

    private void setupSpinner() {
        // Crea el ArrayAdapter usando el archivo XML spinner_item_black para los ítems
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                this,
                R.array.opciones_genero,  // El array de opciones de género
                R.layout.spinner_item_black  // Layout personalizado para los ítems
        );

        // Usa un layout estándar para el desplegable, pero puedes cambiarlo si es necesario
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);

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
                onBackPressed(); // Esto permite que el botón "Atrás" funcione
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

        // Validar que todos los campos estén completos
        if (nombres.isEmpty() || apellidos.isEmpty() || correo.isEmpty() ||
                contrasena.isEmpty() || confirmarContrasena.isEmpty()) {
            Toast.makeText(this, "Todos los campos son obligatorios", Toast.LENGTH_SHORT).show();
            return;
        }

        // Validar que las contraseñas coincidan
        if (!contrasena.equals(confirmarContrasena)) {
            Toast.makeText(this, "Las contraseñas no coinciden", Toast.LENGTH_SHORT).show();
            return;
        }

        // Validar que se haya seleccionado una opción de discapacidad auditiva
        if (!rbSi.isChecked() && !rbNo.isChecked()) {
            Toast.makeText(this, "Debe seleccionar si presenta discapacidad auditiva", Toast.LENGTH_SHORT).show();
            return;
        }

        // Construir fecha de nacimiento desde los spinners
        String dia = String.format("%02d", Integer.parseInt(spnDia.getSelectedItem().toString()));
        int mesNumero = spnMes.getSelectedItemPosition() + 1; // Los meses empiezan en 0
        String mes = String.format("%02d", mesNumero);
        String anio = spnAnio.getSelectedItem().toString();
        String fechaNacimiento = anio + "-" + mes + "-" + dia; // Formato YYYY-MM-DD

        // Verificar si el correo ya está registrado
        VerificarCorreoRequest verificarCorreoRequest = new VerificarCorreoRequest(correo);
        ApiClient.getApiService().verificarCorreo(verificarCorreoRequest).enqueue(new Callback<ApiResponse>() {
            @Override
            public void onResponse(Call<ApiResponse> call, Response<ApiResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    ApiResponse apiResponse = response.body();

                    // Si la respuesta de la API indica que el correo ya está registrado
                    if (!apiResponse.isExito()) {
                        // Mostrar el mensaje genérico sin el formato JSON
                        Toast.makeText(RegistrarseActivity.this, "Este correo ya existe, intente con otro", Toast.LENGTH_SHORT).show();
                        txtCorreo.requestFocus(); // Hacer focus en el campo correo
                    } else {
                        // Si el correo no está registrado, proceder con el flujo normal
                        EnviarCodigoRequest codigoRequest = new EnviarCodigoRequest(correo);
                        ApiClient.getApiService().enviarCodigoRegistro(codigoRequest)
                                .enqueue(new Callback<ApiResponse>() {
                                    @Override
                                    public void onResponse(Call<ApiResponse> call, Response<ApiResponse> response) {
                                        if (response.isSuccessful() && response.body() != null && response.body().isExito()) {
                                            Intent intent = new Intent(RegistrarseActivity.this, VerificarCodigoActivity.class);
                                            intent.putExtra("correo", correo);
                                            intent.putExtra("nombres", nombres);
                                            intent.putExtra("apellidos", apellidos);
                                            intent.putExtra("contrasena", contrasena);
                                            intent.putExtra("genero", String.valueOf(genero.charAt(0)));
                                            intent.putExtra("fechaNacimiento", fechaNacimiento); // AGREGADO
                                            intent.putExtra("discapacidadAuditiva", discapacidadAuditiva);
                                            startActivity(intent);
                                        } else {
                                            Toast.makeText(RegistrarseActivity.this,
                                                    "Error al enviar código de verificación", Toast.LENGTH_SHORT).show();
                                        }
                                    }

                                    @Override
                                    public void onFailure(Call<ApiResponse> call, Throwable t) {
                                        Toast.makeText(RegistrarseActivity.this,
                                                "Error de conexión: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                                    }
                                });
                    }
                } else {
                    // Error en la respuesta de la API (por ejemplo, BAD REQUEST)
                    Toast.makeText(RegistrarseActivity.this, "Este correo ya existe, intenta con otro.", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<ApiResponse> call, Throwable t) {
                // Manejar los errores de conexión
                Toast.makeText(RegistrarseActivity.this,
                        "Error de conexión: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }
}