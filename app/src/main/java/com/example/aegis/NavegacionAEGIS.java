package com.example.aegis;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.util.Log;
import android.view.View;
import android.widget.TextView;

import com.example.aegis.deteccion_golpes.Deteccion_golpes;

public class NavegacionAEGIS {

    // ========================================
    // IDENTIFICADORES DE LAS PANTALLAS
    // ========================================

    public static final int INICIO = 0;
    public static final int MI_MALETA = 1;
    public static final int HISTORIAL = 2;
    public static final int MI_CUENTA = 3;

    // Colores oficiales de AEGIS
    private static final int COLOR_AZUL =
            Color.parseColor("#236B97");

    private static final int COLOR_GRIS =
            Color.parseColor("#526777");

    private static final int COLOR_FONDO_ACTIVO =
            Color.parseColor("#E4EDF3");

    // ========================================
    // CONFIGURAR LA BARRA DE NAVEGACION
    // ========================================

    public static void configurar(
            Activity pantalla,
            View barra,
            int seccionActual) {

        // Compruebo que la barra exista
        if (barra == null) {
            Log.e("AEGIS",
                    "No se ha encontrado la barra de navegación");
            return;
        }

        // Busco los cuatro accesos del XML comun
        View navInicio =
                barra.findViewById(R.id.navInicio);

        View navMiMaleta =
                barra.findViewById(R.id.navMiMaleta);

        View navHistorial =
                barra.findViewById(R.id.navHistorial);

        View navMiCuenta =
                barra.findViewById(R.id.navMiCuenta);

        // Busco los textos de los accesos
        TextView txtInicio =
                barra.findViewById(R.id.txtNavInicio);

        TextView txtMiMaleta =
                barra.findViewById(R.id.txtNavMiMaleta);

        TextView txtHistorial =
                barra.findViewById(R.id.txtNavHistorial);

        TextView txtMiCuenta =
                barra.findViewById(R.id.txtNavMiCuenta);

        // ====================================
        // CONFIGURAR LOS BOTONES
        // ====================================

        // Cuando pulso Inicio
        navInicio.setOnClickListener(v ->
                abrirPantalla(pantalla, MainActivity.class)
        );

        // Cuando pulso Mi maleta
        navMiMaleta.setOnClickListener(v ->
                abrirPantalla(pantalla, MiMaletaActivity.class)
        );

        // Cuando pulso Historial
        navHistorial.setOnClickListener(v ->
                abrirPantalla(pantalla, Deteccion_golpes.class)
        );

        // Cuando pulso Mi cuenta
        navMiCuenta.setOnClickListener(v ->
                abrirPantalla(pantalla, CuentaActivity.class)
        );

        // ====================================
        // MARCAR LA PANTALLA ACTUAL
        // ====================================

        // Destaco Inicio si estoy en Inicio
        marcarSeleccion(
                navInicio,
                txtInicio,
                seccionActual == INICIO
        );

        // Destaco Mi maleta si estoy en Mi maleta
        marcarSeleccion(
                navMiMaleta,
                txtMiMaleta,
                seccionActual == MI_MALETA
        );

        // Destaco Historial si estoy en Historial
        marcarSeleccion(
                navHistorial,
                txtHistorial,
                seccionActual == HISTORIAL
        );

        // Destaco Mi cuenta si estoy en Mi cuenta
        marcarSeleccion(
                navMiCuenta,
                txtMiCuenta,
                seccionActual == MI_CUENTA
        );
    }

    // ========================================
    // ABRIR UNA PANTALLA
    // ========================================

    private static void abrirPantalla(
            Activity pantalla,
            Class<?> destino) {

        // Si ya estoy en esa pantalla,
        // no necesito abrirla otra vez
        if (pantalla.getClass().equals(destino)) {
            return;
        }

        // Preparo la navegacion
        Intent intent = new Intent(
                pantalla,
                destino
        );

        // Evito crear copias innecesarias
        // de pantallas que ya estan abiertas
        intent.addFlags(
                Intent.FLAG_ACTIVITY_CLEAR_TOP |
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
        );

        // Abro la pantalla correspondiente
        pantalla.startActivity(intent);
    }

    // ========================================
    // DESTACAR LA SECCION ACTUAL
    // ========================================

    private static void marcarSeleccion(
            View boton,
            TextView texto,
            boolean seleccionado) {

        if (seleccionado) {

            // Fondo azul claro para la pantalla actual
            boton.setBackgroundColor(COLOR_FONDO_ACTIVO);

            // Texto azul y en negrita
            texto.setTextColor(COLOR_AZUL);
            texto.setTypeface(null, Typeface.BOLD);

        } else {

            // El resto de botones quedan normales
            boton.setBackgroundColor(Color.TRANSPARENT);

            texto.setTextColor(COLOR_GRIS);
            texto.setTypeface(null, Typeface.NORMAL);
        }
    }
}
