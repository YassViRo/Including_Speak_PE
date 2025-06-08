package com.example.includingspeakpe.activities;

import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.includingspeakpe.R;
import com.example.includingspeakpe.api.ApiClient;
import com.example.includingspeakpe.api.ApiService;
import com.example.includingspeakpe.models.ReporteMesTraduccionesResponse;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

import android.widget.ArrayAdapter;
import android.widget.Spinner;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;


public class Reporte2TotalTraduccionesMes extends AppCompatActivity {

    private PieChart pieChart;
    private int mes;
    private RecyclerView recyclerMeses;
    private MesesAdapter adapter; // Deberás crear este Adapter para tu RecyclerView

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reporte_2_total_traducciones_mes);

        // Botón atrás
        ImageView icAtras = findViewById(R.id.ic_atras);
        icAtras.setOnClickListener(v -> finish());

        pieChart = findViewById(R.id.pieChart);
        recyclerMeses = findViewById(R.id.recyclerMeses);

        recyclerMeses.setLayoutManager(new LinearLayoutManager(this));
        adapter = new MesesAdapter(new ArrayList<>()); // Debes crear esta clase (te la puedo dar)
        recyclerMeses.setAdapter(adapter);

        Spinner spinnerAnio = findViewById(R.id.spinnerAnio);

        // Rango de años, por ejemplo desde 2022 hasta el año actual+1
        Calendar calendar = Calendar.getInstance();
        int currentYear = calendar.get(Calendar.YEAR);
        int startYear = 2022, endYear = currentYear + 1;
        List<Integer> años = new ArrayList<>();
        for (int y = startYear; y <= endYear; y++) años.add(y);

        ArrayAdapter<Integer> adapterAño = new ArrayAdapter<>(this, R.layout.spinner_item_black, años);
        adapterAño.setDropDownViewResource(R.layout.spinner_item_black);
        spinnerAnio.setAdapter(adapterAño);
        spinnerAnio.setSelection(años.indexOf(currentYear)); // Año actual seleccionado

        // Listener para actualizar cuando cambie el año
        spinnerAnio.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                int selectedYear = años.get(position);
                cargarDatosReporte(selectedYear);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        cargarDatosReporte(currentYear);
    }

    private void cargarDatosReporte(int anio) {
        SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        String token = prefs.getString("token", null);

        ApiService apiService = ApiClient.getApiService();
        apiService.getReporteTraduccionesPorMes("Bearer " + token)
                .enqueue(new Callback<List<ReporteMesTraduccionesResponse>>() {
                    @Override
                    public void onResponse(Call<List<ReporteMesTraduccionesResponse>> call, Response<List<ReporteMesTraduccionesResponse>> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            // Filtra solo los del año seleccionado
                            List<ReporteMesTraduccionesResponse> filtrados = new ArrayList<>();
                            for (ReporteMesTraduccionesResponse r : response.body()) {
                                if (r.anio == anio) filtrados.add(r);
                            }
                            mostrarDatos(filtrados);
                        } else {
                            Toast.makeText(Reporte2TotalTraduccionesMes.this, "Sin datos", Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<List<ReporteMesTraduccionesResponse>> call, Throwable t) {
                        Toast.makeText(Reporte2TotalTraduccionesMes.this, "Error de conexión", Toast.LENGTH_SHORT).show();
                    }
                });
    }



    private void mostrarDatos(List<ReporteMesTraduccionesResponse> datos) {
        // Actualiza RecyclerView
        adapter.actualizarLista(datos);

        // PieChart
        ArrayList<PieEntry> entries = new ArrayList<>();
        for (ReporteMesTraduccionesResponse d : datos) {
            entries.add(new PieEntry(d.total, d.getMesSoloTexto())); // Solo el mes
        }


        PieDataSet dataSet = new PieDataSet(entries, "");
        dataSet.setColors(new int[]{
                R.color.mes_color_1,
                R.color.mes_color_2,
                R.color.mes_color_3,
                R.color.mes_color_4,
                R.color.mes_color_5,
                R.color.mes_color_6,
                R.color.mes_color_7,
                R.color.mes_color_8,
                R.color.mes_color_9,
                R.color.mes_color_10,
                R.color.mes_color_11,
                R.color.mes_color_12
        }, this);

        dataSet.setValueTextSize(14f);

        PieData pieData = new PieData(dataSet);
        pieChart.setData(pieData);

        // Oculta el label de descripción por defecto
        pieChart.getDescription().setEnabled(false);

        pieChart.invalidate(); // refresca el gráfico
    }
}
