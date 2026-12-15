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

    private static final String TAG = "AegisNotificationService";
    private static final String CHANNEL_ID = "aegis_security_channel";

    public static boolean isRunning = false;

    private FirebaseFirestore db;
    private FirebaseAuth auth;
    private final List<ListenerRegistration> listeners = new ArrayList<>();
    private boolean isInitialLoadGolpes = true;
    private boolean isInitialLoadAperturas = true;

    @Override
    public void onCreate() {
        super.onCreate();
        isRunning = true;
        crearCanalNotificacion();

        db = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();
        iniciarEscuchaAlertasFirebase();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        isRunning = true;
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
        isRunning = false;
        Intent restartServiceIntent = new Intent(getApplicationContext(), this.getClass());
        restartServiceIntent.setPackage(getPackageName());
        getApplicationContext().startService(restartServiceIntent);
    }

    private void crearCanalNotificacion() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            CharSequence name = "AEGIS Alertas de Seguridad";
            String description = "Notificaciones en segundo plano para golpes y aperturas de maletas";
            int importance = NotificationManager.IMPORTANCE_HIGH;
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID, name, importance);
            channel.setDescription(description);

            NotificationManager notificationManager = getSystemService(NotificationManager.class);
            if (notificationManager != null) {
                notificationManager.createNotificationChannel(channel);
            }
        }
    }

    private void iniciarEscuchaAlertasFirebase() {
        FirebaseUser usuario = auth.getCurrentUser();
        if (usuario == null) {
            return;
        }

        String uid = usuario.getUid();

        db.collection("Usuarios")
                .document(uid)
                .collection("Maletas")
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    for (DocumentSnapshot maletaDoc : querySnapshot.getDocuments()) {
                        String idMaleta = maletaDoc.getId();

                        // Escuchar Historial_golpes
                        ListenerRegistration listenerGolpes = db.collection("Usuarios")
                                .document(uid)
                                .collection("Maletas")
                                .document(idMaleta)
                                .collection("Sensores")
                                .document("Sensor_Tilt")
                                .collection("Historial_golpes")
                                .addSnapshotListener((snapshots, error) -> {
                                    if (error != null) {
                                        Log.e(TAG, "Error escuchando golpes", error);
                                        return;
                                    }

                                    if (isInitialLoadGolpes) {
                                        isInitialLoadGolpes = false;
                                        return;
                                    }

                                    if (snapshots != null) {
                                        for (DocumentChange dc : snapshots.getDocumentChanges()) {
                                            if (dc.getType() == DocumentChange.Type.ADDED) {
                                                DocumentSnapshot doc = dc.getDocument();
                                                String fecha = doc.getString("golpe_recibido_fecha");
                                                String hora = doc.getString("golpe_recibido_hora");
                                                Double fuerza = doc.getDouble("fuerza_golpe_recibido");
                                                Double lat = doc.getDouble("latitud");
                                                Double lng = doc.getDouble("longitud");

                                                enviarNotificacion(
                                                        "Golpe detectado",
                                                        "La maleta ha sido golpeada",
                                                        "GOLPE",
                                                        "Golpe detectado",
                                                        fecha,
                                                        hora,
                                                        fuerza != null ? fuerza : 0.0,
                                                        0.0,
                                                        "",
                                                        lat != null ? lat : 0.0,
                                                        lng != null ? lng : 0.0
                                                );
                                            }
                                        }
                                    }
                                });
                        listeners.add(listenerGolpes);

                        // Escuchar Historial_aperturas
                        ListenerRegistration listenerAperturas = db.collection("Usuarios")
                                .document(uid)
                                .collection("Maletas")
                                .document(idMaleta)
                                .collection("Sensores")
                                .document("Sensor_Luz")
                                .collection("Historial_aperturas")
                                .addSnapshotListener((snapshots, error) -> {
                                    if (error != null) {
                                        Log.e(TAG, "Error escuchando aperturas", error);
                                        return;
                                    }

                                    if (isInitialLoadAperturas) {
                                        isInitialLoadAperturas = false;
                                        return;
                                    }

                                    if (snapshots != null) {
                                        for (DocumentChange dc : snapshots.getDocumentChanges()) {
                                            if (dc.getType() == DocumentChange.Type.ADDED) {
                                                DocumentSnapshot doc = dc.getDocument();
                                                String fecha = doc.getString("apertura_recibida_fecha");
                                                String hora = doc.getString("apertura_recibida_hora");
                                                Double luminosidad = doc.getDouble("apertura_luminosidad");
                                                String fotoUrl = doc.getString("imagen_url");
                                                if (fotoUrl == null) fotoUrl = doc.getString("apertura_foto");
                                                Double lat = doc.getDouble("latitud");
                                                Double lng = doc.getDouble("longitud");

                                                enviarNotificacion(
                                                        "Posible apertura",
                                                        "Abierta sin consentimiento",
                                                        "APERTURA",
                                                        "Posible apertura",
                                                        fecha,
                                                        hora,
                                                        0.0,
                                                        luminosidad != null ? luminosidad : 0.0,
                                                        fotoUrl != null ? fotoUrl : "",
                                                        lat != null ? lat : 0.0,
                                                        lng != null ? lng : 0.0
                                                );
                                            }
                                        }
                                    }
                                });
                        listeners.add(listenerAperturas);
                    }
                });
    }

    private void enviarNotificacion(String titulo, String descripcion, String tipo, String tituloEvento, String fecha, String hora, double fuerza, double luminosidad, String fotoUrl, double lat, double lng) {
        Intent intent = new Intent(this, Maps.class);
        intent.putExtra("tipo", tipo);
        intent.putExtra("titulo", tituloEvento);
        intent.putExtra("fecha", fecha);
        intent.putExtra("hora", hora);
        intent.putExtra("fuerza", fuerza);
        intent.putExtra("luminosidad", luminosidad);
        intent.putExtra("fotoUrl", fotoUrl);
        intent.putExtra("latitud", lat);
        intent.putExtra("longitud", lng);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);

        PendingIntent pendingIntent = PendingIntent.getActivity(
                this,
                (int) System.currentTimeMillis(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.logo_aegis)
                .setContentTitle(titulo)
                .setContentText(descripcion)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent);

        NotificationManager notificationManager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (notificationManager != null) {
            notificationManager.notify((int) System.currentTimeMillis(), builder.build());
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        isRunning = false;
        for (ListenerRegistration listener : listeners) {
            if (listener != null) {
                listener.remove();
            }
        }
    }
}
