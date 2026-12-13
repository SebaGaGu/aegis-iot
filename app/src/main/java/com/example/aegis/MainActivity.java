package com.example.aegis;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.aegis.deteccion_golpes.Deteccion_golpes;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

public class MainActivity extends AppCompatActivity {

    // ========================================
    // ELEMENTOS DE MI PANTALLA DE INICIO
    // ========================================

    private TextView tvSaludo;
    private TextView tvNombreMaletaInicio;
    private TextView tvEstadoMaletaInicio;
    private TextView tvVigilanciaInicio;
    private TextView tvMensajeInicio;

    private Button btnActualizarInicio;
    private Button btnMiMaleta;
    private Button btnHistorial;
    private Button btnMiCuenta;

    // Firebase Authentication y Firestore
    private FirebaseAuth auth;
    private FirebaseFirestore db;

    // Colores que utilizamos en AEGIS
    private final int COLOR_VERDE = Color.parseColor("#35765C");
    private final int COLOR_ROJO = Color.parseColor("#BD4A43");
    private final int COLOR_GRIS = Color.parseColor("#526777");

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Mantengo la configuracion de pantalla completa
        EdgeToEdge.enable(this);

        setContentView(R.layout.activity_main);

        // Ajusto el contenido a las barras del movil
        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main),
                (v, insets) -> {

                    Insets systemBars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                    );

                    v.setPadding(
                            systemBars.left,
                            systemBars.top,
                            systemBars.right,
                            systemBars.bottom
                    );

                    return insets;
                }
        );

        // Relaciono los TextView con el XML
        tvSaludo = findViewById(R.id.tvSaludo);
        tvNombreMaletaInicio = findViewById(R.id.tvNombreMaletaInicio);
        tvEstadoMaletaInicio = findViewById(R.id.tvEstadoMaletaInicio);
        tvVigilanciaInicio = findViewById(R.id.tvVigilanciaInicio);
        tvMensajeInicio = findViewById(R.id.tvMensajeInicio);

        // Relaciono los botones con el XML
        btnActualizarInicio = findViewById(R.id.btnActualizarInicio);
        btnMiMaleta = findViewById(R.id.btnMiMaleta);
        btnHistorial = findViewById(R.id.btnHistorial);
        btnMiCuenta = findViewById(R.id.btnMiCuenta);

        // Inicializo Firebase
        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        // Boton para actualizar el estado de la maleta
        btnActualizarInicio.setOnClickListener(v -> cargarDatosMaleta());

        // Boton para abrir Mi maleta
        btnMiMaleta.setOnClickListener(v -> abrirMiMaleta());

        // Boton para abrir el historial de golpes
        btnHistorial.setOnClickListener(v -> abrirHistorial());

        // Boton para abrir Mi cuenta
        btnMiCuenta.setOnClickListener(v -> abrirMiCuenta());
    }

    // ========================================
    // ACTUALIZAR AL VOLVER A INICIO
    // ========================================

    @Override
    protected void onResume() {
        super.onResume();

        // Actualizo los datos cuando entro o vuelvo a Inicio
        mostrarUsuario();
        cargarDatosMaleta();
    }

    // ========================================
    // MOSTRAR EL USUARIO IDENTIFICADO
    // ========================================

    private void mostrarUsuario() {

        FirebaseUser usuario = auth.getCurrentUser();

        // Si no hay sesion, vuelvo al login
        if (usuario == null) {
            volverAlLogin();
            return;
        }

        // Obtengo el nombre de Firebase Authentication
        String nombre = usuario.getDisplayName();

        if (nombre == null || nombre.trim().isEmpty()) {
            nombre = "usuario";
        }

        tvSaludo.setText("Bienvenido, " + nombre);
    }

    // ========================================
    // CONSULTAR EL ESTADO DE LA MALETA
    // ========================================

    private void cargarDatosMaleta() {

        FirebaseUser usuario = auth.getCurrentUser();

        if (usuario == null) {
            volverAlLogin();
            return;
        }

        // Muestro que estoy consultando Firebase
        btnActualizarInicio.setEnabled(false);

        tvNombreMaletaInicio.setText("Consultando maleta...");
        tvEstadoMaletaInicio.setText("Consultando...");
        tvEstadoMaletaInicio.setTextColor(COLOR_GRIS);

        tvVigilanciaInicio.setText("Consultando...");
        tvVigilanciaInicio.setTextColor(COLOR_GRIS);

        tvMensajeInicio.setText("Obteniendo datos de Firestore...");
        tvMensajeInicio.setTextColor(COLOR_GRIS);

        // Accedo a la coleccion de maletas de este usuario
        db.collection("Usuarios")
                .document(usuario.getUid())
                .collection("Maletas")
                .get()
                .addOnSuccessListener(resultado -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    btnActualizarInicio.setEnabled(true);

                    // Compruebo si el usuario tiene alguna maleta
                    if (resultado.isEmpty()) {

                        tvNombreMaletaInicio.setText("Sin maleta asociada");
                        tvEstadoMaletaInicio.setText("No disponible");
                        tvEstadoMaletaInicio.setTextColor(COLOR_GRIS);

                        tvVigilanciaInicio.setText("No disponible");
                        tvVigilanciaInicio.setTextColor(COLOR_GRIS);

                        tvMensajeInicio.setText(
                                "No se ha encontrado ninguna maleta para esta cuenta."
                        );

                        return;
                    }

                    // Si tiene varias maletas, debe seleccionar una
                    // desde la pantalla Mi maleta
                    if (resultado.size() > 1) {

                        tvNombreMaletaInicio.setText("Varias maletas asociadas");
                        tvEstadoMaletaInicio.setText("Sin seleccionar");
                        tvEstadoMaletaInicio.setTextColor(COLOR_GRIS);

                        tvVigilanciaInicio.setText("Sin seleccionar");
                        tvVigilanciaInicio.setTextColor(COLOR_GRIS);

                        tvMensajeInicio.setText(
                                "Tienes varias maletas. Entra en Mi maleta "
                                        + "para seleccionar y consultar una."
                        );

                        return;
                    }

                    // Si solo tiene una maleta, muestro su resumen
                    DocumentSnapshot maleta =
                            resultado.getDocuments().get(0);

                    mostrarEstadoMaleta(maleta);

                })
                .addOnFailureListener(error -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    btnActualizarInicio.setEnabled(true);

                    // Informo si no puedo obtener los datos
                    tvNombreMaletaInicio.setText("Mi maleta AEGIS");

                    tvEstadoMaletaInicio.setText("Estado no disponible");
                    tvEstadoMaletaInicio.setTextColor(COLOR_GRIS);

                    tvVigilanciaInicio.setText("No disponible");
                    tvVigilanciaInicio.setTextColor(COLOR_GRIS);

                    tvMensajeInicio.setText(
                            "Error al consultar Firestore. "
                                    + "Comprueba Internet y los permisos."
                    );
                    tvMensajeInicio.setTextColor(COLOR_ROJO);
                });
    }

    // ========================================
    // MOSTRAR EL RESUMEN DE LA MALETA
    // ========================================

    private void mostrarEstadoMaleta(DocumentSnapshot maleta) {

        // Obtengo el nombre de la maleta
        String nombre = maleta.getString("nombre");

        if (nombre == null || nombre.trim().isEmpty()) {
            nombre = "Mi maleta AEGIS";
        }

        tvNombreMaletaInicio.setText(nombre);

        // Leo los estados guardados en Firestore
        Boolean conectada = maleta.getBoolean("maleta_conectada");
        Boolean vigilancia = maleta.getBoolean("vigilancia_activada");

        // Muestro el estado de conexion
        if (conectada == null) {

            tvEstadoMaletaInicio.setText("Estado no definido");
            tvEstadoMaletaInicio.setTextColor(COLOR_GRIS);

        } else if (conectada) {

            tvEstadoMaletaInicio.setText("Conectada (según Firestore)");
            tvEstadoMaletaInicio.setTextColor(COLOR_VERDE);

        } else {

            tvEstadoMaletaInicio.setText("Sin conectar");
            tvEstadoMaletaInicio.setTextColor(COLOR_GRIS);
        }

        // Muestro el estado de vigilancia
        if (vigilancia == null) {

            tvVigilanciaInicio.setText("Estado no definido");
            tvVigilanciaInicio.setTextColor(COLOR_GRIS);

        } else if (vigilancia) {

            tvVigilanciaInicio.setText("Vigilancia activada");
            tvVigilanciaInicio.setTextColor(COLOR_VERDE);

        } else {

            tvVigilanciaInicio.setText("Vigilancia desactivada");
            tvVigilanciaInicio.setTextColor(COLOR_ROJO);
        }

        // Aclaro que la informacion procede de Firebase
        tvMensajeInicio.setText(
                "Datos obtenidos de Firestore. "
                        + "No se comprueba la conexión física en tiempo real."
        );
        tvMensajeInicio.setTextColor(COLOR_GRIS);
    }

    // ========================================
    // ABRIR LA PANTALLA MI MALETA
    // ========================================

    private void abrirMiMaleta() {

        Intent intent = new Intent(
                MainActivity.this,
                MiMaletaActivity.class
        );

        startActivity(intent);
    }

    // ========================================
    // ABRIR EL HISTORIAL DE GOLPES
    // ========================================

    private void abrirHistorial() {

        Intent intent = new Intent(
                MainActivity.this,
                Deteccion_golpes.class
        );

        startActivity(intent);
    }

    // ========================================
    // ABRIR MI CUENTA
    // ========================================

    private void abrirMiCuenta() {

        Intent intent = new Intent(
                MainActivity.this,
                CuentaActivity.class
        );

        startActivity(intent);
    }

    // ========================================
    // VOLVER AL LOGIN SI NO HAY SESION
    // ========================================

    private void volverAlLogin() {

        Toast.makeText(
                this,
                "Debes iniciar sesión",
                Toast.LENGTH_SHORT
        ).show();

        Intent intent = new Intent(
                MainActivity.this,
                LoginActivity.class
        );

        // Evito volver a Inicio sin iniciar sesion
        intent.addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);
        finish();
    }
}
