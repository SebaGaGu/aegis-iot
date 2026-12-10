package com.example.aegis;

import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class AcercaDeActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_acerca_de);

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