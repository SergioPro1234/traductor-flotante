package com.traductorflotante.data.translation

import com.traductorflotante.core.model.AppLanguage

/**
 * Analizador contextual ligero que resuelve abreviaciones ambiguas de Internet
 * según la estructura gramatical de la frase antes de traducir con ML Kit.
 *
 * Prioridad:
 * 1. Análisis contextual de tokens vecinos (p. ej. "ur my best friend" → "you're",
 *    "ur best friend" → "your").
 * 2. Contracciones y pronombres informales ("im" → "I'm", "i" → "I").
 * 3. Abreviaciones no ambiguas delegadas a [SlangGlossary].
 * 4. Puntuación natural para vocativos ("Idk bro," → "I don't know, bro,").
 *
 * No censura, no suaviza y no altera el tono original.
 */
object ContextualTextNormalizer {

    private val TOKEN_REGEX = Regex("[A-Za-zÁÉÍÓÚÜÑáéíóúüñ']+|[0-9]+|[^\\sA-Za-zÁÉÍÓÚÜÑáéíóúüñ'0-9]+|\\s+")

    // Palabras que tras "ur" indican estructura de verbo ser/estar ("you're")
    private val YOU_ARE_DETERMINERS = setOf(
        "my", "our", "their", "his", "her", "its",
        "a", "an", "the", "this", "that", "these", "those", "such"
    )

    private val YOU_ARE_MODIFIERS = setOf(
        "not", "so", "too", "very", "really", "pretty", "always", "never",
        "just", "still", "only", "definitely", "totally", "literally",
        "probably", "already", "actually", "almost", "even", "such", "about",
        "gonna", "gotta", "wanna", "finna", "supposed"
    )

    private val YOU_ARE_PREDICATES = setOf(
        "right", "wrong", "late", "early", "ready", "here", "there", "back",
        "dead", "cooked", "fine", "ok", "okay", "good", "cool", "nice",
        "awesome", "amazing", "dumb", "stupid", "crazy", "mad", "sad", "happy",
        "busy", "free", "funny", "serious", "toxic", "trash", "noob", "welcome",
        "safe", "done", "ugly", "hot", "cute", "weird", "sus", "cap", "mid",
        "insane", "annoying", "hilarious", "mean", "rude", "kind", "sweet", "smart"
    )

    private val R_ARE_PREV_WORDS = setOf(
        "u", "you", "we", "they", "who", "what", "where", "why", "how", "ya", "yall"
    )

    private val R_ARE_NEXT_WORDS = setOf(
        "u", "you", "we", "they", "doing", "going", "saying", "talking", "playing",
        "ok", "okay", "ready", "mad", "serious", "sure", "here", "there"
    )

    private val ENGLISH_VOCATIVES = setOf("bro", "bruh", "dude", "man", "sis", "mate", "homie")

    private val ENGLISH_INFORMAL_CONTRACTIONS = mapOf(
        "im" to "I'm",
        "ive" to "I've",
        "ill" to "I'll",
        "dont" to "don't",
        "cant" to "can't",
        "wont" to "won't",
        "didnt" to "didn't",
        "doesnt" to "doesn't",
        "isnt" to "isn't",
        "arent" to "aren't",
        "wasnt" to "wasn't",
        "werent" to "weren't",
        "youre" to "you're",
        "theyre" to "they're",
        "hes" to "he's",
        "shes" to "she's",
        "thats" to "that's",
        "whats" to "what's",
        "gonna" to "going to",
        "wanna" to "want to",
        "gotta" to "got to",
        "kinda" to "kind of",
        "sorta" to "sort of",
        "lemme" to "let me",
        "gimme" to "give me"
    )

    private val SPANISH_NO_SE_HERMANO = Regex(
        "\\b([Nn]o sé)\\s+(?:hermano|bro)\\b"
    )

    fun normalizeForTranslation(
        text: String,
        source: AppLanguage,
        glossary: SlangGlossary
    ): String {
        if (source == AppLanguage.SPANISH) {
            return glossary.expandAbbreviations(text, source)
        }

        val tokens = TOKEN_REGEX.findAll(text).map { it.value }.toList()
        if (tokens.isEmpty()) return text

        // Extraemos solo índices de palabras para analizar vecinos ignorando espacios
        val wordIndices = tokens.indices.filter { isWordToken(tokens[it]) }
        val result = tokens.toMutableList()

        for (pos in wordIndices.indices) {
            val tokenIndex = wordIndices[pos]
            val rawWord = tokens[tokenIndex]
            val lower = rawWord.lowercase()
            val prevWord = wordIndices.getOrNull(pos - 1)?.let { tokens[it].lowercase() }
            val nextWord = wordIndices.getOrNull(pos + 1)?.let { tokens[it].lowercase() }

            val replacement = when (lower) {
                "i" -> "I"
                "ur" -> resolveUr(prevWord = prevWord, nextWord = nextWord)
                "u" -> "you"
                "r" -> if (prevWord in R_ARE_PREV_WORDS || nextWord in R_ARE_NEXT_WORDS) "are" else null
                else -> {
                    ENGLISH_INFORMAL_CONTRACTIONS[lower]
                        ?: glossary.lookupAbbreviation(lower, AppLanguage.ENGLISH)
                }
            }

            if (replacement != null) {
                result[tokenIndex] = matchLeadingCase(rawWord, replacement)
            }
        }

        return normalizeEnglishVocativeCommas(result.joinToString(separator = ""))
    }

    /**
     * Decide contextualmente si "ur" equivale a "you're" o "your".
     */
    fun resolveUr(prevWord: String?, nextWord: String?): String {
        if (nextWord == null) {
            // Final de cláusula ("yes ur", "sure ur") suele ser "you're"
            return "you're"
        }

        if (nextWord in YOU_ARE_DETERMINERS) {
            // "ur my best friend" -> "you're my best friend"
            // "ur a genius" -> "you're a genius"
            return "you're"
        }

        if (nextWord in YOU_ARE_MODIFIERS || nextWord in YOU_ARE_PREDICATES) {
            // "ur so funny", "ur not ready", "ur right" -> "you're ..."
            return "you're"
        }

        if (nextWord.length >= 5 && nextWord.endsWith("ing") && nextWord != "thing" && nextWord != "ring" && nextWord != "king" && nextWord != "wing" && nextWord != "bring") {
            // "ur lying", "ur playing", "ur cheating" -> "you're ..."
            return "you're"
        }

        if (prevWord == "cause" || prevWord == "cuz" || prevWord == "because" || prevWord == "when" || prevWord == "if") {
            if (nextWord == "good" || nextWord == "mad" || nextWord == "done") {
                return "you're"
            }
        }

        // En el resto de casos con sustantivo o posesivo ("ur phone", "ur fault", "ur best friend") -> "your"
        return "your"
    }

    /**
     * Pulido mínimo post-traducción para conservar puntuación natural de vocativos
     * y mantener "bro" si el texto original en inglés usó "bro".
     */
    fun polishOutput(
        originalText: String,
        translatedText: String,
        source: AppLanguage,
        target: AppLanguage
    ): String {
        if (source != AppLanguage.ENGLISH || target != AppLanguage.SPANISH) {
            return translatedText
        }

        var output = translatedText.trim()
        val originalHasBro = Regex("\\bbro\\b", RegexOption.IGNORE_CASE).containsMatchIn(originalText)
        if (originalHasBro) {
            output = output.replace(SPANISH_NO_SE_HERMANO) { match ->
                "${match.groupValues[1]}, bro"
            }
        }

        // Capitalizar la primera letra si el original empezaba con mayúscula
        if (originalText.firstOrNull()?.isUpperCase() == true && output.isNotEmpty()) {
            output = if (output.startsWith("¿") && output.length > 1) {
                "¿" + output[1].uppercaseChar() + output.substring(2)
            } else if (output.startsWith("¡") && output.length > 1) {
                "¡" + output[1].uppercaseChar() + output.substring(2)
            } else {
                output[0].uppercaseChar() + output.substring(1)
            }
        }

        return output
    }

    private fun normalizeEnglishVocativeCommas(text: String): String {
        val pattern = Regex(
            "\\b(I don't know|Wait|Hey|Look|Listen)\\s+(${ENGLISH_VOCATIVES.joinToString("|")})\\b",
            RegexOption.IGNORE_CASE
        )
        return text.replace(pattern) { match ->
            "${match.groupValues[1]}, ${match.groupValues[2]}"
        }
    }

    private fun isWordToken(token: String): Boolean {
        val first = token.firstOrNull() ?: return false
        return first.isLetter() || first == '\''
    }

    private fun matchLeadingCase(original: String, replacement: String): String {
        if (original.isEmpty() || replacement.isEmpty()) return replacement
        if (replacement.startsWith("I ") || replacement == "I" || replacement.startsWith("I'")) {
            return replacement
        }
        return if (original[0].isUpperCase()) {
            replacement[0].uppercaseChar() + replacement.substring(1)
        } else {
            replacement
        }
    }
}
