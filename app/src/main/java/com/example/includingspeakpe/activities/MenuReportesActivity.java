package com.example.includingspeakpe.activities;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.PopupMenu;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.includingspeakpe.R;

public class MenuReportesActivity extends AppCompatActivity {
    private ImageView icUsuario;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        try {
            super.onCreate(savedInstanceState);
            setContentView(R.layout.activity_menu_reportes);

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
        icUsuario = findViewById(R.id.ic_usuario);
        // NUEVO
        ImageView icOjo1 = findViewById(R.id.ic_ojo1);
        ImageView icOjo2 = findViewById(R.id.ic_ojo2);
        ImageView icOjo3 = findViewById(R.id.ic_ojo3);
        ImageView icOjo4 = findViewById(R.id.ic_ojo4);
        ImageView icOjo5 = findViewById(R.id.ic_ojo5);
        ImageView icOjo6 = findViewById(R.id.ic_ojo6);


        // Listener para ojito 1 (reporte de traducciones por tipo)
        icOjo1.setOnClickListener(v -> {
            Intent intent = new Intent(MenuReportesActivity.this, Reporte1TotalTipoTraduccion.class);
            startActivity(intent);
        });

        icOjo2.setOnClickListener(v -> {
            Intent intent = new Intent(MenuReportesActivity.this, Reporte2TotalTraduccionesMes.class);
            startActivity(intent);
        });

        icOjo3.setOnClickListener(v -> {
            Intent intent = new Intent(MenuReportesActivity.this, Reporte3HorasMayorActividad.class);
            startActivity(intent);
        });

        icOjo4.setOnClickListener(v -> {
            Intent intent = new Intent(MenuReportesActivity.this, Reporte4ValoracionesPromedioDia.class);
            startActivity(intent);
        });

        icOjo5.setOnClickListener(v -> {
            Intent intent = new Intent(MenuReportesActivity.this, Reporte5ComparativaTipoUsuario.class);
            startActivity(intent);
        });

        icOjo6.setOnClickListener(v -> {
            Intent intent = new Intent(MenuReportesActivity.this, Reporte6SesionesCompletasIncompletas.class);
            startActivity(intent);
        });
    }

    private void setupListeners() {
        icUsuario.setOnClickListener(this::showUserMenu);
    }

    private void showUserMenu(View view) {
        PopupMenu popup = new PopupMenu(this, view);
        popup.getMenuInflater().inflate(R.menu.user_menu, popup.getMenu());
        popup.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.menu_perfil) {
                Intent intent = new Intent(MenuReportesActivity.this, PerfilUsuarioActivity.class);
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
                .setPositiveButton("Sí", (dialog, which) -> cerrarSesion())
                .setNegativeButton("No", null)
                .show();
    }

    private void cerrarSesion() {
        SharedPreferences.Editor editor = prefs.edit();
        editor.clear();
        editor.apply();
        redirectToLogin();
    }

    private void redirectToLogin() {
        Intent intent = new Intent(this, IniciarSesionActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void checkUserSession() {
        String token = prefs.getString("token", null);
        String tipoUsuario = prefs.getString("tipo_usuario", null);
        if (token == null || !"A".equals(tipoUsuario)) {
            Toast.makeText(this, "Sesión no válida para administrador", Toast.LENGTH_SHORT).show();
            redirectToLogin();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        checkUserSession();
    }
}
