package com.example.includingspeakpe.activities;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import androidx.appcompat.app.AppCompatActivity;

import com.example.includingspeakpe.IniciarSesionActivity;
import com.example.includingspeakpe.R;

public class SplashActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        // Espera 2 segundos y pasa a la pantalla principal (ajusta la clase destino si es necesario)
        new Handler().postDelayed(new Runnable() {
            @Override
            public void run() {
                Intent intent = new Intent(SplashActivity.this, IniciarSesionActivity.class);
                startActivity(intent);
                finish();
            }
        }, 2000); // 2 segundos
    }
}