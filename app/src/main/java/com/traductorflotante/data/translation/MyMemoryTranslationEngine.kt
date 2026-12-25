package com.traductorflotante.data.translation

import com.traductorflotante.core.model.AppLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Cliente opcional de traducción online gratuita (sin API key ni servidor propio).
 */
interface OnlineTranslationClient {
    suspend fun translate(
        text: String,
        source: AppLanguage,
        target: AppLanguage
    ): Result<String>
}

/**
 * Implementación gratuita sin clave ni registro usando MyMemory Translation API.
 *
 * Condiciones oficiales conocidas:
 * - Uso anónimo gratuito limitado a 5.000 caracteres/día.
 * - El texto enviado se transmite por HTTPS al servidor externo de MyMemory
 *   (por eso SOLO se invoca si el usuario autorizó explícitamente el modo online).
 * - No almacena conversaciones localmente ni en backend propio.
 */
class MyMemoryTranslationEngine(
    private val connectTimeoutMs: Int = DEFAULT_CONNECT_TIMEOUT_MS,
    private val readTimeoutMs: Int = DEFAULT_READ_TIMEOUT_MS
) : OnlineTranslationClient {

    override suspend fun translate(
        text: String,
        source: AppLanguage,
        target: AppLanguage
    ): Result<String> = withContext(Dispatchers.IO) {
        if (source == target) return@withContext Result.success(text)

        var connection: HttpURLConnection? = null
        try {
            val encodedText = URLEncoder.encode(text, Charsets.UTF_8.name())
            val langPair = "${source.code}|${target.code}"
            val url = URL("https://api.mymemory.translated.net/get?q=$encodedText&langpair=$langPair")

            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = connectTimeoutMs
                readTimeout = readTimeoutMs
                setRequestProperty("Accept", "application/json")
            }

            val httpCode = connection.responseCode
            if (httpCode != HttpURLConnection.HTTP_OK) {
                return@withContext Result.failure(IllegalStateException("HTTP $httpCode"))
            }

            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val json = JSONObject(body)

            if (json.optBoolean("quotaFinished", false)) {
                return@withContext Result.failure(IllegalStateException("quota_finished"))
            }

            val responseStatus = json.optInt("responseStatus", 500)
            if (responseStatus != 200) {
                val detail = json.optString("responseDetails", "status_$responseStatus")
                return@withContext Result.failure(IllegalStateException(detail))
            }

            val translatedText = json
                .optJSONObject("responseData")
                ?.optString("translatedText")
                ?.trim()
                .orEmpty()

            if (translatedText.isEmpty()) {
                return@withContext Result.failure(IllegalStateException("empty_response"))
            }

            Result.success(translatedText)
        } catch (exception: Exception) {
            Result.failure(exception)
        } finally {
            connection?.disconnect()
        }
    }

    companion object {
        const val DEFAULT_CONNECT_TIMEOUT_MS = 4_000
        const val DEFAULT_READ_TIMEOUT_MS = 5_000
    }
}
