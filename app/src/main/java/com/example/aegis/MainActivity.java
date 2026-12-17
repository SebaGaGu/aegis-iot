package com.example.aegis;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FieldPath;
import com.example.aegis.ServicioNotificacionAegis;

public class MainActivity extends AppCompatActivity {

    // ========================================
    // ELEMENTOS DE LA PANTALLA INICIO
    // ========================================

    private TextView tvSaludo;
    private TextView tvSinMaletasInicio;
    private TextView tvMensajeInicio;
    private TextView tvEventosRecientes;

    private Button btnActualizarInicio;
    private Button btnVincularMaleta;

    private View btnMasOpciones;
    private View barraNavegacion;

    // ========================================
    // RECYCLERVIEW DE MALETAS
    // ========================================

    // Aqui voy a mostrar todas las maletas
    // que el usuario tenga guardadas en Firebase
    private RecyclerView rvMaletasInicio;

    // Adaptador que rellena las tarjetas
    // con los datos obtenidos de Firestore
    private AdaptadorMaletasInicio adaptadorMaletas;

    // ========================================
    // FIREBASE
    // ========================================

    private FirebaseAuth auth;
    private FirebaseFirestore db;

    // Colores que utilizo en AEGIS
    private static final int COLOR_GRIS =
            Color.parseColor("#526777");

    private static final int COLOR_ROJO =
            Color.parseColor("#BD4A43");

    // ========================================
    // INICIAR LA PANTALLA
    // ========================================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Configuro los bordes de la pantalla
        EdgeToEdge.enable(this);

        // Cargo el nuevo diseño de Inicio
        setContentView(R.layout.activity_main);

        // Iniciar servicio en segundo plano de notificaciones y permisos
        iniciarServicioNotificaciones();
        comprobarYSolicitarPermisos();

        // Ajusto el contenido a las barras del sistema
        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main),
                (v, insets) -> {

                    Insets barras = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                    );

                    v.setPadding(
                            barras.left,
                            barras.top,
                            barras.right,
                            barras.bottom
                    );

                    return insets;
                }
        );

        // ====================================
        // RELACIONO LOS ELEMENTOS CON EL XML
        // ====================================

        tvSaludo = findViewById(R.id.tvSaludo);

        tvSinMaletasInicio =
                findViewById(R.id.tvSinMaletasInicio);

        tvMensajeInicio =
                findViewById(R.id.tvMensajeInicio);

        tvEventosRecientes =
                findViewById(R.id.tvEventosRecientes);

        btnActualizarInicio =
                findViewById(R.id.btnActualizarInicio);

        btnVincularMaleta =
                findViewById(R.id.btnVincularMaleta);

        btnMasOpciones =
                findViewById(R.id.btnMasOpciones);

        barraNavegacion =
                findViewById(R.id.barraNavegacion);

        rvMaletasInicio =
                findViewById(R.id.rvMaletasInicio);

        // ====================================
        // INICIALIZO FIREBASE
        // ====================================

        auth = FirebaseAuth.getInstance();

        db = FirebaseFirestore.getInstance();

        // ====================================
        // CONFIGURO EL RECYCLERVIEW
        // ====================================

        configurarRecyclerView();

        // ====================================
        // CONFIGURO LOS BOTONES
        // ====================================

        // Cuando pulso Actualizar vuelvo
        // a consultar las maletas en Firebase
        btnActualizarInicio.setOnClickListener(v ->
                cargarMaletas()
        );

        // La vinculacion fisica de maletas
        btnVincularMaleta.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, ConexionMaletaActivity.class);
            startActivity(intent);
        });

        // Menu de tres puntitos
        btnMasOpciones.setOnClickListener(v ->
                mostrarMenuOpciones()
        );

        // ====================================
        // BARRA GLOBAL DE NAVEGACION
        // ====================================

        NavegacionAEGIS.configurar(
                this,
                barraNavegacion,
                NavegacionAEGIS.INICIO
        );

        // ====================================
        // EVENTOS RECIENTES
        // ====================================

        // Mantengo este apartado pendiente
        // hasta integrar el resumen del historial
        tvEventosRecientes.setText(
                "El resumen de eventos estará disponible " +
                        "cuando se integre el historial completo."
        );
    }

    // ========================================
    // CONFIGURAR EL RECYCLERVIEW
    // ========================================

    private void configurarRecyclerView() {

        // Muestro las tarjetas una debajo de otra
        rvMaletasInicio.setLayoutManager(
                new LinearLayoutManager(this)
        );

        // Evito que el RecyclerView tenga
        // un desplazamiento independiente
        // porque ya esta dentro del ScrollView
        rvMaletasInicio.setNestedScrollingEnabled(false);

        // Creo el adaptador que hemos desarrollado
        adaptadorMaletas = new AdaptadorMaletasInicio(
                idMaleta -> {

                    // Cuando pulso una tarjeta,
                    // abro la pantalla Mi maleta
                    Intent intent = new Intent(
                            MainActivity.this,
                            MiMaletaActivity.class
                    );

                    // Envio el ID de la maleta pulsada.
                    // Despues adaptaremos MiMaletaActivity
                    // para seleccionar ese ID directamente.
                    intent.putExtra(
                            "idMaletaSeleccionada",
                            idMaleta
                    );

                    startActivity(intent);
                }
        );

        // Asigno el adaptador al RecyclerView
        rvMaletasInicio.setAdapter(adaptadorMaletas);
    }

    // ========================================
    // ACTUALIZAR AL ENTRAR EN INICIO
    // ========================================

    @Override
    protected void onResume() {
        super.onResume();

        // Compruebo que hay una sesion abierta
        if (!mostrarUsuario()) {
            return;
        }

        // Consulto las maletas al abrir Inicio
        // o al volver desde otra pantalla
        cargarMaletas();
    }

    // ========================================
    // MOSTRAR EL USUARIO AUTENTICADO
    // ========================================

    private boolean mostrarUsuario() {

        FirebaseUser usuario = auth.getCurrentUser();

        // Si no hay usuario vuelvo al Login
        if (usuario == null) {
            volverAlLogin();
            return false;
        }

        // Obtengo el nombre de Firebase
        String nombre = usuario.getDisplayName();

        if (nombre == null || nombre.trim().isEmpty()) {
            nombre = "usuario";
        }

        tvSaludo.setText("Bienvenido, " + nombre);

        return true;
    }

    // ========================================
    // CONSULTAR TODAS LAS MALETAS EN FIRESTORE
    // ========================================

    private void cargarMaletas() {

        FirebaseUser usuario = auth.getCurrentUser();

        if (usuario == null) {
            volverAlLogin();
            return;
        }

        // Desactivo el boton mientras consulto
        btnActualizarInicio.setEnabled(false);

        // Oculto el mensaje de lista vacia
        // hasta saber si hay maletas
        tvSinMaletasInicio.setVisibility(View.GONE);

        tvMensajeInicio.setText(
                "Consultando maletas"
        );

        tvMensajeInicio.setTextColor(COLOR_GRIS);

        // ====================================
        // CONSULTA A FIRESTORE
        // ====================================

        // Antes consultabamos una sola maleta.
        // Ahora recupero todos los documentos
        // asociados al usuario identificado.

        db.collection("Usuarios")
                .document(usuario.getUid())
                .collection("Maletas")
                .whereNotEqualTo(
                        FieldPath.documentId(),
                        GestionUsuarioFirestore.DOCUMENTO_INICIAL
                )
                .get()
                .addOnSuccessListener(resultado -> {

                    // Compruebo que la Activity exista
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    btnActualizarInicio.setEnabled(true);

                    // Paso todas las maletas al adaptador
                    adaptadorMaletas.actualizarMaletas(
                            resultado.getDocuments()
                    );

                    // ====================================
                    // USUARIO SIN MALETAS
                    // ====================================

                    if (resultado.isEmpty()) {

                        // No hay documentos en la coleccion
                        tvSinMaletasInicio.setVisibility(
                                View.VISIBLE
                        );

                        tvMensajeInicio.setText(
                                "No hay maletas asociadas a esta cuenta."
                        );

                        return;
                    }

                    // ====================================
                    // USUARIO CON UNA O VARIAS MALETAS
                    // ====================================

                    tvSinMaletasInicio.setVisibility(
                            View.GONE
                    );

                    tvMensajeInicio.setText("");

                })
                .addOnFailureListener(error -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    btnActualizarInicio.setEnabled(true);

                    // Limpio los datos anteriores para
                    // no mostrar informacion desactualizada
                    adaptadorMaletas.actualizarMaletas(null);

                    tvSinMaletasInicio.setVisibility(
                            View.GONE
                    );

                    // Informo de que ha fallado la consulta
                    tvMensajeInicio.setText(
                            "Error al consultar Firestore. " +
                                    "Comprueba Internet y los permisos."
                    );

                    tvMensajeInicio.setTextColor(
                            COLOR_ROJO
                    );
                });
    }

    // ========================================
    // MENU DE TRES PUNTITOS
    // ========================================

    private void mostrarMenuOpciones() {

        PopupMenu menu = new PopupMenu(
                this,
                btnMasOpciones
        );

        // Añado la opcion Acerca de
        menu.getMenu().add(
                0,
                1,
                0,
                "Acerca de"
        );

        menu.setOnMenuItemClickListener(item -> {

            if (item.getItemId() == 1) {

                // Abro la pantalla de nuestro compañero
                Intent intent = new Intent(
                        MainActivity.this,
                        AcercaDeActivity.class
                );

                startActivity(intent);

                return true;
            }

            return false;
        });

        menu.show();
    }

    // ========================================
    // VOLVER AL LOGIN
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

        // Limpio las pantallas anteriores
        // para impedir volver sin iniciar sesion
        intent.addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);
        finish();
    }

    private void iniciarServicioNotificaciones() {
        try {
            Intent intencionServicio = new Intent(this, ServicioNotificacionAegis.class);
            stopService(intencionServicio);
            startService(intencionServicio);
        } catch (Exception e) {
            Log.e("MainActivity", "Error al iniciar servicio de notificaciones", e);
        }
    }

    private void comprobarYSolicitarPermisos() {
        if (androidx.core.content.ContextCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_FINE_LOCATION) != android.content.pm.PackageManager.PERMISSION_GRANTED
                || (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU && androidx.core.content.ContextCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED)) {

            String[] permisos = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU ?
                    new String[]{android.Manifest.permission.ACCESS_FINE_LOCATION, android.Manifest.permission.ACCESS_COARSE_LOCATION, android.Manifest.permission.POST_NOTIFICATIONS} :
                    new String[]{android.Manifest.permission.ACCESS_FINE_LOCATION, android.Manifest.permission.ACCESS_COARSE_LOCATION};

            androidx.core.app.ActivityCompat.requestPermissions(this, permisos, 101);
        }
    }
}
