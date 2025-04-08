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

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.includingspeakpe.IniciarSesionActivity;
import com.example.includingspeakpe.R;

public class MenuPrincipalActivity extends AppCompatActivity {
    private ImageView icUsuario, icMenu;
    private Button btnCapturarVoz, btnCapturarSenas;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_menu_principal);

        initializeViews();
        setupListeners();
        checkUserSession();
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
            // Implementar funcionalidad de captura de voz
        });
        btnCapturarSenas.setOnClickListener(v -> {
            // Implementar funcionalidad de captura de señas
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
            SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
            String token = prefs.getString("token", null);
            String tipoUsuario = prefs.getString("tipo_usuario", null);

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