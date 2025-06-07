package com.example.includingspeakpe.activities;

import android.animation.ValueAnimator;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.includingspeakpe.R;
import com.example.includingspeakpe.api.ApiClient;
import com.example.includingspeakpe.api.ApiService;
import com.example.includingspeakpe.models.ComparativaTipoUsuarioResponse;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class Reporte5ComparativaTipoUsuario extends AppCompatActivity {

    private View barSordo, barOyente;
    private TextView txtSordo, txtOyente;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reporte_5_comparativa_tipo_usuario);

        barSordo = findViewById(R.id.barSordo);
        barOyente = findViewById(R.id.barOyente);
        txtSordo = findViewById(R.id.txtSordo);
        txtOyente = findViewById(R.id.txtOyente);

        ImageView icAtras = findViewById(R.id.ic_atras);
        icAtras.setOnClickListener(v -> finish());

        Spinner spinnerAnio = findViewById(R.id.spinnerAnio);
        Spinner spinnerMes = findViewById(R.id.spinnerMes);

        // Año y mes actual
        Calendar calendar = Calendar.getInstance();
        int currentYear = calendar.get(Calendar.YEAR);
        int currentMonth = calendar.get(Calendar.MONTH) + 1;

        // Rellenar años
        List<Integer> años = new ArrayList<>();
        int startYear = 2022, endYear = currentYear + 1;
        for (int y = startYear; y <= endYear; y++) años.add(y);

        ArrayAdapter<Integer> adapterAño = new ArrayAdapter<>(this, R.layout.spinner_item_black, años);
        adapterAño.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerAnio.setAdapter(adapterAño);
        spinnerAnio.setSelection(años.indexOf(currentYear));

        String[] meses = {"Enero","Febrero","Marzo","Abril","Mayo","Junio","Julio","Agosto","Septiembre","Octubre","Noviembre","Diciembre"};
        ArrayAdapter<String> adapterMes = new ArrayAdapter<>(this, R.layout.spinner_item_black, meses);
        adapterMes.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerMes.setAdapter(adapterMes);
        spinnerMes.setSelection(currentMonth - 1);

        // Listeners para recargar cuando cambien filtros
        spinnerAnio.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                int anio = (Integer) spinnerAnio.getSelectedItem();
                int mes = spinnerMes.getSelectedItemPosition() + 1;
                cargarDatosReporte(anio, mes);
            }
            @Override public void onNothingSelected(android.widget.AdapterView<?> parent) {}
        });
        spinnerMes.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                int anio = (Integer) spinnerAnio.getSelectedItem();
                int mes = spinnerMes.getSelectedItemPosition() + 1;
                cargarDatosReporte(anio, mes);
            }
            @Override public void onNothingSelected(android.widget.AdapterView<?> parent) {}
        });

        // Primer carga
        cargarDatosReporte(currentYear, currentMonth);
    }

    private void cargarDatosReporte(int anio, int mes) {
        SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        String token = prefs.getString("token", null);

        ApiService apiService = ApiClient.getApiService();
        apiService.getComparativaTipoUsuario("Bearer " + token, anio, mes)
                .enqueue(new Callback<List<ComparativaTipoUsuarioResponse>>() {
                    @Override
                    public void onResponse(Call<List<ComparativaTipoUsuarioResponse>> call, Response<List<ComparativaTipoUsuarioResponse>> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            mostrarDatos(response.body());
                        } else {
                            txtSordo.setText("0");
                            txtOyente.setText("0");
                            animarBarra(barSordo, 0);
                            animarBarra(barOyente, 0);
                            Toast.makeText(Reporte5ComparativaTipoUsuario.this, "Sin datos", Toast.LENGTH_SHORT).show();
                        }
                    }
                    @Override
                    public void onFailure(Call<List<ComparativaTipoUsuarioResponse>> call, Throwable t) {
                        txtSordo.setText("0");
                        txtOyente.setText("0");
                        animarBarra(barSordo, 0);
                        animarBarra(barOyente, 0);
                    }
                });
    }

    private void mostrarDatos(List<ComparativaTipoUsuarioResponse> data) {
        int cantidadSordo = 0, cantidadOyente = 0;
        for (ComparativaTipoUsuarioResponse r : data) {
            if ("sordo".equalsIgnoreCase(r.tipo_usuario)) cantidadSordo = r.total_uso;
            if ("oyente".equalsIgnoreCase(r.tipo_usuario)) cantidadOyente = r.total_uso;
        }

        txtSordo.setText(String.valueOf(cantidadSordo));
        txtOyente.setText(String.valueOf(cantidadOyente));

        int maxBarHeightDp = 320;
        int maxCantidad = Math.max(cantidadSordo, cantidadOyente);
        if (maxCantidad == 0) maxCantidad = 1;

        int alturaSordo = (int) (maxBarHeightDp * (cantidadSordo / (float) maxCantidad));
        int alturaOyente = (int) (maxBarHeightDp * (cantidadOyente / (float) maxCantidad));

        float escala = getResources().getDisplayMetrics().density;
        int alturaPxSordo = (int) (alturaSordo * escala);
        int alturaPxOyente = (int) (alturaOyente * escala);

        animarBarra(barSordo, alturaPxSordo);
        animarBarra(barOyente, alturaPxOyente);
    }

    private void animarBarra(final View barra, int alturaFinalPx) {
        barra.getLayoutParams().height = 0;
        barra.requestLayout();

        ValueAnimator animator = ValueAnimator.ofInt(0, alturaFinalPx);
        animator.setDuration(800); // ms
        animator.addUpdateListener(animation -> {
            int value = (int) animation.getAnimatedValue();
            barra.getLayoutParams().height = value;
            barra.requestLayout();
        });
        animator.start();
    }
}
