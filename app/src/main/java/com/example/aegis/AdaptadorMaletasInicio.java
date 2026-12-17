
package com.example.aegis;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.DocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class AdaptadorMaletasInicio extends
        RecyclerView.Adapter<AdaptadorMaletasInicio.ViewHolder> {

    // ========================================
    // LISTA DE MALETAS DEL USUARIO
    // ========================================

    // Aqui guardo los documentos de las maletas
    // que obtendremos desde Firebase Firestore
    private final List<DocumentSnapshot> maletas =
            new ArrayList<>();

    // Escuchador para detectar cuando pulso una maleta
    public interface OnMaletaClickListener {
        void onMaletaClick(String idMaleta);
    }

    private final OnMaletaClickListener escuchador;

    // ========================================
    // CONSTRUCTOR DEL ADAPTADOR
    // ========================================

    public AdaptadorMaletasInicio(
            OnMaletaClickListener escuchador) {

        this.escuchador = escuchador;
    }

    // ========================================
    // CREAR LA TARJETA DE CADA MALETA
    // ========================================

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType) {

        // Cargo el XML que hemos creado
        // para representar una maleta
        View vista = LayoutInflater.from(
                parent.getContext()
        ).inflate(
                R.layout.item_maleta_inicio,
                parent,
                false
        );

        return new ViewHolder(vista);
    }

    // ========================================
    // MOSTRAR LOS DATOS DE CADA MALETA
    // ========================================

    @Override
    public void onBindViewHolder(
            @NonNull ViewHolder holder,
            int position) {

        // Obtengo la maleta de esta posicion
        DocumentSnapshot maleta = maletas.get(position);

        // ====================================
        // NOMBRE DE LA MALETA
        // ====================================

        String nombre = maleta.getString("nombre");

        // Si el documento no tiene nombre,
        // muestro uno por defecto
        if (nombre == null || nombre.trim().isEmpty()) {
            nombre = "Mi maleta AEGIS";
        }

        holder.tvNombre.setText(nombre);

        // ====================================
        // ESTADO DE CONEXION
        // ====================================

        Boolean conectada =
                maleta.getBoolean("maleta_conectada");

        if (conectada == null) {

            holder.tvEstado.setText(
                    "Estado desconocido"
            );

            holder.tvEstado.setTextColor(
                    Color.parseColor("#526777")
            );

        } else if (conectada) {

            holder.tvEstado.setText(
                    "Conectada"
            );

            holder.tvEstado.setTextColor(
                    Color.parseColor("#35765C")
            );

        } else {

            holder.tvEstado.setText(
                    "Sin conectar"
            );

            holder.tvEstado.setTextColor(
                    Color.parseColor("#526777")
            );
        }

        // ====================================
        // ESTADO DE VIGILANCIA
        // ====================================

        Boolean vigilancia =
                maleta.getBoolean("vigilancia_activada");

        if (vigilancia == null) {

            holder.tvVigilancia.setText(
                    "Vigilancia desconocida"
            );

            holder.tvVigilancia.setTextColor(
                    Color.parseColor("#526777")
            );

        } else if (vigilancia) {

            holder.tvVigilancia.setText(
                    "Vigilancia activada"
            );

            holder.tvVigilancia.setTextColor(
                    Color.parseColor("#35765C")
            );

        } else {

            holder.tvVigilancia.setText(
                    "Vigilancia desactivada"
            );

            holder.tvVigilancia.setTextColor(
                    Color.parseColor("#BD4A43")
            );
        }

        // ====================================
        // DETECTAR CUANDO PULSO UNA MALETA
        // ====================================

        // El primer elemento del XML es la tarjeta.
        // Le asigno el evento directamente para
        // poder detectar correctamente la pulsacion.
        View tarjeta =
                ((ViewGroup) holder.itemView).getChildAt(0);

        tarjeta.setOnClickListener(v -> {

            // Obtengo el ID real de Firestore
            String idMaleta = maleta.getId();

            // Aviso a la pantalla de Inicio
            // de que se ha seleccionado esta maleta
            if (escuchador != null) {
                escuchador.onMaletaClick(idMaleta);
            }
        });
    }

    // ========================================
    // NUMERO DE MALETAS
    // ========================================

    @Override
    public int getItemCount() {

        // Devuelvo el numero de documentos
        // que tenemos en nuestra lista
        return maletas.size();
    }

    // ========================================
    // ACTUALIZAR LA LISTA
    // ========================================

    public void actualizarMaletas(
            List<DocumentSnapshot> nuevasMaletas) {

        // Limpio los datos anteriores
        maletas.clear();

        // Guardo las maletas obtenidas de Firestore (excluyendo maletaPrueba)
        if (nuevasMaletas != null) {
            for (DocumentSnapshot doc : nuevasMaletas) {
                if (doc != null && !"maletaPrueba".equals(doc.getId())) {
                    maletas.add(doc);
                }
            }
        }

        // Aviso al RecyclerView de que los
        // datos han cambiado y debe actualizarse
        notifyDataSetChanged();
    }

    // ========================================
    // VIEWHOLDER DE CADA TARJETA
    // ========================================

    public static class ViewHolder
            extends RecyclerView.ViewHolder {

        TextView tvNombre;
        TextView tvEstado;
        TextView tvVigilancia;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);

            // Relaciono los elementos con
            // item_maleta_inicio.xml

            tvNombre = itemView.findViewById(
                    R.id.tvNombreMaletaItem
            );

            tvEstado = itemView.findViewById(
                    R.id.tvEstadoMaletaItem
            );

            tvVigilancia = itemView.findViewById(
                    R.id.tvVigilanciaMaletaItem
            );
        }
    }
}
