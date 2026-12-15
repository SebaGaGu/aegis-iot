package com.example.aegis.deteccion_golpes;

import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.aegis.R;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Deteccion_golpes extends AppCompatActivity {
    private static final String TAG = "Deteccion_golpes";

    private RecyclerView recyclerView;
    public AdaptadorGolpes adaptadorGolpes;
    private final List<Golpes> listaCompletaEvents = new ArrayList<>();
    private final List<Golpes> listaFiltradaEvents = new ArrayList<>();

    private MaterialButton btnFiltroTodos;
    private MaterialButton btnFiltroGolpes;
    private MaterialButton btnFiltroAperturas;
    private LinearLayout layoutSinGolpes;
    private TextView tvTituloVacio;
    private TextView tvDescVacio;

    private FirebaseFirestore db;
    private FirebaseAuth auth;

    private String filtroActual = "TODOS"; // "TODOS", "GOLPES", "APERTURAS"

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.golpes_recibidos_historial);

        // Inicializar vistas
        recyclerView = findViewById(R.id.recycler_view);
        btnFiltroTodos = findViewById(R.id.btnFiltroTodos);
        btnFiltroGolpes = findViewById(R.id.btnFiltroGolpes);
        btnFiltroAperturas = findViewById(R.id.btnFiltroAperturas);
        layoutSinGolpes = findViewById(R.id.layoutSinGolpes);
        tvTituloVacio = findViewById(R.id.tvTituloVacio);
        tvDescVacio = findViewById(R.id.tvDescVacio);

        // Configurar RecyclerView
        adaptadorGolpes = new AdaptadorGolpes(listaFiltradaEvents);
        recyclerView.setHasFixedSize(true);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adaptadorGolpes);

        // Configurar escuchadores de los filtros
        btnFiltroTodos.setOnClickListener(v -> aplicarFiltro("TODOS"));
        btnFiltroGolpes.setOnClickListener(v -> aplicarFiltro("GOLPES"));
        btnFiltroAperturas.setOnClickListener(v -> aplicarFiltro("APERTURAS"));

        // Inicializar Firebase
        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        cargarHistorialCompletoFirebase();
    }

    private void aplicarFiltro(String filtro) {
        filtroActual = filtro;
        actualizarEstiloBotonesFiltro();

        // Ordenar lista de eventos de más recientes a menos recientes antes de filtrar
        ordenarEventosDescendente();

        listaFiltradaEvents.clear();
        for (Golpes evento : listaCompletaEvents) {
            // Descartar avisos nulos o sin información real
            if (!esEventoValido(evento)) {
                continue;
            }

            if ("TODOS".equals(filtroActual)) {
                listaFiltradaEvents.add(evento);
            } else if ("GOLPES".equals(filtroActual) && !evento.isApertura()) {
                listaFiltradaEvents.add(evento);
            } else if ("APERTURAS".equals(filtroActual) && evento.isApertura()) {
                listaFiltradaEvents.add(evento);
            }
        }

        adaptadorGolpes.notifyDataSetChanged();
        actualizarEstadoVacio();
    }

    private boolean esEventoValido(Golpes evento) {
        if (evento == null) return false;

        String fecha = evento.getFecha();
        boolean fechaValida = fecha != null && !fecha.trim().isEmpty()
                && !"00/00/0000".equals(fecha.trim())
                && !"00/00/00".equals(fecha.trim())
                && !"Sin fecha".equalsIgnoreCase(fecha.trim());

        return fechaValida || evento.getFuerza() > 0 || evento.getLuminosidad() > 0;
    }

    private void ordenarEventosDescendente() {
        Collections.sort(listaCompletaEvents, (e1, e2) -> {
            String f1 = obtenerClaveOrdenamiento(e1);
            String f2 = obtenerClaveOrdenamiento(e2);
            return f2.compareTo(f1); // Descendente: más reciente primero
        });
    }

    private String obtenerClaveOrdenamiento(Golpes evento) {
        if (evento == null) return "0000/00/00 00:00";
        String fecha = evento.getFecha();
        String hora = evento.getHora();

        if (fecha == null) fecha = "";
        if (hora == null) hora = "";

        String[] partes = fecha.split("/");
        if (partes.length == 3) {
            String anio = partes[2].length() == 2 ? "20" + partes[2] : partes[2];
            String mes = partes[1].length() == 1 ? "0" + partes[1] : partes[1];
            String dia = partes[0].length() == 1 ? "0" + partes[0] : partes[0];
            fecha = anio + "/" + mes + "/" + dia;
        }

        return fecha + " " + hora;
    }

    private void actualizarEstiloBotonesFiltro() {
        int colorActivoBg = ContextCompat.getColor(this, R.color.aegis_azul_tecnologico);
        int colorActivoTxt = ContextCompat.getColor(this, R.color.white);
        int colorInactivoBg = ContextCompat.getColor(this, R.color.aegis_superficie);
        int colorInactivoTxt = ContextCompat.getColor(this, R.color.aegis_azul_tecnologico);

        // Botón Todos
        if ("TODOS".equals(filtroActual)) {
            btnFiltroTodos.setBackgroundColor(colorActivoBg);
            btnFiltroTodos.setTextColor(colorActivoTxt);
            btnFiltroTodos.setStrokeWidth(0);
        } else {
            btnFiltroTodos.setBackgroundColor(colorInactivoBg);
            btnFiltroTodos.setTextColor(colorInactivoTxt);
            btnFiltroTodos.setStrokeWidth(2);
        }

        // Botón Golpes
        if ("GOLPES".equals(filtroActual)) {
            btnFiltroGolpes.setBackgroundColor(colorActivoBg);
            btnFiltroGolpes.setTextColor(colorActivoTxt);
            btnFiltroGolpes.setStrokeWidth(0);
        } else {
            btnFiltroGolpes.setBackgroundColor(colorInactivoBg);
            btnFiltroGolpes.setTextColor(colorInactivoTxt);
            btnFiltroGolpes.setStrokeWidth(2);
        }

        // Botón Aperturas
        if ("APERTURAS".equals(filtroActual)) {
            btnFiltroAperturas.setBackgroundColor(colorActivoBg);
            btnFiltroAperturas.setTextColor(colorActivoTxt);
            btnFiltroAperturas.setStrokeWidth(0);
        } else {
            btnFiltroAperturas.setBackgroundColor(colorInactivoBg);
            btnFiltroAperturas.setTextColor(colorInactivoTxt);
            btnFiltroAperturas.setStrokeWidth(2);
        }
    }

    private void actualizarEstadoVacio() {
        if (listaFiltradaEvents.isEmpty()) {
            recyclerView.setVisibility(View.GONE);
            layoutSinGolpes.setVisibility(View.VISIBLE);

            if ("GOLPES".equals(filtroActual)) {
                tvTituloVacio.setText("No hay golpes");
                tvDescVacio.setText("Actualmente no se han registrado eventos de golpes.");
            } else if ("APERTURAS".equals(filtroActual)) {
                tvTituloVacio.setText("Sin aperturas");
                tvDescVacio.setText("No se han registrado posibles eventos de apertura de la maleta.");
            } else {
                tvTituloVacio.setText("No hay eventos");
                tvDescVacio.setText("Actualmente no se han registrado eventos de seguridad.");
            }
        } else {
            recyclerView.setVisibility(View.VISIBLE);
            layoutSinGolpes.setVisibility(View.GONE);
        }
    }

    private void cargarHistorialCompletoFirebase() {
        FirebaseUser usuarioActual = auth.getCurrentUser();
        if (usuarioActual == null) {
            Log.e(TAG, "No hay usuario autenticado.");
            return;
        }

        String uid = usuarioActual.getUid();

        // 1. Consultar maletas del usuario: Usuarios/{uid}/Maletas
        db.collection("Usuarios")
                .document(uid)
                .collection("Maletas")
                .addSnapshotListener((maletasSnapshots, errorMaletas) -> {
                    if (errorMaletas != null) {
                        Log.e(TAG, "Error al consultar maletas del usuario: ", errorMaletas);
                        return;
                    }

                    if (maletasSnapshots != null && !maletasSnapshots.isEmpty()) {
                        listaCompletaEvents.clear();

                        for (DocumentSnapshot maletaDoc : maletasSnapshots.getDocuments()) {
                            String idMaleta = maletaDoc.getId();

                            // Escuchar Historial_golpes
                            db.collection("Usuarios")
                                    .document(uid)
                                    .collection("Maletas")
                                    .document(idMaleta)
                                    .collection("Sensores")
                                    .document("Sensor_Tilt")
                                    .collection("Historial_golpes")
                                    .addSnapshotListener((golpesSnapshots, errorGolpes) -> {
                                        if (golpesSnapshots != null) {
                                            for (DocumentSnapshot doc : golpesSnapshots.getDocuments()) {
                                                try {
                                                    Golpes golpe = doc.toObject(Golpes.class);
                                                    if (esEventoValido(golpe)) {
                                                        golpe.setId(doc.getId());
                                                        golpe.setTipo("GOLPE");
                                                        reemplazarOAgregarEvento(golpe);
                                                    }
                                                } catch (Exception e) {
                                                    Log.e(TAG, "Error procesando golpe " + doc.getId(), e);
                                                }
                                            }
                                            aplicarFiltro(filtroActual);
                                        }
                                    });

                            // Escuchar Historial_aperturas
                            db.collection("Usuarios")
                                    .document(uid)
                                    .collection("Maletas")
                                    .document(idMaleta)
                                    .collection("Sensores")
                                    .document("Sensor_Luz")
                                    .collection("Historial_aperturas")
                                    .addSnapshotListener((aperturasSnapshots, errorAperturas) -> {
                                        if (aperturasSnapshots != null) {
                                            for (DocumentSnapshot doc : aperturasSnapshots.getDocuments()) {
                                                try {
                                                    Golpes apertura = doc.toObject(Golpes.class);
                                                    if (esEventoValido(apertura)) {
                                                        apertura.setId(doc.getId());
                                                        apertura.setTipo("APERTURA");
                                                        reemplazarOAgregarEvento(apertura);
                                                    }
                                                } catch (Exception e) {
                                                    Log.e(TAG, "Error procesando apertura " + doc.getId(), e);
                                                }
                                            }
                                            aplicarFiltro(filtroActual);
                                        }
                                    });
                        }
                    } else {
                        aplicarFiltro(filtroActual);
                    }
                });
    }

    private void reemplazarOAgregarEvento(Golpes nuevoEvento) {
        if (nuevoEvento == null || nuevoEvento.getId() == null) return;

        for (int i = 0; i < listaCompletaEvents.size(); i++) {
            if (nuevoEvento.getId().equals(listaCompletaEvents.get(i).getId())) {
                listaCompletaEvents.set(i, nuevoEvento);
                return;
            }
        }
        listaCompletaEvents.add(nuevoEvento);
    }

    public void onClickVolver(View view) {
        finish();
    }
}
