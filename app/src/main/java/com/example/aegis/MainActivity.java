package com.example.aegis;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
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

    // Boton de los tres puntitos
    private ImageView btnMasOpciones;

    // Componente comun de navegacion
    private View barraNavegacion;

    // Firebase Authentication y Firestore
    private FirebaseAuth auth;
    private FirebaseFirestore db;

    // Colores oficiales de AEGIS
    private final int COLOR_VERDE =
            Color.parseColor("#35765C");

    private final int COLOR_ROJO =
            Color.parseColor("#BD4A43");

    private final int COLOR_GRIS =
            Color.parseColor("#526777");

    // ========================================
    // INICIAR LA PANTALLA
    // ========================================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Configuro los margenes del movil
        EdgeToEdge.enable(this);

        // Cargo el diseño de Inicio
        setContentView(R.layout.activity_main);

        // Ajusto el contenido a las barras del sistema
        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main),
                (v, insets) -> {

                    Insets systemBars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                    );

                    v.setPadding(
                            systemBars.left,
                            systemBars.top,
                            systemBars.right,
                            systemBars.bottom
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

        // Los tres puntitos de la cabecera
        btnMasOpciones =
                findViewById(R.id.btnMasOpciones);

        // Barra de navegacion comun
        barraNavegacion =
                findViewById(R.id.barraNavegacion);

        // ====================================
        // INICIALIZO FIREBASE
        // ====================================

        auth = FirebaseAuth.getInstance();

        db = FirebaseFirestore.getInstance();

        // ====================================
        // CONFIGURO LOS BOTONES DE INICIO
        // ====================================

        // Actualizo los datos de Firestore
        btnActualizarInicio.setOnClickListener(v ->
                cargarDatosMaleta()
        );

        // La vinculacion aun no esta disponible
        btnVincularMaleta.setOnClickListener(v -> {

            Toast.makeText(
                    this,
                    "La vinculación de maletas todavía no está disponible",
                    Toast.LENGTH_LONG
            ).show();
        });

        // Acceso rapido a Mi maleta
        btnMiMaleta.setOnClickListener(v ->
                abrirMiMaleta()
        );

        // Acceso rapido al historial
        btnHistorial.setOnClickListener(v ->
                abrirHistorial()
        );

        // ====================================
        // CONFIGURO LOS TRES PUNTITOS
        // ====================================

        // Cuando pulso los tres puntos,
        // muestro el menu de opciones
        btnMasOpciones.setOnClickListener(v ->
                mostrarMenuOpciones()
        );

        // ====================================
        // CONFIGURO LA NAVEGACION COMUN
        // ====================================

        // Utilizo la clase que hemos creado
        // para controlar los cuatro botones inferiores
        NavegacionAEGIS.configurar(
                this,
                barraNavegacion,
                NavegacionAEGIS.INICIO
        );

        // ====================================
        // EVENTOS RECIENTES
        // ====================================

        // Los eventos se conectaran al historial
        // cuando este completamente integrado
        tvEventosRecientes.setText(
                "El resumen de eventos estará disponible " +
                        "cuando se integre el historial completo."
        );
    }

    // ========================================
    // MOSTRAR EL MENU DE TRES PUNTITOS
    // ========================================

    private void mostrarMenuOpciones() {

        // Creo un menu que aparece debajo
        // del icono de los tres puntitos
        PopupMenu menu = new PopupMenu(
                this,
                btnMasOpciones
        );

        // Añado la opcion Acerca de
        menu.getMenu().add("Acerca de");

        // Detecto cuando pulso una opcion
        menu.setOnMenuItemClickListener(item -> {

            // Compruebo si he pulsado Acerca de
            if (item.getTitle().toString().equals("Acerca de")) {

                // Abro la pantalla creada
                // por nuestro compañero
                abrirAcercaDe();

                return true;
            }

            return false;
        });

        // Muestro el menu en pantalla
        menu.show();
    }

    // ========================================
    // ABRIR LA PANTALLA ACERCA DE
    // ========================================

    private void abrirAcercaDe() {

        // Abro AcercaDeActivity sin cerrar Inicio
        // para poder regresar con el boton Volver
        Intent intent = new Intent(
                MainActivity.this,
                AcercaDeActivity.class
        );

        startActivity(intent);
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

        // Actualizo el estado al entrar o volver
        cargarDatosMaleta();
    }

    // ========================================
    // MOSTRAR EL USUARIO AUTENTICADO
    // ========================================

    private boolean mostrarUsuario() {

        FirebaseUser usuario = auth.getCurrentUser();

        // Si no hay una sesion abierta,
        // regreso a la pantalla de login
        if (usuario == null) {

            volverAlLogin();
            return false;
        }

        // Obtengo el nombre de Firebase
        String nombre = usuario.getDisplayName();

        // Si el usuario no tiene nombre,
        // utilizo uno por defecto
        if (nombre == null || nombre.trim().isEmpty()) {
            nombre = "usuario";
        }

        // Muestro la bienvenida
        tvSaludo.setText("Bienvenido, " + nombre);

        return true;
    }

    // ========================================
    // CONSULTAR EL ESTADO DE LA MALETA
    // ========================================

    private void cargarDatosMaleta() {

        FirebaseUser usuario = auth.getCurrentUser();

        // Compruebo que haya una sesion abierta
        if (usuario == null) {
            volverAlLogin();
            return;
        }

        // Desactivo temporalmente Actualizar
        btnActualizarInicio.setEnabled(false);

        // Muestro que los datos se estan consultando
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
        // al usuario que ha iniciado sesion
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

                        // No selecciono ninguna maleta al azar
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
                                "Entra en Mi maleta para seleccionar una."
                        );

                        return;
                    }

                    // ====================================
                    // USUARIO CON UNA MALETA
                    // ====================================

                    // Obtengo el documento de la maleta
                    DocumentSnapshot maleta =
                            resultado.getDocuments().get(0);

                    // Muestro su informacion
                    mostrarEstadoMaleta(maleta);

                })
                .addOnFailureListener(error -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    btnActualizarInicio.setEnabled(true);

                    // Muestro un error sin inventar estados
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

    private void mostrarEstadoMaleta(DocumentSnapshot maleta) {

        // Obtengo el nombre de la maleta
        String nombre = maleta.getString("nombre");

        if (nombre == null || nombre.trim().isEmpty()) {
            nombre = "Mi maleta AEGIS";
        }

        tvNombreMaletaInicio.setText(nombre);

        // Obtengo los campos guardados
        // en el documento de Firestore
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

        // Indico de donde procede la informacion
        tvMensajeInicio.setText(
                "Datos obtenidos de Firestore. " +
                        "No se comprueba la conexión física en tiempo real."
        );

        tvMensajeInicio.setTextColor(
                COLOR_GRIS
        );
    }

    // ========================================
    // ABRIR MI MALETA
    // ========================================

    private void abrirMiMaleta() {

        // Abro la pantalla de estado y vigilancia
        Intent intent = new Intent(
                MainActivity.this,
                MiMaletaActivity.class
        );

        startActivity(intent);
    }

    // ========================================
    // ABRIR HISTORIAL
    // ========================================

    private void abrirHistorial() {

        // Esta pantalla ya existe en AEGIS
        // y mas adelante incluira las aperturas

        Intent intent = new Intent(
                MainActivity.this,
                Deteccion_golpes.class
        );

        startActivity(intent);
    }

    // ========================================
    // ABRIR MI CUENTA
    // ========================================

    private void abrirMiCuenta() {

        // Abro la pantalla del usuario
        Intent intent = new Intent(
                MainActivity.this,
                CuentaActivity.class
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

        // Evito regresar a Inicio sin sesion
        intent.addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);
        finish();
    }
}
