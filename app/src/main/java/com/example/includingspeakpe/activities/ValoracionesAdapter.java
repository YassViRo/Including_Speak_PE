package com.example.includingspeakpe.activities;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.includingspeakpe.R;
import com.example.includingspeakpe.models.ReporteValoracionDiaResponse;

import java.util.List;

public class ValoracionesAdapter extends RecyclerView.Adapter<ValoracionesAdapter.ViewHolder> {
    private List<ReporteValoracionDiaResponse> listaDias;

    public ValoracionesAdapter(List<ReporteValoracionDiaResponse> listaDias) {
        this.listaDias = listaDias;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_valoracion_dia, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ReporteValoracionDiaResponse item = listaDias.get(position);
        holder.txtFecha.setText(item.getFechaFormateada());
        holder.txtPromedio.setText(String.valueOf(item.promedio_dia));
        holder.txtSesiones.setText(String.valueOf(item.total_sesiones));
    }

    @Override
    public int getItemCount() {
        return listaDias.size();
    }

    public void actualizarLista(List<ReporteValoracionDiaResponse> nuevaLista) {
        this.listaDias = nuevaLista;
        notifyDataSetChanged();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView txtFecha, txtPromedio, txtSesiones;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            txtFecha = itemView.findViewById(R.id.txtFecha);
            txtPromedio = itemView.findViewById(R.id.txtPromedio);
            txtSesiones = itemView.findViewById(R.id.txtSesiones);
        }
    }
}
