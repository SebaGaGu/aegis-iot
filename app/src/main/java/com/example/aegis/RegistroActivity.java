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
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class RegistroActivity extends AppCompatActivity {

    private static final String TAG = "RegistroActivity";

    private EditText etCorreo, etContrasena, etRepetir;
    private Button btnCrearCuenta;
    private TextView tvIrLogin;

    private FirebaseAuth auth;
    private FirebaseFirestore db;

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

        // Inicializamos Firebase Authentication y Firestore
        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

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
            etContrasena.setError("La contraseña debe tener al menos 6 caracteres");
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
                        FirebaseUser firebaseUser = auth.getCurrentUser();
                        String uid = firebaseUser.getUid();

                        // Extraer el nombre de usuario a partir del correo (ej. "test@test.com" -> "test")
                        String nombre = correo.contains("@") ? correo.split("@")[0] : correo;

                        // Actualizar el perfil del usuario en FirebaseAuth con su nombre
                        UserProfileChangeRequest profileUpdates = new UserProfileChangeRequest.Builder()
                                .setDisplayName(nombre)
                                .build();
                        firebaseUser.updateProfile(profileUpdates);

                        // Crear documento del usuario en Firestore: Usuarios / {UUID}
                        // Campos exactos según consola de Firebase: correo, nombre
                        Map<String, Object> datosUsuario = new HashMap<>();
                        datosUsuario.put("correo", correo);
                        datosUsuario.put("nombre", nombre);

                        db.collection("Usuarios")
                                .document(uid)
                                .set(datosUsuario)
                                .addOnSuccessListener(aVoid -> {
                                    // Inicializar la subcolección "Maletas" para que exista en la consola de Firebase
                                    db.collection("Usuarios")
                                            .document(uid)
                                            .collection("Maletas")
                                            .document("maletaPrueba")
                                            .set(new HashMap<>())
                                            .addOnCompleteListener(taskSub -> {
                                                btnCrearCuenta.setEnabled(true);
                                                Toast.makeText(RegistroActivity.this, "Cuenta creada correctamente", Toast.LENGTH_SHORT).show();
                                                auth.signOut();
                                                finish();
                                            });
                                })
                                .addOnFailureListener(e -> {
                                    btnCrearCuenta.setEnabled(true);
                                    Log.e(TAG, "Error al guardar el usuario en Firestore", e);
                                    Toast.makeText(RegistroActivity.this, "Error al registrar en la base de datos: " + e.getMessage(), Toast.LENGTH_LONG).show();
                                    auth.signOut();
                                    finish();
                                });

                    } else {
                        btnCrearCuenta.setEnabled(true);
                        Toast.makeText(RegistroActivity.this,
                                "No se pudo crear la cuenta. Comprueba los datos o si ya existe.",
                                Toast.LENGTH_LONG).show();
                    }
                });
    }
}
