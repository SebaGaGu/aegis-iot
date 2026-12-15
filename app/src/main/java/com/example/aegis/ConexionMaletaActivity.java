package com.example.aegis;

import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class ConexionMaletaActivity extends AppCompatActivity {

    private static final String TAG = "ConexionMaletaActivity";

    private TextInputLayout tilCodigoMaleta;
    private TextInputEditText etCodigoMaleta;
    private Button btnAnadirCodigo;
    private Button btnCancelar;
    private ImageView btnVolver;

    private FirebaseFirestore db;
    private FirebaseAuth auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_conexion_maleta);

        // Ajustar insets para las barras del sistema
        View layoutRoot = findViewById(R.id.layoutConexionMaleta);
        if (layoutRoot != null) {
            ViewCompat.setOnApplyWindowInsetsListener(layoutRoot, (v, insets) -> {
                Insets barras = insets.getInsets(
                        WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout()
                );
                v.setPadding(barras.left, barras.top, barras.right, barras.bottom);
                return insets;
            });
            ViewCompat.requestApplyInsets(layoutRoot);
        }

        // Obtener referencias de la interfaz de usuario
        tilCodigoMaleta = findViewById(R.id.tilCodigoMaleta);
        etCodigoMaleta = findViewById(R.id.etCodigoMaleta);
        btnAnadirCodigo = findViewById(R.id.btnAnadirCodigo);
        btnCancelar = findViewById(R.id.btnCancelar);
        btnVolver = findViewById(R.id.btnVolverConexion);

        // Inicializar Firebase
        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        // Configurar escuchadores de eventos
        if (btnVolver != null) {
            btnVolver.setOnClickListener(v -> finish());
        }

        if (btnCancelar != null) {
            btnCancelar.setOnClickListener(v -> finish());
        }

        if (btnAnadirCodigo != null) {
            btnAnadirCodigo.setOnClickListener(v -> vincularMaleta());
        }
    }

    private void vincularMaleta() {
        if (etCodigoMaleta == null) return;

        String codigoIntroducido = etCodigoMaleta.getText() != null
                ? etCodigoMaleta.getText().toString().trim()
                : "";

        if (TextUtils.isEmpty(codigoIntroducido)) {
            tilCodigoMaleta.setError("Por favor, introduce el código de la maleta.");
            return;
        } else {
            tilCodigoMaleta.setError(null);
        }

        FirebaseUser usuarioActual = auth.getCurrentUser();
        if (usuarioActual == null) {
            Toast.makeText(this, "Debes iniciar sesión para realizar la conexión.", Toast.LENGTH_SHORT).show();
            return;
        }

        String uuidUsuario = usuarioActual.getUid();
        btnAnadirCodigo.setEnabled(false);

        // 1. Consultar la colección raíz "maletas" si la maleta existe
        // Primero buscar por el campo "codigo_maleta"
        db.collection("maletas")
                .whereEqualTo("codigo_maleta", codigoIntroducido)
                .get()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful() && task.getResult() != null && !task.getResult().isEmpty()) {
                        DocumentSnapshot maletaDoc = task.getResult().getDocuments().get(0);
                        procesarVinculacionMaleta(maletaDoc, codigoIntroducido, uuidUsuario);
                    } else {
                        // Si no se encontró por el campo "codigo_maleta", buscar por el ID de documento directo
                        db.collection("maletas").document(codigoIntroducido).get()
                                .addOnCompleteListener(taskDoc -> {
                                    if (taskDoc.isSuccessful() && taskDoc.getResult() != null && taskDoc.getResult().exists()) {
                                        procesarVinculacionMaleta(taskDoc.getResult(), codigoIntroducido, uuidUsuario);
                                    } else {
                                        btnAnadirCodigo.setEnabled(true);
                                        Toast.makeText(ConexionMaletaActivity.this, "El código de la maleta no existe.", Toast.LENGTH_LONG).show();
                                    }
                                });
                    }
                });
    }

    private void procesarVinculacionMaleta(DocumentSnapshot maletaDoc, String codigoIntroducido, String uuidUsuario) {
        String existingUuid = maletaDoc.getString("uuid");
        String idMaleta = maletaDoc.getId();

        // Diagrama: "Si maleta ya tiene usuario" -> Manda mensaje de error por la pantalla (Maleta ya tiene usuario)
        if (existingUuid != null && !existingUuid.trim().isEmpty() && !existingUuid.equals(uuidUsuario)) {
            btnAnadirCodigo.setEnabled(true);
            Toast.makeText(this, "Maleta ya tiene usuario", Toast.LENGTH_LONG).show();
            return;
        }

        // Diagrama: En Firebase Maletas (Colección raíz) > Maleta (documento), se introduce el uuid de la cuenta
        db.collection("maletas").document(idMaleta)
                .update("uuid", uuidUsuario)
                .addOnSuccessListener(aVoid -> {
                    // Siguiente paso del diagrama: Comprobar colección en el usuario
                    comprobarYCrearColeccionUsuario(idMaleta, codigoIntroducido, uuidUsuario);
                })
                .addOnFailureListener(e -> {
                    btnAnadirCodigo.setEnabled(true);
                    Log.e(TAG, "Error al actualizar la maleta en la colección raíz maletas", e);
                    Toast.makeText(ConexionMaletaActivity.this, "Error al guardar el usuario en la maleta: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void comprobarYCrearColeccionUsuario(String idMaleta, String codigoIntroducido, String uuidUsuario) {
        // Ruta en Firebase según capturas: Usuarios / {uuid} / Maletas / {idMaleta}
        DocumentReference refMaletaUsuario = db.collection("Usuarios")
                .document(uuidUsuario)
                .collection("Maletas")
                .document(idMaleta);

        refMaletaUsuario.get().addOnCompleteListener(task -> {
            btnAnadirCodigo.setEnabled(true);
            if (task.isSuccessful() && task.getResult() != null && task.getResult().exists()) {
                // Diagrama: Ya hay una colección creada con la de la maleta (Sí) -> Se lee en la app
                refMaletaUsuario.update("maleta_conectada", true);
                mostrarExitoYFinalizar();
            } else {
                // Diagrama: (No) -> Creación de la colección de maleta en el documento del usuario con sus subcolecciones
                Map<String, Object> datosMaleta = new HashMap<>();
                datosMaleta.put("nombre", "Maleta " + codigoIntroducido);
                datosMaleta.put("maleta_conectada", true);
                datosMaleta.put("vigilancia_activada", false);

                refMaletaUsuario.set(datosMaleta)
                        .addOnSuccessListener(aVoid -> {
                            crearSensoresIniciales(refMaletaUsuario);
                            mostrarExitoYFinalizar();
                        })
                        .addOnFailureListener(e -> {
                            Log.e(TAG, "Error al registrar la maleta en Usuarios", e);
                            mostrarExitoYFinalizar();
                        });
            }
        });
    }

    private void crearSensoresIniciales(DocumentReference refMaletaUsuario) {
        // Estructura de sensores y sus subcolecciones para el usuario actual (sin campos iniciales en los historiales):
        // 1. Sensor_Luz -> Historial_aperturas
        DocumentReference refSensorLuz = refMaletaUsuario.collection("Sensores").document("Sensor_Luz");
        Map<String, Object> datosSensorLuz = new HashMap<>();
        datosSensorLuz.put("aviso_apertura_activado", false);
        refSensorLuz.set(datosSensorLuz);
        refSensorLuz.collection("Historial_aperturas").document("Apertura 1").set(new HashMap<>());

        // 2. Sensor_Tilt -> Historial_golpes
        DocumentReference refSensorTilt = refMaletaUsuario.collection("Sensores").document("Sensor_Tilt");
        Map<String, Object> datosSensorTilt = new HashMap<>();
        refSensorTilt.set(datosSensorTilt);
        refSensorTilt.collection("Historial_golpes").document("Golpe 1").set(new HashMap<>());

        // 3. Sensor_RFID -> Historial_lecturas
        DocumentReference refSensorRfid = refMaletaUsuario.collection("Sensores").document("Sensor_RFID");
        Map<String, Object> datosSensorRfid = new HashMap<>();
        datosSensorRfid.put("sensor_rfid", "");
        refSensorRfid.set(datosSensorRfid);
        refSensorRfid.collection("Historial_lecturas").document("lectura 1").set(new HashMap<>());
    }

    private void mostrarExitoYFinalizar() {
        // Diagrama: La app muestra que se ha realizado la conexion con exito
        Toast.makeText(this, "Se ha realizado la conexión con éxito", Toast.LENGTH_LONG).show();
        finish();
    }
}
