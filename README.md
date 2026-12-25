# Traductor Flotante

Aplicación Android nativa (Kotlin + Jetpack Compose + Material 3) enfocada exclusivamente en **español ↔ inglés**, gratuita (\$0) y con procesamiento local por defecto.

## Descargas de prueba

* **Etapa 4 — Comunicación por voz (`v0.5.0` release optimizado R8 + `arm64-v8a`, `32 MB`):** [TraductorFlotante-v0.5.0-voz-optimizado.apk](https://github.com/SergioPro1234/traductor-flotante/raw/main/downloads/TraductorFlotante-v0.5.0-voz-optimizado.apk)
* **Optimizado release (`v0.4.6` — indicador `ONLINE`/`OFFLINE` + normalización OCR + R8, `32 MB`):** [TraductorFlotante-v0.4.6-optimizado.apk](https://github.com/SergioPro1234/traductor-flotante/raw/main/downloads/TraductorFlotante-v0.4.6-optimizado.apk)
* **Optimizado release (`v0.4.5` — R8 + `arm64-v8a`, `32 MB`):** [TraductorFlotante-v0.4.5-optimizado.apk](https://github.com/SergioPro1234/traductor-flotante/raw/main/downloads/TraductorFlotante-v0.4.5-optimizado.apk)
* **Corrección contextual `meet` + modo online opcional (`v0.4.5` debug — `arm64-v8a`, `48 MB`):** [TraductorFlotante-v0.4.5-meet-online.apk](https://github.com/SergioPro1234/traductor-flotante/raw/main/downloads/TraductorFlotante-v0.4.5-meet-online.apk)
* **Auditoría OCR + filtro de checks + corrección contextual (`v0.4.4`):** [TraductorFlotante-v0.4.4-ocr-audit.apk](https://github.com/SergioPro1234/traductor-flotante/raw/main/downloads/TraductorFlotante-v0.4.4-ocr-audit.apk)
* **Spanglish y frases mixtas (`v0.4.3`):** [TraductorFlotante-v0.4.3-spanglish.apk](https://github.com/SergioPro1234/traductor-flotante/raw/main/downloads/TraductorFlotante-v0.4.3-spanglish.apk)
* **OCR estructurado + filtro de metadatos (`v0.4.2`):** [TraductorFlotante-v0.4.2-ocr-contexto.apk](https://github.com/SergioPro1234/traductor-flotante/raw/main/downloads/TraductorFlotante-v0.4.2-ocr-contexto.apk)
* **OCR corregido + sesión reutilizable (`v0.4.1`):** [TraductorFlotante-v0.4.1-ocr-sesion.apk](https://github.com/SergioPro1234/traductor-flotante/raw/main/downloads/TraductorFlotante-v0.4.1-ocr-sesion.apk)
* **Panel flotante + OCR (`v0.4.0`):** [TraductorFlotante-v0.4.0-ocr-flotante.apk](https://github.com/SergioPro1234/traductor-flotante/raw/main/downloads/TraductorFlotante-v0.4.0-ocr-flotante.apk)
* **Etapa 3 (`v0.3.0`):** [TraductorFlotante-v0.3.0-etapa3.apk](https://github.com/SergioPro1234/traductor-flotante/raw/main/downloads/TraductorFlotante-v0.3.0-etapa3.apk)
* **Etapa 2.2 (`v0.2.2`):** [TraductorFlotante-v0.2.2-etapa2.apk](https://github.com/SergioPro1234/traductor-flotante/raw/main/downloads/TraductorFlotante-v0.2.2-etapa2.apk)
* **Etapa 1 (`v0.1.0`):** [TraductorFlotante-v0.1.0-etapa1.apk](https://github.com/SergioPro1234/traductor-flotante/raw/main/downloads/TraductorFlotante-v0.1.0-etapa1.apk)

### Novedades en `v0.5.0` (Etapa 4 — Comunicación por voz)
* **Módulo 1 — «Mi idioma» (Español):** dictado a texto con `SpeechRecognizer`, edición/copia/compartir, lectura en voz alta con `TextToSpeech` (reproducir, repetir, detener) y carga del texto pegado o del último OCR.
* **Módulo 2 — «Español ↔ Inglés»:** dictar en español y traducir al inglés con pronunciación en voz alta, o escribir/pegar/cargar OCR en inglés y traducirlo al español con audio. Reutiliza `TranslationOrchestrator` e indicadores `ONLINE`/`OFFLINE`.
* Botón compacto **Escuchar traducción** en la tarjeta flotante OCR.
* 58/58 pruebas unitarias aprobadas.
