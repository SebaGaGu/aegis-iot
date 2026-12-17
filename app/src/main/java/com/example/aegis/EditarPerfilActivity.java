package com.example.aegis;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.firestore.FirebaseFirestore;

import android.util.Log;

public class EditarPerfilActivity extends AppCompatActivity {

    // Elementos de mi pantalla
    private TextInputLayout tilNombreEditar;
    private TextInputEditText etNombreEditar;
    private TextView tvErrorEditarPerfil;

    private Button btnGuardarPerfil;
    private Button btnVolverPerfil;
    private Button btnVolverEditarPerfil;

    // Firebase Authentication
    private FirebaseAuth auth;

    private boolean guardando = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_editar_perfil);

        // Evito que el contenido quede debajo de las
        // barras del sistema o del teclado
        View layout = findViewById(R.id.layoutEditarPerfil);

        ViewCompat.setOnApplyWindowInsetsListener(layout, (v, insets) -> {

            Insets espacio = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars()
                            | WindowInsetsCompat.Type.displayCutout()
                            | WindowInsetsCompat.Type.ime()
            );

            v.setPadding(
                    espacio.left,
                    espacio.top,
                    espacio.right,
                    espacio.bottom
            );

            return insets;
        });

        ViewCompat.requestApplyInsets(layout);

        // Busco los elementos del XML
        tilNombreEditar = findViewById(R.id.tilNombreEditar);
        etNombreEditar = findViewById(R.id.etNombreEditar);
        tvErrorEditarPerfil = findViewById(R.id.tvErrorEditarPerfil);

        btnGuardarPerfil = findViewById(R.id.btnGuardarPerfil);
        btnVolverPerfil = findViewById(R.id.btnVolverPerfil);
        btnVolverEditarPerfil = findViewById(R.id.btnVolverEditarPerfil);

        // Inicializo Firebase
        auth = FirebaseAuth.getInstance();

        // Cargo el nombre actual del usuario
        cargarDatosUsuario();

        // Cuando pulso Guardar cambios
        btnGuardarPerfil.setOnClickListener(v -> guardarCambios());

        // Regreso a Mi cuenta sin crear otra Activity
        btnVolverPerfil.setOnClickListener(v -> finish());
        btnVolverEditarPerfil.setOnClickListener(v -> finish());
    }

    // ========================================
    // CARGAR LOS DATOS DEL USUARIO
    // ========================================

    private void cargarDatosUsuario() {

        FirebaseUser usuario = auth.getCurrentUser();

        // Compruebo que la sesion sigue iniciada
        if (usuario == null) {
            volverAlLogin();
            return;
        }

        String nombre = usuario.getDisplayName();

        // Si no tiene nombre, utilizo el mismo
        // nombre por defecto que en Mi cuenta
        if (nombre == null || nombre.trim().isEmpty()) {
            nombre = "Usuario de AEGIS";
        }

        etNombreEditar.setText(nombre);
    }

    // ========================================
    // GUARDAR LOS CAMBIOS
    // ========================================

    private void guardarCambios() {

        // Evito pulsar varias veces mientras se guarda
        if (guardando) {
            return;
        }

        // Limpio los mensajes de error anteriores
        tilNombreEditar.setError(null);
        tvErrorEditarPerfil.setVisibility(View.GONE);

        // Obtengo el nombre introducido
        String nombre = etNombreEditar.getText() != null
                ? etNombreEditar.getText().toString().trim()
                : "";

        // Compruebo que el nombre no este vacio
        if (nombre.isEmpty()) {

            tilNombreEditar.setError(
                    "El nombre no puede estar vacío"
            );

            etNombreEditar.requestFocus();
            return;
        }

        FirebaseUser usuario = auth.getCurrentUser();

        if (usuario == null) {
            volverAlLogin();
            return;
        }

        // Desactivo temporalmente los botones
        cambiarEstadoGuardado(true);

        // Preparo la modificacion del nombre
        UserProfileChangeRequest cambios =
                new UserProfileChangeRequest.Builder()
                        .setDisplayName(nombre)
                        .build();

        // Actualizo el perfil en Firebase Authentication
        usuario.updateProfile(cambios)
                .addOnCompleteListener(task -> {

                    if (task.isSuccessful()) {

                        // Actualizo tambien el nombre en Firestore
                        actualizarNombreFirestore(usuario, nombre);

                    } else {

                        if (isFinishing() || isDestroyed()) {
                            return;
                        }

                        cambiarEstadoGuardado(false);

                        tvErrorEditarPerfil.setText(
                                "No se han podido guardar los cambios. Inténtalo de nuevo."
                        );

                        tvErrorEditarPerfil.setVisibility(View.VISIBLE);
                    }
                });
    }

    // ========================================
    // ACTUALIZAR NOMBRE EN FIRESTORE
    // ========================================

    private void actualizarNombreFirestore(
            FirebaseUser usuario,
            String nombre
    ) {

        FirebaseFirestore db = FirebaseFirestore.getInstance();

        // Accedo al documento del usuario mediante su UID
        db.collection("Usuarios")
                .document(usuario.getUid())
                .update("nombre", nombre)
                .addOnCompleteListener(task -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    cambiarEstadoGuardado(false);

                    if (task.isSuccessful()) {

                        // Los cambios se han guardado en ambos servicios
                        Toast.makeText(
                                this,
                                "Cambios guardados correctamente",
                                Toast.LENGTH_SHORT
                        ).show();

                        // Regreso a Mi cuenta
                        finish();

                    } else {
                        Log.e("AEGIS_FIRESTORE", "Error al actualizar nombre", task.getException());

                        // Authentication se ha actualizado,
                        // pero Firestore ha fallado
                        tvErrorEditarPerfil.setText(
                                "El nombre se ha actualizado en Authentication, "
                                        + "pero no en Firestore. Inténtalo de nuevo."
                        );

                        tvErrorEditarPerfil.setVisibility(View.VISIBLE);
                    }
                });
    }

    // ========================================
    // ESTADO DEL FORMULARIO
    // ========================================

    private void cambiarEstadoGuardado(boolean estado) {

        guardando = estado;

        btnGuardarPerfil.setEnabled(!estado);
        btnVolverPerfil.setEnabled(!estado);
        btnVolverEditarPerfil.setEnabled(!estado);
        etNombreEditar.setEnabled(!estado);

        if (estado) {
            btnGuardarPerfil.setText("Guardando...");
        } else {
            btnGuardarPerfil.setText("Guardar cambios");
        }
    }

    // ========================================
    // VOLVER AL INICIO DE SESION
    // ========================================

    private void volverAlLogin() {

        Intent intent = new Intent(
                EditarPerfilActivity.this,
                LoginActivity.class
        );

        intent.addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);
        finish();
    }
}
