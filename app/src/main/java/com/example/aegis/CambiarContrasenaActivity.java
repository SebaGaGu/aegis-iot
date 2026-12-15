package com.example.aegis;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;
import com.google.firebase.auth.UserInfo;

public class CambiarContrasenaActivity extends AppCompatActivity {

    // Campos del formulario
    private TextInputLayout tilContrasenaActual;
    private TextInputLayout tilNuevaContrasena;
    private TextInputLayout tilRepetirNuevaContrasena;

    private TextInputEditText etContrasenaActual;
    private TextInputEditText etNuevaContrasena;
    private TextInputEditText etRepetirNuevaContrasena;

    private TextView tvErrorCambiarContrasena;

    // Botones de mi pantalla
    private Button btnGuardarContrasena;
    private Button btnVolverContrasena;
    private Button btnVolverCambiarContrasena;

    // Firebase Authentication
    private FirebaseAuth auth;

    private boolean guardando = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cambiar_contrasena);

        // Evito que el contenido quede debajo de
        // las barras del sistema o del teclado
        View layout = findViewById(R.id.layoutCambiarContrasena);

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
        tilContrasenaActual =
                findViewById(R.id.tilContrasenaActual);

        tilNuevaContrasena =
                findViewById(R.id.tilNuevaContrasena);

        tilRepetirNuevaContrasena =
                findViewById(R.id.tilRepetirNuevaContrasena);

        etContrasenaActual =
                findViewById(R.id.etContrasenaActual);

        etNuevaContrasena =
                findViewById(R.id.etNuevaContrasena);

        etRepetirNuevaContrasena =
                findViewById(R.id.etRepetirNuevaContrasena);

        tvErrorCambiarContrasena =
                findViewById(R.id.tvErrorCambiarContrasena);

        btnGuardarContrasena =
                findViewById(R.id.btnGuardarContrasena);

        btnVolverContrasena =
                findViewById(R.id.btnVolverContrasena);

        btnVolverCambiarContrasena =
                findViewById(R.id.btnVolverCambiarContrasena);

        // Inicializo Firebase
        auth = FirebaseAuth.getInstance();

        // Compruebo si el usuario puede cambiar
        // su contraseña desde AEGIS
        if (!comprobarUsuario()) {
            return;
        }

        // Cuando pulso Cambiar contraseña
        btnGuardarContrasena.setOnClickListener(
                v -> cambiarContrasena()
        );

        // Regreso a Mi cuenta
        btnVolverContrasena.setOnClickListener(v -> finish());
        btnVolverCambiarContrasena.setOnClickListener(v -> finish());

        // Evito salir con el boton Atras mientras
        // se esta cambiando la contraseña
        getOnBackPressedDispatcher().addCallback(
                this,
                new OnBackPressedCallback(true) {
                    @Override
                    public void handleOnBackPressed() {
                        if (!guardando) {
                            finish();
                        }
                    }
                }
        );
    }

    // ========================================
    // COMPROBAR EL METODO DE AUTENTICACION
    // ========================================

    private boolean comprobarUsuario() {

        FirebaseUser usuario = auth.getCurrentUser();

        if (usuario == null) {
            volverAlLogin();
            return false;
        }

        // Compruebo si tiene una cuenta
        // vinculada mediante correo y contraseña
        boolean tieneContrasena = false;

        for (UserInfo proveedor : usuario.getProviderData()) {

            if (EmailAuthProvider.PROVIDER_ID.equals(
                    proveedor.getProviderId())) {

                tieneContrasena = true;
                break;
            }
        }

        // Si utiliza solamente Google u otro proveedor
        if (!tieneContrasena) {

            btnGuardarContrasena.setEnabled(false);

            new MaterialAlertDialogBuilder(this)
                    .setTitle("Cambiar contraseña")
                    .setMessage(
                            "Tu cuenta utiliza un proveedor externo. "
                                    + "Debes gestionar tu contraseña "
                                    + "desde ese proveedor."
                    )
                    .setPositiveButton("Aceptar", (dialog, which) -> {
                        finish();
                    })
                    .setCancelable(false)
                    .show();

            return false;
        }

        return true;
    }

    // ========================================
    // VALIDAR Y CAMBIAR LA CONTRASENA
    // ========================================

    private void cambiarContrasena() {

        // Evito pulsar varias veces
        if (guardando) {
            return;
        }

        // Limpio los errores anteriores
        limpiarErrores();

        // Obtengo las contraseñas introducidas
        String actual = obtenerTexto(etContrasenaActual);
        String nueva = obtenerTexto(etNuevaContrasena);
        String repetir = obtenerTexto(etRepetirNuevaContrasena);

        boolean datosValidos = true;

        // Compruebo los campos obligatorios
        if (actual.isEmpty()) {

            tilContrasenaActual.setError(
                    "Introduce tu contraseña actual"
            );

            datosValidos = false;
        }

        if (nueva.isEmpty()) {

            tilNuevaContrasena.setError(
                    "Introduce la nueva contraseña"
            );

            datosValidos = false;

        } else if (nueva.length() < 6) {

            tilNuevaContrasena.setError(
                    "Debe tener al menos 6 caracteres"
            );

            datosValidos = false;
        }

        if (repetir.isEmpty()) {

            tilRepetirNuevaContrasena.setError(
                    "Repite la nueva contraseña"
            );

            datosValidos = false;

        } else if (!nueva.equals(repetir)) {

            tilRepetirNuevaContrasena.setError(
                    "Las contraseñas no coinciden"
            );

            datosValidos = false;
        }

        // Evito utilizar la misma contraseña
        if (!actual.isEmpty() && actual.equals(nueva)) {

            tilNuevaContrasena.setError(
                    "La nueva contraseña debe ser diferente"
            );

            datosValidos = false;
        }

        if (!datosValidos) {
            return;
        }

        // Obtengo el usuario autenticado
        FirebaseUser usuario = auth.getCurrentUser();

        if (usuario == null) {
            volverAlLogin();
            return;
        }

        String correo = usuario.getEmail();

        if (correo == null || correo.isEmpty()) {

            mostrarError(
                    "No se ha podido obtener el correo de tu cuenta."
            );

            return;
        }

        // Desactivo temporalmente el formulario
        cambiarEstadoGuardado(true);

        // Preparo las credenciales para comprobar
        // la contraseña actual
        AuthCredential credencial =
                EmailAuthProvider.getCredential(correo, actual);

        // Reautentico al usuario mediante Firebase
        usuario.reauthenticate(credencial)
                .addOnCompleteListener(task -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    if (task.isSuccessful()) {

                        // Si la contraseña actual es correcta,
                        // actualizo la contraseña
                        actualizarContrasena(usuario, nueva);

                    } else {

                        cambiarEstadoGuardado(false);

                        if (task.getException()
                                instanceof FirebaseAuthInvalidCredentialsException) {

                            tilContrasenaActual.setError(
                                    "La contraseña actual es incorrecta"
                            );

                        } else {

                            mostrarError(
                                    "No se ha podido verificar tu identidad. "
                                            + "Inténtalo de nuevo."
                            );
                        }
                    }
                });
    }

    // ========================================
    // ACTUALIZAR CONTRASENA EN FIREBASE
    // ========================================

    private void actualizarContrasena(
            FirebaseUser usuario,
            String nueva
    ) {

        FirebaseUser usuarioActual = auth.getCurrentUser();

        if (usuarioActual == null ||
                !usuario.getUid().equals(usuarioActual.getUid())) {

            volverAlLogin();
            return;
        }

        usuario.updatePassword(nueva)
                .addOnCompleteListener(task -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    cambiarEstadoGuardado(false);

                    if (task.isSuccessful()) {

                        // Limpio los campos de contraseña
                        etContrasenaActual.setText("");
                        etNuevaContrasena.setText("");
                        etRepetirNuevaContrasena.setText("");

                        Toast.makeText(
                                this,
                                "Contraseña modificada correctamente",
                                Toast.LENGTH_SHORT
                        ).show();

                        // Regreso a Mi cuenta
                        finish();

                    } else {

                        if (task.getException()
                                instanceof FirebaseAuthWeakPasswordException) {

                            tilNuevaContrasena.setError(
                                    "La contraseña no cumple "
                                            + "los requisitos de seguridad"
                            );

                        } else {

                            mostrarError(
                                    "No se ha podido cambiar la contraseña. "
                                            + "Inténtalo de nuevo."
                            );
                        }
                    }
                });
    }

    // ========================================
    // OBTENER EL TEXTO DE UN CAMPO
    // ========================================

    private String obtenerTexto(TextInputEditText campo) {

        if (campo.getText() != null) {
            return campo.getText().toString();
        }

        return "";
    }

    // ========================================
    // LIMPIAR LOS MENSAJES DE ERROR
    // ========================================

    private void limpiarErrores() {

        tilContrasenaActual.setError(null);
        tilNuevaContrasena.setError(null);
        tilRepetirNuevaContrasena.setError(null);

        tvErrorCambiarContrasena.setVisibility(View.GONE);
    }

    // ========================================
    // MOSTRAR ERROR GENERAL
    // ========================================

    private void mostrarError(String mensaje) {

        tvErrorCambiarContrasena.setText(mensaje);
        tvErrorCambiarContrasena.setVisibility(View.VISIBLE);
    }

    // ========================================
    // ESTADO DEL FORMULARIO
    // ========================================

    private void cambiarEstadoGuardado(boolean estado) {

        guardando = estado;

        btnGuardarContrasena.setEnabled(!estado);
        btnVolverContrasena.setEnabled(!estado);
        btnVolverCambiarContrasena.setEnabled(!estado);

        tilContrasenaActual.setEnabled(!estado);
        tilNuevaContrasena.setEnabled(!estado);
        tilRepetirNuevaContrasena.setEnabled(!estado);

        if (estado) {

            btnGuardarContrasena.setText("Cambiando...");

        } else {

            btnGuardarContrasena.setText("Cambiar contraseña");
        }
    }

    // ========================================
    // VOLVER AL INICIO DE SESION
    // ========================================

    private void volverAlLogin() {

        Intent intent = new Intent(
                CambiarContrasenaActivity.this,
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
