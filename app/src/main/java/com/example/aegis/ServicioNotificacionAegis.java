package com.example.aegis;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import com.example.aegis.deteccion_golpes.Golpes;
import com.example.aegis.deteccion_golpes.Maps;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentChange;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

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
    private final Set<String> maletasEscuchadas = new HashSet<>();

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
        maletasEscuchadas.clear();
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
            // Escuchar la colección de Maletas del usuario en TIEMPO REAL
            ListenerRegistration escuchadorMaletas = baseDatos.collection("Usuarios")
                    .document(uid)
                    .collection("Maletas")
                    .addSnapshotListener((maletasSnapshots, errorMaletas) -> {
                        if (errorMaletas != null || maletasSnapshots == null) {
                            if (errorMaletas != null) Log.e(ETIQUETA, "Error consultando maletas: " + errorMaletas.getMessage());
                            return;
                        }

                        for (DocumentSnapshot maletaDoc : maletasSnapshots.getDocuments()) {
                            String idMaleta = maletaDoc.getId();

                            if ("maletaPrueba".equals(idMaleta)) {
                                continue;
                            }

                            if (!maletasEscuchadas.contains(idMaleta)) {
                                maletasEscuchadas.add(idMaleta);
                                suscribirSensoresMaleta(uid, idMaleta);
                            }
                        }
                    });

            escuchadores.add(escuchadorMaletas);
        } catch (Exception e) {
            Log.e(ETIQUETA, "Error general en iniciarEscuchaAlertasFirebase", e);
        }
    }

    private void suscribirSensoresMaleta(String uid, String idMaleta) {
        // Escuchar Historial_golpes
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

                    if (esInicialGolpes[0]) {
                        esInicialGolpes[0] = false;
                        return;
                    }

                    for (DocumentChange dc : snapshots.getDocumentChanges()) {
                        if (dc.getType() == DocumentChange.Type.ADDED || dc.getType() == DocumentChange.Type.MODIFIED) {
                            try {
                                DocumentSnapshot doc = dc.getDocument();
                                Golpes golpe = doc.toObject(Golpes.class);

                                String foto = obtenerFotoUrlManualmente(doc);
                                if (foto == null || foto.isEmpty()) {
                                    if (golpe != null) foto = golpe.getFotoUrl();
                                }

                                double lat = parsearDoble(doc.get("latitud"));
                                if (lat == 0.0 && golpe != null) lat = golpe.getLatitud();

                                double lng = parsearDoble(doc.get("longitud"));
                                if (lng == 0.0 && golpe != null) lng = golpe.getLongitud();

                                String fecha = doc.getString("golpe_recibido_fecha");
                                String hora = doc.getString("golpe_recibido_hora");
                                double fuerza = parsearDoble(doc.get("fuerza_golpe_recibido"));

                                Log.d(ETIQUETA, "Golpe captado (" + dc.getType() + "): foto=" + foto + ", lat=" + lat + ", lng=" + lng);

                                enviarNotificacion(
                                        "Golpe detectado",
                                        "La maleta ha sido golpeada",
                                        "GOLPE",
                                        "Golpe detectado",
                                        fecha,
                                        hora,
                                        fuerza,
                                        0.0,
                                        foto,
                                        lat,
                                        lng,
                                        idMaleta,
                                        doc.getId()
                                );
                            } catch (Exception e) {
                                Log.e(ETIQUETA, "Error al procesar documento de golpe", e);
                            }
                        }
                    }
                });
        escuchadores.add(escuchadorGolpes);

        // Escuchar Historial_aperturas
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

                    if (esInicialAperturas[0]) {
                        esInicialAperturas[0] = false;
                        return;
                    }

                    for (DocumentChange dc : snapshots.getDocumentChanges()) {
                        if (dc.getType() == DocumentChange.Type.ADDED || dc.getType() == DocumentChange.Type.MODIFIED) {
                            try {
                                DocumentSnapshot doc = dc.getDocument();
                                Golpes apertura = doc.toObject(Golpes.class);

                                String foto = obtenerFotoUrlManualmente(doc);
                                if (foto == null || foto.isEmpty()) {
                                    if (apertura != null) foto = apertura.getFotoUrl();
                                }

                                double lat = parsearDoble(doc.get("latitud"));
                                if (lat == 0.0 && apertura != null) lat = apertura.getLatitud();

                                double lng = parsearDoble(doc.get("longitud"));
                                if (lng == 0.0 && apertura != null) lng = apertura.getLongitud();

                                String fecha = doc.getString("apertura_recibida_fecha");
                                String hora = doc.getString("apertura_recibida_hora");
                                double luminosidad = parsearDoble(doc.get("apertura_luminosidad"));

                                Log.d(ETIQUETA, "Apertura captada (" + dc.getType() + "): foto=" + foto + ", lat=" + lat + ", lng=" + lng);

                                enviarNotificacion(
                                        "Posible apertura",
                                        "Abierta sin consentimiento",
                                        "APERTURA",
                                        "Posible apertura",
                                        fecha,
                                        hora,
                                        0.0,
                                        luminosidad,
                                        foto,
                                        lat,
                                        lng,
                                        idMaleta,
                                        doc.getId()
                                );
                            } catch (Exception e) {
                                Log.e(ETIQUETA, "Error al procesar documento de apertura", e);
                            }
                        }
                    }
                });
        escuchadores.add(escuchadorAperturas);
    }

    private String obtenerFotoUrlManualmente(DocumentSnapshot doc) {
        if (doc == null) return "";
        String[] campos = {"imagen_url", "apertura_foto", "apertura_recibida_foto_url", "foto", "url", "imagen", "foto_url"};
        for (String campo : campos) {
            Object valObj = doc.get(campo);
            if (valObj != null) {
                String val = String.valueOf(valObj).trim();
                if (!val.isEmpty() && !"null".equalsIgnoreCase(val)) {
                    return val;
                }
            }
        }
        return "";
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

    private void enviarNotificacion(String titulo, String descripcion, String tipo, String tituloEvento, String fecha, String hora, double fuerza, double luminosidad, String fotoUrl, double lat, double lng, String idMaleta, String idDocumento) {
        try {
            long timestamp = System.currentTimeMillis();
            Intent intencion = new Intent(this, Maps.class);
            intencion.setData(Uri.parse("aegis://notification/" + timestamp));
            intencion.putExtra("desdeNotificacion", true);
            intencion.putExtra("tipo", tipo);
            intencion.putExtra("titulo", tituloEvento);
            intencion.putExtra("fecha", fecha);
            intencion.putExtra("hora", hora);
            intencion.putExtra("fuerza", fuerza);
            intencion.putExtra("luminosidad", luminosidad);
            intencion.putExtra("fotoUrl", fotoUrl != null ? fotoUrl.trim() : "");
            intencion.putExtra("latitud", lat);
            intencion.putExtra("longitud", lng);
            intencion.putExtra("idMaleta", idMaleta != null ? idMaleta : "");
            intencion.putExtra("idDocumento", idDocumento != null ? idDocumento : "");
            intencion.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);

            int requestCode = (int) (timestamp % 1000000);

            PendingIntent intencionPendiente = PendingIntent.getActivity(
                    this,
                    requestCode,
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
                administradorNotificaciones.notify((int) timestamp, constructorNotificacion.build());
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
