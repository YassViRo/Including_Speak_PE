package com.example.includingspeakpe.activities;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.Spinner;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.includingspeakpe.R;
import com.example.includingspeakpe.api.ApiClient;
import com.example.includingspeakpe.api.ApiService;
import com.example.includingspeakpe.models.ReporteHoraActividadResponse;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class Reporte3HorasMayorActividad extends AppCompatActivity {

    private RecyclerView recyclerHorasAM;
    private RecyclerView recyclerHorasPM;
    private HorasAdapter adapterAM;
    private HorasAdapter adapterPM;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reporte_3_horas_mayor_actividad);

        ImageView icAtras = findViewById(R.id.ic_atras);
        icAtras.setOnClickListener(v -> finish());

        recyclerHorasAM = findViewById(R.id.recyclerHorasAM);
        recyclerHorasAM.setLayoutManager(new LinearLayoutManager(this));
        adapterAM = new HorasAdapter(new ArrayList<>());
        recyclerHorasAM.setAdapter(adapterAM);

        recyclerHorasPM = findViewById(R.id.recyclerHorasPM);
        recyclerHorasPM.setLayoutManager(new LinearLayoutManager(this));
        adapterPM = new HorasAdapter(new ArrayList<>());
        recyclerHorasPM.setAdapter(adapterPM);

        Spinner spinnerAnio = findViewById(R.id.spinnerAnio);
        Spinner spinnerMes = findViewById(R.id.spinnerMes);

        // En onCreate después de definir los spinners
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

        spinnerAnio.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                int anio = (Integer) spinnerAnio.getSelectedItem();
                int mes = spinnerMes.getSelectedItemPosition() + 1;
                cargarDatosReporte(anio, mes);
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        spinnerMes.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                int anio = (Integer) spinnerAnio.getSelectedItem();
                int mes = spinnerMes.getSelectedItemPosition() + 1;
                cargarDatosReporte(anio, mes);
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        cargarDatosReporte(currentYear, currentMonth);

    }

    private void cargarDatosReporte(int anio, int mes) {
        SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        String token = prefs.getString("token", null);

        ApiService apiService = ApiClient.getApiService();
        apiService.getReporteTopHoras("Bearer " + token, anio, mes)
                .enqueue(new Callback<List<ReporteHoraActividadResponse>>() {
                    @Override
                    public void onResponse(Call<List<ReporteHoraActividadResponse>> call, Response<List<ReporteHoraActividadResponse>> response) {
                        if (response.isSuccessful() && response.body() != null) {

                            List<ReporteHoraActividadResponse> listaAM = new ArrayList<>();
                            List<ReporteHoraActividadResponse> listaPM = new ArrayList<>();

                            for (ReporteHoraActividadResponse item : response.body()) {
                                String horaTexto = item.getHora_formato().toUpperCase();
                                if (horaTexto.contains("AM")) {
                                    listaAM.add(item);
                                } else if (horaTexto.contains("PM")) {
                                    listaPM.add(item);
                                }
                            }

                            adapterAM.actualizarLista(listaAM);
                            adapterPM.actualizarLista(listaPM);
                        } else {
                            adapterAM.actualizarLista(new ArrayList<>());
                            adapterPM.actualizarLista(new ArrayList<>());
                        }
                    }

                    @Override
                    public void onFailure(Call<List<ReporteHoraActividadResponse>> call, Throwable t) {
                        adapterAM.actualizarLista(new ArrayList<>());
                        adapterPM.actualizarLista(new ArrayList<>());
                    }
                });
    }

}
