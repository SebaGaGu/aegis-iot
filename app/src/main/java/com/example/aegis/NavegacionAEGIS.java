package com.example.aegis;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.util.Log;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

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
    // CONFIGURAR LA BARRA GLOBAL
    // ========================================

    public static void configurar(
            Activity pantalla,
            View barra,
            int seccionActual) {

        // Compruebo que la barra exista
        if (barra == null) {
            Log.e("AEGIS",
                    "No se encuentra la barra de navegación");
            return;
        }

        // ====================================
        // BUSCO LOS CUATRO ACCESOS
        // ====================================

        View navInicio =
                barra.findViewById(R.id.navInicio);

        View navMiMaleta =
                barra.findViewById(R.id.navMiMaleta);

        View navHistorial =
                barra.findViewById(R.id.navHistorial);

        View navMiCuenta =
                barra.findViewById(R.id.navMiCuenta);

        // ====================================
        // BUSCO LOS TEXTOS
        // ====================================

        TextView txtInicio =
                barra.findViewById(R.id.txtNavInicio);

        TextView txtMiMaleta =
                barra.findViewById(R.id.txtNavMiMaleta);

        TextView txtHistorial =
                barra.findViewById(R.id.txtNavHistorial);

        TextView txtMiCuenta =
                barra.findViewById(R.id.txtNavMiCuenta);

        // ====================================
        // CONFIGURO LA NAVEGACION
        // ====================================

        // Abro la pantalla principal de AEGIS
        navInicio.setOnClickListener(v ->
                abrirPantalla(pantalla, MainActivity.class)
        );

        // ====================================
        // ABRIR MI MALETA - T20
        // ====================================

        // Ahora que hemos incorporado la T20,
        // puedo abrir la pantalla Mi maleta.
        navMiMaleta.setOnClickListener(v ->
                abrirPantalla(
                        pantalla,
                        MiMaletaActivity.class
                )
        );

        // Abro el historial actual
        navHistorial.setOnClickListener(v ->
                abrirPantalla(pantalla, Deteccion_golpes.class)
        );

        // Abro Mi cuenta
        navMiCuenta.setOnClickListener(v ->
                abrirPantalla(pantalla, CuentaActivity.class)
        );

        // ====================================
        // DESTACO LA PANTALLA ACTUAL
        // ====================================

        marcarSeleccion(
                navInicio,
                txtInicio,
                seccionActual == INICIO
        );

        marcarSeleccion(
                navMiMaleta,
                txtMiMaleta,
                seccionActual == MI_MALETA
        );

        marcarSeleccion(
                navHistorial,
                txtHistorial,
                seccionActual == HISTORIAL
        );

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

        // Si ya estoy en esta pantalla,
        // no necesito abrirla otra vez
        if (pantalla.getClass().equals(destino)) {
            return;
        }

        // Creo el Intent para cambiar de pantalla
        Intent intent = new Intent(
                pantalla,
                destino
        );

        // Evito duplicar pantallas que ya existen
        // en la pila de navegacion
        intent.addFlags(
                Intent.FLAG_ACTIVITY_CLEAR_TOP |
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
        );

        pantalla.startActivity(intent);
    }

    // ========================================
    // MARCAR LA PANTALLA SELECCIONADA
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

            // El resto de accesos quedan normales
            boton.setBackgroundColor(Color.TRANSPARENT);

            texto.setTextColor(COLOR_GRIS);
            texto.setTypeface(null, Typeface.NORMAL);
        }
    }
}
