package com.example.aegis;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.aegis.deteccion_golpes.Deteccion_golpes;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class CuentaActivity extends AppCompatActivity {

    // Elementos de la pantalla
    private TextView tvNombreUsuario;
    private TextView tvCorreoUsuario;
    private TextView tvEstadoConexion;

    private Button btnConectarMaleta;
    private Button btnCerrarSesion;
    private Button btnGolpes;

    // Firebase Authentication
    private FirebaseAuth auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cuenta);

        // Relaciono los elementos con el XML
        tvNombreUsuario = findViewById(R.id.tvNombreUsuario);
        tvCorreoUsuario = findViewById(R.id.tvCorreoUsuario);
        tvEstadoConexion = findViewById(R.id.tvEstadoConexion);

        btnConectarMaleta = findViewById(R.id.btnConectarMaleta);
        btnCerrarSesion = findViewById(R.id.btnCerrarSesion);
        btnGolpes = findViewById(R.id.golpes);

        // Inicializo Firebase
        auth = FirebaseAuth.getInstance();

        // Muestro los datos del usuario
        mostrarDatosUsuario();

        // Cambio el texto del boton para que sea mas claro
        btnConectarMaleta.setText("Ver mi maleta");

        // Abro la pantalla con los estados de la maleta
        btnConectarMaleta.setOnClickListener(v -> abrirMiMaleta());

        // Cierro la sesion
        btnCerrarSesion.setOnClickListener(v -> cerrarSesion());

        // Abro el historial de golpes
        btnGolpes.setOnClickListener(v -> abrirHistorialGolpes());
    }

    // ========================================
    // MOSTRAR DATOS DEL USUARIO
    // ========================================

    private void mostrarDatosUsuario() {

        FirebaseUser usuario = auth.getCurrentUser();

        // Compruebo si hay un usuario identificado
        if (usuario == null) {
            Toast.makeText(this,
                    "Debes iniciar sesión",
                    Toast.LENGTH_SHORT).show();

            volverAlLogin();
            return;
        }

        // Obtengo su nombre y correo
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

        // El estado real se consulta en MiMaletaActivity
        tvEstadoConexion.setText("Consultar en Mi maleta");
    }

    // ========================================
    // ABRIR MI MALETA
    // ========================================

    private void abrirMiMaleta() {

        // Abro la pantalla donde consultare Firestore
        Intent intent = new Intent(
                CuentaActivity.this,
                MiMaletaActivity.class
        );

        startActivity(intent);
    }

    // ========================================
    // ABRIR HISTORIAL DE GOLPES
    // ========================================

    private void abrirHistorialGolpes() {

        Intent intent = new Intent(
                CuentaActivity.this,
                Deteccion_golpes.class
        );

        startActivity(intent);
    }

    // ========================================
    // CERRAR SESION
    // ========================================

    private void cerrarSesion() {

        auth.signOut();

        Toast.makeText(this,
                "Sesión cerrada correctamente",
                Toast.LENGTH_SHORT).show();

        volverAlLogin();
    }

    // ========================================
    // VOLVER AL LOGIN
    // ========================================

    private void volverAlLogin() {

        Intent intent = new Intent(
                CuentaActivity.this,
                LoginActivity.class
        );

        // Evito volver a la cuenta con el boton Atras
        intent.addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);
        finish();
    }
}
