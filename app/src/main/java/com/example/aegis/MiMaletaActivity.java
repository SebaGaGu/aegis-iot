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
    private Button btnEliminarMaleta;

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

        idMaletaSeleccionada = getIntent().getStringExtra(
                "idMaletaSeleccionada"
        );

        // ========================================
        // BARRA GLOBAL DE NAVEGACION DE AEGIS
        // ========================================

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
        btnEliminarMaleta = findViewById(R.id.btnEliminarMaleta);
        Button btnEliminarMaletaHistorial = findViewById(R.id.btnEliminarMaletaHistorial);

        // Inicializo Firebase
        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        // Dejo el interruptor en modo solo lectura
        switchVigilancia.setEnabled(false);

        // Boton para consultar de nuevo los datos
        btnActualizarMaleta.setOnClickListener(v -> cargarMaletas());

        // Boton para abrir el historial de golpes
        btnVerHistorialGolpes.setOnClickListener(v -> abrirHistorialGolpes());

        // Boton para eliminar la maleta
        if (btnEliminarMaleta != null) {
            btnEliminarMaleta.setOnClickListener(v -> confirmarEliminacionMaleta());
        }

        // Boton para eliminar la maleta e historial
        if (btnEliminarMaletaHistorial != null) {
            btnEliminarMaletaHistorial.setOnClickListener(v -> confirmarEliminacionMaletaHistorial());
        }

        // Cargo la informacion al entrar en la pantalla
        cargarMaletas();
    }

    // ========================================
    // CONSULTAR LAS MALETAS EN FIRESTORE
    // ========================================

    private void cargarMaletas() {

        FirebaseUser usuario = auth.getCurrentUser();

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

        btnActualizarMaleta.setEnabled(false);
        if (btnEliminarMaleta != null) btnEliminarMaleta.setEnabled(false);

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
                    if (btnEliminarMaleta != null) btnEliminarMaleta.setEnabled(true);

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

                    if (maletas.size() == 1) {
                        mostrarDatosMaleta(maletas.get(0));
                        return;
                    }

                    if (idMaletaSeleccionada != null) {

                        for (DocumentSnapshot maleta : maletas) {

                            if (maleta.getId().equals(idMaletaSeleccionada)) {
                                mostrarDatosMaleta(maleta);
                                return;
                            }
                        }
                    }

                    seleccionarMaleta(maletas);

                })
                .addOnFailureListener(error -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    btnActualizarMaleta.setEnabled(true);
                    if (btnEliminarMaleta != null) btnEliminarMaleta.setEnabled(true);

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

        for (int i = 0; i < maletas.size(); i++) {

            String nombre = maletas.get(i).getString("nombre");

            if (nombre == null || nombre.trim().isEmpty()) {
                nombre = "Maleta " + (i + 1);
            }

            opciones[i] = nombre;
        }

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

        idMaletaSeleccionada = maleta.getId();

        String nombre = maleta.getString("nombre");

        if (nombre == null || nombre.trim().isEmpty()) {
            nombre = "Mi maleta AEGIS";
        }

        tvNombreMaleta.setText(nombre);

        Boolean conectada = maleta.getBoolean("maleta_conectada");
        Boolean vigilancia = maleta.getBoolean("vigilancia_activada");

        if (conectada == null) {

            tvEstadoMaleta.setText("Estado no definido");
            tvEstadoMaleta.setTextColor(COLOR_GRIS);

        } else if (conectada) {

            tvEstadoMaleta.setText("Conectada");
            tvEstadoMaleta.setTextColor(COLOR_VERDE);

        } else {

            tvEstadoMaleta.setText("Sin conectar");
            tvEstadoMaleta.setTextColor(COLOR_GRIS);
        }

        if (vigilancia == null) {

            tvEstadoVigilancia.setText("Estado no definido");
            switchVigilancia.setChecked(false);

            tvEstadoAlertas.setText("Estado desconocido");
            tvEstadoAlertas.setTextColor(COLOR_GRIS);

            tvDetalleAlertas.setText("");

        } else if (vigilancia) {

            tvEstadoVigilancia.setText(
                    "Vigilancia activada en la configuración"
            );
            switchVigilancia.setChecked(true);

            tvEstadoAlertas.setText("Vigilancia activada");
            tvEstadoAlertas.setTextColor(COLOR_VERDE);

            tvDetalleAlertas.setText("");

        } else {

            tvEstadoVigilancia.setText("Vigilancia desactivada");
            switchVigilancia.setChecked(false);

            tvEstadoAlertas.setText("Vigilancia desactivada");
            tvEstadoAlertas.setTextColor(COLOR_ROJO);

            tvDetalleAlertas.setText("");
        }

        switchVigilancia.setEnabled(false);

        tvMensajeMaleta.setText("");
    }

    // ========================================
    // ELIMINAR MALETA
    // ========================================

    private void confirmarEliminacionMaleta() {
        if (idMaletaSeleccionada == null || idMaletaSeleccionada.isEmpty()) {
            Toast.makeText(this, "No hay ninguna maleta seleccionada para eliminar", Toast.LENGTH_SHORT).show();
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Eliminar Maleta")
                .setMessage("¿Estás seguro de que deseas eliminar esta maleta?")
                .setPositiveButton("Eliminar", (dialog, which) -> ejecutarEliminacionMaleta())
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void ejecutarEliminacionMaleta() {
        FirebaseUser usuario = auth.getCurrentUser();
        if (usuario == null) return;

        String uid = usuario.getUid();
        String idMaleta = idMaletaSeleccionada;

        if (btnEliminarMaleta != null) btnEliminarMaleta.setEnabled(false);

        // 1. Remover el uuid del campo en la colección raíz "maletas"
        db.collection("maletas").document(idMaleta)
                .update("uuid", "")
                .addOnSuccessListener(aVoid -> {
                    // 2. Marcar la maleta como desconectada en la subcolección del usuario (SIN eliminar el documento)
                    db.collection("Usuarios")
                            .document(uid)
                            .collection("Maletas")
                            .document(idMaleta)
                            .update("maleta_conectada", false)
                            .addOnCompleteListener(task -> {
                                if (btnEliminarMaleta != null) btnEliminarMaleta.setEnabled(true);
                                Toast.makeText(MiMaletaActivity.this, "Maleta eliminada correctamente", Toast.LENGTH_SHORT).show();
                                idMaletaSeleccionada = null;
                                cargarMaletas();
                            });
                })
                .addOnFailureListener(e -> {
                    if (btnEliminarMaleta != null) btnEliminarMaleta.setEnabled(true);
                    Toast.makeText(MiMaletaActivity.this, "Error al eliminar la maleta: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    // ========================================
    // ELIMINAR MALETA E HISTORIAL
    // ========================================

    private void confirmarEliminacionMaletaHistorial() {
        if (idMaletaSeleccionada == null || idMaletaSeleccionada.isEmpty()) {
            Toast.makeText(this, "No hay ninguna maleta seleccionada para eliminar", Toast.LENGTH_SHORT).show();
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Eliminar maleta e Historial")
                .setMessage("¿Estás seguro de que deseas eliminar la maleta y todo su historial de tu cuenta?")
                .setPositiveButton("Eliminar", (dialog, which) -> ejecutarEliminacionMaletaHistorial())
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void ejecutarEliminacionMaletaHistorial() {
        FirebaseUser usuario = auth.getCurrentUser();
        if (usuario == null) return;

        String uid = usuario.getUid();
        String idMaleta = idMaletaSeleccionada;

        Button btnEliminarMaletaHistorial = findViewById(R.id.btnEliminarMaletaHistorial);
        if (btnEliminarMaletaHistorial != null) btnEliminarMaletaHistorial.setEnabled(false);

        // 1. Remover el uuid del campo en la colección raíz "maletas"
        db.collection("maletas").document(idMaleta)
                .update("uuid", "")
                .addOnSuccessListener(aVoid -> {
                    // 2. Borrar completamente el documento de la maleta y su historial en Usuarios/{uid}/Maletas/{idMaleta}
                    db.collection("Usuarios")
                            .document(uid)
                            .collection("Maletas")
                            .document(idMaleta)
                            .delete()
                            .addOnCompleteListener(task -> {
                                if (btnEliminarMaletaHistorial != null) btnEliminarMaletaHistorial.setEnabled(true);
                                Toast.makeText(MiMaletaActivity.this, "Maleta e historial eliminados correctamente", Toast.LENGTH_SHORT).show();
                                idMaletaSeleccionada = null;
                                cargarMaletas();
                            });
                })
                .addOnFailureListener(e -> {
                    Button btnHistorial = findViewById(R.id.btnEliminarMaletaHistorial);
                    if (btnHistorial != null) btnHistorial.setEnabled(true);
                    Toast.makeText(MiMaletaActivity.this, "Error al eliminar la maleta: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    // ========================================
    // ABRIR EL HISTORIAL DE GOLPES
    // ========================================

    private void abrirHistorialGolpes() {
        Intent intent = new Intent(
                MiMaletaActivity.this,
                Deteccion_golpes.class
        );
        startActivity(intent);
    }
}
