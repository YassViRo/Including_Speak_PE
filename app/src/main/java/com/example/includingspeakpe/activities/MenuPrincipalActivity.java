package com.example.includingspeakpe.activities;

import static android.content.ContentValues.TAG;

import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.PopupMenu;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.includingspeakpe.IniciarSesionActivity;
import com.example.includingspeakpe.R;
import com.example.includingspeakpe.api.ApiClient;
import com.example.includingspeakpe.models.Usuario;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MenuPrincipalActivity extends AppCompatActivity {

    private ImageView icUsuario, icMenu;
    private Button btnCapturarVoz, btnCapturarSenas;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_menu_principal);

        prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        initializeViews();
        setupListeners();
        checkUserSession();
        loadUserImage();
    }

    private void loadUserImage() {
        String token = prefs.getString("token", null);
        int userId = prefs.getInt("userId", -1);

        if (token == null || userId == -1) {
            return;
        }

        String authToken = "Bearer " + token;

        ApiClient.getApiService().obtenerUsuario(userId, authToken)
                .enqueue(new Callback<Usuario>() {
                    @Override
                    public void onResponse(Call<Usuario> call, Response<Usuario> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            Usuario usuario = response.body();
                            if (usuario.getImagen() != null && !usuario.getImagen().isEmpty()) {
                                Glide.with(MenuPrincipalActivity.this)
                                        .load(usuario.getImagen())
                                        .placeholder(R.drawable.ic_usuario)
                                        .error(R.drawable.ic_usuario)
                                        .circleCrop()
                                        .into(icUsuario);
                            }
                        }
                    }

                    @Override
                    public void onFailure(Call<Usuario> call, Throwable t) {
                        Log.e(TAG, "Error loading user image: " + t.getMessage());
                    }
                });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadUserImage();
    }

    private void initializeViews() {
        icUsuario = findViewById(R.id.ic_usuario);
        icMenu = findViewById(R.id.ic_menu);
        btnCapturarVoz = findViewById(R.id.btnCapturarVoz);
        btnCapturarSenas = findViewById(R.id.btnCapturarSeñas);
    }

    private void setupListeners() {
        icUsuario.setOnClickListener(v -> showUserMenu(v));
        btnCapturarVoz.setOnClickListener(v -> {
            Intent intent = new Intent(MenuPrincipalActivity.this, SimpleHandDetectionActivity.class);
            startActivity(intent);
        });
        btnCapturarSenas.setOnClickListener(v -> {
            Intent intent = new Intent(MenuPrincipalActivity.this, CapturarSenasActivity.class);
            startActivity(intent);
        });
    }

    private void showUserMenu(View view) {
        PopupMenu popup = new PopupMenu(this, view);
        popup.getMenuInflater().inflate(R.menu.user_menu, popup.getMenu());

        popup.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.menu_perfil) {
                Intent intent = new Intent(MenuPrincipalActivity.this, PerfilUsuarioActivity.class);
                startActivity(intent);
                return true;
            } else if (id == R.id.menu_cerrar_sesion) {
                mostrarDialogoConfirmacionCerrarSesion();
                return true;
            }
            return false;
        });

        popup.show();
    }

    private void mostrarDialogoConfirmacionCerrarSesion() {
        new AlertDialog.Builder(this)
                .setTitle("Cerrar Sesión")
                .setMessage("¿Está seguro que desea cerrar sesión?")
                .setPositiveButton("Sí", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        cerrarSesion();
                    }
                })
                .setNegativeButton("No", null)
                .show();
    }

    private void cerrarSesion() {
        SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        editor.clear();
        editor.apply();

        Intent intent = new Intent(this, IniciarSesionActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private boolean isTokenExpired() {
        SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        long expirationTime = prefs.getLong("token_expiration", 0);
        return System.currentTimeMillis() > expirationTime;
    }


    private void checkUserSession() {
        try {
            Toast.makeText(this, "Inicio de sesión exitoso", Toast.LENGTH_SHORT).show();
            SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
            String token = prefs.getString("token", null);
            String tipoUsuario = prefs.getString("tipo_usuario", null);

            // Verificar si el token es nulo o ha expirado
            if (token == null || isTokenExpired()) {
                // Token expirado o no existe, redirigir a login
                Intent intent = new Intent(this, IniciarSesionActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
                return;
            }

            // Token válido, verificar tipo de usuario
            if ("A".equals(tipoUsuario)) {

                // Redirigir a MenuReportesActivity
                Intent intent = new Intent(this, MenuReportesActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            }
        } catch (Exception e) {
            Log.e(TAG, "Error en checkExistingSession: " + e.getMessage());
        }
    }



}