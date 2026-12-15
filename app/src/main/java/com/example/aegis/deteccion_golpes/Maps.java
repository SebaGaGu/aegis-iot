package com.example.aegis.deteccion_golpes;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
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

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.Executors;

public class Maps extends AppCompatActivity implements OnMapReadyCallback {

    private static final String TAG = "MapsActivity";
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

        TextView tvTituloFotoApertura = findViewById(R.id.tvTituloFotoApertura);
        View cardFotoApertura = findViewById(R.id.cardFotoApertura);
        ImageView ivFotoApertura = findViewById(R.id.ivFotoApertura);

        findViewById(R.id.btnCerrarDetalle).setOnClickListener(v -> finish());

        if (btnVolver != null) {
            btnVolver.setOnClickListener(v -> finish());
        }

        if (getIntent() != null) {
            String tipo = getIntent().getStringExtra("tipo");
            String titulo = getIntent().getStringExtra("titulo");
            String fecha = getIntent().getStringExtra("fecha");
            String hora = getIntent().getStringExtra("hora");
            String fotoUrl = getIntent().getStringExtra("fotoUrl");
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

            // Si es una apertura y se tiene la URL de la foto en Firebase Storage
            if (isApertura && fotoUrl != null && !fotoUrl.trim().isEmpty()) {
                if (tvTituloFotoApertura != null) tvTituloFotoApertura.setVisibility(View.VISIBLE);
                if (cardFotoApertura != null) cardFotoApertura.setVisibility(View.VISIBLE);
                cargarFotoStorage(fotoUrl, ivFotoApertura, cardFotoApertura, tvTituloFotoApertura);
            } else {
                if (tvTituloFotoApertura != null) tvTituloFotoApertura.setVisibility(View.GONE);
                if (cardFotoApertura != null) cardFotoApertura.setVisibility(View.GONE);
            }
        }

        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.mapFragment);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }
    }

    private void cargarFotoStorage(String urlStr, ImageView imageView, View containerCard, TextView titleView) {
        if (imageView == null) return;

        Executors.newSingleThreadExecutor().execute(() -> {
            try {
                URL url = new URL(urlStr);
                HttpURLConnection connection = (HttpURLConnection) url.openConnection();
                connection.setDoInput(true);
                connection.connect();
                InputStream input = connection.getInputStream();
                Bitmap bitmap = BitmapFactory.decodeStream(input);

                imageView.post(() -> {
                    if (bitmap != null) {
                        imageView.setImageBitmap(bitmap);
                    } else {
                        if (containerCard != null) containerCard.setVisibility(View.GONE);
                        if (titleView != null) titleView.setVisibility(View.GONE);
                    }
                });
            } catch (Exception e) {
                Log.e(TAG, "Error al cargar la foto de apertura desde Storage", e);
                imageView.post(() -> {
                    if (containerCard != null) containerCard.setVisibility(View.GONE);
                    if (titleView != null) titleView.setVisibility(View.GONE);
                });
            }
        });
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
