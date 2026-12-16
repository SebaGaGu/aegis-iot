package com.example.aegis;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import com.example.aegis.deteccion_golpes.Maps;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentChange;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.List;

public class ServicioNotificacionAegis extends Service {

    private static final String ETIQUETA = "ServicioNotificacionAegis";
    private static final String ID_CANAL = "canal_seguridad_aegis";

    public static boolean estaEjecutandose = false;

    private FirebaseFirestore baseDatos;
    private FirebaseAuth autenticacion;
    private FirebaseAuth.AuthStateListener escuchadorAutenticacion;
    private final List<ListenerRegistration> escuchadores = new ArrayList<>();

    private boolean estaEscuchando = false;
    private String uidEscuchandoActual = null;

    @Override
    public void onCreate() {
        super.onCreate();
        estaEjecutandose = true;
        crearCanalNotificacion();

        try {
            baseDatos = FirebaseFirestore.getInstance();
            autenticacion = FirebaseAuth.getInstance();

            // Escuchador de cambios en el estado de autenticación
            escuchadorAutenticacion = firebaseAuth -> {
                FirebaseUser usuario = firebaseAuth.getCurrentUser();
                if (usuario != null) {
                    iniciarEscuchaAlertasFirebase(usuario.getUid());
                } else {
                    detenerEscuchas();
                    stopSelf();
                }
            };
            autenticacion.addAuthStateListener(escuchadorAutenticacion);
        } catch (Exception e) {
            Log.e(ETIQUETA, "Error en onCreate del servicio", e);
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        estaEjecutandose = true;
        FirebaseUser usuario = autenticacion != null ? autenticacion.getCurrentUser() : null;
        if (usuario != null) {
            iniciarEscuchaAlertasFirebase(usuario.getUid());
        }
        return START_STICKY;
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onTaskRemoved(Intent rootIntent) {
        super.onTaskRemoved(rootIntent);
        estaEjecutandose = false;
        try {
            Intent intencionReiniciarServicio = new Intent(getApplicationContext(), this.getClass());
            intencionReiniciarServicio.setPackage(getPackageName());
            getApplicationContext().startService(intencionReiniciarServicio);
        } catch (Exception e) {
            Log.e(ETIQUETA, "Error al reiniciar servicio en onTaskRemoved", e);
        }
    }

    private void crearCanalNotificacion() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            CharSequence nombre = "AEGIS Alertas de Seguridad";
            String descripcion = "Notificaciones en segundo plano para golpes y aperturas de maletas";
            int importancia = NotificationManager.IMPORTANCE_HIGH;
            NotificationChannel canal = new NotificationChannel(ID_CANAL, nombre, importancia);
            canal.setDescription(descripcion);

            NotificationManager administradorNotificaciones = getSystemService(NotificationManager.class);
            if (administradorNotificaciones != null) {
                administradorNotificaciones.createNotificationChannel(canal);
            }
        }
    }

    private synchronized void detenerEscuchas() {
        estaEscuchando = false;
        uidEscuchandoActual = null;
        List<ListenerRegistration> copiaEscuchadores = new ArrayList<>(escuchadores);
        escuchadores.clear();
        for (ListenerRegistration escuchador : copiaEscuchadores) {
            if (escuchador != null) {
                try {
                    escuchador.remove();
                } catch (Exception ignored) {
                }
            }
        }
    }

    private synchronized void iniciarEscuchaAlertasFirebase(String uid) {
        if (uid == null || uid.trim().isEmpty()) {
            return;
        }

        if (uid.equals(uidEscuchandoActual) && estaEscuchando && !escuchadores.isEmpty()) {
            return;
        }

        detenerEscuchas();
        uidEscuchandoActual = uid;
        estaEscuchando = true;

        try {
            baseDatos.collection("Usuarios")
                    .document(uid)
                    .collection("Maletas")
                    .get()
                    .addOnSuccessListener(querySnapshot -> {
                        if (querySnapshot == null || querySnapshot.isEmpty()) {
                            return;
                        }
                        for (DocumentSnapshot maletaDoc : querySnapshot.getDocuments()) {
                            String idMaleta = maletaDoc.getId();

                            if ("maletaPrueba".equals(idMaleta)) {
                                continue;
                            }

                            // Escuchar Historial_golpes (Solo nuevos eventos futuros)
                            final boolean[] esInicialGolpes = {true};
                            ListenerRegistration escuchadorGolpes = baseDatos.collection("Usuarios")
                                    .document(uid)
                                    .collection("Maletas")
                                    .document(idMaleta)
                                    .collection("Sensores")
                                    .document("Sensor_Tilt")
                                    .collection("Historial_golpes")
                                    .addSnapshotListener((snapshots, error) -> {
                                        if (error != null || snapshots == null) {
                                            if (error != null) Log.e(ETIQUETA, "Error escuchando golpes: " + error.getMessage());
                                            return;
                                        }

                                        // Ignorar la carga inicial de datos antiguos ya existentes
                                        if (esInicialGolpes[0]) {
                                            esInicialGolpes[0] = false;
                                            return;
                                        }

                                        for (DocumentChange dc : snapshots.getDocumentChanges()) {
                                            if (dc.getType() == DocumentChange.Type.ADDED) {
                                                try {
                                                    DocumentSnapshot doc = dc.getDocument();
                                                    String fecha = doc.getString("golpe_recibido_fecha");
                                                    String hora = doc.getString("golpe_recibido_hora");
                                                    double fuerza = parsearDoble(doc.get("fuerza_golpe_recibido"));
                                                    double lat = parsearDoble(doc.get("latitud"));
                                                    double lng = parsearDoble(doc.get("longitud"));

                                                    if (esEventoValido(fecha, fuerza, 0.0)) {
                                                        enviarNotificacion(
                                                                "Golpe detectado",
                                                                "La maleta ha sido golpeada",
                                                                "GOLPE",
                                                                "Golpe detectado",
                                                                fecha,
                                                                hora,
                                                                fuerza,
                                                                0.0,
                                                                "",
                                                                lat,
                                                                lng
                                                        );
                                                    }
                                                } catch (Exception e) {
                                                    Log.e(ETIQUETA, "Error al procesar documento de golpe", e);
                                                }
                                            }
                                        }
                                    });
                            escuchadores.add(escuchadorGolpes);

                            // Escuchar Historial_aperturas (Solo nuevos eventos futuros)
                            final boolean[] esInicialAperturas = {true};
                            ListenerRegistration escuchadorAperturas = baseDatos.collection("Usuarios")
                                    .document(uid)
                                    .collection("Maletas")
                                    .document(idMaleta)
                                    .collection("Sensores")
                                    .document("Sensor_Luz")
                                    .collection("Historial_aperturas")
                                    .addSnapshotListener((snapshots, error) -> {
                                        if (error != null || snapshots == null) {
                                            if (error != null) Log.e(ETIQUETA, "Error escuchando aperturas: " + error.getMessage());
                                            return;
                                        }

                                        // Ignorar la carga inicial de datos antiguos ya existentes
                                        if (esInicialAperturas[0]) {
                                            esInicialAperturas[0] = false;
                                            return;
                                        }

                                        for (DocumentChange dc : snapshots.getDocumentChanges()) {
                                            if (dc.getType() == DocumentChange.Type.ADDED) {
                                                try {
                                                    DocumentSnapshot doc = dc.getDocument();
                                                    String fecha = doc.getString("apertura_recibida_fecha");
                                                    String hora = doc.getString("apertura_recibida_hora");
                                                    double luminosidad = parsearDoble(doc.get("apertura_luminosidad"));
                                                    String fotoUrl = doc.getString("imagen_url");
                                                    if (fotoUrl == null) fotoUrl = doc.getString("apertura_foto");
                                                    double lat = parsearDoble(doc.get("latitud"));
                                                    double lng = parsearDoble(doc.get("longitud"));

                                                    if (esEventoValido(fecha, 0.0, luminosidad)) {
                                                        enviarNotificacion(
                                                                "Posible apertura",
                                                                "Abierta sin consentimiento",
                                                                "APERTURA",
                                                                "Posible apertura",
                                                                fecha,
                                                                hora,
                                                                0.0,
                                                                luminosidad,
                                                                fotoUrl != null ? fotoUrl : "",
                                                                lat,
                                                                lng
                                                        );
                                                    }
                                                } catch (Exception e) {
                                                    Log.e(ETIQUETA, "Error al procesar documento de apertura", e);
                                                }
                                            }
                                        }
                                    });
                            escuchadores.add(escuchadorAperturas);
                        }
                    })
                    .addOnFailureListener(e -> Log.e(ETIQUETA, "Fallo al consultar maletas en servicio", e));
        } catch (Exception e) {
            Log.e(ETIQUETA, "Error general en iniciarEscuchaAlertasFirebase", e);
        }
    }

    private boolean esEventoValido(String fecha, double fuerza, double luminosidad) {
        boolean fechaValida = fecha != null && !fecha.trim().isEmpty()
                && !"00/00/0000".equals(fecha.trim())
                && !"00/00/00".equals(fecha.trim())
                && !"Sin fecha".equalsIgnoreCase(fecha.trim());
        return fechaValida || fuerza > 0 || luminosidad > 0;
    }

    private double parsearDoble(Object obj) {
        if (obj instanceof Number) {
            return ((Number) obj).doubleValue();
        } else if (obj instanceof String) {
            try {
                return Double.parseDouble((String) obj);
            } catch (Exception ignored) {
            }
        }
        return 0.0;
    }

    private void enviarNotificacion(String titulo, String descripcion, String tipo, String tituloEvento, String fecha, String hora, double fuerza, double luminosidad, String fotoUrl, double lat, double lng) {
        try {
            Intent intencion = new Intent(this, Maps.class);
            intencion.putExtra("tipo", tipo);
            intencion.putExtra("titulo", tituloEvento);
            intencion.putExtra("fecha", fecha);
            intencion.putExtra("hora", hora);
            intencion.putExtra("fuerza", fuerza);
            intencion.putExtra("luminosidad", luminosidad);
            intencion.putExtra("fotoUrl", fotoUrl);
            intencion.putExtra("latitud", lat);
            intencion.putExtra("longitud", lng);
            intencion.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);

            PendingIntent intencionPendiente = PendingIntent.getActivity(
                    this,
                    (int) System.currentTimeMillis(),
                    intencion,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );

            NotificationCompat.Builder constructorNotificacion = new NotificationCompat.Builder(this, ID_CANAL)
                    .setSmallIcon(R.drawable.logo_aegis)
                    .setContentTitle(titulo)
                    .setContentText(descripcion)
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setAutoCancel(true)
                    .setContentIntent(intencionPendiente);

            NotificationManager administradorNotificaciones = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (administradorNotificaciones != null) {
                administradorNotificaciones.notify((int) System.currentTimeMillis(), constructorNotificacion.build());
            }
        } catch (Exception e) {
            Log.e(ETIQUETA, "Error al enviar notificación", e);
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        estaEjecutandose = false;
        if (escuchadorAutenticacion != null && autenticacion != null) {
            try {
                autenticacion.removeAuthStateListener(escuchadorAutenticacion);
            } catch (Exception ignored) {
            }
        }
        detenerEscuchas();
    }
}
