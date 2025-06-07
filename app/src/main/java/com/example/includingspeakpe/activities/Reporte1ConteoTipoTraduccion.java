package com.example.includingspeakpe.activities;

import android.animation.ValueAnimator;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.includingspeakpe.R;
import com.example.includingspeakpe.api.ApiClient;
import com.example.includingspeakpe.api.ApiService;
import com.example.includingspeakpe.models.ReporteTipoTraduccionResponse;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class Reporte1ConteoTipoTraduccion extends AppCompatActivity {

    private View barVozSenas, barSenasVoz;
    private TextView txtVozSenas, txtSenasVoz;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_reporte_1_conteo_tipo_traduccion);

        ImageView icAtras = findViewById(R.id.ic_atras);
        icAtras.setOnClickListener(v -> finish());

        barVozSenas = findViewById(R.id.barVozSenas);
        barSenasVoz = findViewById(R.id.barSenasVoz);
        txtVozSenas = findViewById(R.id.txtVozSenas);
        txtSenasVoz = findViewById(R.id.txtSenasVoz);

        cargarDatosReporte();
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


    private void cargarDatosReporte() {
        // Recupera el token
        SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        String token = prefs.getString("token", null);

        ApiService apiService = ApiClient.getApiService();
        apiService.getReporteTipoTraduccion("Bearer " + token)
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
                            Toast.makeText(Reporte1ConteoTipoTraduccion.this, "Sin datos", Toast.LENGTH_SHORT).show();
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
