package com.example.aegis;

import android.os.Bundle;
import android.util.Log;
import android.util.Patterns;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;

public class RegistroActivity extends AppCompatActivity {

    private static final String TAG = "RegistroActivity";

    private EditText etCorreo, etContrasena, etRepetir;
    private Button btnCrearCuenta;
    private TextView tvIrLogin;
    private FirebaseAuth auth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_registro);

        // Conectamos los elementos de la pantalla
        etCorreo = findViewById(R.id.etCorreoRegistro);
        etContrasena = findViewById(R.id.etContrasenaRegistro);
        etRepetir = findViewById(R.id.etRepetirContrasena);
        btnCrearCuenta = findViewById(R.id.btnCrearCuenta);
        tvIrLogin = findViewById(R.id.tvIrLogin);

        // Inicializamos Firebase Authentication
        auth = FirebaseAuth.getInstance();

        // Boton para crear una nueva cuenta
        btnCrearCuenta.setOnClickListener(v -> crearCuenta());

        // Volvemos a la pantalla de inicio de sesion
        tvIrLogin.setOnClickListener(v -> finish());
    }

    private void crearCuenta() {

        // Recogemos los datos introducidos
        String correo = etCorreo.getText().toString().trim();
        String contrasena = etContrasena.getText().toString();
        String repetir = etRepetir.getText().toString();

        // Comprobamos que se haya escrito el correo
        if (correo.isEmpty()) {
            etCorreo.setError("Introduce tu correo");
            etCorreo.requestFocus();
            return;
        }

        // Comprobamos el formato del correo
        if (!Patterns.EMAIL_ADDRESS.matcher(correo).matches()) {
            etCorreo.setError("Correo electronico no valido");
            etCorreo.requestFocus();
            return;
        }

        // Comprobamos que haya una contraseña
        if (contrasena.isEmpty()) {
            etContrasena.setError("Introduce una contraseña");
            etContrasena.requestFocus();
            return;
        }

        // Firebase requiere al menos 6 caracteres
        if (contrasena.length() < 6) {
            etContrasena.setError(
                    "La contraseña debe tener al menos 6 caracteres");
            etContrasena.requestFocus();
            return;
        }

        // Comprobamos que las contraseñas coincidan
        if (!contrasena.equals(repetir)) {
            etRepetir.setError("Las contraseñas no coinciden");
            etRepetir.requestFocus();
            return;
        }

        // Desactivamos el boton durante el registro
        btnCrearCuenta.setEnabled(false);

        // Creamos el usuario en Firebase Authentication
        auth.createUserWithEmailAndPassword(correo, contrasena)
                .addOnCompleteListener(this, task -> {

                    if (task.isSuccessful() && auth.getCurrentUser() != null) {

                        FirebaseUser usuario = auth.getCurrentUser();

                        // Obtenemos el nombre a partir del correo
                        String nombre = correo.contains("@")
                                ? correo.split("@")[0]
                                : correo;

                        // Actualizamos el nombre en Firebase Authentication
                        UserProfileChangeRequest profileUpdates =
                                new UserProfileChangeRequest.Builder()
                                        .setDisplayName(nombre)
                                        .build();

                        usuario.updateProfile(profileUpdates)
                                .addOnCompleteListener(perfil -> {

                                    if (!perfil.isSuccessful()) {
                                        Log.e(
                                                TAG,
                                                "Error al actualizar el nombre",
                                                perfil.getException()
                                        );
                                    }

                                    // Creamos el perfil y la subcoleccion Maletas
                                    GestionUsuarioFirestore.asegurarPerfil(usuario)
                                            .addOnCompleteListener(resultado -> {

                                                // Cerramos la sesion despues de guardar
                                                auth.signOut();

                                                if (isFinishing() || isDestroyed()) {
                                                    return;
                                                }

                                                btnCrearCuenta.setEnabled(true);

                                                if (resultado.isSuccessful()
                                                        && perfil.isSuccessful()) {

                                                    Toast.makeText(
                                                            this,
                                                            "Cuenta creada correctamente",
                                                            Toast.LENGTH_SHORT
                                                    ).show();

                                                } else {

                                                    if (!resultado.isSuccessful()) {
                                                        Log.e(
                                                                "AEGIS_FIRESTORE",
                                                                "Error al crear el perfil",
                                                                resultado.getException()
                                                        );
                                                    }

                                                    Toast.makeText(
                                                            this,
                                                            "Cuenta creada, pero no se ha podido guardar el perfil completamente.",
                                                            Toast.LENGTH_LONG
                                                    ).show();
                                                }

                                                // Regresamos a LoginActivity
                                                finish();
                                            });
                                });

                    } else {

                        btnCrearCuenta.setEnabled(true);

                        Toast.makeText(
                                this,
                                "No se pudo crear la cuenta. "
                                        + "Comprueba los datos o si ya existe.",
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }
}