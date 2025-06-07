package com.example.includingspeakpe.activities;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.includingspeakpe.R;
import com.example.includingspeakpe.models.ReporteHoraActividadResponse;

import java.util.List;

public class HorasAdapter extends RecyclerView.Adapter<HorasAdapter.HoraViewHolder> {
    private List<ReporteHoraActividadResponse> listaHoras;

    public HorasAdapter(List<ReporteHoraActividadResponse> listaHoras) {
        this.listaHoras = listaHoras;
    }

    @NonNull
    @Override
    public HoraViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_hora_actividad, parent, false);
        return new HoraViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull HoraViewHolder holder, int position) {
        ReporteHoraActividadResponse item = listaHoras.get(position);
        holder.txtHora.setText(item.getHora_formato());
        holder.txtTotal.setText(String.valueOf(item.total));
    }

    @Override
    public int getItemCount() {
        return listaHoras.size();
    }

    public void actualizarLista(List<ReporteHoraActividadResponse> nuevaLista) {
        this.listaHoras = nuevaLista;
        notifyDataSetChanged();
    }

    static class HoraViewHolder extends RecyclerView.ViewHolder {
        TextView txtHora, txtTotal;
        HoraViewHolder(@NonNull View itemView) {
            super(itemView);
            txtHora = itemView.findViewById(R.id.txtHora);
            txtTotal = itemView.findViewById(R.id.txtTotal);
        }
    }
}
