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
        setContentView(R.layout.activity_acerca_de);

        // Ajusto los margenes de las barras del sistema
        View layout = findViewById(R.id.layoutAcercaDe);

        ViewCompat.setOnApplyWindowInsetsListener(layout, (v, insets) -> {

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
        });

        ViewCompat.requestApplyInsets(layout);

        // Elementos de la pantalla
        ImageView btnVolver = findViewById(R.id.btnVolverAcercaDe);
        TextView tvVersion = findViewById(R.id.tvVersionAplicacion);

        // Volver a la pantalla anterior
        btnVolver.setOnClickListener(v -> finish());

        // Obtener la version actual de la aplicacion
        try {
            String version = getPackageManager()
                    .getPackageInfo(getPackageName(), 0)
                    .versionName;

            tvVersion.setText("v" + version);

        } catch (PackageManager.NameNotFoundException e) {
            tvVersion.setText("Versión no disponible");
        }
    }
}