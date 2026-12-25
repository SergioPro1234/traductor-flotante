package com.traductorflotante.data.ocr

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.tasks.await

interface OcrProcessor {
    suspend fun extractText(bitmap: Bitmap): Result<String>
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
        return try {
            val image = InputImage.fromBitmap(bitmap, 0)
            val result = recognizer.process(image).await()
            val cleaned = result.text
                .lines()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .joinToString(separator = "\n")
            Result.success(cleaned)
        } catch (exception: Exception) {
            Result.failure(exception)
        }
    }

    override fun close() {
        recognizer.close()
    }
}
