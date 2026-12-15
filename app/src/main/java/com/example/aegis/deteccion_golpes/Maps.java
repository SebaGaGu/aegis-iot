package com.example.aegis.deteccion_golpes;

import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.aegis.R;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;

public class Maps extends AppCompatActivity implements OnMapReadyCallback {

    private double latitud = 0.0;
    private double longitud = 0.0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.golpes_recibidos_mas_informacion);

        ImageView btnVolver = findViewById(R.id.boton_cerrar_btnINF);
        TextView tvTituloDetalle = findViewById(R.id.tvTituloDetalleGolpe);
        TextView tvSubtituloDetalle = findViewById(R.id.tvSubtituloDetalle);
        TextView tvFecha = findViewById(R.id.fecha);
        TextView tvHora = findViewById(R.id.hora);
        TextView tvDescripcion = findViewById(R.id.tvDescripcionDetalle);

        findViewById(R.id.btnCerrarDetalle).setOnClickListener(v -> finish());

        if (btnVolver != null) {
            btnVolver.setOnClickListener(v -> finish());
        }

        if (getIntent() != null) {
            String tipo = getIntent().getStringExtra("tipo");
            String titulo = getIntent().getStringExtra("titulo");
            String fecha = getIntent().getStringExtra("fecha");
            String hora = getIntent().getStringExtra("hora");
            double fuerza = getIntent().getDoubleExtra("fuerza", 0.0);
            double luminosidad = getIntent().getDoubleExtra("luminosidad", 0.0);
            latitud = getIntent().getDoubleExtra("latitud", 0.0);
            longitud = getIntent().getDoubleExtra("longitud", 0.0);

            boolean isApertura = "APERTURA".equalsIgnoreCase(tipo);

            if (tvTituloDetalle != null) {
                tvTituloDetalle.setText(isApertura ? "Detalle de apertura" : "Detalle de golpe");
            }

            if (tvSubtituloDetalle != null) {
                tvSubtituloDetalle.setText(titulo != null ? titulo : (isApertura ? "Posible apertura" : "Golpe detectado"));
            }

            if (tvFecha != null) tvFecha.setText("Fecha: " + (fecha != null ? fecha : "—"));
            if (tvHora != null) tvHora.setText("Hora: " + (hora != null ? hora : "—"));

            if (tvDescripcion != null) {
                if (isApertura) {
                    if (luminosidad > 0) {
                        tvDescripcion.setText("Se registró un posible evento de apertura de la maleta con una luminosidad de " + luminosidad + " lx.");
                    } else {
                        tvDescripcion.setText("Se registró un posible evento de apertura de la maleta.");
                    }
                } else {
                    if (fuerza > 0) {
                        tvDescripcion.setText("Se reportó un impacto de seguridad con una fuerza registrada de " + fuerza + " G.");
                    } else {
                        tvDescripcion.setText("Se reportó un incidente de seguridad en la zona de embarque.");
                    }
                }
            }
        }

        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.mapFragment);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        googleMap.setMapType(GoogleMap.MAP_TYPE_NORMAL);

        LatLng posicionImpacto = new LatLng(latitud, longitud);
        googleMap.addMarker(new MarkerOptions()
                .position(posicionImpacto)
                .title("Ubicación del evento"));

        googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(posicionImpacto, 15f));
    }
}
