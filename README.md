# Traductor Flotante

Aplicación Android nativa (Kotlin + Jetpack Compose + Material 3) enfocada exclusivamente en **español ↔ inglés**, gratuita (\$0) y con procesamiento local por defecto.

## Descargas de prueba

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

### Novedades en `v0.4.5`
* Corrección contextual offline de expresiones con `meet` (`Meet me` → `Encuéntrame`, `Let's meet` → `Reunámonos`, `We should meet` → `Deberíamos reunirnos`), manteniendo `Nice to meet you` → `Encantado de conocerte`.
* Modo online opcional gratuito con **MyMemory Translation API** (sin API key, 5.000 caracteres/día), **solo con autorización explícita** del usuario y respaldo automático a ML Kit offline si no hay conexión o se alcanza el límite.
* Selector de **Motor de traducción** en Ajustes y tarjeta de consentimiento única en la pantalla de prueba.
* 54/54 pruebas unitarias aprobadas.
