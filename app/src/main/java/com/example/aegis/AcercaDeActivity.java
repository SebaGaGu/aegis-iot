package com.example.aegis;

import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class AcercaDeActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Cargo el diseño de Acerca de AEGIS
        setContentView(R.layout.activity_acerca_de);

        // ========================================
        // AJUSTAR LOS MARGENES DE LA PANTALLA
        // ========================================

        View layout = findViewById(R.id.layoutAcercaDe);

        ViewCompat.setOnApplyWindowInsetsListener(
                layout,
                (v, insets) -> {

                    Insets barras = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                                    | WindowInsetsCompat.Type.displayCutout()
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

        ViewCompat.requestApplyInsets(layout);

        // ========================================
        // ELEMENTOS DE LA PANTALLA
        // ========================================

        ImageView btnVolver =
                findViewById(R.id.btnVolverAcercaDe);

        TextView tvVersion =
                findViewById(R.id.tvVersionAplicacion);

        // ========================================
        // BOTON PARA VOLVER
        // ========================================

        // Cuando pulso la flecha regreso
        // a la pantalla anterior
        btnVolver.setOnClickListener(v -> finish());

        // ========================================
        // MOSTRAR LA VERSION DE AEGIS
        // ========================================

        try {

            // Obtengo la version actual
            // que tiene nuestra aplicacion
            String version = getPackageManager()
                    .getPackageInfo(getPackageName(), 0)
                    .versionName;

            // Muestro la version en pantalla
            tvVersion.setText("v" + version);

        } catch (PackageManager.NameNotFoundException e) {

            // Si no puedo consultar la version,
            // muestro un mensaje informativo
            tvVersion.setText("Versión no disponible");
        }
    }
}
