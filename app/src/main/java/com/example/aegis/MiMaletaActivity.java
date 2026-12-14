package com.example.aegis;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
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

import java.util.List;

public class MiMaletaActivity extends AppCompatActivity {

    // ========================================
    // ELEMENTOS DE MI PANTALLA
    // ========================================

    private TextView tvNombreMaleta;
    private TextView tvEstadoMaleta;
    private TextView tvEstadoVigilancia;
    private TextView tvMensajeMaleta;

    // Elementos de las alertas de seguridad
    private TextView tvEstadoAlertas;
    private TextView tvDetalleAlertas;

    // Interruptor de vigilancia
    private SwitchCompat switchVigilancia;

    // Botones principales
    private Button btnActualizarMaleta;
    private Button btnVerHistorialGolpes;

    // Barra comun de navegacion
    private View barraNavegacion;

    // Firebase Authentication y Firestore
    private FirebaseAuth auth;
    private FirebaseFirestore db;

    // Guardo el ID de la maleta seleccionada
    private String idMaletaSeleccionada = null;

    // Colores oficiales de AEGIS
    private final int COLOR_VERDE =
            Color.parseColor("#35765C");

    private final int COLOR_ROJO =
            Color.parseColor("#BD4A43");

    private final int COLOR_GRIS =
            Color.parseColor("#526777");

    // ========================================
    // INICIAR LA PANTALLA MI MALETA
    // ========================================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Cargo el diseño de Mi maleta
        setContentView(R.layout.activity_mi_maleta);

        // ====================================
        // RELACIONO LOS TEXTVIEW CON EL XML
        // ====================================

        tvNombreMaleta =
                findViewById(R.id.tvNombreMaleta);

        tvEstadoMaleta =
                findViewById(R.id.tvEstadoMaleta);

        tvEstadoVigilancia =
                findViewById(R.id.tvEstadoVigilancia);

        tvMensajeMaleta =
                findViewById(R.id.tvMensajeMaleta);

        // Elementos de las alertas
        tvEstadoAlertas =
                findViewById(R.id.tvEstadoAlertas);

        tvDetalleAlertas =
                findViewById(R.id.tvDetalleAlertas);

        // Interruptor de vigilancia
        switchVigilancia =
                findViewById(R.id.switchVigilancia);

        // ====================================
        // RELACIONO LOS BOTONES
        // ====================================

        btnActualizarMaleta =
                findViewById(R.id.btnActualizarMaleta);

        btnVerHistorialGolpes =
                findViewById(R.id.btnVerHistorialGolpes);

        // ====================================
        // INICIALIZO FIREBASE
        // ====================================

        auth = FirebaseAuth.getInstance();

        db = FirebaseFirestore.getInstance();

        // ====================================
        // CONFIGURO LOS BOTONES
        // ====================================

        // El interruptor solamente muestra el estado
        // porque aun no controlamos la vigilancia fisica
        switchVigilancia.setEnabled(false);

        // Actualizo la informacion de Firestore
        btnActualizarMaleta.setOnClickListener(v ->
                cargarMaletas()
        );

        // Abro el historial de detecciones
        btnVerHistorialGolpes.setOnClickListener(v ->
                abrirHistorial()
        );

        // ====================================
        // BARRA GLOBAL DE NAVEGACION
        // ====================================

        // Busco el componente comun del XML
        barraNavegacion =
                findViewById(R.id.barraNavegacion);

        // Configuro los cuatro accesos inferiores
        // y destaco la seccion Mi maleta
        NavegacionAEGIS.configurar(
                this,
                barraNavegacion,
                NavegacionAEGIS.MI_MALETA
        );

        // ====================================
        // CARGO LOS DATOS DE LA MALETA
        // ====================================

        // Consulto los datos al abrir la pantalla
        cargarMaletas();
    }

    // ========================================
    // CONSULTAR LAS MALETAS EN FIRESTORE
    // ========================================

    private void cargarMaletas() {

        // Obtengo el usuario que ha iniciado sesion
        FirebaseUser usuario = auth.getCurrentUser();

        // Compruebo si existe una sesion abierta
        if (usuario == null) {

            Toast.makeText(
                    this,
                    "Debes iniciar sesión",
                    Toast.LENGTH_SHORT
            ).show();

            volverAlLogin();
            return;
        }

        // Desactivo temporalmente Actualizar
        btnActualizarMaleta.setEnabled(false);

        // Muestro que estoy consultando Firebase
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

        // ====================================
        // CONSULTA A FIRESTORE
        // ====================================

        // Busco las maletas del usuario identificado
        db.collection("Usuarios")
                .document(usuario.getUid())
                .collection("Maletas")
                .get()
                .addOnSuccessListener(resultado -> {

                    // Compruebo si la pantalla sigue abierta
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    btnActualizarMaleta.setEnabled(true);

                    // ====================================
                    // USUARIO SIN MALETAS
                    // ====================================

                    if (resultado.isEmpty()) {

                        idMaletaSeleccionada = null;

                        tvNombreMaleta.setText(
                                "Sin maleta asociada"
                        );

                        tvEstadoMaleta.setText(
                                "No disponible"
                        );

                        tvEstadoMaleta.setTextColor(
                                COLOR_GRIS
                        );

                        tvEstadoVigilancia.setText(
                                "No disponible"
                        );

                        switchVigilancia.setChecked(false);

                        tvEstadoAlertas.setText(
                                "Sin información"
                        );

                        tvEstadoAlertas.setTextColor(
                                COLOR_GRIS
                        );

                        tvDetalleAlertas.setText(
                                "No hay ninguna maleta asociada a esta cuenta."
                        );

                        tvMensajeMaleta.setText(
                                "No se ha encontrado ninguna maleta en Firestore."
                        );

                        tvMensajeMaleta.setTextColor(
                                COLOR_ROJO
                        );

                        return;
                    }

                    // Obtengo los documentos de las maletas
                    List<DocumentSnapshot> maletas =
                            resultado.getDocuments();

                    // ====================================
                    // USUARIO CON UNA SOLA MALETA
                    // ====================================

                    if (maletas.size() == 1) {

                        mostrarDatosMaleta(maletas.get(0));
                        return;
                    }

                    // ====================================
                    // USUARIO CON VARIAS MALETAS
                    // ====================================

                    // Compruebo si ya habia elegido una
                    if (idMaletaSeleccionada != null) {

                        for (DocumentSnapshot maleta : maletas) {

                            if (maleta.getId().equals(
                                    idMaletaSeleccionada)) {

                                mostrarDatosMaleta(maleta);
                                return;
                            }
                        }
                    }

                    // Si hay varias, dejo elegir una
                    seleccionarMaleta(maletas);

                })
                .addOnFailureListener(error -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    btnActualizarMaleta.setEnabled(true);

                    // No muestro estados inventados
                    tvNombreMaleta.setText(
                            "Mi maleta AEGIS"
                    );

                    tvEstadoMaleta.setText(
                            "Estado no disponible"
                    );

                    tvEstadoMaleta.setTextColor(
                            COLOR_GRIS
                    );

                    tvEstadoVigilancia.setText(
                            "No disponible"
                    );

                    switchVigilancia.setChecked(false);

                    tvEstadoAlertas.setText(
                            "Error de consulta"
                    );

                    tvEstadoAlertas.setTextColor(
                            COLOR_ROJO
                    );

                    tvDetalleAlertas.setText(
                            "No se ha podido consultar el estado de las alertas."
                    );

                    tvMensajeMaleta.setText(
                            "Error al consultar Firestore. " +
                                    "Comprueba Internet y los permisos."
                    );

                    tvMensajeMaleta.setTextColor(
                            COLOR_ROJO
                    );
                });
    }

    // ========================================
    // SELECCIONAR UNA MALETA
    // ========================================

    private void seleccionarMaleta(
            List<DocumentSnapshot> maletas) {

        String[] opciones = new String[maletas.size()];

        // Obtengo los nombres de las maletas
        for (int i = 0; i < maletas.size(); i++) {

            String nombre =
                    maletas.get(i).getString("nombre");

            if (nombre == null || nombre.trim().isEmpty()) {
                nombre = "Maleta " + (i + 1);
            }

            opciones[i] = nombre;
        }

        // Muestro una ventana para elegir la maleta
        new AlertDialog.Builder(this)
                .setTitle("Selecciona tu maleta")
                .setItems(opciones, (dialog, posicion) -> {

                    // Muestro la maleta elegida
                    mostrarDatosMaleta(
                            maletas.get(posicion)
                    );
                })
                .setNegativeButton(
                        "Cancelar",
                        (dialog, which) -> {

                            idMaletaSeleccionada = null;

                            tvNombreMaleta.setText(
                                    "Sin maleta seleccionada"
                            );

                            tvEstadoMaleta.setText(
                                    "Sin seleccionar"
                            );

                            tvEstadoMaleta.setTextColor(
                                    COLOR_GRIS
                            );

                            tvEstadoVigilancia.setText(
                                    "No disponible"
                            );

                            switchVigilancia.setChecked(false);

                            tvEstadoAlertas.setText(
                                    "Sin seleccionar"
                            );

                            tvEstadoAlertas.setTextColor(
                                    COLOR_GRIS
                            );

                            tvDetalleAlertas.setText(
                                    "Selecciona una maleta para consultar sus alertas."
                            );

                            tvMensajeMaleta.setText(
                                    "Selecciona una maleta para consultar su estado."
                            );

                            tvMensajeMaleta.setTextColor(
                                    COLOR_GRIS
                            );
                        }
                )
                .show();
    }

    // ========================================
    // MOSTRAR LOS DATOS DE LA MALETA
    // ========================================

    private void mostrarDatosMaleta(
            DocumentSnapshot maleta) {

        // Guardo el ID de la maleta seleccionada
        idMaletaSeleccionada = maleta.getId();

        // ====================================
        // NOMBRE DE LA MALETA
        // ====================================

        String nombre = maleta.getString("nombre");

        if (nombre == null || nombre.trim().isEmpty()) {
            nombre = "Mi maleta AEGIS";
        }

        tvNombreMaleta.setText(nombre);

        // ====================================
        // ESTADOS GUARDADOS EN FIRESTORE
        // ====================================

        Boolean conectada =
                maleta.getBoolean("maleta_conectada");

        Boolean vigilancia =
                maleta.getBoolean("vigilancia_activada");

        // ====================================
        // ESTADO DE CONEXION
        // ====================================

        if (conectada == null) {

            tvEstadoMaleta.setText(
                    "Estado no definido"
            );

            tvEstadoMaleta.setTextColor(
                    COLOR_GRIS
            );

        } else if (conectada) {

            tvEstadoMaleta.setText(
                    "Conectada (según Firestore)"
            );

            tvEstadoMaleta.setTextColor(
                    COLOR_VERDE
            );

        } else {

            tvEstadoMaleta.setText(
                    "Sin conectar"
            );

            tvEstadoMaleta.setTextColor(
                    COLOR_GRIS
            );
        }

        // ====================================
        // ESTADO DE VIGILANCIA Y ALERTAS
        // ====================================

        if (vigilancia == null) {

            // El estado no esta definido
            tvEstadoVigilancia.setText(
                    "Estado no definido"
            );

            switchVigilancia.setChecked(false);

            tvEstadoAlertas.setText(
                    "Estado desconocido"
            );

            tvEstadoAlertas.setTextColor(
                    COLOR_GRIS
            );

            tvDetalleAlertas.setText(
                    "No hay información de vigilancia en Firestore."
            );

        } else if (vigilancia) {

            // La vigilancia figura como activada
            tvEstadoVigilancia.setText(
                    "Vigilancia activada en la configuración"
            );

            switchVigilancia.setChecked(true);

            tvEstadoAlertas.setText(
                    "Vigilancia activada"
            );

            tvEstadoAlertas.setTextColor(
                    COLOR_VERDE
            );

            tvDetalleAlertas.setText(
                    "La vigilancia está marcada como activada " +
                            "en Firestore. Esto no confirma que " +
                            "la maleta esté enviando avisos ahora mismo."
            );

        } else {

            // La vigilancia figura como desactivada
            tvEstadoVigilancia.setText(
                    "Vigilancia desactivada"
            );

            switchVigilancia.setChecked(false);

            tvEstadoAlertas.setText(
                    "Vigilancia desactivada"
            );

            tvEstadoAlertas.setTextColor(
                    COLOR_ROJO
            );

            tvDetalleAlertas.setText(
                    "La vigilancia está desactivada en la " +
                            "configuración guardada de esta maleta."
            );
        }

        // El interruptor es de solo lectura
        switchVigilancia.setEnabled(false);

        // Indico de donde proceden los datos
        tvMensajeMaleta.setText(
                "Datos obtenidos de Firestore. " +
                        "La conexión física aún no se comprueba desde esta pantalla."
        );

        tvMensajeMaleta.setTextColor(
                COLOR_GRIS
        );
    }

    // ========================================
    // ABRIR EL HISTORIAL
    // ========================================

    private void abrirHistorial() {

        // Abro el historial que ya tenemos en AEGIS
        // Por ahora muestra las detecciones existentes
        Intent intent = new Intent(
                MiMaletaActivity.this,
                Deteccion_golpes.class
        );

        startActivity(intent);
    }

    // ========================================
    // VOLVER AL LOGIN
    // ========================================

    private void volverAlLogin() {

        Intent intent = new Intent(
                MiMaletaActivity.this,
                LoginActivity.class
        );

        // Impido regresar a pantallas protegidas
        // cuando no hay una sesion iniciada
        intent.addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);
        finish();
    }
}
