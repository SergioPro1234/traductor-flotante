package com.traductorflotante.data.ocr

/**
 * Corrector conservador y contextual para errores frecuentes de OCR:
 * 1. Confusiones entre letras y dígitos (p. ej. "do9" → "dog", "g00d" → "good").
 * 2. Mayúsculas inconsistentes dentro de palabras comunes (p. ej. "yOu" → "you").
 *
 * Reglas de seguridad para no alterar marcas, siglas, nombres propios, usuarios ni códigos:
 * - Solo se ejecuta sobre texto proveniente de OCR (no sobre texto escrito manualmente).
 * - Nunca toca tokens con prefijos @, #, números puros, códigos alfanuméricos ("A7B9"),
 *   siglas en mayúsculas ("NASA") ni marcas/CamelCase conocidos ("YouTube", "iPhone", "WhatsApp").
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

    // Marcas y nombres propios conocidos con mayúsculas internas intencionales
    private val PROTECTED_MIXED_CASE = setOf(
        "youtube", "iphone", "ipad", "ipod", "ios", "macos", "whatsapp",
        "tiktok", "github", "gitlab", "paypal", "playstation", "linkedin",
        "wifi", "ebay", "javascript", "typescript", "opengl", "directx",
        "mcdonalds", "mcdonald", "onedrive", "dropbox", "chatgpt", "youtube",
        "androidtv", "chromebook", "wordpress", "soundcloud", "soundcloud"
    )

    // Palabras comunes donde una mayúscula aislada interna ("yOu", "tHe") suele ser ruido de OCR
    private val COMMON_WORDS_FOR_CASING = setOf(
        "you", "your", "the", "and", "for", "are", "but", "not", "all", "can",
        "was", "were", "has", "have", "had", "will", "with", "this", "that",
        "from", "they", "them", "their", "what", "when", "where", "who", "how",
        "why", "meet", "nice", "see", "later", "hello", "hey", "yes", "yeah",
        "love", "like", "know", "good", "bad", "bro", "friend", "always",
        "que", "con", "por", "para", "como", "pero", "los", "las", "una",
        "uno", "est", "está", "hola", "bien", "todo", "más", "muy", "aquí",
        "perro", "amigo", "amiga", "amor", "prueba", "mejor"
    )

    fun correct(text: String): String {
        if (text.isBlank()) return text

        val tokens = TOKEN_REGEX.findAll(text).map { it.value }.toList()
        if (tokens.isEmpty()) return text

        val wordIndices = tokens.indices.filter { isAlphanumericToken(tokens[it]) }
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

            val digitFixed = tryCorrectToken(raw)
            if (digitFixed != null) {
                result[tokenIndex] = digitFixed
                continue
            }

            val casingFixed = tryNormalizeInconsistentCasing(raw)
            if (casingFixed != null) {
                result[tokenIndex] = casingFixed
            }
        }

        return result.joinToString(separator = "")
    }

    private fun tryCorrectToken(raw: String): String? {
        if (raw.length < 3) return null

        val letterCount = raw.count { it.isLetter() }
        val digitCount = raw.count { it.isDigit() }
        if (digitCount == 0 || digitCount > 2 || letterCount < 2) return null

        if (raw.any { it.isDigit() && it !in CONFUSED_DIGITS }) return null

        val candidateLower = buildString(raw.length) {
            for (ch in raw) {
                val mapped = CONFUSED_DIGITS[ch]
                append(mapped ?: ch.lowercaseChar())
            }
        }

        if (candidateLower !in SAFE_WORDS) return null

        return if (raw.first().isUpperCase()) {
            candidateLower[0].uppercaseChar() + candidateLower.substring(1)
        } else {
            candidateLower
        }
    }

    /**
     * Normaliza mayúsculas internas erráticas producidas por el OCR en palabras comunes
     * (p. ej. "yOu" → "you", "tHe" → "the") sin tocar siglas ("NASA"), marcas ("YouTube")
     * ni códigos alfanuméricos ("A7B9").
     */
    private fun tryNormalizeInconsistentCasing(raw: String): String? {
        if (raw.length < 2) return null
        // Solo letras puras (nunca códigos como A7B9)
        if (!raw.all { it.isLetter() }) return null

        val lower = raw.lowercase()
        if (lower in PROTECTED_MIXED_CASE) return null

        val hasLower = raw.any { it.isLowerCase() }
        val hasUpper = raw.any { it.isUpperCase() }
        if (!hasLower || !hasUpper) return null

        // Respetar Title Case normal (p. ej. "Nice", "Google", "Hola")
        val isSimpleTitleCase = raw.first().isUpperCase() && raw.drop(1).all { it.isLowerCase() }
        if (isSimpleTitleCase) return null

        // Solo corregir si la palabra pertenece al vocabulario cotidiano seguro
        if (lower !in COMMON_WORDS_FOR_CASING) return null

        return if (raw.first().isUpperCase()) {
            lower[0].uppercaseChar() + lower.substring(1)
        } else {
            lower
        }
    }

    private fun isAlphanumericToken(token: String): Boolean {
        val first = token.firstOrNull() ?: return false
        return first.isLetterOrDigit() || first == '@' || first == '#'
    }
}
