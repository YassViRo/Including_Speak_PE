package com.example.includingspeakpe.activities;

import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.includingspeakpe.R;
import com.example.includingspeakpe.api.ApiClient;
import com.example.includingspeakpe.models.ActualizarUsuarioRequest;
import com.example.includingspeakpe.models.ActualizarUsuarioResponse;

import java.io.IOException;

public class PerfilUsuarioActivity extends AppCompatActivity {

    private static final int PICK_IMAGE_REQUEST = 1;
    private static final int CAMERA_REQUEST = 2;

    private EditText txtNombres, txtApellidos, txtEmail;
    private ImageView imgPerfil, imgBack;
    private Button btnGuardar, btnCambiarImagen;

    private Uri imageUri = null;  // Almacenar la URI de la imagen seleccionada

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_perfil_usuario);

        initializeViews();
        loadUserData();
        setupListeners();
    }

    private void initializeViews() {
        txtNombres = findViewById(R.id.txtNombres);
        txtApellidos = findViewById(R.id.txtApellidos);
        txtEmail = findViewById(R.id.txtCorreo);
        imgPerfil = findViewById(R.id.imgPerfil);
        imgBack = findViewById(R.id.imgBack); // Flecha de retroceso
        btnGuardar = findViewById(R.id.btnGuardar);
        btnCambiarImagen = findViewById(R.id.btnCambiarImagen);
    }

    private void loadUserData() {
        // Aquí cargarías los datos del usuario, por ejemplo, desde SharedPreferences o una base de datos
        txtNombres.setText("Juan");
        txtApellidos.setText("Perez");
        txtEmail.setText("juanperez@gmail.com");
    }

    private void setupListeners() {
        btnGuardar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                actualizarPerfil();
            }
        });

        btnCambiarImagen.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openImageChooser();
            }
        });

        imgBack.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onBackPressed();  // Regresar a la actividad anterior
            }
        });
    }

    private void openImageChooser() {
        // Crear una intención para abrir la cámara o galería
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        startActivityForResult(intent, PICK_IMAGE_REQUEST);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode == RESULT_OK && data != null && data.getData() != null) {
            imageUri = data.getData();  // Obtener la URI de la imagen seleccionada
            try {
                Bitmap bitmap = MediaStore.Images.Media.getBitmap(getContentResolver(), imageUri);
                imgPerfil.setImageBitmap(bitmap);  // Mostrar la imagen seleccionada
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    private void actualizarPerfil() {
        // Aquí puedes incluir el código para actualizar el perfil
        // Por ejemplo, puedes convertir la imagen seleccionada a un archivo y enviarla a tu API
        Toast.makeText(this, "Perfil actualizado con éxito", Toast.LENGTH_SHORT).show();
    }
}