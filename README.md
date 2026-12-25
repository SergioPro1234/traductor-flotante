# Traductor Flotante

Aplicación Android nativa (Kotlin + Jetpack Compose + Material 3) enfocada exclusivamente en **español ↔ inglés**, gratuita (\$0) y con procesamiento local.

## Descargas de prueba

* **Spanglish y frases mixtas (`v0.4.3` — `arm64-v8a`):** [TraductorFlotante-v0.4.3-spanglish.apk](https://github.com/SergioPro1234/traductor-flotante/raw/main/downloads/TraductorFlotante-v0.4.3-spanglish.apk)
* **OCR estructurado + filtro de metadatos + jerga contextual (`v0.4.2`):** [TraductorFlotante-v0.4.2-ocr-contexto.apk](https://github.com/SergioPro1234/traductor-flotante/raw/main/downloads/TraductorFlotante-v0.4.2-ocr-contexto.apk)
* **OCR corregido + sesión reutilizable (`v0.4.1`):** [TraductorFlotante-v0.4.1-ocr-sesion.apk](https://github.com/SergioPro1234/traductor-flotante/raw/main/downloads/TraductorFlotante-v0.4.1-ocr-sesion.apk)
* **Panel flotante + OCR (`v0.4.0`):** [TraductorFlotante-v0.4.0-ocr-flotante.apk](https://github.com/SergioPro1234/traductor-flotante/raw/main/downloads/TraductorFlotante-v0.4.0-ocr-flotante.apk)
* **Etapa 3 (`v0.3.0` — burbuja flotante):** [TraductorFlotante-v0.3.0-etapa3.apk](https://github.com/SergioPro1234/traductor-flotante/raw/main/downloads/TraductorFlotante-v0.3.0-etapa3.apk)
* **Etapa 2.2 (`v0.2.2` — jerga sin censura):** [TraductorFlotante-v0.2.2-etapa2.apk](https://github.com/SergioPro1234/traductor-flotante/raw/main/downloads/TraductorFlotante-v0.2.2-etapa2.apk)
* **Etapa 1 (`v0.1.0`):** [TraductorFlotante-v0.1.0-etapa1.apk](https://github.com/SergioPro1234/traductor-flotante/raw/main/downloads/TraductorFlotante-v0.1.0-etapa1.apk)

### Novedades en `v0.4.3`
* Reconocimiento contextual de `"mi"` como variante de `"my"` en frases mixtas (`"Ur mi best friend"` → `"You're my best friend"` → `"Eres mi mejor amigo"`).
* Protección de palabras españolas válidas dentro de frases inglesas mediante marcadores numéricos estables (`90800`, etc.) para evitar que ML Kit las deforme (`prueba` → `pruelba`).
* Inferencia prudente del verbo `"is"` omitido en estructuras demostrativas (`"This a prueba..."` → `"This is a ..."`) y ajuste de género en el artículo indefinido para sustantivos femeninos protegidos.
* Sin cambios en OCR, recortes, filtrado de metadatos, burbuja, permisos ni vocabulario de jerga.
