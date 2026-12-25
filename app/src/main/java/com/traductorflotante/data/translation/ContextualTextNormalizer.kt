package com.traductorflotante.data.translation

import com.traductorflotante.core.model.AppLanguage

/**
 * Resultado de la preparación contextual de una oración antes de enviarla a ML Kit.
 * [protectedSpans] guarda fragmentos válidos que ya estaban en el idioma de destino
 * (p. ej. "prueba", "amigo", "perro") reemplazados por marcadores numéricos estables
 * para que ML Kit no los deforme (como "prueba" → "pruelba").
 */
data class PreparedTranslationInput(
    val textForEngine: String,
    val protectedSpans: Map<String, String> = emptyMap()
) {
    fun restoreProtectedSpans(translatedText: String): String {
        if (protectedSpans.isEmpty()) return translatedText
        var restored = translatedText
        for ((marker, originalWord) in protectedSpans) {
            restored = restored.replace(marker, originalWord)
        }
        return restored
    }
}

/**
 * Analizador contextual ligero que procesa:
 * 1. Abreviaciones ambiguas según contexto gramatical ("ur my" / "ur mi" → "you're my").
 * 2. Omisiones gramaticales evidentes en inglés informal ("This a ..." → "This is a ...").
 * 3. Detección y protección de palabras españolas válidas dentro de frases en inglés (Spanglish).
 * 4. Contracciones informales ("im", "dont", "gonna", "i" → "I") y puntuación vocativa.
 *
 * No censura, no suaviza y no altera el tono original.
 */
object ContextualTextNormalizer {

    private val TOKEN_REGEX = Regex("[A-Za-zÁÉÍÓÚÜÑáéíóúüñ']+|[0-9]+|[^\\sA-Za-zÁÉÍÓÚÜÑáéíóúüñ'0-9]+|\\s+")

    // Palabras que tras "ur" indican estructura de verbo ser/estar ("you're")
    private val YOU_ARE_DETERMINERS = setOf(
        "my", "mi", "our", "their", "his", "her", "its",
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

    // Demostrativos/pronombres donde falta "is" cuando siguen directamente un artículo/posesivo
    private val COPULA_SUBJECTS = setOf("this", "that", "it")
    private val COPULA_FOLLOWERS = setOf("a", "an", "the", "my", "mi", "our", "his", "her", "their")

    // Señales de que una frase tiene base inglesa (permite distinguir Spanglish de español puro)
    private val ENGLISH_STRUCTURE_WORDS = setOf(
        "the", "is", "are", "am", "was", "were", "this", "that", "of", "to",
        "in", "on", "at", "for", "with", "my", "your", "you", "you're", "ur", "i",
        "i'm", "me", "meet", "love", "like", "have", "here", "there", "app", "best", "friend",
        "always", "support", "idk", "bro", "bruh", "a", "an", "not", "do", "don't",
        "what", "who", "where", "how", "why", "good", "bad", "very", "so"
    )

    // Palabras españolas frecuentes en Spanglish que no son homógrafas con palabras inglesas comunes.
    // Actúa como apoyo junto con detección de tildes/ñ para evitar que ML Kit las deforme.
    private val SPANISH_LOANWORDS_IN_ENGLISH = setOf(
        "prueba", "amigo", "amiga", "amigos", "amigas", "perro", "perra", "gato", "gata",
        "casa", "calle", "escuela", "trabajo", "familia", "comida", "agua", "dinero",
        "plata", "tiempo", "juego", "nivel", "ayuda", "problema", "pregunta", "respuesta",
        "hermano", "hermana", "mama", "papa", "novio", "novia", "vida", "muerte",
        "historia", "nombre", "fiesta", "gente", "persona", "mundo", "mierda", "chucha",
        "weon", "culiao", "fome", "bacan", "pololo", "polola", "broma", "mentira",
        "verdad", "suerte", "fuerza", "ganas", "loco", "loca", "bueno", "buena",
        "malo", "mala", "grande", "lindo", "linda", "bonito", "bonita", "feo", "fea"
    )

    private val SPANISH_DIACRITICS = Regex("[áéíóúüñÁÉÍÓÚÜÑ]")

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

    private val EN_MEET_ME_LITERAL = Regex(
        "\\b([Mm])eet\\s+me\\b"
    )
    private val EN_NICE_TO_MEET = Regex(
        "\\b(?:nice|pleased|glad|happy|good)\\s+to\\s+meet\\b",
        RegexOption.IGNORE_CASE
    )
    private val EN_LETS_MEET = Regex(
        "\\b(?:let's|lets)\\s+meet\\b(?!\\s+(?:you|him|her|them|your|my))",
        RegexOption.IGNORE_CASE
    )
    private val EN_WE_SHOULD_MEET = Regex(
        "\\bwe\\s+should\\s+meet\\b(?!\\s+(?:him|her|them|your|my))",
        RegexOption.IGNORE_CASE
    )
    private val ES_MEET_ME_MISTRANSLATION = Regex(
        "\\b([Nn]os\\s+conoce|[Cc]onóceme|[Mm]e\\s+conoce)\\b"
    )
    private val ES_LETS_MEET_MISTRANSLATION = Regex(
        "\\b([Vv]amos\\s+a\\s+conocer(?:nos)?)\\b"
    )
    private val ES_SHOULD_MEET_MISTRANSLATION = Regex(
        "\\b([Dd]eberíamos)\\s+conocer(?:nos)?\\b"
    )

    // Evita "un prueba" si ML Kit asignó masculino a un marcador numérico de sustantivo femenino conocido
    private val FEMININE_SPANISH_WORDS = setOf(
        "prueba", "amiga", "casa", "calle", "escuela", "familia", "comida", "agua",
        "plata", "ayuda", "pregunta", "respuesta", "hermana", "mama", "novia", "vida",
        "muerte", "historia", "fiesta", "gente", "persona", "mierda", "chucha", "broma",
        "mentira", "verdad", "suerte", "fuerza"
    )

    /**
     * Versión simple sin protección de marcadores (compatible con llamadas y pruebas existentes).
     */
    fun normalizeForTranslation(
        text: String,
        source: AppLanguage,
        glossary: SlangGlossary
    ): String = prepareForTranslation(text, source, glossary).textForEngine

    /**
     * Prepara una oración analizando contexto, abreviaciones, omisiones evidentes
     * y protegiendo palabras españolas válidas dentro de frases en inglés (Spanglish).
     */
    fun prepareForTranslation(
        text: String,
        source: AppLanguage,
        glossary: SlangGlossary
    ): PreparedTranslationInput {
        if (source == AppLanguage.SPANISH) {
            return PreparedTranslationInput(
                textForEngine = glossary.expandAbbreviations(text, source)
            )
        }

        val tokens = TOKEN_REGEX.findAll(text).map { it.value }.toList()
        if (tokens.isEmpty()) return PreparedTranslationInput(text)

        val wordIndices = tokens.indices.filter { isWordToken(tokens[it]) }
        val result = tokens.toMutableList()
        val lowerWords = wordIndices.map { tokens[it].lowercase() }
        val hasEnglishFrame = hasEnglishSentenceFrame(lowerWords)
        val protectedSpans = LinkedHashMap<String, String>()
        var markerSeq = 0

        for (pos in wordIndices.indices) {
            val tokenIndex = wordIndices[pos]
            val rawWord = tokens[tokenIndex]
            val lower = rawWord.lowercase()
            val prevWord = wordIndices.getOrNull(pos - 1)?.let { tokens[it].lowercase() }
            val nextWord = wordIndices.getOrNull(pos + 1)?.let { tokens[it].lowercase() }

            // 1. Resolver "mi" en frases mixtas inglesas ("Ur mi best friend", "I love mi perro")
            if (lower == "mi" && hasEnglishFrame && prevWord != "do" && prevWord != "re") {
                result[tokenIndex] = if (rawWord[0].isUpperCase()) "My" else "my"
                continue
            }

            // 2. Proteger palabras españolas válidas dentro de frases mixtas EN→ES
            if (hasEnglishFrame && isValidSpanishWordInMixedSentence(rawWord, lower)) {
                val marker = "9080${markerSeq++}"
                protectedSpans[marker] = rawWord
                result[tokenIndex] = marker
                continue
            }

            // 3. Resolución contextual de abreviaciones y contracciones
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

        // 4. Inferencia prudente de verbo "is" omitido ("This a prueba..." → "This is a 90800...")
        val joined = if (hasEnglishFrame) {
            inferMissingEnglishCopula(result.joinToString(separator = ""))
        } else {
            result.joinToString(separator = "")
        }

        val withVocatives = normalizeEnglishVocativeCommas(joined)
        return PreparedTranslationInput(
            textForEngine = withVocatives,
            protectedSpans = protectedSpans
        )
    }

    /**
     * Decide contextualmente si "ur" equivale a "you're" o "your".
     */
    fun resolveUr(prevWord: String?, nextWord: String?): String {
        if (nextWord == null) {
            return "you're"
        }

        if (nextWord in YOU_ARE_DETERMINERS) {
            // "ur my best friend" / "ur mi best friend" -> "you're my best friend"
            // "ur a genius" -> "you're a genius"
            return "you're"
        }

        if (nextWord in YOU_ARE_MODIFIERS || nextWord in YOU_ARE_PREDICATES) {
            return "you're"
        }

        if (
            nextWord.length >= 5 &&
            nextWord.endsWith("ing") &&
            nextWord !in setOf("thing", "ring", "king", "wing", "bring")
        ) {
            return "you're"
        }

        if (prevWord in setOf("cause", "cuz", "because", "when", "if") && nextWord in setOf("good", "mad", "done")) {
            return "you're"
        }

        return "your"
    }

    /**
     * Restaura palabras españolas protegidas y aplica pulido mínimo de género/vocativo
     * sin censurar ni suavizar la traducción.
     */
    fun polishOutput(
        originalText: String,
        translatedText: String,
        source: AppLanguage,
        target: AppLanguage,
        preparedInput: PreparedTranslationInput? = null
    ): String {
        if (source != AppLanguage.ENGLISH || target != AppLanguage.SPANISH) {
            return translatedText
        }

        var output = preparedInput?.restoreProtectedSpans(translatedText)?.trim()
            ?: translatedText.trim()

        // Corregir artículo indefinido si ML Kit devolvió "un prueba" / "un amiga" para sustantivo femenino protegido
        if (preparedInput != null && preparedInput.protectedSpans.isNotEmpty()) {
            for (word in preparedInput.protectedSpans.values) {
                val lowerWord = word.lowercase()
                if (lowerWord in FEMININE_SPANISH_WORDS) {
                    output = output.replace(
                        Regex("\\bun\\s+(${Regex.escape(word)})\\b", RegexOption.IGNORE_CASE)
                    ) { match ->
                        "una ${match.groupValues[1]}"
                    }
                    output = output.replace(
                        Regex("\\b([Ee])sto\\s+es\\s+(una\\s+${Regex.escape(word)})\\b", RegexOption.IGNORE_CASE)
                    ) { match ->
                        val initial = if (match.groupValues[1].first().isUpperCase()) "Esta" else "esta"
                        "$initial es ${match.groupValues[2]}"
                    }
                }
            }
        }

        // Corrección contextual para acepciones de "meet" cuando ML Kit elige "conocer" por error
        if (!EN_NICE_TO_MEET.containsMatchIn(originalText)) {
            if (EN_MEET_ME_LITERAL.containsMatchIn(originalText)) {
                output = output.replace(ES_MEET_ME_MISTRANSLATION) { match ->
                    if (match.value.first().isUpperCase()) "Encuéntrame" else "encuéntrame"
                }
            }
            if (EN_LETS_MEET.containsMatchIn(originalText)) {
                output = output.replace(ES_LETS_MEET_MISTRANSLATION) { match ->
                    if (match.value.first().isUpperCase()) "Reunámonos" else "reunámonos"
                }
            }
            if (EN_WE_SHOULD_MEET.containsMatchIn(originalText)) {
                output = output.replace(ES_SHOULD_MEET_MISTRANSLATION) { match ->
                    "${match.groupValues[1]} reunirnos"
                }
            }
        }

        val originalHasBro = Regex("\\bbro\\b", RegexOption.IGNORE_CASE).containsMatchIn(originalText)
        if (originalHasBro) {
            output = output.replace(SPANISH_NO_SE_HERMANO) { match ->
                "${match.groupValues[1]}, bro"
            }
        }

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

    private fun hasEnglishSentenceFrame(lowerWords: List<String>): Boolean {
        val englishCount = lowerWords.count { it in ENGLISH_STRUCTURE_WORDS }
        return englishCount >= 2 || (lowerWords.size <= 3 && englishCount >= 1)
    }

    private fun isValidSpanishWordInMixedSentence(rawWord: String, lower: String): Boolean {
        if (lower in SPANISH_LOANWORDS_IN_ENGLISH) return true
        // Palabras con tildes o ñ en una frase mayoritariamente inglesa son claramente españolas
        if (SPANISH_DIACRITICS.containsMatchIn(rawWord)) return true
        return false
    }

    /**
     * Infiere el verbo "is" únicamente en construcciones demostrativas muy claras
     * como "This a ..." / "That a ..." / "This my ..." donde el verbo se omitió.
     */
    private fun inferMissingEnglishCopula(text: String): String {
        val pattern = Regex(
            "^(\\s*)(${COPULA_SUBJECTS.joinToString("|")})(\\s+)(${COPULA_FOLLOWERS.joinToString("|")})\\b",
            RegexOption.IGNORE_CASE
        )
        return pattern.replace(text) { match ->
            val leading = match.groupValues[1]
            val subject = match.groupValues[2]
            val space = match.groupValues[3]
            val follower = match.groupValues[4]
            "$leading$subject is$space$follower"
        }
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
