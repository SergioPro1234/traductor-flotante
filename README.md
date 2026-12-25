# Traductor Flotante

Aplicación Android nativa (Kotlin + Jetpack Compose + Material 3) enfocada exclusivamente en **español ↔ inglés**, gratuita (\$0) y con procesamiento local.

## Descargas de prueba

* **OCR corregido + sesión reutilizable (`v0.4.1` — `arm64-v8a`):** [TraductorFlotante-v0.4.1-ocr-sesion.apk](https://github.com/SergioPro1234/traductor-flotante/raw/main/downloads/TraductorFlotante-v0.4.1-ocr-sesion.apk)
* **Panel flotante + OCR (`v0.4.0`):** [TraductorFlotante-v0.4.0-ocr-flotante.apk](https://github.com/SergioPro1234/traductor-flotante/raw/main/downloads/TraductorFlotante-v0.4.0-ocr-flotante.apk)
* **Etapa 3 (`v0.3.0` — burbuja flotante):** [TraductorFlotante-v0.3.0-etapa3.apk](https://github.com/SergioPro1234/traductor-flotante/raw/main/downloads/TraductorFlotante-v0.3.0-etapa3.apk)
* **Etapa 2.2 (`v0.2.2` — jerga sin censura):** [TraductorFlotante-v0.2.2-etapa2.apk](https://github.com/SergioPro1234/traductor-flotante/raw/main/downloads/TraductorFlotante-v0.2.2-etapa2.apk)
* **Etapa 1 (`v0.1.0`):** [TraductorFlotante-v0.1.0-etapa1.apk](https://github.com/SergioPro1234/traductor-flotante/raw/main/downloads/TraductorFlotante-v0.1.0-etapa1.apk)

### Novedades en `v0.4.1`
* Alineación exacta de selección OCR borde a borde (`rawX`/`rawY`, `LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES`, `getRealMetrics`) para evitar incluir mensajes vecinos arriba o perder el último mensaje abajo.
* Sesión `MediaProjection` reutilizable bajo demanda mientras el usuario la mantenga activa (sin volver a pedir permiso en cada traducción).
* Pregunta **única** de modalidad (*Toda la pantalla* / *Solo una aplicación*) guardada en DataStore y editable desde Ajustes.
* Respeto estricto de `MediaProjectionConfig` en Android 14+.
