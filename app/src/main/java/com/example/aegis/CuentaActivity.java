package com.example.aegis;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.example.aegis.deteccion_golpes.Deteccion_golpes;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

public class CuentaActivity extends AppCompatActivity {

    private static final int REQUEST_CODE_UBICACION = 101;

    // Elementos de mi pantalla
    private TextView tvNombreUsuario;
    private TextView tvCorreoUsuario;
    private TextView tvEstadoConexion;
    private ImageView ivEstadoConexion;
    private MaterialCardView cardEstadoConexion;

    private Button btnConectarMaleta;
    private Button btnCerrarSesion;
    private Button btnGolpes;
    private Button btnAcercaDe;

    // Firebase Authentication y Firestore
    private FirebaseAuth auth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cuenta);

        // ========================================
        // BARRA GLOBAL DE NAVEGACION DE AEGIS
        // ========================================

        // Utilizo la misma barra inferior que
        // tenemos en Inicio y Mi maleta.
        // Marco Mi cuenta como pantalla seleccionada.
        NavegacionAEGIS.configurar(
                this,
                findViewById(R.id.barraNavegacion),
                NavegacionAEGIS.MI_CUENTA
        );

        // Busco los elementos que he creado en el XML
        tvNombreUsuario = findViewById(R.id.tvNombreUsuario);
        tvCorreoUsuario = findViewById(R.id.tvCorreoUsuario);
        tvEstadoConexion = findViewById(R.id.tvEstadoConexion);
        ivEstadoConexion = findViewById(R.id.ivEstadoConexion);
        cardEstadoConexion = findViewById(R.id.cardEstadoConexion);

        btnConectarMaleta = findViewById(R.id.btnConectarMaleta);
        btnCerrarSesion = findViewById(R.id.btnCerrarSesion);
        btnGolpes = findViewById(R.id.golpes);
        btnAcercaDe = findViewById(R.id.btnAcercaDe);

        // Inicializo Firebase
        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        // Muestro los datos del usuario que ha iniciado sesion
        mostrarDatosUsuario();

        // Tras iniciar sesión, solicitar permisos de ubicación mediante un popup
        comprobarYSolicitarPermisosUbicacion();

        // Cuando pulso conectar maleta -> Abrir la pantalla de vinculacion
        btnConectarMaleta.setOnClickListener(v -> conectarMaleta());

        // Cuando pulso cerrar sesion
        btnCerrarSesion.setOnClickListener(v -> cerrarSesion());

        // Cuando pulso Historial Detecciones
        btnGolpes.setOnClickListener(v -> onClickDeteccionHistorial());

        // Cuando pulso Acerca de AEGIS
        btnAcercaDe.setOnClickListener(v -> {
            Intent intent = new Intent(
                    CuentaActivity.this,
                    AcercaDeActivity.class
            );
            startActivity(intent);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Comprobar si el usuario tiene una maleta conectada para reflejarlo en pantalla
        comprobarEstadoMaleta();
    }

    private void comprobarYSolicitarPermisosUbicacion() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED
                && ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {

            new AlertDialog.Builder(this)
                    .setTitle("Permiso de ubicación")
                    .setMessage("AEGIS necesita acceder a tu ubicación para mostrar en el mapa la localización exacta de los avisos y eventos de seguridad de tu maleta.")
                    .setPositiveButton("Permitir", (dialog, which) -> {
                        ActivityCompat.requestPermissions(
                                CuentaActivity.this,
                                new String[]{
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                },
                                REQUEST_CODE_UBICACION
                        );
                    })
                    .setNegativeButton("Ahora no", null)
                    .show();
        }
    }

    // =========================================
    // MOSTRAR LOS DATOS DEL USUARIO
    // =========================================

    private void mostrarDatosUsuario() {
        FirebaseUser usuario = auth.getCurrentUser();

        if (usuario == null) {
            Toast.makeText(
                    this,
                    "Debes iniciar sesión",
                    Toast.LENGTH_SHORT
            ).show();

            volverAlLogin();
            return;
        }

        String nombre = usuario.getDisplayName();
        String correo = usuario.getEmail();

        if (nombre == null || nombre.trim().isEmpty()) {
            nombre = "Usuario de AEGIS";
        }

        if (correo == null || correo.trim().isEmpty()) {
            correo = "Correo no disponible";
        }

        tvNombreUsuario.setText(nombre);
        tvCorreoUsuario.setText(correo);
    }

    // =========================================
    // COMPROBAR SI LA MALETA ESTÁ CONECTADA
    // =========================================

    private void comprobarEstadoMaleta() {
        FirebaseUser usuario = auth.getCurrentUser();
        if (usuario == null) return;

        String uid = usuario.getUid();

        // Ruta: Usuarios / {uid} / Maletas
        db.collection("Usuarios")
                .document(uid)
                .collection("Maletas")
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful() && task.getResult() != null && !task.getResult().isEmpty()) {
                        boolean maletaConectada = false;
                        String nombreMaleta = "";

                        for (DocumentSnapshot doc : task.getResult().getDocuments()) {
                            Boolean conectada = doc.getBoolean("maleta_conectada");
                            if (conectada != null && conectada) {
                                maletaConectada = true;
                                nombreMaleta = doc.getString("nombre");
                                if (nombreMaleta == null || nombreMaleta.isEmpty()) {
                                    nombreMaleta = "Maleta conectada";
                                }
                                break;
                            }
                        }

                        if (maletaConectada) {
                            tvEstadoConexion.setText("Conectada: " + nombreMaleta);
                            tvEstadoConexion.setTextColor(ContextCompat.getColor(this, R.color.aegis_verde));

                            if (cardEstadoConexion != null) {
                                cardEstadoConexion.setCardBackgroundColor(ContextCompat.getColor(this, R.color.aegis_fondo_conectado));
                            }

                            if (ivEstadoConexion != null) {
                                ivEstadoConexion.setImageResource(R.drawable.ic_vincular);
                                ivEstadoConexion.setColorFilter(ContextCompat.getColor(this, R.color.aegis_verde));
                            }
                        } else {
                            mostrarSinConectar();
                        }
                    } else {
                        mostrarSinConectar();
                    }
                });
    }

    private void mostrarSinConectar() {
        tvEstadoConexion.setText("Sin conectar");
        tvEstadoConexion.setTextColor(ContextCompat.getColor(this, R.color.aegis_texto_secundario));

        if (cardEstadoConexion != null) {
            cardEstadoConexion.setCardBackgroundColor(ContextCompat.getColor(this, R.color.aegis_fondo_desconectado));
        }

        if (ivEstadoConexion != null) {
            ivEstadoConexion.setImageResource(R.drawable.ic_informacion);
            ivEstadoConexion.setColorFilter(ContextCompat.getColor(this, R.color.aegis_texto_secundario));
        }
    }

    // =========================================
    // CONECTAR LA MALETA
    // =========================================

    private void conectarMaleta() {
        Intent intent = new Intent(
                CuentaActivity.this,
                ConexionMaletaActivity.class
        );
        startActivity(intent);
    }

    // =========================================
    // CERRAR SESION
    // =========================================

    private void cerrarSesion() {
        // Detener el servicio de notificaciones al cerrar sesión
        try {
            Intent serviceIntent = new Intent(this, ServicioNotificacionAegis.class);
            stopService(serviceIntent);
        } catch (Exception e) {
            Log.e("CuentaActivity", "Error al detener servicio al cerrar sesión", e);
        }

        // Limpiar la lista global de eventos del objeto Application
        try {
            com.example.aegis.deteccion_golpes.AplicacionRecyclerView app = (com.example.aegis.deteccion_golpes.AplicacionRecyclerView) getApplication();
            if (app != null && app.golpes != null) {
                app.golpes.clear();
                if (app.adaptadorGolpes != null) {
                    app.adaptadorGolpes.notifyDataSetChanged();
                }
            }
        } catch (Exception ignored) {
        }

        auth.signOut();

        Toast.makeText(
                this,
                "Sesión cerrada correctamente",
                Toast.LENGTH_SHORT
        ).show();

        volverAlLogin();
    }

    // =========================================
    // VOLVER AL INICIO DE SESION
    // =========================================

    private void volverAlLogin() {
        Intent intent = new Intent(
                CuentaActivity.this,
                LoginActivity.class
        );

        intent.addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);
        finish();
    }

    public void onClickDeteccionHistorial() {
        Intent intent = new Intent(this, Deteccion_golpes.class);
        startActivity(intent);
    }
}
