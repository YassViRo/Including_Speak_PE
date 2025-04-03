package com.example.includingspeakpe.activities;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.includingspeakpe.IniciarSesionActivity;
import com.example.includingspeakpe.R;

public class MenuPrincipalActivity extends AppCompatActivity {
    private ImageView icUsuario;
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
        btnCapturarVoz = findViewById(R.id.btnCapturarVoz);
        btnCapturarSenas = findViewById(R.id.btnCapturarSeñas);
    }

    private void setupListeners() {
        icUsuario.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Implementar navegación al perfil del usuario
                Intent intent = new Intent(MenuPrincipalActivity.this, PerfilUsuarioActivity.class);
                startActivity(intent);
            }
        });

        btnCapturarVoz.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Implementar funcionalidad de captura de voz
            }
        });

        btnCapturarSenas.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Implementar funcionalidad de captura de señas
            }
        });
    }

    private void checkUserSession() {
        SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        String token = prefs.getString("token", null);

        if (token == null) {
            // Si no hay token, redirigir al login
            Intent intent = new Intent(this, IniciarSesionActivity.class);
            startActivity(intent);
            finish();
        }
    }
}