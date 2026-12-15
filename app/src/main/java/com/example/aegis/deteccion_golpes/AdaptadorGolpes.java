package com.example.aegis.deteccion_golpes;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.aegis.R;

import java.util.List;

public class AdaptadorGolpes extends RecyclerView.Adapter<AdaptadorGolpes.ViewHolder> {

    protected List<Golpes> listaGolpes;

    public AdaptadorGolpes(List<Golpes> listaGolpes) {
        this.listaGolpes = listaGolpes;
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        public View vBarraColor;
        public ImageView foto;
        public TextView tvTituloEvento;
        public TextView tvFechaHora;
        public Button btnMasInformacion;

        public ViewHolder(View itemView) {
            super(itemView);
            vBarraColor = itemView.findViewById(R.id.vBarraColor);
            foto = itemView.findViewById(R.id.imageView);
            tvTituloEvento = itemView.findViewById(R.id.tvTituloEvento);
            tvFechaHora = itemView.findViewById(R.id.textView3);
            btnMasInformacion = itemView.findViewById(R.id.button2);
        }

        public void personaliza(Golpes golpe) {
            if (tvTituloEvento != null) {
                tvTituloEvento.setText(golpe.getTitulo());
            }

            if (tvFechaHora != null) {
                String fechaStr = golpe.getFecha();
                String horaStr = golpe.getHora();
                tvFechaHora.setText(fechaStr + " · " + horaStr);
            }

            if (foto != null) {
                foto.setImageResource(R.drawable.maleta_verde);
                foto.setScaleType(ImageView.ScaleType.FIT_CENTER);
            }

            if (vBarraColor != null) {
                if (golpe.isApertura()) {
                    vBarraColor.setBackgroundColor(Color.parseColor("#BD4A43"));
                } else {
                    vBarraColor.setBackgroundColor(Color.parseColor("#236B97"));
                }
            }
        }
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.golpes_recibidos_elementos, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int posicion) {
        Golpes golpe = listaGolpes.get(posicion);
        holder.personaliza(golpe);

        holder.btnMasInformacion.setOnClickListener(v -> {
            Context context = v.getContext();
            Intent intent = new Intent(context, Maps.class);

            intent.putExtra("tipo", golpe.getTipo());
            intent.putExtra("titulo", golpe.getTitulo());
            intent.putExtra("fecha", golpe.getFecha());
            intent.putExtra("hora", golpe.getHora());
            intent.putExtra("fuerza", golpe.getFuerza());
            intent.putExtra("luminosidad", golpe.getLuminosidad());
            intent.putExtra("fotoUrl", golpe.getFotoUrl());
            intent.putExtra("latitud", golpe.getLatitud());
            intent.putExtra("longitud", golpe.getLongitud());
            context.startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return listaGolpes != null ? listaGolpes.size() : 0;
    }
}
