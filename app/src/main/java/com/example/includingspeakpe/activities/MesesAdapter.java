package com.example.includingspeakpe.activities;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.includingspeakpe.R;
import com.example.includingspeakpe.models.ReporteMesTraduccionesResponse;

import java.util.List;

public class MesesAdapter extends RecyclerView.Adapter<MesesAdapter.MesViewHolder> {
    private List<ReporteMesTraduccionesResponse> listaMeses;

    public MesesAdapter(List<ReporteMesTraduccionesResponse> listaMeses) {
        this.listaMeses = listaMeses;
    }

    @NonNull
    @Override
    public MesViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_mes_traducciones, parent, false);
        return new MesViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull MesViewHolder holder, int position) {
        ReporteMesTraduccionesResponse item = listaMeses.get(position);
        holder.txtMes.setText(item.getMesSoloTexto()); // ← SOLO el mes
        holder.txtTotal.setText(String.valueOf(item.getTotal()));
    }

    @Override
    public int getItemCount() {
        return listaMeses.size();
    }

    public void actualizarLista(List<ReporteMesTraduccionesResponse> nuevaLista) {
        this.listaMeses = nuevaLista;
        notifyDataSetChanged();
    }

    static class MesViewHolder extends RecyclerView.ViewHolder {
        TextView txtMes, txtTotal;

        MesViewHolder(@NonNull View itemView) {
            super(itemView);
            txtMes = itemView.findViewById(R.id.txtMes);
            txtTotal = itemView.findViewById(R.id.txtTotal);
        }
    }


}
