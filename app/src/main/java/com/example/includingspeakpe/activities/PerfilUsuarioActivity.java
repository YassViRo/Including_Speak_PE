package com.example.includingspeakpe.activities;

import android.Manifest;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.loader.content.CursorLoader;

import com.bumptech.glide.Glide;
import com.example.includingspeakpe.IniciarSesionActivity;
import com.example.includingspeakpe.R;
import com.example.includingspeakpe.api.ApiClient;
import com.example.includingspeakpe.models.ActualizarUsuarioRequest;
import com.example.includingspeakpe.models.ActualizarUsuarioResponse;
import com.example.includingspeakpe.models.ImageUploadResponse;
import com.example.includingspeakpe.models.Usuario;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class PerfilUsuarioActivity extends AppCompatActivity {
    private static final int PICK_IMAGE_REQUEST = 1;
    private static final int CAMERA_REQUEST = 2;
    private static final int PERMISSION_REQUEST = 100;

    private EditText txtNombres, txtApellidos, txtEmail;
    private ImageView imgPerfil, imgBack;
    private Button btnGuardar, btnCambiarImagen;
    private Uri imageUri;
    private String currentPhotoPath;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_perfil_usuario);

        prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        initializeViews();
        loadUserData();
        setupListeners();
    }

    private void initializeViews() {
        txtNombres = findViewById(R.id.txtNombres);
        txtApellidos = findViewById(R.id.txtApellidos);
        txtEmail = findViewById(R.id.txtCorreo);
        imgPerfil = findViewById(R.id.imgPerfil);
        imgBack = findViewById(R.id.imgBack);
        btnGuardar = findViewById(R.id.btnGuardar);
        btnCambiarImagen = findViewById(R.id.btnCambiarImagen);
    }

    private void loadUserData() {
        String token = prefs.getString("token", null);
        int userId = prefs.getInt("userId", -1);

        if (token == null || userId == -1) {
            Toast.makeText(this, "Error de sesión", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Always add Bearer prefix for API calls
        String authToken = "Bearer " + token;

        ApiClient.getApiService().obtenerUsuario(userId, authToken)
                .enqueue(new Callback<Usuario>() {
                    @Override
                    public void onResponse(Call<Usuario> call, Response<Usuario> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            Usuario usuario = response.body();
                            actualizarInterfazUsuario(usuario);
                        } else {
                            try {
                                String errorBody = response.errorBody() != null ?
                                        response.errorBody().string() : "Error desconocido";
                                Log.e("API_ERROR", "Error: " + errorBody);

                                if (response.code() == 401) {
                                    // Token expired or invalid
                                    Toast.makeText(PerfilUsuarioActivity.this,
                                            "Sesión expirada. Por favor, inicie sesión nuevamente",
                                            Toast.LENGTH_SHORT).show();
                                    logout();
                                } else {
                                    Toast.makeText(PerfilUsuarioActivity.this,
                                            "Error al cargar datos: " + errorBody,
                                            Toast.LENGTH_SHORT).show();
                                }
                            } catch (IOException e) {
                                e.printStackTrace();
                            }
                        }
                    }

                    @Override
                    public void onFailure(Call<Usuario> call, Throwable t) {
                        Log.e("API_ERROR", "Error de conexión: " + t.getMessage());
                        Toast.makeText(PerfilUsuarioActivity.this,
                                "Error de conexión: " + t.getMessage(),
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void logout() {
        SharedPreferences.Editor editor = prefs.edit();
        editor.clear();
        editor.apply();

        Intent intent = new Intent(this, IniciarSesionActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void actualizarInterfazUsuario(Usuario usuario) {
        txtNombres.setText(usuario.getNombres());
        txtApellidos.setText(usuario.getApellidos());
        txtEmail.setText(usuario.getEmail());

        if (usuario.getImagen() != null && !usuario.getImagen().isEmpty()) {
            Glide.with(this)
                    .load(usuario.getImagen())
                    .placeholder(R.drawable.ic_usuario)
                    .error(R.drawable.ic_usuario)
                    .into(imgPerfil);
        }
    }

    private void manejarErrorRespuesta(Response<?> response) {
        try {
            String mensajeError = response.errorBody() != null ?
                    response.errorBody().string() : "Error desconocido";
            Toast.makeText(this, mensajeError, Toast.LENGTH_SHORT).show();
        } catch (IOException e) {
            Toast.makeText(this, "Error al cargar datos", Toast.LENGTH_SHORT).show();
        }
    }

    private void setupListeners() {
        btnGuardar.setOnClickListener(v -> mostrarDialogoConfirmacion());
        btnCambiarImagen.setOnClickListener(v -> showImageSourceDialog());
        imgBack.setOnClickListener(v -> onBackPressed());
    }

    private void mostrarDialogoConfirmacion() {
        new AlertDialog.Builder(this)
                .setTitle("Confirmar cambios")
                .setMessage("¿Está seguro que desea guardar los cambios?")
                .setPositiveButton("Sí", (dialog, which) -> actualizarPerfil())
                .setNegativeButton("No", null)
                .show();
    }

    private void showImageSourceDialog() {
        String[] options = {"Tomar foto", "Elegir de galería"};
        new AlertDialog.Builder(this)
                .setTitle("Seleccionar imagen")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) checkCameraPermission();
                    else openGallery();
                })
                .show();
    }

    private void checkCameraPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.CAMERA},
                    PERMISSION_REQUEST);
        } else {
            openCamera();
        }
    }

    private void openCamera() {
        Intent takePictureIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        if (takePictureIntent.resolveActivity(getPackageManager()) != null) {
            File photoFile = null;
            try {
                photoFile = createImageFile();
            } catch (IOException ex) {
                Toast.makeText(this, "Error al crear archivo", Toast.LENGTH_SHORT).show();
                return;
            }

            if (photoFile != null) {
                Uri photoURI = FileProvider.getUriForFile(this,
                        getApplicationContext().getPackageName() + ".fileprovider",
                        photoFile);
                takePictureIntent.putExtra(MediaStore.EXTRA_OUTPUT, photoURI);
                startActivityForResult(takePictureIntent, CAMERA_REQUEST);
            }
        }
    }

    private File createImageFile() throws IOException {
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
        String imageFileName = "JPEG_" + timeStamp + "_";
        File storageDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        File image = File.createTempFile(imageFileName, ".jpg", storageDir);
        currentPhotoPath = image.getAbsolutePath();
        return image;
    }

    private static final int STORAGE_PERMISSION_REQUEST = 101;

    private void openGallery() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.READ_EXTERNAL_STORAGE},
                    STORAGE_PERMISSION_REQUEST);
        } else {
            launchGallery();
        }
    }

    private void launchGallery() {
        Intent intent = new Intent(Intent.ACTION_PICK);
        intent.setType("image/*");
        startActivityForResult(intent, PICK_IMAGE_REQUEST);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST &&
                grantResults.length > 0 &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            openCamera();
        } else if (requestCode == STORAGE_PERMISSION_REQUEST &&
                grantResults.length > 0 &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            launchGallery();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (resultCode == RESULT_OK) {
            try {
                if (requestCode == PICK_IMAGE_REQUEST && data != null) {
                    // Show loading indicator
                    Toast.makeText(this, "Cargando imagen...", Toast.LENGTH_SHORT).show();

                    imageUri = data.getData();
                    // Show preview immediately while uploading
                    Glide.with(this)
                            .load(imageUri)
                            .placeholder(R.drawable.ic_usuario)
                            .into(imgPerfil);

                    loadImageIntoView(imageUri);

                } else if (requestCode == CAMERA_REQUEST) {
                    File f = new File(currentPhotoPath);
                    imageUri = Uri.fromFile(f);

                    // Show preview immediately while uploading
                    Glide.with(this)
                            .load(imageUri)
                            .placeholder(R.drawable.ic_usuario)
                            .into(imgPerfil);

                    loadImageIntoView(imageUri);
                }
            } catch (Exception e) {
                Toast.makeText(this, "Error al cargar la imagen: " + e.getMessage(),
                        Toast.LENGTH_SHORT).show();
                Log.e("ImageUpload", "Error: " + e.getMessage());
            }
        }
    }


    private void loadImageIntoView(Uri uri) {
        if (uri != null) {
            uploadImage(uri);  // Primero subimos la imagen al servidor
        }
    }

    private void uploadImage(Uri imageUri) {
        try {
            String realPath = getRealPathFromURI(imageUri);
            if (realPath == null) {
                Toast.makeText(this, "No se pudo obtener la ruta de la imagen", Toast.LENGTH_SHORT).show();
                return;
            }

            File imageFile = new File(realPath);
            if (!imageFile.exists()) {
                Toast.makeText(this, "No se pudo encontrar el archivo de imagen", Toast.LENGTH_SHORT).show();
                return;
            }

            // Crear RequestBody desde el archivo
            RequestBody requestFile = RequestBody.create(
                    MediaType.parse(getContentResolver().getType(imageUri)),
                    imageFile
            );

            // Crear MultipartBody.Part
            MultipartBody.Part body = MultipartBody.Part.createFormData(
                    "image",
                    imageFile.getName(),
                    requestFile
            );

            String token = prefs.getString("token", null);

            // Llamar al endpoint de subida
            ApiClient.getApiService()
                    .uploadImage("Bearer " + token, body)
                    .enqueue(new Callback<ImageUploadResponse>() {
                        @Override
                        public void onResponse(Call<ImageUploadResponse> call,
                                               Response<ImageUploadResponse> response) {
                            if (response.isSuccessful() && response.body() != null) {
                                String imageUrl = response.body().getImagenUrl();
                                // Actualizar la imagen en la UI
                                Glide.with(PerfilUsuarioActivity.this)
                                        .load(imageUrl)
                                        .placeholder(R.drawable.ic_usuario)
                                        .error(R.drawable.ic_usuario)
                                        .into(imgPerfil);
                                Toast.makeText(PerfilUsuarioActivity.this,
                                        "Imagen actualizada con éxito", Toast.LENGTH_SHORT).show();
                            } else {
                                manejarErrorRespuesta(response);
                            }
                        }

                        @Override
                        public void onFailure(Call<ImageUploadResponse> call, Throwable t) {
                            Toast.makeText(PerfilUsuarioActivity.this,
                                    "Error al subir imagen: " + t.getMessage(),
                                    Toast.LENGTH_SHORT).show();
                        }
                    });

        } catch (Exception e) {
            Toast.makeText(this, "Error al procesar imagen: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            Log.e("PerfilUsuario", "Error processing image: " + e.getMessage());
        }
    }

    private String getRealPathFromURI(Uri contentUri) {
        try {
            String[] projection = {MediaStore.Images.Media.DATA};
            Cursor cursor = getContentResolver().query(contentUri, projection, null, null, null);
            if (cursor == null) {
                return contentUri.getPath();
            }
            int column_index = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATA);
            cursor.moveToFirst();
            String path = cursor.getString(column_index);
            cursor.close();
            return path;
        } catch (Exception e) {
            Log.e("PerfilUsuario", "Error getting real path: " + e.getMessage());
            return null;
        }
    }

    private void actualizarPerfil() {
        String nombres = txtNombres.getText().toString().trim();
        String apellidos = txtApellidos.getText().toString().trim();
        String email = txtEmail.getText().toString().trim();

        ActualizarUsuarioRequest request = new ActualizarUsuarioRequest(
                nombres.isEmpty() ? null : nombres,
                apellidos.isEmpty() ? null : apellidos,
                email.isEmpty() ? null : email,
                null, null, null);

        String token = prefs.getString("token", null);
        int userId = prefs.getInt("userId", -1);

        if (token == null || userId == -1) {
            Toast.makeText(this, "Error de sesión", Toast.LENGTH_SHORT).show();
            return;
        }

        // Make sure token has "Bearer " prefix
        String authToken = token.startsWith("Bearer ") ? token : "Bearer " + token;

        ApiClient.getApiService().actualizarUsuario(userId, authToken, request)
                .enqueue(new Callback<ActualizarUsuarioResponse>() {
                    @Override
                    public void onResponse(Call<ActualizarUsuarioResponse> call,
                                           Response<ActualizarUsuarioResponse> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            actualizarPreferencias(nombres, apellidos);
                            Toast.makeText(PerfilUsuarioActivity.this,
                                    "Perfil actualizado con éxito", Toast.LENGTH_SHORT).show();
                            finish();
                        } else {
                            try {
                                String errorBody = response.errorBody() != null ?
                                        response.errorBody().string() : "Error desconocido";
                                Log.e("API_ERROR", "Error: " + errorBody);
                                Toast.makeText(PerfilUsuarioActivity.this,
                                        "Error al actualizar: " + errorBody,
                                        Toast.LENGTH_SHORT).show();
                            } catch (IOException e) {
                                e.printStackTrace();
                            }
                        }
                    }

                    @Override
                    public void onFailure(Call<ActualizarUsuarioResponse> call, Throwable t) {
                        Log.e("API_ERROR", "Error de conexión: " + t.getMessage());
                        Toast.makeText(PerfilUsuarioActivity.this,
                                "Error de conexión: " + t.getMessage(),
                                Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void actualizarPreferencias(String nombres, String apellidos) {
        SharedPreferences.Editor editor = prefs.edit();
        editor.putString("nombre", nombres + " " + apellidos);
        editor.apply();
    }
}