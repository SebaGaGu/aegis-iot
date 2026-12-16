package com.example.aegis;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;

import com.example.aegis.deteccion_golpes.Deteccion_golpes;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FieldPath;

import java.util.List;

public class MiMaletaActivity extends AppCompatActivity {

    // ========================================
    // ELEMENTOS DE MI PANTALLA
    // ========================================

    private TextView tvNombreMaleta;
    private TextView tvEstadoMaleta;
    private TextView tvEstadoVigilancia;
    private TextView tvMensajeMaleta;

    // Elementos de la seccion de alertas
    private TextView tvEstadoAlertas;
    private TextView tvDetalleAlertas;

    private SwitchCompat switchVigilancia;

    private Button btnActualizarMaleta;
    private Button btnVerHistorialGolpes;

    // Firebase Authentication y Firestore
    private FirebaseAuth auth;
    private FirebaseFirestore db;

    // Guardo el ID de la maleta seleccionada
    private String idMaletaSeleccionada = null;

    // Colores oficiales de AEGIS
    private final int COLOR_VERDE = Color.parseColor("#35765C");
    private final int COLOR_ROJO = Color.parseColor("#BD4A43");
    private final int COLOR_GRIS = Color.parseColor("#526777");

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        // Cargo el diseño de la pantalla Mi maleta
        setContentView(R.layout.activity_mi_maleta);

        // ========================================
        // RECIBIR LA MALETA SELECCIONADA EN INICIO
        // ========================================

        // Cuando pulso una tarjeta del RecyclerView,
        // Inicio me envia el ID de esa maleta.
        // Lo guardo para consultar sus datos.

        idMaletaSeleccionada = getIntent().getStringExtra(
                "idMaletaSeleccionada"
        );

        // ========================================
        // BARRA GLOBAL DE NAVEGACION DE AEGIS
        // ========================================

        // Utilizo la misma barra que ya tenemos
        // en Inicio, desarrollada durante la T17.
        // Marco Mi maleta como pantalla seleccionada.
        NavegacionAEGIS.configurar(
                this,
                findViewById(R.id.barraNavegacion),
                NavegacionAEGIS.MI_MALETA
        );


        // Relaciono los elementos con el XML
        tvNombreMaleta = findViewById(R.id.tvNombreMaleta);
        tvEstadoMaleta = findViewById(R.id.tvEstadoMaleta);
        tvEstadoVigilancia = findViewById(R.id.tvEstadoVigilancia);
        tvMensajeMaleta = findViewById(R.id.tvMensajeMaleta);

        // Elementos de las alertas
        tvEstadoAlertas = findViewById(R.id.tvEstadoAlertas);
        tvDetalleAlertas = findViewById(R.id.tvDetalleAlertas);

        switchVigilancia = findViewById(R.id.switchVigilancia);

        btnActualizarMaleta = findViewById(R.id.btnActualizarMaleta);
        btnVerHistorialGolpes = findViewById(R.id.btnVerHistorialGolpes);

        // Inicializo Firebase
        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        // Dejo el interruptor en modo solo lectura
        // porque aun no controlamos la vigilancia fisica
        switchVigilancia.setEnabled(false);

        // Boton para consultar de nuevo los datos
        btnActualizarMaleta.setOnClickListener(v -> cargarMaletas());

        // Boton para abrir el historial de golpes
        btnVerHistorialGolpes.setOnClickListener(v -> abrirHistorialGolpes());

        // Cargo la informacion al entrar en la pantalla
        cargarMaletas();
    }

    // ========================================
    // CONSULTAR LAS MALETAS EN FIRESTORE
    // ========================================

    private void cargarMaletas() {

        FirebaseUser usuario = auth.getCurrentUser();

        // Compruebo si el usuario ha iniciado sesion
        if (usuario == null) {

            Toast.makeText(
                    this,
                    "Debes iniciar sesión",
                    Toast.LENGTH_SHORT
            ).show();

            Intent intent = new Intent(
                    this,
                    LoginActivity.class
            );

            intent.addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK |
                            Intent.FLAG_ACTIVITY_CLEAR_TASK
            );

            startActivity(intent);
            finish();
            return;
        }

        // Muestro que los datos se estan consultando
        btnActualizarMaleta.setEnabled(false);

        tvEstadoMaleta.setText("Consultando...");
        tvEstadoMaleta.setTextColor(COLOR_GRIS);

        tvEstadoVigilancia.setText("Consultando...");

        tvEstadoAlertas.setText("Consultando alertas...");
        tvEstadoAlertas.setTextColor(COLOR_GRIS);

        tvDetalleAlertas.setText(
                "Comprobando la configuración de vigilancia."
        );

        tvMensajeMaleta.setText("");

        switchVigilancia.setChecked(false);

        // Consulto las maletas del usuario identificado
        // Consulto las maletas del usuario identificado
        db.collection("Usuarios")
                .document(usuario.getUid())
                .collection("Maletas")
                .whereNotEqualTo(
                        FieldPath.documentId(),
                        GestionUsuarioFirestore.DOCUMENTO_INICIAL
                )
                .get()
                .addOnSuccessListener(resultado -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    btnActualizarMaleta.setEnabled(true);

                    // Compruebo si tiene alguna maleta
                    if (resultado.isEmpty()) {

                        idMaletaSeleccionada = null;

                        tvNombreMaleta.setText("Sin maleta");
                        tvEstadoMaleta.setText("Sin conectar");
                        tvEstadoMaleta.setTextColor(COLOR_GRIS);

                        tvEstadoVigilancia.setText("No disponible");
                        switchVigilancia.setChecked(false);

                        tvEstadoAlertas.setText("Sin información");
                        tvEstadoAlertas.setTextColor(COLOR_GRIS);

                        tvDetalleAlertas.setText(
                                "No hay ninguna maleta asociada a esta cuenta."
                        );

                        tvMensajeMaleta.setText(
                                "No se ha encontrado ninguna maleta en Firestore."
                        );
                        tvMensajeMaleta.setTextColor(COLOR_ROJO);

                        return;
                    }

                    List<DocumentSnapshot> maletas =
                            resultado.getDocuments();

                    // Si tiene una sola maleta, muestro sus datos
                    if (maletas.size() == 1) {
                        mostrarDatosMaleta(maletas.get(0));
                        return;
                    }

                    // Mantengo la maleta seleccionada anteriormente
                    if (idMaletaSeleccionada != null) {

                        for (DocumentSnapshot maleta : maletas) {

                            if (maleta.getId().equals(idMaletaSeleccionada)) {
                                mostrarDatosMaleta(maleta);
                                return;
                            }
                        }
                    }

                    // Si tiene varias maletas, dejo elegir una
                    seleccionarMaleta(maletas);

                })
                .addOnFailureListener(error -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    btnActualizarMaleta.setEnabled(true);

                    tvNombreMaleta.setText("Mi maleta AEGIS");

                    tvEstadoMaleta.setText("Estado no disponible");
                    tvEstadoMaleta.setTextColor(COLOR_GRIS);

                    tvEstadoVigilancia.setText("No disponible");
                    switchVigilancia.setChecked(false);

                    tvEstadoAlertas.setText("Error de consulta");
                    tvEstadoAlertas.setTextColor(COLOR_ROJO);

                    tvDetalleAlertas.setText(
                            "No se ha podido consultar el estado de las alertas."
                    );

                    tvMensajeMaleta.setText(
                            "Error al consultar Firestore. "
                                    + "Comprueba Internet y los permisos."
                    );
                    tvMensajeMaleta.setTextColor(COLOR_ROJO);
                });
    }

    // ========================================
    // SELECCIONAR UNA MALETA
    // ========================================

    private void seleccionarMaleta(List<DocumentSnapshot> maletas) {

        String[] opciones = new String[maletas.size()];

        // Obtengo el nombre de cada maleta
        for (int i = 0; i < maletas.size(); i++) {

            String nombre = maletas.get(i).getString("nombre");

            if (nombre == null || nombre.trim().isEmpty()) {
                nombre = "Maleta " + (i + 1);
            }

            opciones[i] = nombre;
        }

        // Muestro las maletas disponibles
        new AlertDialog.Builder(this)
                .setTitle("Selecciona tu maleta")
                .setItems(opciones, (dialog, posicion) -> {
                    mostrarDatosMaleta(maletas.get(posicion));
                })
                .setNegativeButton("Cancelar", (dialog, which) -> {

                    tvEstadoMaleta.setText("Sin seleccionar");
                    tvEstadoMaleta.setTextColor(COLOR_GRIS);

                    tvEstadoVigilancia.setText("No disponible");
                    switchVigilancia.setChecked(false);

                    tvEstadoAlertas.setText("Sin seleccionar");
                    tvEstadoAlertas.setTextColor(COLOR_GRIS);

                    tvDetalleAlertas.setText(
                            "Selecciona una maleta para consultar sus alertas."
                    );

                    tvMensajeMaleta.setText(
                            "Selecciona una maleta para consultar su estado."
                    );
                    tvMensajeMaleta.setTextColor(COLOR_GRIS);
                })
                .show();
    }

    // ========================================
    // MOSTRAR LOS DATOS DE LA MALETA
    // ========================================

    private void mostrarDatosMaleta(DocumentSnapshot maleta) {

        // Guardo el identificador de esta maleta
        idMaletaSeleccionada = maleta.getId();

        // Obtengo el nombre guardado en Firestore
        String nombre = maleta.getString("nombre");

        if (nombre == null || nombre.trim().isEmpty()) {
            nombre = "Mi maleta AEGIS";
        }

        tvNombreMaleta.setText(nombre);

        // Obtengo los campos de conexion y vigilancia
        Boolean conectada = maleta.getBoolean("maleta_conectada");
        Boolean vigilancia = maleta.getBoolean("vigilancia_activada");

        // ====================================
        // ESTADO DE CONEXION
        // ====================================

        if (conectada == null) {

            tvEstadoMaleta.setText("Estado no definido");
            tvEstadoMaleta.setTextColor(COLOR_GRIS);

        } else if (conectada) {

            tvEstadoMaleta.setText("Conectada (según Firestore)");
            tvEstadoMaleta.setTextColor(COLOR_VERDE);

        } else {

            tvEstadoMaleta.setText("Sin conectar");
            tvEstadoMaleta.setTextColor(COLOR_GRIS);
        }

        // ====================================
        // ESTADO DE VIGILANCIA Y ALERTAS
        // ====================================

        if (vigilancia == null) {

            // El campo no existe o no tiene valor
            tvEstadoVigilancia.setText("Estado no definido");
            switchVigilancia.setChecked(false);

            tvEstadoAlertas.setText("Estado desconocido");
            tvEstadoAlertas.setTextColor(COLOR_GRIS);

            tvDetalleAlertas.setText(
                    "No hay información de vigilancia en Firestore."
            );

        } else if (vigilancia) {

            // La vigilancia figura como activada
            tvEstadoVigilancia.setText(
                    "Vigilancia activada en la configuración"
            );
            switchVigilancia.setChecked(true);

            tvEstadoAlertas.setText("Vigilancia activada");
            tvEstadoAlertas.setTextColor(COLOR_VERDE);

            tvDetalleAlertas.setText(
                    "La vigilancia está marcada como activada "
                            + "en Firestore. Esto no confirma que "
                            + "la maleta esté enviando avisos ahora mismo."
            );

        } else {

            // La vigilancia figura como desactivada
            tvEstadoVigilancia.setText("Vigilancia desactivada");
            switchVigilancia.setChecked(false);

            tvEstadoAlertas.setText("Vigilancia desactivada");
            tvEstadoAlertas.setTextColor(COLOR_ROJO);

            tvDetalleAlertas.setText(
                    "La vigilancia está desactivada en la "
                            + "configuración guardada de esta maleta."
            );
        }

        // El interruptor solamente muestra el estado
        switchVigilancia.setEnabled(false);

        // Informo de que son datos guardados en Firebase
        tvMensajeMaleta.setText(
                "Datos obtenidos de Firestore. "
                        + "La conexión física aún no se comprueba desde esta pantalla."
        );
        tvMensajeMaleta.setTextColor(COLOR_GRIS);
    }

    // ========================================
    // ABRIR EL HISTORIAL DE GOLPES
    // ========================================

    private void abrirHistorialGolpes() {

        // Reutilizo la pantalla de golpes que ya existe
        Intent intent = new Intent(
                MiMaletaActivity.this,
                Deteccion_golpes.class
        );

        startActivity(intent);
    }
}
