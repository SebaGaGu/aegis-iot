package com.example.aegis.deteccion_golpes;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.aegis.MainActivity;
import com.example.aegis.R;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.storage.FirebaseStorage;

import java.io.ByteArrayOutputStream;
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
        View btnCerrar = findViewById(R.id.btnCerrarDetalle);

        if (btnCerrar != null) {
            btnCerrar.setOnClickListener(v -> navegarAPaginaPrincipal());
        }

        if (btnVolver != null) {
            btnVolver.setOnClickListener(v -> navegarAPaginaPrincipal());
        }

        // Manejar botón físico o gesto de volver de Android
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                navegarAPaginaPrincipal();
            }
        });

        if (getIntent() != null) {
            String tipo = getIntent().getStringExtra("tipo");
            String titulo = getIntent().getStringExtra("titulo");
            String fecha = getIntent().getStringExtra("fecha");
            String hora = getIntent().getStringExtra("hora");
            String fotoUrl = getIntent().getStringExtra("fotoUrl");
            String idMaleta = getIntent().getStringExtra("idMaleta");
            String idDocumento = getIntent().getStringExtra("idDocumento");

            if ((fotoUrl == null || fotoUrl.trim().isEmpty()) && getIntent().getExtras() != null) {
                Object fotoObj = getIntent().getExtras().get("fotoUrl");
                if (fotoObj != null) {
                    fotoUrl = String.valueOf(fotoObj).trim();
                }
            }

            if (getIntent().getExtras() != null) {
                latitud = parsearDoble(getIntent().getExtras().get("latitud"));
                longitud = parsearDoble(getIntent().getExtras().get("longitud"));
            }

            double fuerza = parsearDoble(getIntent().getExtras() != null ? getIntent().getExtras().get("fuerza") : 0.0);
            double luminosidad = parsearDoble(getIntent().getExtras() != null ? getIntent().getExtras().get("luminosidad") : 0.0);

            Log.d(TAG, "Intent recibido - tipo: " + tipo + ", fotoUrl: " + fotoUrl + ", lat: " + latitud + ", lng: " + longitud);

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

            // Cargar foto si hay URL disponible en el Intent o consultar Firestore en tiempo real si falta la foto
            if (fotoUrl != null && !fotoUrl.trim().isEmpty() && !"null".equalsIgnoreCase(fotoUrl.trim())) {
                if (tvTituloFotoApertura != null) tvTituloFotoApertura.setVisibility(View.VISIBLE);
                if (cardFotoApertura != null) cardFotoApertura.setVisibility(View.VISIBLE);
                cargarFotoStorage(fotoUrl, ivFotoApertura);
            } else if (isApertura && idMaleta != null && idDocumento != null && !idMaleta.trim().isEmpty() && !idDocumento.trim().isEmpty()) {
                consultarFotoAperturaFirestore(idMaleta, idDocumento, tvTituloFotoApertura, cardFotoApertura, ivFotoApertura);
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

    private void consultarFotoAperturaFirestore(String idMaleta, String idDocumento, TextView tvTitulo, View cardView, ImageView imageView) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;
        String uid = user.getUid();

        FirebaseFirestore.getInstance().collection("Usuarios")
                .document(uid)
                .collection("Maletas")
                .document(idMaleta)
                .collection("Sensores")
                .document("Sensor_Luz")
                .collection("Historial_aperturas")
                .document(idDocumento)
                .addSnapshotListener((doc, error) -> {
                    if (doc != null && doc.exists()) {
                        String fotoUrl = obtenerFotoUrlManualmente(doc);
                        if (fotoUrl != null && !fotoUrl.trim().isEmpty() && !"null".equalsIgnoreCase(fotoUrl.trim())) {
                            if (tvTitulo != null) tvTitulo.setVisibility(View.VISIBLE);
                            if (cardView != null) cardView.setVisibility(View.VISIBLE);
                            cargarFotoStorage(fotoUrl, imageView);
                        }
                    }
                });
    }

    private String obtenerFotoUrlManualmente(DocumentSnapshot doc) {
        if (doc == null) return "";
        String[] campos = {"imagen_url", "apertura_foto", "apertura_recibida_foto_url", "foto", "url", "imagen", "foto_url"};
        for (String campo : campos) {
            Object valObj = doc.get(campo);
            if (valObj != null) {
                String val = String.valueOf(valObj).trim();
                if (!val.isEmpty() && !"null".equalsIgnoreCase(val)) {
                    return val;
                }
            }
        }
        return "";
    }

    private void navegarAPaginaPrincipal() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private double parsearDoble(Object obj) {
        if (obj instanceof Number) {
            return ((Number) obj).doubleValue();
        } else if (obj instanceof String) {
            try {
                return Double.parseDouble((String) obj);
            } catch (Exception ignored) {
            }
        }
        return 0.0;
    }

    private void cargarFotoStorage(String urlStr, ImageView imageView) {
        if (imageView == null || urlStr == null || urlStr.trim().isEmpty()) return;

        imageView.setImageDrawable(null);
        Log.d(TAG, "Cargando foto desde Storage: " + urlStr);

        Executors.newSingleThreadExecutor().execute(() -> {
            Bitmap bitmap = null;
            try {
                if (urlStr.startsWith("http://") || urlStr.startsWith("https://")) {
                    bitmap = descargarBitmapSeguro(urlStr);
                }
            } catch (Exception e) {
                Log.e(TAG, "Error descargando foto vía HTTP", e);
            }

            if (bitmap != null) {
                final Bitmap finalBitmap = bitmap;
                runOnUiThread(() -> {
                    imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
                    imageView.setPadding(0, 0, 0, 0);
                    imageView.setImageBitmap(finalBitmap);
                    Log.d(TAG, "Foto de apertura cargada con éxito en ImageView");
                });
            } else {
                // Fallback con el SDK de Firebase Storage
                cargarConStorageSDK(urlStr, imageView);
            }
        });
    }

    private Bitmap descargarBitmapSeguro(String urlStr) {
        try {
            URL url = new URL(urlStr);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setInstanceFollowRedirects(true);
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(15000);
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)");
            conn.connect();

            int code = conn.getResponseCode();
            if (code == HttpURLConnection.HTTP_MOVED_PERM || code == HttpURLConnection.HTTP_MOVED_TEMP || code == 307 || code == 308) {
                String nuevaUrl = conn.getHeaderField("Location");
                if (nuevaUrl != null && !nuevaUrl.isEmpty()) {
                    return descargarBitmapSeguro(nuevaUrl);
                }
            }

            if (code == HttpURLConnection.HTTP_OK) {
                InputStream input = conn.getInputStream();
                ByteArrayOutputStream buffer = new ByteArrayOutputStream();
                int nRead;
                byte[] data = new byte[16384];
                while ((nRead = input.read(data, 0, data.length)) != -1) {
                    buffer.write(data, 0, nRead);
                }
                buffer.flush();
                byte[] bytes = buffer.toByteArray();
                return BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
            }
        } catch (Exception e) {
            Log.e(TAG, "Excepción descargando bitmap seguro: " + e.getMessage());
        }
        return null;
    }

    private void cargarConStorageSDK(String urlStr, ImageView imageView) {
        try {
            FirebaseStorage.getInstance().getReferenceFromUrl(urlStr)
                    .getBytes(10 * 1024 * 1024)
                    .addOnSuccessListener(bytes -> {
                        Bitmap bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                        if (bitmap != null) {
                            runOnUiThread(() -> {
                                imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
                                imageView.setPadding(0, 0, 0, 0);
                                imageView.setImageBitmap(bitmap);
                                Log.d(TAG, "Foto cargada con éxito mediante SDK de Firebase Storage");
                            });
                        }
                    })
                    .addOnFailureListener(e -> Log.e(TAG, "Error descargando foto con SDK", e));
        } catch (Exception e) {
            Log.e(TAG, "Exception en cargarConStorageSDK", e);
        }
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        googleMap.setMapType(GoogleMap.MAP_TYPE_NORMAL);

        if (latitud == 0.0 && longitud == 0.0) {
            latitud = 38.9337341;
            longitud = -0.1665536;
        }

        LatLng posicionImpacto = new LatLng(latitud, longitud);
        googleMap.clear();
        googleMap.addMarker(new MarkerOptions()
                .position(posicionImpacto)
                .title("Ubicación del evento"));

        googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(posicionImpacto, 15f));
    }
}
