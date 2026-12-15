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
import com.google.firebase.storage.FirebaseStorage;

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

            Log.d(TAG, "Intent recibido - tipo: " + tipo + ", fotoUrl: " + fotoUrl);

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

            // Cargar foto utilizando el SDK oficial de Firebase Storage si hay URL de foto disponible
            if (fotoUrl != null && !fotoUrl.trim().isEmpty()) {
                if (tvTituloFotoApertura != null) tvTituloFotoApertura.setVisibility(View.VISIBLE);
                if (cardFotoApertura != null) cardFotoApertura.setVisibility(View.VISIBLE);
                cargarFotoStorage(fotoUrl, ivFotoApertura);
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

    private void cargarFotoStorage(String urlStr, ImageView imageView) {
        if (imageView == null) return;

        imageView.setImageDrawable(null);
        Log.d(TAG, "Cargando foto desde Storage con SDK: " + urlStr);

        // FirebaseStorage.getReferenceFromUrl soporta tanto URLs HTTPS de descarga como URIs gs://
        FirebaseStorage.getInstance().getReferenceFromUrl(urlStr)
                .getBytes(10 * 1024 * 1024) // 10 MB max
                .addOnSuccessListener(bytes -> {
                    Bitmap bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                    if (bitmap != null) {
                        imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
                        imageView.setPadding(0, 0, 0, 0);
                        imageView.setImageBitmap(bitmap);
                        Log.d(TAG, "Foto de apertura cargada con éxito mediante Firebase Storage SDK");
                    } else {
                        Log.w(TAG, "El array de bytes descargado no se pudo decodificar a Bitmap");
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error al descargar la foto con Firebase Storage SDK. Revisa las reglas de Storage o la URL.", e);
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
