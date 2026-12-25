package com.traductorflotante.data.ocr

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.traductorflotante.data.capture.PixelRect
import kotlinx.coroutines.tasks.await

/**
 * Línea OCR con sus coordenadas dentro del recorte (en píxeles).
 * Puro en Kotlin para facilitar pruebas unitarias en JVM.
 */
data class OcrLine(
    val text: String,
    val bounds: PixelRect
)

/**
 * Documento OCR estructurado con las dimensiones de la imagen analizada.
 */
data class OcrDocument(
    val lines: List<OcrLine>,
    val imageWidth: Int,
    val imageHeight: Int
)

interface OcrProcessor {
    suspend fun extractText(bitmap: Bitmap): Result<String>
    suspend fun extractStructured(bitmap: Bitmap): Result<OcrDocument>
    fun close() {}
}

/**
 * Reconocimiento óptico de caracteres (OCR) 100 % local y gratuito
 * con Google ML Kit Text Recognition (script latino: español e inglés).
 */
class MlKitOcrProcessor : OcrProcessor {

    private val recognizer: TextRecognizer =
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    override suspend fun extractText(bitmap: Bitmap): Result<String> {
        return extractStructured(bitmap).map { doc ->
            val filtered = ChatMetadataFilter.extractCleanMessage(doc)
            OcrErrorCorrector.correct(filtered)
        }
    }

    override suspend fun extractStructured(bitmap: Bitmap): Result<OcrDocument> {
        return try {
            val image = InputImage.fromBitmap(bitmap, 0)
            val result = recognizer.process(image).await()
            val lines = result.textBlocks
                .flatMap { block -> block.lines }
                .mapNotNull { line ->
                    val cleaned = line.text.trim()
                    if (cleaned.isEmpty()) return@mapNotNull null
                    val box = line.boundingBox
                    val bounds = if (box != null) {
                        PixelRect(box.left, box.top, box.right, box.bottom)
                    } else {
                        PixelRect(0, 0, bitmap.width, bitmap.height)
                    }
                    OcrLine(text = cleaned, bounds = bounds)
                }
                .sortedWith(compareBy({ it.bounds.top }, { it.bounds.left }))

            Result.success(
                OcrDocument(
                    lines = lines,
                    imageWidth = bitmap.width,
                    imageHeight = bitmap.height
                )
            )
        } catch (exception: Exception) {
            Result.failure(exception)
        }
    }

    override fun close() {
        recognizer.close()
    }
}
