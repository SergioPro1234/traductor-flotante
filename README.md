# Traductor Flotante

Aplicación Android nativa (Kotlin + Jetpack Compose + Material 3) enfocada exclusivamente en **español ↔ inglés**, gratuita (\$0) y con procesamiento local.

## Descargas de prueba

* **OCR estructurado + filtro de metadatos + jerga contextual (`v0.4.2` — `arm64-v8a`):** [TraductorFlotante-v0.4.2-ocr-contexto.apk](https://github.com/SergioPro1234/traductor-flotante/raw/main/downloads/TraductorFlotante-v0.4.2-ocr-contexto.apk)
* **OCR corregido + sesión reutilizable (`v0.4.1`):** [TraductorFlotante-v0.4.1-ocr-sesion.apk](https://github.com/SergioPro1234/traductor-flotante/raw/main/downloads/TraductorFlotante-v0.4.1-ocr-sesion.apk)
* **Panel flotante + OCR (`v0.4.0`):** [TraductorFlotante-v0.4.0-ocr-flotante.apk](https://github.com/SergioPro1234/traductor-flotante/raw/main/downloads/TraductorFlotante-v0.4.0-ocr-flotante.apk)
* **Etapa 3 (`v0.3.0` — burbuja flotante):** [TraductorFlotante-v0.3.0-etapa3.apk](https://github.com/SergioPro1234/traductor-flotante/raw/main/downloads/TraductorFlotante-v0.3.0-etapa3.apk)
* **Etapa 2.2 (`v0.2.2` — jerga sin censura):** [TraductorFlotante-v0.2.2-etapa2.apk](https://github.com/SergioPro1234/traductor-flotante/raw/main/downloads/TraductorFlotante-v0.2.2-etapa2.apk)
* **Etapa 1 (`v0.1.0`):** [TraductorFlotante-v0.1.0-etapa1.apk](https://github.com/SergioPro1234/traductor-flotante/raw/main/downloads/TraductorFlotante-v0.1.0-etapa1.apk)

### Novedades en `v0.4.2`
* Margen controlado de recorte (`4dp` horizontal, `2dp` vertical) para evitar cortar la primera y última letra sin invadir mensajes vecinos.
* Extracción OCR estructurada por líneas y coordenadas (`OcrDocument` / `OcrLine`).
* `ChatMetadataFilter`: filtra `Editado`/`Fditedo`, horas `HH:MM` y checks `✓✓`/`vw`/`vv` en el pie o borde derecho sin eliminar horas ni números dentro del mensaje.
* `ContextualTextNormalizer`: resuelve contextualmente `ur` (`you're` vs `your`), `r`, contracciones informales (`im`, `dont`, `gonna`), pronombre `i` y puntuación vocativa natural (`«No sé, bro, eres mi mejor amigo, siempre te apoyo»`).
