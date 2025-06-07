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
import com.example.includingspeakpe.models.ReporteTipoTraduccionResponse;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import java.util.Calendar;

public class Reporte1TotalTipoTraduccion extends AppCompatActivity {

    private View barVozSenas, barSenasVoz;
    private TextView txtVozSenas, txtSenasVoz;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reporte_1_total_tipo_traduccion);

        Calendar calendar = Calendar.getInstance();
        int currentYear = calendar.get(Calendar.YEAR);
        int currentMonth = calendar.get(Calendar.MONTH) + 1; // ¡OJO! Enero es 0, por eso +1

        Spinner spinnerAnio = findViewById(R.id.spinnerAnio);
        Spinner spinnerMes = findViewById(R.id.spinnerMes);


        ImageView icAtras = findViewById(R.id.ic_atras);
        icAtras.setOnClickListener(v -> finish());

        barVozSenas = findViewById(R.id.barVozSenas);
        barSenasVoz = findViewById(R.id.barSenasVoz);
        txtVozSenas = findViewById(R.id.txtVozSenas);
        txtSenasVoz = findViewById(R.id.txtSenasVoz);

        // Rango de años, por ejemplo desde 2022 hasta el año actual+1
        List<Integer> años = new ArrayList<>();
        int startYear = 2022, endYear = currentYear + 1;
        for (int y = startYear; y <= endYear; y++) años.add(y);

        ArrayAdapter<Integer> adapterAño = new ArrayAdapter<>(this, R.layout.spinner_item_black, años);
        adapterAño.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerAnio.setAdapter(adapterAño);
        spinnerAnio.setSelection(años.indexOf(currentYear)); // Selecciona el año actual

        String[] meses = {"Enero","Febrero","Marzo","Abril","Mayo","Junio","Julio","Agosto","Septiembre","Octubre","Noviembre","Diciembre"};
        ArrayAdapter<String> adapterMes = new ArrayAdapter<>(this, R.layout.spinner_item_black, meses);
        adapterMes.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerMes.setAdapter(adapterMes);
        spinnerMes.setSelection(currentMonth - 1); // Selecciona el mes actual


        // Selecciona por defecto el año y mes actual
        cargarDatosReporte(currentYear, currentMonth);

        // Cuando cambie año o mes, vuelve a pedir los datos
        spinnerAnio.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                int anio = (Integer) spinnerAnio.getSelectedItem();
                int mes = spinnerMes.getSelectedItemPosition() + 1;
                cargarDatosReporte(anio, mes);
            }

            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) {}
        });
        spinnerMes.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                int anio = (Integer) spinnerAnio.getSelectedItem();
                int mes = spinnerMes.getSelectedItemPosition() + 1;
                cargarDatosReporte(anio, mes);
            }

            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) {}
        });

    }

    private void animarBarra(final View barra, int alturaFinalPx) {
        barra.getLayoutParams().height = 0;
        barra.requestLayout();

        ValueAnimator animator = ValueAnimator.ofInt(0, alturaFinalPx);
        animator.setDuration(800); // duración en ms
        animator.addUpdateListener(animation -> {
            int value = (int) animation.getAnimatedValue();
            barra.getLayoutParams().height = value;
            barra.requestLayout();
        });
        animator.start();
    }


    private void cargarDatosReporte(int anio, int mes) {
        // Recupera el token
        SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        String token = prefs.getString("token", null);

        ApiService apiService = ApiClient.getApiService();
        apiService.getReporteTipoTraduccion("Bearer " + token, anio, mes)
                .enqueue(new Callback<List<ReporteTipoTraduccionResponse>>() {
                    @Override
                    public void onResponse(Call<List<ReporteTipoTraduccionResponse>> call, Response<List<ReporteTipoTraduccionResponse>> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            List<ReporteTipoTraduccionResponse> list = response.body();
                            // Imprime para ver si llega algo
                            System.out.println("REPORTE: " + list.size());
                            for (ReporteTipoTraduccionResponse r : list) {
                                System.out.println("Tipo: " + r.tipo_traduccion + " Total: " + r.total);
                            }
                            mostrarDatos(list);
                        } else {
                            // ¡Muestra el código de error!
                            System.out.println("ERROR CODE: " + response.code());
                            try {
                                System.out.println("ERROR BODY: " + response.errorBody().string());
                            } catch (Exception e) {}
                            Toast.makeText(Reporte1TotalTipoTraduccion.this, "Sin datos", Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<List<ReporteTipoTraduccionResponse>> call, Throwable t) {
                        // Podrías mostrar un Toast de error aquí si quieres
                    }
                });
    }

    private void mostrarDatos(List<ReporteTipoTraduccionResponse> data) {
        int cantidadVozSenas = 0, cantidadSenasVoz = 0;
        for (ReporteTipoTraduccionResponse r : data) {
            if ("voz_a_senas".equals(r.tipo_traduccion)) cantidadVozSenas = r.total;
            if ("senas_a_voz".equals(r.tipo_traduccion)) cantidadSenasVoz = r.total;
        }

        txtVozSenas.setText(String.valueOf(cantidadVozSenas));
        txtSenasVoz.setText(String.valueOf(cantidadSenasVoz));

        // Altura máxima para la barra (en dp)
        int maxBarHeightDp = 320;
        int maxCantidad = Math.max(cantidadVozSenas, cantidadSenasVoz);
        if (maxCantidad == 0) maxCantidad = 1; // Evitar división por cero

        int alturaVozSenas = (int) (maxBarHeightDp * (cantidadVozSenas / (float) maxCantidad));
        int alturaSenasVoz = (int) (maxBarHeightDp * (cantidadSenasVoz / (float) maxCantidad));

        // Convierte dp a px
        float escala = getResources().getDisplayMetrics().density;
        int alturaPx1 = (int) (alturaVozSenas * escala);
        int alturaPx2 = (int) (alturaSenasVoz * escala);

        animarBarra(barVozSenas, alturaPx1);
        animarBarra(barSenasVoz, alturaPx2);


        barSenasVoz.getLayoutParams().height = alturaPx2;
        barSenasVoz.requestLayout();
    }
}
