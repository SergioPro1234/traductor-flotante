# Traductor Flotante

Aplicación Android nativa (Kotlin + Jetpack Compose + Material 3) enfocada exclusivamente en **español ↔ inglés**, gratuita (\$0) y con procesamiento local.

## Descargas de prueba

* **Etapa 2.1 (`v0.2.1` — correcciones HONOR 400):** [TraductorFlotante-v0.2.1-etapa2.apk](https://github.com/SergioPro1234/traductor-flotante/raw/main/downloads/TraductorFlotante-v0.2.1-etapa2.apk)
* **Etapa 2 (`v0.2.0`):** [TraductorFlotante-v0.2.0-etapa2.apk](https://github.com/SergioPro1234/traductor-flotante/raw/main/downloads/TraductorFlotante-v0.2.0-etapa2.apk)
* **Etapa 1 (`v0.1.0`):** [TraductorFlotante-v0.1.0-etapa1.apk](https://github.com/SergioPro1234/traductor-flotante/raw/main/downloads/TraductorFlotante-v0.1.0-etapa1.apk)

### Correcciones en `v0.2.1`
* Caché LRU mantenida internamente sin contadores ni etiquetas técnicas en la interfaz.
* Detección automática ajustada para palabras aisladas y textos cortos (`«perro»`, `«idk bro»`) con intento de traducción en lugar de bloqueo.
* Dirección explícita (`EN → ES` / `ES → EN`) respetada sin omisiones por detecciones erróneas en jerga o abreviaciones.

*Aún no incluye burbuja flotante, OCR ni servicios de accesibilidad.*
