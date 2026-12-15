package com.example.aegis;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class CuentaActivity extends AppCompatActivity {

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
        btnCerrarSesion.setOnClickListener(v -> confirmarCerrarSesion());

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
                .setMessage("¿Estás seguro de que quieres cerrar sesión?")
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
