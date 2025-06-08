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
import android.widget.RatingBar;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.includingspeakpe.R;
import com.example.includingspeakpe.api.ApiClient;
import com.example.includingspeakpe.models.ApiResponse;
import com.example.includingspeakpe.models.SesionFinRequest;
import com.example.includingspeakpe.models.Usuario;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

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
        btnCapturarVoz = findViewById(R.id.btnCapturarVoz);
        btnCapturarSenas = findViewById(R.id.btnCapturarSeñas);
    }

    private void setupListeners() {
        icUsuario.setOnClickListener(v -> showUserMenu(v));
        btnCapturarVoz.setOnClickListener(v -> {
            Intent intent = new Intent(this, TraducirVozSenas.class);
            startActivity(intent);
        });
        btnCapturarSenas.setOnClickListener(v -> {
            Intent intent = new Intent(this, TraducirSenasVoz.class);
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
        // Mostrar diálogo de calificación
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_rating, null);
        RatingBar ratingBar = dialogView.findViewById(R.id.ratingBar);

        new AlertDialog.Builder(this)
                .setTitle("Califica tu experiencia")
                .setView(dialogView)
                .setPositiveButton("Enviar", (dialog, which) -> {
                    int valoracion = (int) ratingBar.getRating();
                    // Si el usuario no selecciona estrellas, podrías interpretar que quiere omitir
                    if (valoracion == 0) {
                        enviarCierreSesion(null); // Envia null
                    } else {
                        enviarCierreSesion(valoracion);
                    }
                })
                .setNegativeButton("Omitir", (dialog, which) -> {
                    enviarCierreSesion(null); // Envía null si omite feedback
                })
                .show();
    }


    private void enviarCierreSesion(Integer valoracion) {
        int idSesion = prefs.getInt("id_sesion", -1);
        String token = prefs.getString("token", null);

        if (idSesion == -1 || token == null) {
            cerrarSesionLocal();
            return;
        }

        // Fecha y hora UTC-5
        TimeZone tz = TimeZone.getTimeZone("America/Lima");
        SimpleDateFormat sdfFecha = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        SimpleDateFormat sdfHora = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());
        sdfFecha.setTimeZone(tz);
        sdfHora.setTimeZone(tz);

        String fechaFin = sdfFecha.format(new Date());
        String horaFin = sdfHora.format(new Date());

        SesionFinRequest finRequest = new SesionFinRequest(fechaFin, horaFin, valoracion);

        ApiClient.getApiService().finalizarSesion(idSesion, "Bearer " + token, finRequest)
                .enqueue(new Callback<ApiResponse>() {
                    @Override
                    public void onResponse(Call<ApiResponse> call, Response<ApiResponse> response) {
                        Log.d(TAG, "Cierre de sesión registrado");
                        Log.d("CerrarSesion", "idSesion=" + idSesion + " token=" + token + " valoracion=" + valoracion);
                        cerrarSesionLocal();
                    }
                    @Override
                    public void onFailure(Call<ApiResponse> call, Throwable t) {
                        Log.e(TAG, "Error al registrar cierre de sesión: " + t.getMessage());
                        cerrarSesionLocal();
                    }
                });
    }

    // Solo limpia preferencias y abre la pantalla de login
    private void cerrarSesionLocal() {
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
        Toast.makeText(this, "Inicio de sesión exitoso", Toast.LENGTH_SHORT).show();
        SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        String token = prefs.getString("token", null);
        String tipoUsuario = prefs.getString("tipo_usuario", null);

        // Si el token es nulo o ha expirado
        if (token == null || isTokenExpired()) {
            // Ir a login y limpiar pila
            Intent intent = new Intent(this, IniciarSesionActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish(); // IMPORTANTE: cerrar la actividad actual
            return;
        }

        // Token válido, verifica tipo usuario (opcional)
        if ("A".equals(tipoUsuario)) {
            Intent intent = new Intent(this, MenuReportesActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
            return;
        }
    }

}