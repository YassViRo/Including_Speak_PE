package com.example.includingspeakpe;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Calendar;

public class RegistrarseActivity extends AppCompatActivity {

    private TextView txtFechaNacimiento;
    private EditText txtNombreCompleto, txtCorreo, txtNumeroCelular, txtContrasena, txtConfirmarContrasena;
    private Spinner spnGenero;
    private Button btnRegistrar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_registrarse); // Asegúrate de que el nombre del archivo XML sea correcto

        // Inicializar vistas
        txtFechaNacimiento = findViewById(R.id.txtFechaNacimiento);
        txtNombreCompleto = findViewById(R.id.txtNombreCompleto);
        txtCorreo = findViewById(R.id.txtCorreo);
        txtNumeroCelular = findViewById(R.id.txtNumeroCelular);
        txtContrasena = findViewById(R.id.txtContrasena);
        txtConfirmarContrasena = findViewById(R.id.txtConfirmarContrasena);
        spnGenero = findViewById(R.id.spnGenero);
        btnRegistrar = findViewById(R.id.btnRegistrar);

        // Configurar el Spinner
        configurarSpinnerGenero();

        // Configurar el listener para la fecha de nacimiento
        txtFechaNacimiento.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                mostrarDatePicker();
            }
        });

        // Configurar el listener para el botón de registro
        btnRegistrar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                registrarUsuario();
            }
        });
    }

    private void configurarSpinnerGenero() {
        // Obtener el arreglo de opciones desde strings.xml
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                this,
                R.array.opciones_genero, // ID del arreglo en strings.xml
                android.R.layout.simple_spinner_item // Layout por defecto para cada item
        );

        // Especificar el layout para el menú desplegable
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);

        // Asignar el adaptador al Spinner
        spnGenero.setAdapter(adapter);
    }

    private void mostrarDatePicker() {
        // Obtener la fecha actual
        final Calendar calendario = Calendar.getInstance();
        int año = calendario.get(Calendar.YEAR);
        int mes = calendario.get(Calendar.MONTH);
        int dia = calendario.get(Calendar.DAY_OF_MONTH);

        // Crear un DatePickerDialog
        DatePickerDialog datePickerDialog = new DatePickerDialog(
                this,
                new DatePickerDialog.OnDateSetListener() {
                    @Override
                    public void onDateSet(DatePicker view, int añoSeleccionado, int mesSeleccionado, int diaSeleccionado) {
                        // Formatear la fecha seleccionada
                        String fechaSeleccionada = diaSeleccionado + "/" + (mesSeleccionado + 1) + "/" + añoSeleccionado;
                        txtFechaNacimiento.setText(fechaSeleccionada);
                    }
                },
                año, mes, dia
        );

        // Mostrar el DatePickerDialog
        datePickerDialog.show();
    }

    private void registrarUsuario() {
        // Obtener los valores de los campos
        String nombreCompleto = txtNombreCompleto.getText().toString().trim();
        String correo = txtCorreo.getText().toString().trim();
        String numeroCelular = txtNumeroCelular.getText().toString().trim();
        String contrasena = txtContrasena.getText().toString().trim();
        String confirmarContrasena = txtConfirmarContrasena.getText().toString().trim();
        String fechaNacimiento = txtFechaNacimiento.getText().toString().trim();
        String genero = spnGenero.getSelectedItem().toString();

        // Validar campos vacíos
        if (nombreCompleto.isEmpty() || correo.isEmpty() || numeroCelular.isEmpty() ||
                contrasena.isEmpty() || confirmarContrasena.isEmpty() || fechaNacimiento.isEmpty()) {
            Toast.makeText(this, "Por favor, complete todos los campos", Toast.LENGTH_SHORT).show();
            return;
        }

        // Validar que las contraseñas coincidan
        if (!contrasena.equals(confirmarContrasena)) {
            Toast.makeText(this, "Las contraseñas no coinciden", Toast.LENGTH_SHORT).show();
            return;
        }

        // Validar que se haya seleccionado un género válido
        if (genero.equals("Seleccione su género")) {
            Toast.makeText(this, "Por favor, seleccione un género", Toast.LENGTH_SHORT).show();
            return;
        }

        // Si todo está bien, proceder con el registro
        Toast.makeText(this, "Registro exitoso", Toast.LENGTH_SHORT).show();
        // Aquí puedes agregar la lógica para registrar al usuario en tu backend o base de datos
    }
}