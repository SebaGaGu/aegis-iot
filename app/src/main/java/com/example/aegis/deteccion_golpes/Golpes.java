package com.example.aegis.deteccion_golpes;

import com.google.firebase.firestore.PropertyName;

public class Golpes {
    private String id;
    private String tipo = "GOLPE"; // "GOLPE" o "APERTURA"
    private double fuerza = 0.0;
    private double luminosidad = 0.0;
    private String fotoUrl = "";
    private String fecha = "";
    private String hora = "";
    private double latitud = 0.0;
    private double longitud = 0.0;

    public Golpes() {
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public boolean isApertura() {
        return "APERTURA".equalsIgnoreCase(tipo);
    }

    public String getTitulo() {
        return isApertura() ? "Posible apertura" : "Golpe detectado";
    }

    // --- PROPIEDADES DE GOLPES ---
    @PropertyName("fuerza_golpe_recibido")
    public double getFuerza() {
        return fuerza;
    }

    @PropertyName("fuerza_golpe_recibido")
    public void setFuerza(Object fuerzaObj) {
        this.fuerza = parseDouble(fuerzaObj);
    }

    @PropertyName("golpe_recibido_fecha")
    public String getGolpeFecha() {
        return fecha;
    }

    @PropertyName("golpe_recibido_fecha")
    public void setGolpeFecha(String fecha) {
        if (fecha != null && !fecha.isEmpty()) {
            this.fecha = fecha;
        }
    }

    @PropertyName("golpe_recibido_hora")
    public String getGolpeHora() {
        return hora;
    }

    @PropertyName("golpe_recibido_hora")
    public void setGolpeHora(String hora) {
        if (hora != null && !hora.isEmpty()) {
            this.hora = hora;
        }
    }

    // --- PROPIEDADES DE APERTURAS (SOPORTE MULTIPLES NOMBRES DE CAMPO) ---
    @PropertyName("imagen_url")
    public String getFotoUrl() {
        return fotoUrl;
    }

    @PropertyName("imagen_url")
    public void setImagenUrl(String imagenUrl) {
        if (imagenUrl != null && !imagenUrl.isEmpty()) {
            this.fotoUrl = imagenUrl;
        }
    }

    @PropertyName("apertura_foto")
    public void setAperturaFoto(String foto) {
        if (foto != null && !foto.isEmpty()) {
            this.fotoUrl = foto;
        }
    }

    @PropertyName("apertura_recibida_foto_url")
    public void setFotoUrlAlt(String fotoUrl) {
        if (fotoUrl != null && !fotoUrl.isEmpty()) {
            this.fotoUrl = fotoUrl;
        }
    }

    @PropertyName("foto")
    public void setFoto(String foto) {
        if (foto != null && !foto.isEmpty()) {
            this.fotoUrl = foto;
        }
    }

    @PropertyName("url")
    public void setUrl(String url) {
        if (url != null && !url.isEmpty()) {
            this.fotoUrl = url;
        }
    }

    @PropertyName("imagen")
    public void setImagen(String imagen) {
        if (imagen != null && !imagen.isEmpty()) {
            this.fotoUrl = imagen;
        }
    }

    @PropertyName("foto_url")
    public void setFotoUrlField(String fotoUrl) {
        if (fotoUrl != null && !fotoUrl.isEmpty()) {
            this.fotoUrl = fotoUrl;
        }
    }

    @PropertyName("apertura_luminosidad")
    public double getLuminosidad() {
        return luminosidad;
    }

    @PropertyName("apertura_luminosidad")
    public void setLuminosidad(Object lumObj) {
        this.luminosidad = parseDouble(lumObj);
    }

    @PropertyName("apertura_recibida_fecha")
    public String getAperturaFecha() {
        return fecha;
    }

    @PropertyName("apertura_recibida_fecha")
    public void setAperturaFecha(String fecha) {
        if (fecha != null && !fecha.isEmpty()) {
            this.fecha = fecha;
        }
    }

    @PropertyName("apertura_recibida_hora")
    public String getAperturaHora() {
        return hora;
    }

    @PropertyName("apertura_recibida_hora")
    public void setAperturaHora(String hora) {
        if (hora != null && !hora.isEmpty()) {
            this.hora = hora;
        }
    }

    // --- PROPIEDADES COMUNES ---
    public String getFecha() {
        return (fecha != null && !fecha.isEmpty()) ? fecha : "Sin fecha";
    }

    public void setFecha(String fecha) {
        this.fecha = fecha;
    }

    public String getHora() {
        return (hora != null && !hora.isEmpty()) ? hora : "Sin hora";
    }

    public void setHora(String hora) {
        this.hora = hora;
    }

    @PropertyName("latitud")
    public double getLatitud() {
        return latitud;
    }

    @PropertyName("latitud")
    public void setLatitud(Object latObj) {
        this.latitud = parseDouble(latObj);
    }

    @PropertyName("longitud")
    public double getLongitud() {
        return longitud;
    }

    @PropertyName("longitud")
    public void setLongitud(Object longObj) {
        this.longitud = parseDouble(longObj);
    }

    private double parseDouble(Object obj) {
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
}
