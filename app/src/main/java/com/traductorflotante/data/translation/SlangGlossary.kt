package com.traductorflotante.data.translation

import com.traductorflotante.core.model.AppLanguage

/**
 * Capa local y ampliable para abreviaciones, jerga de Internet, videojuegos
 * y expresiones coloquiales o vulgares entre inglés y español.
 *
 * No censura, no suaviza ni añade advertencias: conserva el tono, intensidad
 * e intención original antes o en lugar de delegar a ML Kit.
 */
class SlangGlossary(
    private val exactEnToEs: Map<String, String> = DEFAULT_EXACT_EN_TO_ES,
    private val exactEsToEn: Map<String, String> = DEFAULT_EXACT_ES_TO_EN,
    private val enAbbreviations: Map<String, String> = DEFAULT_EN_ABBREVIATIONS,
    private val esAbbreviations: Map<String, String> = DEFAULT_ES_ABBREVIATIONS
) {

    /**
     * Si el texto completo coincide con una expresión frecuente (ignorando mayúsculas
     * y puntuación final), devuelve su equivalencia natural conservando ? o !.
     */
    fun matchExactExpression(
        text: String,
        source: AppLanguage,
        target: AppLanguage
    ): String? {
        val (core, trailingPunctuation) = splitTrailingPunctuation(text.trim())
        if (core.isEmpty()) return null

        val table = when {
            source == AppLanguage.ENGLISH && target == AppLanguage.SPANISH -> exactEnToEs
            source == AppLanguage.SPANISH && target == AppLanguage.ENGLISH -> exactEsToEn
            else -> return null
        }

        val normalizedKey = core.lowercase().replace(MULTIPLE_SPACES, " ")
        val matched = table[normalizedKey] ?: return null
        return applyPunctuation(matched, trailingPunctuation)
    }

    /**
     * Expande abreviaciones comunes de Internet y videojuegos en el idioma de origen
     * para que ML Kit traduzca el significado real sin dejar siglas sueltas.
     */
    fun expandAbbreviations(text: String, source: AppLanguage): String {
        val table = when (source) {
            AppLanguage.ENGLISH -> enAbbreviations
            AppLanguage.SPANISH -> esAbbreviations
        }
        if (table.isEmpty()) return text

        return WORD_TOKEN.replace(text) { match ->
            val token = match.value
            val replacement = table[token.lowercase()]
            replacement ?: token
        }
    }

    fun lookupAbbreviation(lowercaseWord: String, source: AppLanguage): String? {
        val table = when (source) {
            AppLanguage.ENGLISH -> enAbbreviations
            AppLanguage.SPANISH -> esAbbreviations
        }
        return table[lowercaseWord]
    }

    private fun splitTrailingPunctuation(input: String): Pair<String, String> {
        var end = input.length
        while (end > 0 && input[end - 1] in TRAILING_PUNCT) {
            end--
        }
        // También recortamos signos de apertura en español para normalizar la clave
        var start = 0
        while (start < end && input[start] in LEADING_PUNCT) {
            start++
        }
        return input.substring(start, end).trim() to input.substring(end)
    }

    private fun applyPunctuation(translated: String, trailingPunctuation: String): String {
        val cleanTarget = translated.trimEnd { it in TRAILING_PUNCT }
        return when {
            '?' in trailingPunctuation -> {
                if (cleanTarget.startsWith("¿")) "$cleanTarget?" else "$cleanTarget?"
            }
            '!' in trailingPunctuation -> "$cleanTarget!"
            trailingPunctuation.isNotEmpty() -> "$cleanTarget$trailingPunctuation"
            else -> translated
        }
    }

    companion object {
        private val MULTIPLE_SPACES = Regex("\\s+")
        private val WORD_TOKEN = Regex("[A-Za-zÁÉÍÓÚÜÑáéíóúüñ']+")
        private val TRAILING_PUNCT = setOf('?', '!', '.', ',', '…')
        private val LEADING_PUNCT = setOf('¿', '¡')

        // Expresiones directas EN → ES (tono íntegro, natural y sin censura)
        val DEFAULT_EXACT_EN_TO_ES: Map<String, String> = mapOf(
            "wtf" to "¿qué mierda?",
            "what the fuck" to "¿qué chucha?",
            "what the hell" to "¿qué diablos?",
            "wtf are you doing" to "¿qué mierda estás haciendo?",
            "what the fuck are you doing" to "¿qué mierda estás haciendo?",
            "stfu" to "cierra la puta boca",
            "shut the fuck up" to "cierra la puta boca",
            "fuck off" to "ándate a la mierda",
            "fuck you" to "jódete",
            "go fuck yourself" to "ándate a la mierda",
            "you're an asshole" to "eres un imbécil",
            "you are an asshole" to "eres un imbécil",
            "piece of shit" to "pedazo de mierda",
            "bullshit" to "pura mierda",
            "no shit" to "no me digas, obvio",
            "holy shit" to "mierda, la cagó",
            "son of a bitch" to "hijo de puta",
            "motherfucker" to "hijo de puta",
            "i don't give a fuck" to "me importa una mierda",
            "i don't give a shit" to "me importa una mierda",
            "idk bro" to "no sé, hermano",
            "idk" to "no sé",
            "idc" to "me da igual",
            "gtfo" to "lárgate a la mierda",
            "ffs" to "por la mierda",
            "smh" to "qué vergüenza, no lo puedo creer",
            "ngl" to "no te voy a mentir",
            "tbh" to "para ser honesto",
            "fr" to "en serio",
            "for real" to "en serio",
            "gg" to "buena partida",
            "gg wp" to "buena partida, bien jugado",
            "ez" to "fácil",
            "brb" to "ya vuelvo",
            "afk" to "ausente del teclado"
        )

        // Expresiones directas ES → EN (tono íntegro, incluye modismos frecuentes de Chile/LatAm)
        val DEFAULT_EXACT_ES_TO_EN: Map<String, String> = mapOf(
            "qué chucha" to "what the fuck",
            "que chucha" to "what the fuck",
            "qué mierda" to "what the fuck",
            "que mierda" to "what the fuck",
            "qué mierda estás haciendo" to "what the fuck are you doing",
            "que mierda estas haciendo" to "what the fuck are you doing",
            "cierra la puta boca" to "shut the fuck up",
            "cállate" to "shut up",
            "callate" to "shut up",
            "ándate a la mierda" to "fuck off",
            "andate a la mierda" to "fuck off",
            "ándate a la chucha" to "fuck off",
            "andate a la chucha" to "fuck off",
            "jódete" to "fuck you",
            "jodete" to "fuck you",
            "hijo de puta" to "son of a bitch",
            "conchetumare" to "motherfucker",
            "ctm" to "motherfucker",
            "culiao" to "asshole",
            "qlo" to "asshole",
            "aweonao" to "dumbass",
            "weon" to "dude",
            "weón" to "dude",
            "wn" to "dude",
            "no sé hermano" to "idk bro",
            "no se hermano" to "idk bro",
            "me importa una mierda" to "i don't give a fuck",
            "pura mierda" to "bullshit"
        )

        // Expansión inline EN para mejorar traducciones compuestas con ML Kit
        val DEFAULT_EN_ABBREVIATIONS: Map<String, String> = mapOf(
            "idk" to "I don't know",
            "idc" to "I don't care",
            "wtf" to "what the fuck",
            "wth" to "what the hell",
            "stfu" to "shut the fuck up",
            "gtfo" to "get the fuck out",
            "ffs" to "for fuck's sake",
            "tbh" to "to be honest",
            "ngl" to "not going to lie",
            "imo" to "in my opinion",
            "imho" to "in my humble opinion",
            "fyi" to "for your information",
            "omw" to "on my way",
            "brb" to "be right back",
            "afk" to "away from keyboard",
            "rn" to "right now",
            "fr" to "for real",
            "af" to "as fuck",
            "bs" to "bullshit",
            "mf" to "motherfucker",
            "sob" to "son of a bitch",
            "lmao" to "laughing my ass off",
            "lmfao" to "laughing my fucking ass off",
            "smh" to "shaking my head",
            "wp" to "well played",
            "ez" to "easy",
            "u" to "you",
            "bc" to "because",
            "cuz" to "because"
        )

        // Expansión inline ES para siglas comunes
        val DEFAULT_ES_ABBREVIATIONS: Map<String, String> = mapOf(
            "ctm" to "conchetumare",
            "wn" to "weón",
            "ql" to "culiao",
            "qlo" to "culiao",
            "hdp" to "hijo de puta",
            "xq" to "por qué",
            "pq" to "porque",
            "tb" to "también",
            "tmb" to "también",
            "bn" to "bien",
            "q" to "que"
        )
    }
}
