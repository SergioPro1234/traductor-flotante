# Traductor Flotante

Aplicación Android nativa (Kotlin + Jetpack Compose + Material 3) enfocada exclusivamente en **español ↔ inglés**, gratuita (\$0) y con procesamiento local.

## Descargas de prueba

* **Etapa 3 (`v0.3.0` — burbuja flotante):** [TraductorFlotante-v0.3.0-etapa3.apk](https://github.com/SergioPro1234/traductor-flotante/raw/main/downloads/TraductorFlotante-v0.3.0-etapa3.apk)
* **Etapa 2.2 (`v0.2.2` — jerga y traducción íntegra sin censura):** [TraductorFlotante-v0.2.2-etapa2.apk](https://github.com/SergioPro1234/traductor-flotante/raw/main/downloads/TraductorFlotante-v0.2.2-etapa2.apk)
* **Etapa 2.1 (`v0.2.1` — correcciones HONOR 400):** [TraductorFlotante-v0.2.1-etapa2.apk](https://github.com/SergioPro1234/traductor-flotante/raw/main/downloads/TraductorFlotante-v0.2.1-etapa2.apk)
* **Etapa 2 (`v0.2.0`):** [TraductorFlotante-v0.2.0-etapa2.apk](https://github.com/SergioPro1234/traductor-flotante/raw/main/downloads/TraductorFlotante-v0.2.0-etapa2.apk)
* **Etapa 1 (`v0.1.0`):** [TraductorFlotante-v0.1.0-etapa1.apk](https://github.com/SergioPro1234/traductor-flotante/raw/main/downloads/TraductorFlotante-v0.1.0-etapa1.apk)

### Novedades en `v0.3.0`
* Burbuja circular flotante pequeña (`56dp`), movible, con ajuste automático a los bordes laterales.
* Servicio persistente en primer plano (`foregroundServiceType="specialUse"`) compatible con Android 14/15 (HONOR 400).
* Activación y desactivación desde Inicio, desde el panel flotante y desde la notificación persistente.
* Flujo guiado para permisos de superposición (`SYSTEM_ALERT_WINDOW`) y notificaciones (`POST_NOTIFICATIONS`).
* Persistencia de estado (`bubbleEnabled` en DataStore) y recuperación segura ante permisos revocados o rotación de pantalla.

*Aún no incluye OCR, captura de pantalla ni AccessibilityService.*
