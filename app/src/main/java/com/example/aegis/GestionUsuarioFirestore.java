
package com.example.aegis;

import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class GestionUsuarioFirestore {

    // Identificador reservado para el documento inicial
    public static final String DOCUMENTO_INICIAL = "_inicial";

    // Compruebo si el usuario tiene un perfil en Firestore
    public static Task<Void> asegurarPerfil(FirebaseUser usuario) {

        FirebaseFirestore db = FirebaseFirestore.getInstance();

        DocumentReference referencia = db
                .collection("Usuarios")
                .document(usuario.getUid());

        // Referencia al documento inicial de Maletas
        DocumentReference referenciaMaletas = referencia
                .collection("Maletas")
                .document(DOCUMENTO_INICIAL);

        // Obtengo el nombre de Authentication
        String nombre = usuario.getDisplayName();

        if (nombre == null || nombre.trim().isEmpty()) {
            nombre = "Usuario de AEGIS";
        }

        // Preparo los datos del usuario
        Map<String, Object> datos = new HashMap<>();

        datos.put("nombre", nombre);
        datos.put("correo", usuario.getEmail());

        return db.runTransaction(transaccion -> {

            // Compruebo si existen los documentos
            boolean existeUsuario =
                    transaccion.get(referencia).exists();

            boolean existeInicial =
                    transaccion.get(referenciaMaletas).exists();

            // Creo el usuario solamente si no existe
            if (!existeUsuario) {
                transaccion.set(referencia, datos);
            }

            // Creo la subcoleccion con un documento vacio
            if (!existeInicial) {
                transaccion.set(
                        referenciaMaletas,
                        new HashMap<String, Object>()
                );
            }

            return null;
        });
    }
}
