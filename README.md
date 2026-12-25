# Traductor Flotante

Aplicación Android nativa (Kotlin + Jetpack Compose + Material 3) enfocada exclusivamente en **español ↔ inglés**, gratuita (\$0) y con procesamiento local.

## Descargas de prueba

* **Auditoría OCR + filtro de checks + corrección contextual (`v0.4.4` — `arm64-v8a`):** [TraductorFlotante-v0.4.4-ocr-audit.apk](https://github.com/SergioPro1234/traductor-flotante/raw/main/downloads/TraductorFlotante-v0.4.4-ocr-audit.apk)
* **Spanglish y frases mixtas (`v0.4.3`):** [TraductorFlotante-v0.4.3-spanglish.apk](https://github.com/SergioPro1234/traductor-flotante/raw/main/downloads/TraductorFlotante-v0.4.3-spanglish.apk)
* **OCR estructurado + filtro de metadatos + jerga contextual (`v0.4.2`):** [TraductorFlotante-v0.4.2-ocr-contexto.apk](https://github.com/SergioPro1234/traductor-flotante/raw/main/downloads/TraductorFlotante-v0.4.2-ocr-contexto.apk)
* **OCR corregido + sesión reutilizable (`v0.4.1`):** [TraductorFlotante-v0.4.1-ocr-sesion.apk](https://github.com/SergioPro1234/traductor-flotante/raw/main/downloads/TraductorFlotante-v0.4.1-ocr-sesion.apk)
* **Panel flotante + OCR (`v0.4.0`):** [TraductorFlotante-v0.4.0-ocr-flotante.apk](https://github.com/SergioPro1234/traductor-flotante/raw/main/downloads/TraductorFlotante-v0.4.0-ocr-flotante.apk)
* **Etapa 3 (`v0.3.0` — burbuja flotante):** [TraductorFlotante-v0.3.0-etapa3.apk](https://github.com/SergioPro1234/traductor-flotante/raw/main/downloads/TraductorFlotante-v0.3.0-etapa3.apk)
* **Etapa 2.2 (`v0.2.2` — jerga sin censura):** [TraductorFlotante-v0.2.2-etapa2.apk](https://github.com/SergioPro1234/traductor-flotante/raw/main/downloads/TraductorFlotante-v0.2.2-etapa2.apk)
* **Etapa 1 (`v0.1.0`):** [TraductorFlotante-v0.1.0-etapa1.apk](https://github.com/SergioPro1234/traductor-flotante/raw/main/downloads/TraductorFlotante-v0.1.0-etapa1.apk)

### Novedades en `v0.4.4`
* `ChatMetadataFilter`: reconocimiento ampliado de ticks de lectura mal leídos por OCR (`✓`, `✓✓`, `V`, `VV`, `VW`, `V!`, `/`, `//`, `\`, `|`, con o sin espacio tras `HH:MM`) sin eliminar barras, horas ni `!` legítimos.
* `OcrErrorCorrector`: corrección contextual conservadora de confusiones OCR entre letras y dígitos (`do9` → `dog`, `g00d` → `good`, `ami9o` → `amigo`) sin tocar `@usuarios`, códigos ni números legítimos.
* 49/49 pruebas unitarias aprobadas.
