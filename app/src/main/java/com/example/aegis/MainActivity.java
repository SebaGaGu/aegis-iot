package com.example.aegis;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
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

import com.example.aegis.deteccion_golpes.Deteccion_golpes;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

public class MainActivity extends AppCompatActivity {

    // ========================================
    // ELEMENTOS DE MI PANTALLA DE INICIO
    // ========================================

    private TextView tvSaludo;
    private TextView tvNombreMaletaInicio;
    private TextView tvEstadoMaletaInicio;
    private TextView tvVigilanciaInicio;
    private TextView tvMensajeInicio;
    private TextView tvEventosRecientes;

    // Botones principales
    private Button btnActualizarInicio;
    private Button btnVincularMaleta;

    // Accesos rapidos
    private View btnMiMaleta;
    private View btnHistorial;

    // Tres puntitos de la cabecera
    private View btnMasOpciones;

    // Componente comun de navegacion
    private View barraNavegacion;

    // Firebase Authentication y Firestore
    private FirebaseAuth auth;
    private FirebaseFirestore db;

    // Colores que utilizamos en AEGIS
    private final int COLOR_VERDE =
            Color.parseColor("#35765C");

    private final int COLOR_ROJO =
            Color.parseColor("#BD4A43");

    private final int COLOR_GRIS =
            Color.parseColor("#526777");

    // ========================================
    // INICIAR LA PANTALLA PRINCIPAL
    // ========================================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Configuro la pantalla para utilizar
        // correctamente el espacio del movil
        EdgeToEdge.enable(this);

        // Cargo el diseño que hemos creado
        setContentView(R.layout.activity_main);

        // Ajusto los margenes de las barras del sistema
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
        // RELACIONO LOS TEXTVIEW CON EL XML
        // ====================================

        tvSaludo =
                findViewById(R.id.tvSaludo);

        tvNombreMaletaInicio =
                findViewById(R.id.tvNombreMaletaInicio);

        tvEstadoMaletaInicio =
                findViewById(R.id.tvEstadoMaletaInicio);

        tvVigilanciaInicio =
                findViewById(R.id.tvVigilanciaInicio);

        tvMensajeInicio =
                findViewById(R.id.tvMensajeInicio);

        tvEventosRecientes =
                findViewById(R.id.tvEventosRecientes);

        // ====================================
        // RELACIONO LOS BOTONES CON EL XML
        // ====================================

        btnActualizarInicio =
                findViewById(R.id.btnActualizarInicio);

        btnVincularMaleta =
                findViewById(R.id.btnVincularMaleta);

        // Accesos rapidos
        btnMiMaleta =
                findViewById(R.id.btnMiMaleta);

        btnHistorial =
                findViewById(R.id.btnHistorial);

        // Tres puntitos de la cabecera
        btnMasOpciones =
                findViewById(R.id.btnMasOpciones);

        // Barra inferior comun
        barraNavegacion =
                findViewById(R.id.barraNavegacion);

        // ====================================
        // INICIALIZO FIREBASE
        // ====================================

        auth = FirebaseAuth.getInstance();

        db = FirebaseFirestore.getInstance();

        // ====================================
        // CONFIGURO LOS BOTONES PRINCIPALES
        // ====================================

        // Cuando pulso Actualizar vuelvo a
        // consultar los datos de Firestore
        btnActualizarInicio.setOnClickListener(v ->
                cargarDatosMaleta()
        );

        // La vinculacion aun no esta integrada
        btnVincularMaleta.setOnClickListener(v -> {

            Toast.makeText(
                    this,
                    "La vinculación de maletas todavía no está disponible",
                    Toast.LENGTH_LONG
            ).show();
        });

        // ====================================
        // CONFIGURO LOS ACCESOS RAPIDOS
        // ====================================


        // ====================================
        // ACCESO A MI MALETA - T20
        // ====================================

        // Ahora abro la pantalla Mi maleta
        // que hemos incorporado al proyecto.
        btnMiMaleta.setOnClickListener(v ->
                abrirMiMaleta()
        );


        // Abro el historial actual
        btnHistorial.setOnClickListener(v ->
                abrirHistorial()
        );

        // ====================================
        // CONFIGURO LOS TRES PUNTITOS
        // ====================================

        btnMasOpciones.setOnClickListener(v ->
                mostrarMenuOpciones()
        );

        // ====================================
        // CONFIGURO LA NAVEGACION GLOBAL
        // ====================================

        // Utilizo el componente comun que
        // hemos creado para todas las pantallas
        NavegacionAEGIS.configurar(
                this,
                barraNavegacion,
                NavegacionAEGIS.INICIO
        );

        // ====================================
        // EVENTOS RECIENTES
        // ====================================

        // Todavia no consulto eventos porque
        // falta integrar el historial completo
        tvEventosRecientes.setText(
                "El resumen de eventos estará disponible " +
                        "cuando se integre el historial completo."
        );
    }

    // ========================================
    // ACTUALIZAR AL ENTRAR EN INICIO
    // ========================================

    @Override
    protected void onResume() {
        super.onResume();

        // Compruebo si el usuario sigue identificado
        if (!mostrarUsuario()) {
            return;
        }

        // Consulto los datos al entrar o volver
        cargarDatosMaleta();
    }

    // ========================================
    // MOSTRAR EL USUARIO AUTENTICADO
    // ========================================

    private boolean mostrarUsuario() {

        // Obtengo el usuario de Firebase
        FirebaseUser usuario = auth.getCurrentUser();

        // Si no hay sesion, vuelvo al login
        if (usuario == null) {
            volverAlLogin();
            return false;
        }

        // Obtengo su nombre
        String nombre = usuario.getDisplayName();

        // Si no tiene nombre, utilizo uno por defecto
        if (nombre == null || nombre.trim().isEmpty()) {
            nombre = "usuario";
        }

        // Muestro el mensaje de bienvenida
        tvSaludo.setText("Bienvenido, " + nombre);

        return true;
    }

    // ========================================
    // CONSULTAR EL ESTADO DE LA MALETA
    // ========================================

    private void cargarDatosMaleta() {

        // Compruebo el usuario autenticado
        FirebaseUser usuario = auth.getCurrentUser();

        if (usuario == null) {
            volverAlLogin();
            return;
        }

        // Desactivo Actualizar durante la consulta
        btnActualizarInicio.setEnabled(false);

        // Indico que estoy consultando Firebase
        tvNombreMaletaInicio.setText(
                "Consultando maleta..."
        );

        tvEstadoMaletaInicio.setText(
                "Consultando..."
        );

        tvEstadoMaletaInicio.setTextColor(
                COLOR_GRIS
        );

        tvVigilanciaInicio.setText(
                "Consultando..."
        );

        tvVigilanciaInicio.setTextColor(
                COLOR_GRIS
        );

        tvMensajeInicio.setText(
                "Consultando información de Firestore..."
        );

        tvMensajeInicio.setTextColor(
                COLOR_GRIS
        );

        // ====================================
        // CONSULTA A FIRESTORE
        // ====================================

        // Busco las maletas asociadas
        // al UID del usuario identificado
        db.collection("Usuarios")
                .document(usuario.getUid())
                .collection("Maletas")
                .get()
                .addOnSuccessListener(resultado -> {

                    // Compruebo que la pantalla siga abierta
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    btnActualizarInicio.setEnabled(true);

                    // ====================================
                    // USUARIO SIN MALETAS
                    // ====================================

                    if (resultado.isEmpty()) {

                        tvNombreMaletaInicio.setText(
                                "Sin maleta asociada"
                        );

                        tvEstadoMaletaInicio.setText(
                                "Sin información"
                        );

                        tvEstadoMaletaInicio.setTextColor(
                                COLOR_GRIS
                        );

                        tvVigilanciaInicio.setText(
                                "No disponible"
                        );

                        tvVigilanciaInicio.setTextColor(
                                COLOR_GRIS
                        );

                        tvMensajeInicio.setText(
                                "No hay ninguna maleta asociada a esta cuenta."
                        );

                        return;
                    }

                    // ====================================
                    // USUARIO CON VARIAS MALETAS
                    // ====================================

                    if (resultado.size() > 1) {

                        // No selecciono una maleta al azar
                        tvNombreMaletaInicio.setText(
                                "Varias maletas asociadas"
                        );

                        tvEstadoMaletaInicio.setText(
                                "Sin seleccionar"
                        );

                        tvEstadoMaletaInicio.setTextColor(
                                COLOR_GRIS
                        );

                        tvVigilanciaInicio.setText(
                                "Sin seleccionar"
                        );

                        tvVigilanciaInicio.setTextColor(
                                COLOR_GRIS
                        );

                        tvMensajeInicio.setText(
                                "Hay varias maletas asociadas. " +
                                        "El resumen individual estará disponible " +
                                        "cuando se integre Mi maleta."
                        );

                        return;
                    }

                    // ====================================
                    // USUARIO CON UNA MALETA
                    // ====================================

                    DocumentSnapshot maleta =
                            resultado.getDocuments().get(0);

                    // Muestro los datos de esta maleta
                    mostrarEstadoMaleta(maleta);

                })
                .addOnFailureListener(error -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    btnActualizarInicio.setEnabled(true);

                    // Muestro un mensaje de error
                    tvNombreMaletaInicio.setText(
                            "Mi maleta AEGIS"
                    );

                    tvEstadoMaletaInicio.setText(
                            "Estado no disponible"
                    );

                    tvEstadoMaletaInicio.setTextColor(
                            COLOR_GRIS
                    );

                    tvVigilanciaInicio.setText(
                            "No disponible"
                    );

                    tvVigilanciaInicio.setTextColor(
                            COLOR_GRIS
                    );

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
    // MOSTRAR LOS DATOS DE LA MALETA
    // ========================================

    private void mostrarEstadoMaleta(
            DocumentSnapshot maleta) {

        // Obtengo el nombre de la maleta
        String nombre = maleta.getString("nombre");

        // Si no tiene nombre, utilizo uno por defecto
        if (nombre == null || nombre.trim().isEmpty()) {
            nombre = "Mi maleta AEGIS";
        }

        tvNombreMaletaInicio.setText(nombre);

        // Consulto los estados que estan
        // guardados en el documento de Firestore
        Boolean conectada =
                maleta.getBoolean("maleta_conectada");

        Boolean vigilancia =
                maleta.getBoolean("vigilancia_activada");

        // ====================================
        // ESTADO DE CONEXION
        // ====================================

        if (conectada == null) {

            tvEstadoMaletaInicio.setText(
                    "Estado desconocido"
            );

            tvEstadoMaletaInicio.setTextColor(
                    COLOR_GRIS
            );

        } else if (conectada) {

            tvEstadoMaletaInicio.setText(
                    "Conectada (según Firestore)"
            );

            tvEstadoMaletaInicio.setTextColor(
                    COLOR_VERDE
            );

        } else {

            tvEstadoMaletaInicio.setText(
                    "Sin conectar"
            );

            tvEstadoMaletaInicio.setTextColor(
                    COLOR_GRIS
            );
        }

        // ====================================
        // ESTADO DE VIGILANCIA
        // ====================================

        if (vigilancia == null) {

            tvVigilanciaInicio.setText(
                    "Vigilancia desconocida"
            );

            tvVigilanciaInicio.setTextColor(
                    COLOR_GRIS
            );

        } else if (vigilancia) {

            tvVigilanciaInicio.setText(
                    "Vigilancia activada"
            );

            tvVigilanciaInicio.setTextColor(
                    COLOR_VERDE
            );

        } else {

            tvVigilanciaInicio.setText(
                    "Vigilancia desactivada"
            );

            tvVigilanciaInicio.setTextColor(
                    COLOR_ROJO
            );
        }

        // Aclaro que la informacion procede
        // de los valores guardados en Firestore
        tvMensajeInicio.setText(
                "Datos obtenidos de Firestore. " +
                        "La conexión física no se comprueba en tiempo real."
        );

        tvMensajeInicio.setTextColor(
                COLOR_GRIS
        );
    }

    // ========================================
    // MOSTRAR EL MENU DE TRES PUNTITOS
    // ========================================

    private void mostrarMenuOpciones() {

        // Creo el menu de la cabecera
        PopupMenu menu = new PopupMenu(
                this,
                btnMasOpciones
        );

        // Añado la opcion Acerca de
        menu.getMenu().add(0, 1, 0, "Acerca de");

        // Detecto cuando selecciono una opcion
        menu.setOnMenuItemClickListener(item -> {

            if (item.getItemId() == 1) {

                // Abro la pantalla de nuestro compañero
                abrirAcercaDe();

                return true;
            }

            return false;
        });

        // Muestro el menu
        menu.show();
    }

    // ========================================
    // ABRIR ACERCA DE
    // ========================================

    private void abrirAcercaDe() {

        // Esta Activity ya existe en Develop
        Intent intent = new Intent(
                MainActivity.this,
                AcercaDeActivity.class
        );

        startActivity(intent);
    }

    // ========================================
    // ABRIR MI MALETA - T20
    // ========================================

    private void abrirMiMaleta() {

        // Creo el Intent para abrir la pantalla
        // donde consulto la maleta y sus alertas.
        Intent intent = new Intent(
                MainActivity.this,
                MiMaletaActivity.class
        );

        // Abro la pantalla Mi maleta
        startActivity(intent);
    }

    // ========================================
    // ABRIR HISTORIAL
    // ========================================

    private void abrirHistorial() {

        // Utilizo la pantalla de detecciones
        // que ya existe en Develop
        Intent intent = new Intent(
                MainActivity.this,
                Deteccion_golpes.class
        );

        startActivity(intent);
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
        // para impedir acceder sin iniciar sesion
        intent.addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);
        finish();
    }
}
