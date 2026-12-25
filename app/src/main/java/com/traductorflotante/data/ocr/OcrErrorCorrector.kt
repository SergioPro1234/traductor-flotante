package com.traductorflotante.data.ocr

/**
 * Corrector conservador y contextual para confusiones frecuentes de OCR
 * entre letras y dígitos (p. ej. "do9" → "dog", "g00d" → "good").
 *
 * Reglas de seguridad para no alterar códigos, nombres de usuario ni números:
 * - Solo se ejecuta sobre texto proveniente de OCR (no sobre texto escrito manualmente).
 * - Nunca toca tokens con prefijos @, #, ni números puros, ni tokens tras palabras
 *   clave de código/usuario/clave/versión.
 * - Solo reemplaza cuando el token tiene al menos 2 letras, 1–2 dígitos confundibles
 *   (0→o, 1→l, 5→s, 8→b, 9→g) y el resultado coincide con una palabra cotidiana conocida
 *   dentro de un contexto de oración.
 */
object OcrErrorCorrector {

    private val TOKEN_REGEX = Regex("[@#]?[A-Za-zÁÉÍÓÚÜÑáéíóúüñ0-9]+|[^\\sA-Za-zÁÉÍÓÚÜÑáéíóúüñ0-9]+|\\s+")

    private val CONFUSED_DIGITS = mapOf(
        '0' to 'o',
        '1' to 'l',
        '5' to 's',
        '8' to 'b',
        '9' to 'g'
    )

    // Si el token anterior sugiere un identificador técnico, no se toca
    private val CODE_CONTEXT_PREV_WORDS = setOf(
        "code", "código", "codigo", "id", "user", "usuario", "username",
        "pass", "password", "clave", "pin", "order", "pedido", "error",
        "version", "versión", "v", "model", "modelo", "ref", "sku", "key"
    )

    // Lista compacta de palabras cotidianas seguras (EN/ES) afectadas por confusión letra/dígito
    private val SAFE_WORDS = setOf(
        "dog", "dogs", "good", "cool", "love", "home", "game", "games", "going",
        "girl", "boys", "boy", "back", "best", "lost", "look", "long", "only",
        "some", "someone", "something", "nothing", "everything", "hello", "help",
        "hold", "hope", "work", "word", "world", "sorry", "stop", "stay", "still",
        "strong", "wrong", "right", "night", "light", "fight", "give", "live",
        "big", "bug", "bag", "leg", "log", "got", "get", "go", "god",
        "amigo", "amiga", "perro", "gato", "todo", "todos", "solo", "sobre",
        "juego", "mejor", "bueno", "buena", "mala", "malo", "hola", "hora", "ahora"
    )

    fun correct(text: String): String {
        if (text.isBlank()) return text

        val tokens = TOKEN_REGEX.findAll(text).map { it.value }.toList()
        if (tokens.isEmpty()) return text

        val wordIndices = tokens.indices.filter { isAlphanumericToken(tokens[it]) }
        // Evita alterar códigos o identificadores aislados sin contexto de oración
        if (wordIndices.size < 2) return text

        val result = tokens.toMutableList()
        for (pos in wordIndices.indices) {
            val tokenIndex = wordIndices[pos]
            val raw = tokens[tokenIndex]
            if (raw.startsWith("@") || raw.startsWith("#")) continue

            val prev = wordIndices.getOrNull(pos - 1)?.let { tokens[it].lowercase() }
            val prev2 = wordIndices.getOrNull(pos - 2)?.let { tokens[it].lowercase() }
            val isCodeContext = prev in CODE_CONTEXT_PREV_WORDS ||
                (prev in setOf("is", "es", "was", "fue", "are", "son") && prev2 in CODE_CONTEXT_PREV_WORDS)
            if (isCodeContext) continue

            val corrected = tryCorrectToken(raw)
            if (corrected != null) {
                result[tokenIndex] = corrected
            }
        }

        return result.joinToString(separator = "")
    }

    private fun tryCorrectToken(raw: String): String? {
        if (raw.length < 3) return null

        val letterCount = raw.count { it.isLetter() }
        val digitCount = raw.count { it.isDigit() }
        if (digitCount == 0 || digitCount > 2 || letterCount < 2) return null

        // Si contiene algún dígito fuera del mapa de confusión OCR (ej. 2,3,4,6,7), no tocar
        if (raw.any { it.isDigit() && it !in CONFUSED_DIGITS }) return null

        val candidateLower = buildString(raw.length) {
            for (ch in raw) {
                val mapped = CONFUSED_DIGITS[ch]
                append(mapped ?: ch.lowercaseChar())
            }
        }

        if (candidateLower !in SAFE_WORDS) return null

        // Conservar mayúscula inicial si la tenía el token original
        return if (raw.first().isUpperCase()) {
            candidateLower[0].uppercaseChar() + candidateLower.substring(1)
        } else {
            candidateLower
        }
    }

    private fun isAlphanumericToken(token: String): Boolean {
        val first = token.firstOrNull() ?: return false
        return first.isLetterOrDigit() || first == '@' || first == '#'
    }
}
