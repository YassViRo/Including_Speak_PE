package com.example.includingspeakpe.activities;

import android.animation.ValueAnimator;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.includingspeakpe.R;
import com.example.includingspeakpe.api.ApiClient;
import com.example.includingspeakpe.api.ApiService;
import com.example.includingspeakpe.models.SesionesCompletasIncompletasResponse;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class Reporte6SesionesCompletasIncompletas extends AppCompatActivity {

    private View barCompletadas, barIncompletas;
    private TextView txtCompletadas, txtIncompletas;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reporte_6_sesiones_completas_incompletas);

        // IDs correctos, ¡ojo!
        barCompletadas = findViewById(R.id.barCompletadas);
        txtCompletadas = findViewById(R.id.txtCompletadas);
        barIncompletas = findViewById(R.id.barIncompletas);
        txtIncompletas = findViewById(R.id.txtIncompletas);

        ImageView icAtras = findViewById(R.id.ic_atras);
        icAtras.setOnClickListener(v -> finish());

        Spinner spinnerAnio = findViewById(R.id.spinnerAnio);
        Spinner spinnerMes = findViewById(R.id.spinnerMes);

        Calendar calendar = Calendar.getInstance();
        int currentYear = calendar.get(Calendar.YEAR);
        int currentMonth = calendar.get(Calendar.MONTH) + 1;

        // Spinner de años
        List<Integer> años = new ArrayList<>();
        int startYear = 2022, endYear = currentYear + 1;
        for (int y = startYear; y <= endYear; y++) años.add(y);

        ArrayAdapter<Integer> adapterAño = new ArrayAdapter<>(this, R.layout.spinner_item_black, años);
        adapterAño.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerAnio.setAdapter(adapterAño);
        spinnerAnio.setSelection(años.indexOf(currentYear));

        // Spinner de meses
        String[] meses = {"Enero","Febrero","Marzo","Abril","Mayo","Junio","Julio","Agosto","Septiembre","Octubre","Noviembre","Diciembre"};
        ArrayAdapter<String> adapterMes = new ArrayAdapter<>(this, R.layout.spinner_item_black, meses);
        adapterMes.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerMes.setAdapter(adapterMes);
        spinnerMes.setSelection(currentMonth - 1);

        // Listeners para recargar datos al cambiar año o mes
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

        // Carga inicial
        cargarDatosReporte(currentYear, currentMonth);
    }

    private void animarBarra(final View barra, int alturaFinalPx) {
        barra.getLayoutParams().height = 0;
        barra.requestLayout();

        ValueAnimator animator = ValueAnimator.ofInt(0, alturaFinalPx);
        animator.setDuration(800);
        animator.addUpdateListener(animation -> {
            int value = (int) animation.getAnimatedValue();
            barra.getLayoutParams().height = value;
            barra.requestLayout();
        });
        animator.start();
    }

    private void cargarDatosReporte(int anio, int mes) {
        SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        String token = prefs.getString("token", null);

        ApiService apiService = ApiClient.getApiService();
        apiService.getSesionesCompletasIncompletas("Bearer " + token, anio, mes)
                .enqueue(new Callback<SesionesCompletasIncompletasResponse>() {
                    @Override
                    public void onResponse(Call<SesionesCompletasIncompletasResponse> call, Response<SesionesCompletasIncompletasResponse> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            mostrarDatos(response.body());
                        } else {
                            txtCompletadas.setText("0%");
                            txtIncompletas.setText("0%");
                            animarBarra(barCompletadas, 1);
                            animarBarra(barIncompletas, 1);
                        }
                    }
                    @Override
                    public void onFailure(Call<SesionesCompletasIncompletasResponse> call, Throwable t) {
                        txtCompletadas.setText("0%");
                        txtIncompletas.setText("0%");
                        animarBarra(barCompletadas, 1);
                        animarBarra(barIncompletas, 1);
                        Toast.makeText(Reporte6SesionesCompletasIncompletas.this, "Error de conexión", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void mostrarDatos(SesionesCompletasIncompletasResponse data) {
        int totalCompletadas = data.completadas;
        int totalIncompletas = data.incompletas;
        int total = totalCompletadas + totalIncompletas;

        // Calcula porcentajes
        int porcentajeCompletadas = (total > 0) ? Math.round(totalCompletadas * 100f / total) : 0;
        int porcentajeIncompletas = (total > 0) ? Math.round(totalIncompletas * 100f / total) : 0;

        txtCompletadas.setText(porcentajeCompletadas + "%");
        txtIncompletas.setText(porcentajeIncompletas + "%");

        // Altura máxima de la barra en dp
        int maxBarHeightDp = 320;
        int maxTotal = Math.max(porcentajeCompletadas, porcentajeIncompletas);
        if (maxTotal == 0) maxTotal = 1;

        int alturaCompletadas = (int) (maxBarHeightDp * (porcentajeCompletadas / (float) maxTotal));
        int alturaIncompletas = (int) (maxBarHeightDp * (porcentajeIncompletas / (float) maxTotal));

        // Convierte dp a px
        float escala = getResources().getDisplayMetrics().density;
        int alturaPx1 = (int) (alturaCompletadas * escala);
        int alturaPx2 = (int) (alturaIncompletas * escala);

        animarBarra(barCompletadas, alturaPx1);
        animarBarra(barIncompletas, alturaPx2);
    }
}
