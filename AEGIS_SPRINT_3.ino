#include <M5Stack.h>
#include <SPI.h>
#include <MFRC522.h>
#include <WiFi.h>
#include <esp_system.h>
#include <PubSubClient.h>

// ==================== WIFI Y MQTT ====================
// La Raspberry Pi y el M5Stack deben compartir la misma red.
const char* WIFI_SSID = "iPhone de Dani";
const char* WIFI_PASSWORD = "dani_134";
const char* MQTT_SERVIDOR = "172.20.10.2";
const int MQTT_PUERTO = 1883;
const char* MQTT_USUARIO = "aegis";
// Introduce aqui la contraseña creada con mosquitto_passwd (NO es necesariamente la del Wi-Fi).
const char* MQTT_PASSWORD = "equipo3";

// Identificador unico de esta maleta. Cambia solo esta linea para otra maleta.
const char* ID_MALETA = "M01";

// Los temas MQTT se generan usando el identificador de esta maleta.
String temaMQTT(const char* evento) {
  return String("aegis/") + ID_MALETA + "/" + evento;
}

WiFiClient clienteWiFi;
PubSubClient mqtt(clienteWiFi);
unsigned long ultimoIntentoMQTT = 0;
unsigned long ultimoIntentoWiFi = 0;

// ==================== RFID ====================
// Pin de seleccion del lector RFID RC522.
#define SS_PIN 21
// Pin de reinicio del lector RFID.
#define RST_PIN 22
// Objeto que gestiona la comunicacion con el modulo RC522.
MFRC522 rfid(SS_PIN, RST_PIN);
// UID del llavero autorizado; se compara byte a byte al acercar una tarjeta.
const byte UID_AUTORIZADO[] = { 0x59, 0xE5, 0xDE, 0xA2 };
// Longitud esperada del UID para rechazar identificadores de otro tamano.
const byte UID_LONGITUD = sizeof(UID_AUTORIZADO);


// ==================== GOLPES ====================
// Entrada digital del sensor de inclinacion.
const int PIN_TILT = 16;
// Entrada digital del sensor de vibracion.
const int PIN_VIBRACION = 17;
// Nivel logico que interpretamos como activacion del TILT.
const int ACTIVO_TILT = HIGH;
// Nivel logico que interpretamos como activacion del sensor de vibracion.
const int ACTIVO_VIBRACION = HIGH;
// Tiempo minimo entre lecturas de los dos sensores, en milisegundos.
const unsigned long INTERVALO_LECTURA = 5;
// Margen para que TILT y vibracion se activen como parte del mismo golpe.
const unsigned long VENTANA_COINCIDENCIA = 450;
// Plazo maximo para acumular los impactos necesarios.
const unsigned long VENTANA_IMPACTOS = 3000;
// Evita contar rebotes demasiado seguidos como golpes independientes.
const unsigned long SEPARACION_IMPACTOS = 100;
// Pausa tras una alarma de golpe antes de aceptar otra secuencia.
const unsigned long COOLDOWN = 2000;
// Cantidad de impactos validos requerida para activar la alarma.
const int IMPACTOS_NECESARIOS = 2;

// ==================== LUZ ====================
// Entrada analogica conectada a la fotoresistencia.
const int PIN_LUZ = 35;
// Lectura a partir de la que se considera posible entrada de luz.
const int UMBRAL_ABIERTA = 3650;
// Umbral distinto al anterior para evitar oscilaciones cerca del limite.
const int UMBRAL_CERRADA = 3700;
// La nueva condicion de luz debe mantenerse un segundo antes de confirmarla.
const unsigned long TIEMPO_CONFIRMACION_LUZ = 1000;
// Periodicidad de la lectura analogica del LDR.
const unsigned long INTERVALO_LUZ = 50;
// Ultimo valor analogico leido del LDR.
int valorLuz = 0;
// Estado confirmado del sensor de luz tras el tiempo de estabilidad.
bool luzAbierta = false;
// Estado provisional pendiente de confirmacion.
bool candidatoLuz = false;
// Instante en que comenzo la posible variacion del estado de luz.
unsigned long inicioCambioLuz = 0;
// Marca temporal para limitar la frecuencia de muestreo del LDR.
unsigned long ultimaLecturaLuz = 0;
// Controla cada cuanto se imprimen las lecturas del LDR por serie.
unsigned long ultimoLogLuz = 0;

// ==================== SISTEMA ====================
// Tiempo de espera entre lecturas RFID aceptadas.
const unsigned long ESPERA_RFID = 2000;
// Indica si la maleta esta en modo vigilancia.
bool vigilanciaActiva = false;
// Marca una alarma de golpes en curso durante el periodo de espera.
bool alarmaActiva = false;
// Indica que el sensor de luz ha detectado una posible apertura.
bool alarmaApertura = false;
// Ultimo instante de comprobacion de los sensores de golpes.
unsigned long ultimaLectura = 0;
// Evita actualizar la pantalla en cada vuelta del programa.
unsigned long ultimaPantalla = 0;
// Sirve para evitar lecturas RFID repetidas demasiado pronto.
unsigned long ultimaLecturaRFID = 0;
// Momento de la ultima activacion nueva del TILT.
unsigned long ultimoTilt = 0;
// Momento de la ultima activacion nueva del sensor de vibracion.
unsigned long ultimaVibracion = 0;
// Inicio de la ventana de acumulacion de golpes.
unsigned long primerImpacto = 0;
// Momento del ultimo golpe valido, para filtrar rebotes.
unsigned long ultimoImpacto = 0;
// Momento de activacion de la alarma, utilizado para el cooldown.
unsigned long ultimoGolpe = 0;
// Contador de impactos validos dentro de la ventana temporal.
int impactos = 0;
// Lectura anterior del TILT; permite detectar el flanco de activacion.
bool anteriorTilt = false;
// Lectura anterior de vibracion para detectar una activacion nueva.
bool anteriorVibracion = false;
// Se ha detectado TILT y se espera coincidencia con vibracion.
bool pendienteTilt = false;
// Se ha detectado vibracion y se espera coincidencia con TILT.
bool pendienteVibracion = false;
// Instante hasta el que debe mostrarse un aviso temporal.
unsigned long mensajeHasta = 0;
// Texto de la ultima confirmacion o aviso transitorio.
String mensajeTemporal = "";

// Compara el UID detectado con el UID autorizado del sistema.
// Publica eventos sin alterar la logica actual de sensores/RFID.
void publicarMQTT(const char* tema, const char* mensaje, bool retenido = false) {
  if (mqtt.connected()) {
    if (!mqtt.publish(tema, mensaje, retenido)) {
      Serial.println("MQTT: no se pudo publicar el evento");
    }
  } else {
    Serial.println("MQTT: sin conexion; evento no enviado");
  }
}

// Reintentos espaciados: el programa sigue revisando sensores aunque no haya red.
void comprobarMQTT() {
  unsigned long ahora = millis();
  if (WiFi.status() != WL_CONNECTED) {
    if (ahora - ultimoIntentoWiFi >= 10000) {
      ultimoIntentoWiFi = ahora;
      Serial.println("Wi-Fi: intentando reconectar...");
      WiFi.reconnect();
    }
    return;
  }

  if (!mqtt.connected()) {
    if (ultimoIntentoMQTT == 0 || ahora - ultimoIntentoMQTT >= 5000) {
      ultimoIntentoMQTT = ahora;
      Serial.println("MQTT: conectando con Raspberry...");
      // Cada maleta usa un identificador de cliente propio para evitar expulsiones.
      String clienteID = String("AEGIS_") + ID_MALETA;
      String temaEstado = temaMQTT("estado");
      String temaVigilancia = temaMQTT("vigilancia");
      if (mqtt.connect(clienteID.c_str(), MQTT_USUARIO, MQTT_PASSWORD,
                       temaEstado.c_str(), 0, true, "offline")) {
        Serial.println("MQTT: conectado");
        mqtt.publish(temaEstado.c_str(), "online", true);
        mqtt.publish(temaVigilancia.c_str(), vigilanciaActiva ? "true" : "false", true);
      } else {
        Serial.printf("MQTT: error de conexion (%d)\n", mqtt.state());
      }
    }
  } else {
    mqtt.loop();
  }
}

// ==================== GEOLOCALIZACION WIFI ====================
// Cola de eventos pendientes: cada evento solicita su propio escaneo.
const int MAX_EVENTOS_GEO = 8;
const int MAX_REDES_GEO = 15;
struct EventoGeo {
  const char* tipo;
  unsigned long instante;
  unsigned long numero;
};
EventoGeo colaGeo[MAX_EVENTOS_GEO];
int inicioGeo = 0;
int cantidadGeo = 0;
unsigned long numeroGeo = 0;
char sesionGeo[17];
bool escaneoGeoActivo = false;
bool bufferGeoDisponible = false;

// Guarda la solicitud sin detener la lectura de sensores.
void solicitarGeolocalizacion(const char* tipo) {
  unsigned long numero = ++numeroGeo;
  String idEvento = String(sesionGeo) + "-" + String(numero);
  String aviso = String("{\"id_evento\":\"") + idEvento + "\"}";
  publicarMQTT(temaMQTT(tipo).c_str(), aviso.c_str());
  if (cantidadGeo >= MAX_EVENTOS_GEO) {
    Serial.println("GEO: cola llena; evento original conservado");
    return;
  }
  int posicion = (inicioGeo + cantidadGeo) % MAX_EVENTOS_GEO;
  colaGeo[posicion].tipo = tipo;
  colaGeo[posicion].instante = millis();
  colaGeo[posicion].numero = numero;
  cantidadGeo++;
}

// Publica las redes de este escaneo, incluso si no hay suficientes.
void enviarGeolocalizacion(int numeroRedes) {
  EventoGeo evento = colaGeo[inicioGeo];
  String mensaje = "{\"evento\":\"";
  mensaje += evento.tipo;
  mensaje += "\",\"numero_evento\":";
  mensaje += String(evento.numero);
  mensaje += ",\"id_evento\":\"";
  mensaje += String(sesionGeo) + "-" + String(evento.numero);
  mensaje += "\"";
  mensaje += ",\"evento_ms\":";
  mensaje += String(evento.instante);
  mensaje += ",\"escaneo_ms\":";
  mensaje += String(millis());
  mensaje += ",\"wifiAccessPoints\":[";

  int redesValidas = 0;
  for (int i = 0; i < numeroRedes && redesValidas < MAX_REDES_GEO; i++) {
    const uint8_t* mac = WiFi.BSSID(i);
    // Descarta MAC locales y direcciones de grupo.
    if (mac == nullptr || (mac[0] & 0x03)) continue;
    if (redesValidas > 0) mensaje += ",";
    mensaje += "{\"macAddress\":\"";
    mensaje += WiFi.BSSIDstr(i);
    mensaje += "\",\"signalStrength\":";
    mensaje += String(WiFi.RSSI(i));
    mensaje += "}";
    redesValidas++;
  }
  mensaje += "]}";

  Serial.printf("GEO: %s | redes validas: %d\n", evento.tipo, redesValidas);
  if (numeroRedes < 0) Serial.println("GEO: error de escaneo");
  if (redesValidas < 2) Serial.println("GEO: redes insuficientes para Google");
  if (bufferGeoDisponible) {
    publicarMQTT(temaMQTT("geolocalizacion").c_str(), mensaje.c_str());
  } else {
    Serial.println("GEO: buffer MQTT no disponible");
  }
  inicioGeo = (inicioGeo + 1) % MAX_EVENTOS_GEO;
  cantidadGeo--;
}

// Inicia y comprueba el escaneo asincrono desde loop().
void comprobarGeolocalizacion() {
  if (cantidadGeo == 0) return;
  int numeroRedes;
  if (!escaneoGeoActivo) {
    // No inicia escaneos mientras el Wi-Fi intenta conectar.
    if (WiFi.status() != WL_CONNECTED || !mqtt.connected()) {
      if (millis() - colaGeo[inicioGeo].instante >= 15000) {
        Serial.println("GEO: sin conexion; solicitud descartada");
        inicioGeo = (inicioGeo + 1) % MAX_EVENTOS_GEO;
        cantidadGeo--;
      }
      return;
    }
    numeroRedes = WiFi.scanNetworks(true);
    escaneoGeoActivo = true;
  } else {
    numeroRedes = WiFi.scanComplete();
  }
  if (numeroRedes == WIFI_SCAN_RUNNING) return;

  enviarGeolocalizacion(numeroRedes);
  WiFi.scanDelete();
  escaneoGeoActivo = false;
}

bool tarjetaAutorizada() {
  // La longitud debe coincidir antes de comparar sus bytes.
  if (rfid.uid.size != UID_LONGITUD) return false;
  for (byte i = 0; i < UID_LONGITUD; i++) {
    // Un solo byte distinto basta para denegar el acceso.
    if (rfid.uid.uidByte[i] != UID_AUTORIZADO[i]) return false;
  }
  return true;
}

// Restablece el contador y sincroniza las lecturas previas de los sensores.
void reiniciarGolpes() {
  impactos = 0;
  pendienteTilt = false;
  pendienteVibracion = false;
  primerImpacto = 0;
  ultimoImpacto = 0;
  alarmaActiva = false;
  anteriorTilt = digitalRead(PIN_TILT) == ACTIVO_TILT;
  anteriorVibracion = digitalRead(PIN_VIBRACION) == ACTIVO_VIBRACION;
}

// Actualiza unicamente las zonas de la pantalla cuyo contenido cambia.
void mostrarEstado() {
  // Con static se conserva el valor entre llamadas a mostrarEstado().
  static bool iniciada = false;
  // Evita redibujar el texto de vigilancia si no ha variado.
  static String estadoAnterior = "";
  // Recuerda el aviso mostrado para evitar parpadeos innecesarios.
  static String avisoAnterior = "";
  // Detecta una transicion entre vigilancia activa e inactiva.
  static bool vigilanciaAnterior = false;

  // Dibuja el encabezado y el pie solo en la primera llamada.
  if (!iniciada) {
    M5.Lcd.fillScreen(BLACK);
    M5.Lcd.setTextSize(3);
    M5.Lcd.setTextColor(CYAN);
    M5.Lcd.setCursor(15, 10);
    M5.Lcd.println("AEGIS");
    M5.Lcd.drawFastHLine(10, 45, 300, DARKGREY);
    M5.Lcd.setTextSize(1);
    M5.Lcd.setTextColor(LIGHTGREY);
    M5.Lcd.setCursor(15, 225);
    M5.Lcd.println("ACERCA TU LLAVERO :)");
    iniciada = true;
  }

  // Limpia la zona central al cambiar de modo para no dejar textos antiguos.
  if (vigilanciaActiva != vigilanciaAnterior) {
    M5.Lcd.fillRect(0, 50, 320, 165, BLACK);
    estadoAnterior = "";
    avisoAnterior = "";
    vigilanciaAnterior = vigilanciaActiva;
  }

  String estado = vigilanciaActiva ? "VIGILANCIA ACTIVA" : "VIGILANCIA OFF";
  // Solo actualiza la etiqueta del estado si ha cambiado.
  if (estado != estadoAnterior) {
    M5.Lcd.fillRect(10, 55, 300, 35, BLACK);
    M5.Lcd.setTextSize(2);
    M5.Lcd.setCursor(15, 60);
    M5.Lcd.setTextColor(vigilanciaActiva ? GREEN : RED);
    M5.Lcd.println(estado);
    estadoAnterior = estado;
  }

  // Vigilancia OFF: NO se muestran datos ni alertas de sensores.
  String aviso = "";
  uint16_t colorAviso = WHITE;
  // Mientras hay vigilancia, se muestran los eventos y el estado de monitorizacion.
  if (vigilanciaActiva) {
    aviso = "MONITORIZANDO...";
    colorAviso = CYAN;
    // Las posibles aperturas tienen prioridad visual sobre los golpes.
    if (alarmaApertura) {
      aviso = "APERTURA DETECTADA";
      colorAviso = RED;
    // Si no hay apertura, se muestra la alarma de golpe activa.
    } else if (alarmaActiva) {
      aviso = "GOLPE DETECTADO";
      colorAviso = RED;
    // Los avisos temporales caducan al llegar a mensajeHasta.
    } else if (mensajeTemporal != "" && (long)(mensajeHasta - millis()) > 0) {
      aviso = mensajeTemporal;
      colorAviso = YELLOW;
    }
  // En modo OFF solo se permite mostrar una denegacion temporal.
  } else if (mensajeTemporal == "ACCESO DENEGADO" &&
             (long)(mensajeHasta - millis()) > 0) {
    aviso = mensajeTemporal;
    colorAviso = RED;
  }

  // Redibuja el area de avisos solo si su contenido ha variado.
  if (aviso != avisoAnterior) {
    M5.Lcd.fillRect(10, 105, 300, 45, BLACK);
    if (aviso != "") {
      M5.Lcd.setTextSize(2);
      M5.Lcd.setCursor(15, 110);
      M5.Lcd.setTextColor(colorAviso);
      M5.Lcd.println(aviso);
    }
    avisoAnterior = aviso;
  }
}

// Revisa si hay una tarjeta y cambia el modo solo si su UID es correcto.
void comprobarRFID() {
  unsigned long ahora = millis();
  // Reduce relecturas consecutivas del mismo llavero.
  if (ultimaLecturaRFID != 0 && ahora - ultimaLecturaRFID < ESPERA_RFID) return;
  // Sin tarjeta cercana, la funcion termina sin modificar el estado.
  if (!rfid.PICC_IsNewCardPresent()) return;
  // Solo se comprueba la autorizacion cuando el UID se ha leido.
  if (!rfid.PICC_ReadCardSerial()) return;
  ultimaLecturaRFID = ahora;

  bool autorizada = tarjetaAutorizada();
  // El llavero correcto alterna entre vigilancia activada y desactivada.
  if (autorizada) {
    vigilanciaActiva = !vigilanciaActiva;
    reiniciarGolpes();
    alarmaApertura = vigilanciaActiva && luzAbierta;
    candidatoLuz = luzAbierta;
    inicioCambioLuz = ahora;

    if (vigilanciaActiva) {
      Serial.println("VIGILANCIA ACTIVADA");
      publicarMQTT(temaMQTT("vigilancia").c_str(), "true", true);
      mensajeTemporal = "ACCESO PERMITIDO";
    } else {
      Serial.println("VIGILANCIA DESACTIVADA");
      publicarMQTT(temaMQTT("vigilancia").c_str(), "false", true);
      mensajeTemporal = "VIGILANCIA OFF";
    }
  } else {
    Serial.println("ACCESO DENEGADO");
    mensajeTemporal = "ACCESO DENEGADO";
  }

  // Registramos cada lectura RFID aceptada por el filtro de repeticion.
  static unsigned long numeroRFID = 0;
  String idLectura = String(sesionGeo) + "-rfid-" + String(++numeroRFID);
  String lectura = String("{\"id_evento\":\"") + idLectura + "\",\"autorizado\":";
  lectura += autorizada ? "true" : "false";
  lectura += ",\"vigilancia_activada\":";
  lectura += vigilanciaActiva ? "true" : "false";
  lectura += "}";
  publicarMQTT(temaMQTT("rfid").c_str(), lectura.c_str());

  mensajeHasta = ahora + 1500;
  rfid.PICC_HaltA();
  rfid.PCD_StopCrypto1();
  mostrarEstado();
}

// Valida cada impacto combinando las señales de TILT y vibracion.
void comprobarGolpes() {
  unsigned long ahora = millis();
  // Respeta el intervalo minimo entre comprobaciones.
  if (ahora - ultimaLectura < INTERVALO_LECTURA) return;
  ultimaLectura = ahora;

  bool tilt = digitalRead(PIN_TILT) == ACTIVO_TILT;
  bool vibracion = digitalRead(PIN_VIBRACION) == ACTIVO_VIBRACION;
  // Cuenta el inicio de una activacion, no un sensor que sigue en HIGH.
  bool nuevoTilt = tilt && !anteriorTilt;
  // El mismo criterio de flanco se aplica al sensor de vibracion.
  bool nuevaVibracion = vibracion && !anteriorVibracion;
  anteriorTilt = tilt;
  anteriorVibracion = vibracion;
  // Los sensores se leen, pero no producen alarmas cuando la vigilancia esta OFF.
  if (!vigilanciaActiva) return;

  // Mientras dura el cooldown no se registran nuevos impactos.
  if (alarmaActiva) {
    // Una vez transcurrida la espera, prepara una nueva secuencia de golpes.
    if (ahora - ultimoGolpe >= COOLDOWN) reiniciarGolpes();
    return;
  }

  // Los golpes caducan si no se completa la secuencia a tiempo.
  if (impactos > 0 && ahora - primerImpacto > VENTANA_IMPACTOS) impactos = 0;
  // Guarda una posible mitad de un impacto valido.
  if (nuevoTilt) {
    ultimoTilt = ahora;
    pendienteTilt = true;
  }
  // Guarda la activacion de vibracion para comprobar coincidencia temporal.
  if (nuevaVibracion) {
    ultimaVibracion = ahora;
    pendienteVibracion = true;
  }
  // Descarta una activacion TILT sin pareja dentro de 450 ms.
  if (pendienteTilt && ahora - ultimoTilt > VENTANA_COINCIDENCIA) pendienteTilt = false;
  // Tambien caduca la espera de una senal de vibracion.
  if (pendienteVibracion && ahora - ultimaVibracion > VENTANA_COINCIDENCIA) pendienteVibracion = false;

  // Solo hay impacto valido si ambos sensores coinciden dentro del margen.
  if (pendienteTilt && pendienteVibracion) {
    // Exige una separacion minima para no acumular rebotes.
    if (ultimoImpacto == 0 || ahora - ultimoImpacto >= SEPARACION_IMPACTOS) {
      // El primer impacto inicia los tres segundos de acumulacion.
      if (impactos == 0) primerImpacto = ahora;
      impactos++;
      ultimoImpacto = ahora;
      Serial.printf("Impacto valido: %d/%d\n", impactos, IMPACTOS_NECESARIOS);
      // La alarma se activa al alcanzar los dos impactos configurados.
      if (impactos >= IMPACTOS_NECESARIOS) {
        alarmaActiva = true;
        ultimoGolpe = ahora;
        Serial.println("!!! GOLPE DETECTADO !!!");
        solicitarGeolocalizacion("golpe");
      }
    }
    pendienteTilt = false;
    pendienteVibracion = false;
  }
}

// Determina posibles aperturas a partir de un cambio sostenido de iluminacion.
void comprobarLuz() {
  unsigned long ahora = millis();
  // Evita lecturas analogicas mas frecuentes de lo necesario.
  if (ahora - ultimaLecturaLuz < INTERVALO_LUZ) return;
  ultimaLecturaLuz = ahora;
  valorLuz = analogRead(PIN_LUZ);

  bool hayLuz = candidatoLuz;
  // Cuando baja del umbral se propone el estado de posible apertura.
  if (valorLuz <= UMBRAL_ABIERTA) hayLuz = true;
  // Cuando sube lo suficiente se propone volver al estado cerrado.
  else if (valorLuz >= UMBRAL_CERRADA) hayLuz = false;

  // Un cambio de candidato reinicia el tiempo de confirmacion.
  if (hayLuz != candidatoLuz) {
    candidatoLuz = hayLuz;
    inicioCambioLuz = ahora;
  }

  // Solo confirma cambios sostenidos; filtra variaciones breves de luz.
  if (candidatoLuz != luzAbierta &&
      ahora - inicioCambioLuz >= TIEMPO_CONFIRMACION_LUZ) {
    luzAbierta = candidatoLuz;
    // Si el cambio confirmado implica luz, se registra el evento.
    if (luzAbierta) {
      Serial.println("LUZ DETECTADA");
      if (vigilanciaActiva) {
        alarmaApertura = true;
        Serial.println("!!! APERTURA DETECTADA !!!");
        solicitarGeolocalizacion("apertura");
      }
    } else {
      Serial.println("OSCURIDAD DETECTADA");
      alarmaApertura = false;
    }
  }
  // Las lecturas se imprimen cada medio segundo para no saturar el monitor.
  if (ahora - ultimoLogLuz >= 500) {
    ultimoLogLuz = ahora;
    Serial.printf("LDR: %d | Abierta: %d\n", valorLuz, luzAbierta);
  }
}

// Inicializa el equipo una sola vez al arrancar.
void setup() {
  // Inicia el M5Stack sin montar la tarjeta microSD.
  M5.begin(true, false, true, false);
  Serial.begin(115200);

  pinMode(PIN_TILT, INPUT);
  pinMode(PIN_VIBRACION, INPUT);
  pinMode(PIN_LUZ, INPUT);
  analogReadResolution(12);

  // Seleccion del RC522 en HIGH antes de inicializar SPI.
  pinMode(SS_PIN, OUTPUT);
  digitalWrite(SS_PIN, HIGH);
  SPI.begin(18, 19, 23, SS_PIN);
  rfid.PCD_Init();
  // Diagnostico de conexion: 0x00 o 0xFF suelen indicar que el RC522 no responde.
  byte versionRFID = rfid.PCD_ReadRegister(MFRC522::VersionReg);
  Serial.printf("RC522 VersionReg: 0x%02X\n", versionRFID);
  if (versionRFID == 0x00 || versionRFID == 0xFF) {
    Serial.println("ERROR RFID: comprobar cables, alimentacion 3.3V y SS GPIO21");
  }
  reiniciarGolpes();

  valorLuz = analogRead(PIN_LUZ);
  luzAbierta = valorLuz <= UMBRAL_ABIERTA;
  candidatoLuz = luzAbierta;
  inicioCambioLuz = millis();

  // Conectar Wi-Fi sin interrumpir el funcionamiento del M5Stack.
  WiFi.mode(WIFI_STA);
  WiFi.begin(WIFI_SSID, WIFI_PASSWORD);
  snprintf(sesionGeo, sizeof(sesionGeo), "%08lx%08lx",
           (unsigned long)esp_random(), (unsigned long)esp_random());
  mqtt.setServer(MQTT_SERVIDOR, MQTT_PUERTO);
  mqtt.setSocketTimeout(1);
  bufferGeoDisponible = mqtt.setBufferSize(2048);
  Serial.println("Wi-Fi: iniciando conexion...");

  Serial.print("ID de maleta: ");
  Serial.println(ID_MALETA);
  Serial.println("AEGIS INICIADO");
  Serial.println("VIGILANCIA DESACTIVADA");
  mostrarEstado();
}

// Atiende RFID, sensores y pantalla de forma repetida.
void loop() {
  M5.update();
  comprobarRFID();
  comprobarGolpes();
  comprobarLuz();
  comprobarMQTT();
  comprobarGeolocalizacion();
  // Limita la actualizacion visual para evitar redibujados continuos.
  if (millis() - ultimaPantalla >= 300) {
    ultimaPantalla = millis();
    mostrarEstado();
  }
}
