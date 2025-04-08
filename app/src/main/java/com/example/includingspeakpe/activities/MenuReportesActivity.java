package com.example.includingspeakpe.activities;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.example.includingspeakpe.IniciarSesionActivity;
import com.example.includingspeakpe.R;

public class MenuReportesActivity extends AppCompatActivity {
    private ImageView imgBack;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        try {
            super.onCreate(savedInstanceState);
            setContentView(R.layout.activity_reportes);

            prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
            initializeViews();
            setupListeners();
            checkUserSession();
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Error al iniciar la actividad", Toast.LENGTH_SHORT).show();
            redirectToLogin();
        }
    }

    private void initializeViews() {
        try {
            imgBack = findViewById(R.id.imgBack);
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Error al inicializar vistas", Toast.LENGTH_SHORT).show();
        }
    }

    private void setupListeners() {
        try {
            imgBack.setOnClickListener(v -> mostrarDialogoConfirmacionCerrarSesion());
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Error al configurar listeners", Toast.LENGTH_SHORT).show();
        }
    }

    private void mostrarDialogoConfirmacionCerrarSesion() {
        new AlertDialog.Builder(this)
                .setTitle("Cerrar Sesión")
                .setMessage("¿Está seguro que desea cerrar sesión?")
                .setPositiveButton("Sí", (dialog, which) -> cerrarSesion())
                .setNegativeButton("No", null)
                .show();
    }

    private void cerrarSesion() {
        try {
            SharedPreferences.Editor editor = prefs.edit();
            editor.clear();
            editor.apply();
            redirectToLogin();
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Error al cerrar sesión", Toast.LENGTH_SHORT).show();
        }
    }

    private void redirectToLogin() {
        Intent intent = new Intent(this, IniciarSesionActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void checkUserSession() {
        try {
            String token = prefs.getString("token", null);
            String tipoUsuario = prefs.getString("tipo_usuario", null);

            if (token == null || !"A".equals(tipoUsuario)) {
                Toast.makeText(this, "Sesión no válida para administrador", Toast.LENGTH_SHORT).show();
                redirectToLogin();
            }
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Error al verificar sesión", Toast.LENGTH_SHORT).show();
            redirectToLogin();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        checkUserSession();
    }
}