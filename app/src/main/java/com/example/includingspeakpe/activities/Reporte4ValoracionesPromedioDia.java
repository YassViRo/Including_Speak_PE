package com.example.includingspeakpe.activities;


import static android.content.Context.MODE_PRIVATE;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.includingspeakpe.R;
import com.example.includingspeakpe.api.ApiClient;
import com.example.includingspeakpe.api.ApiService;
import com.example.includingspeakpe.models.ReporteValoracionesPromedioResponse;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class Reporte4ValoracionesPromedioDia  extends AppCompatActivity {
    private RecyclerView recyclerDias;
    private ValoracionesAdapter adapter;
    private TextView txtPromedioGeneral;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reporte_4_valoraciones_promedio);

        ImageView icAtras = findViewById(R.id.ic_atras);
        icAtras.setOnClickListener(v -> finish());

        recyclerDias = findViewById(R.id.recyclerDias);
        recyclerDias.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ValoracionesAdapter(new ArrayList<>());
        recyclerDias.setAdapter(adapter);

        txtPromedioGeneral = findViewById(R.id.txtPromedioGeneral);

        Spinner spinnerAnio = findViewById(R.id.spinnerAnio);
        Spinner spinnerMes = findViewById(R.id.spinnerMes);

        Calendar calendar = Calendar.getInstance();
        int currentYear = calendar.get(Calendar.YEAR);
        int currentMonth = calendar.get(Calendar.MONTH) + 1;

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

        AdapterView.OnItemSelectedListener listener = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                int anio = (Integer) spinnerAnio.getSelectedItem();
                int mes = spinnerMes.getSelectedItemPosition() + 1;
                cargarDatosReporte(anio, mes);
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        };
        spinnerAnio.setOnItemSelectedListener(listener);
        spinnerMes.setOnItemSelectedListener(listener);

        cargarDatosReporte(currentYear, currentMonth);
    }

    private void cargarDatosReporte(int anio, int mes) {
        SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        String token = prefs.getString("token", null);

        ApiService apiService = ApiClient.getApiService();
        apiService.getReporteValoracionesPromedio("Bearer " + token, anio, mes)
                .enqueue(new Callback<ReporteValoracionesPromedioResponse>() {
                    @Override
                    public void onResponse(Call<ReporteValoracionesPromedioResponse> call, Response<ReporteValoracionesPromedioResponse> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            txtPromedioGeneral.setText("Promedio mes: " + response.body().promedio_mes);
                            adapter.actualizarLista(response.body().dias);
                        } else {
                            txtPromedioGeneral.setText("Promedio mes: 0");
                            adapter.actualizarLista(new ArrayList<>());
                        }
                    }
                    @Override
                    public void onFailure(Call<com.example.includingspeakpe.models.ReporteValoracionesPromedioResponse> call, Throwable t) {
                        txtPromedioGeneral.setText("Promedio mes: 0");
                        adapter.actualizarLista(new ArrayList<>());
                    }
                });
    }
}
