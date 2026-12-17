package com.example.aegis;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.example.aegis.deteccion_golpes.AplicacionRecyclerView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class CuentaActivity extends AppCompatActivity {

    private static final int REQUEST_CODE_UBICACION = 101;
    private static final String TAG = "CuentaActivity";

    // Elementos de mi pantalla
    private TextView tvNombreUsuario;
    private TextView tvCorreoUsuario;

    private Button btnEditarPerfil;
    private Button btnCambiarContrasena;
    private Button btnCerrarSesion;
    private Button btnAcercaDe;

    // Firebase Authentication
    private FirebaseAuth auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cuenta);

        // ========================================
        // BARRA GLOBAL DE NAVEGACION DE AEGIS
        // ========================================

        NavegacionAEGIS.configurar(
                this,
                findViewById(R.id.barraNavegacion),
                NavegacionAEGIS.MI_CUENTA
        );

        // Busco los elementos del XML
        tvNombreUsuario = findViewById(R.id.tvNombreUsuario);
        tvCorreoUsuario = findViewById(R.id.tvCorreoUsuario);

        btnEditarPerfil = findViewById(R.id.btnEditarPerfil);
        btnCambiarContrasena = findViewById(R.id.btnCambiarContrasena);
        btnCerrarSesion = findViewById(R.id.btnCerrarSesion);
        btnAcercaDe = findViewById(R.id.btnAcercaDe);

        // Inicializo Firebase
        auth = FirebaseAuth.getInstance();

        // Solicito los permisos de ubicacion
        // si hay un usuario autenticado
        if (auth.getCurrentUser() != null) {
            comprobarYSolicitarPermisosUbicacion();
        }

        // Cuando pulso Editar perfil
        btnEditarPerfil.setOnClickListener(v -> {
            Intent intent = new Intent(
                    CuentaActivity.this,
                    EditarPerfilActivity.class
            );
            startActivity(intent);
        });

        // Cuando pulso Cambiar contraseña
        btnCambiarContrasena.setOnClickListener(v -> {
            Intent intent = new Intent(
                    CuentaActivity.this,
                    CambiarContrasenaActivity.class
            );
            startActivity(intent);
        });

        // Cuando pulso Cerrar sesion
        btnCerrarSesion.setOnClickListener(
                v -> confirmarCerrarSesion()
        );

        // Cuando pulso Acerca de AEGIS
        btnAcercaDe.setOnClickListener(v -> {
            Intent intent = new Intent(
                    CuentaActivity.this,
                    AcercaDeActivity.class
            );
            startActivity(intent);
        });
    }

    // ========================================
    // ACTUALIZAR LOS DATOS AL VOLVER A MI CUENTA
    // ========================================

    @Override
    protected void onResume() {
        super.onResume();
        mostrarDatosUsuario();
    }

    // ========================================
    // PERMISOS DE UBICACION
    // ========================================

    private void comprobarYSolicitarPermisosUbicacion() {

        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
        ) != PackageManager.PERMISSION_GRANTED

                && ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_COARSE_LOCATION
        ) != PackageManager.PERMISSION_GRANTED) {

            new AlertDialog.Builder(this)
                    .setTitle("Permiso de ubicación")
                    .setMessage(
                            "AEGIS necesita acceder a tu ubicación "
                                    + "para mostrar en el mapa la localización "
                                    + "exacta de los avisos y eventos de "
                                    + "seguridad de tu maleta."
                    )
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

    // ========================================
    // MOSTRAR LOS DATOS DEL USUARIO
    // ========================================

    private void mostrarDatosUsuario() {

        FirebaseUser usuario = auth.getCurrentUser();

        // Si no hay ningun usuario, vuelvo al login
        if (usuario == null) {

            Toast.makeText(
                    this,
                    "Debes iniciar sesión",
                    Toast.LENGTH_SHORT
            ).show();

            volverAlLogin();
            return;
        }

        // Obtengo el nombre y el correo
        String nombre = usuario.getDisplayName();
        String correo = usuario.getEmail();

        // Si no tiene nombre, muestro uno por defecto
        if (nombre == null || nombre.trim().isEmpty()) {
            nombre = "Usuario de AEGIS";
        }

        // Si no tiene correo, muestro un mensaje
        if (correo == null || correo.trim().isEmpty()) {
            correo = "Correo no disponible";
        }

        // Muestro los datos en mi pantalla
        tvNombreUsuario.setText(nombre);
        tvCorreoUsuario.setText(correo);
    }

    // ========================================
    // CONFIRMAR CIERRE DE SESION
    // ========================================

    private void confirmarCerrarSesion() {

        new MaterialAlertDialogBuilder(this)
                .setTitle("Cerrar sesión")
                .setMessage(
                        "¿Estás seguro de que quieres cerrar sesión?"
                )
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Cerrar sesión", (dialog, which) -> {
                    cerrarSesion();
                })
                .show();
    }

    // ========================================
    // CERRAR SESION
    // ========================================

    private void cerrarSesion() {

        // Detengo el servicio de notificaciones
        try {

            Intent serviceIntent = new Intent(
                    this,
                    ServicioNotificacionAegis.class
            );

            stopService(serviceIntent);

        } catch (Exception e) {

            Log.e(
                    TAG,
                    "Error al detener servicio al cerrar sesión",
                    e
            );
        }

        // Limpio la lista global de eventos
        try {

            AplicacionRecyclerView app =
                    (AplicacionRecyclerView) getApplication();

            if (app != null && app.golpes != null) {

                app.golpes.clear();

                if (app.adaptadorGolpes != null) {
                    app.adaptadorGolpes.notifyDataSetChanged();
                }
            }

        } catch (Exception e) {

            Log.e(
                    TAG,
                    "Error al limpiar los eventos de la sesión",
                    e
            );
        }

        // Cierro la sesion actual de Firebase
        auth.signOut();

        Toast.makeText(
                this,
                "Sesión cerrada correctamente",
                Toast.LENGTH_SHORT
        ).show();

        volverAlLogin();
    }

    // ========================================
    // VOLVER AL INICIO DE SESION
    // ========================================

    private void volverAlLogin() {

        Intent intent = new Intent(
                CuentaActivity.this,
                LoginActivity.class
        );

        // Limpio las pantallas anteriores para que
        // no se pueda volver a la cuenta con Atras
        intent.addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);
        finish();
    }
}