package com.traductorflotante.core.cache

import com.traductorflotante.core.model.AppLanguage

data class TranslationCacheKey(
    val source: AppLanguage,
    val target: AppLanguage,
    val normalizedText: String
)

/**
 * Caché LRU en memoria y segura para múltiples hilos.
 * Evita retraducir textos repetidos (por ejemplo menús, botones o mensajes frecuentes).
 * No persiste texto en disco para respetar la privacidad del usuario.
 */
class TranslationLruCache(
    private val maxEntries: Int = DEFAULT_MAX_ENTRIES
) {
    init {
        require(maxEntries > 0) { "maxEntries debe ser mayor que 0" }
    }

    private val lock = Any()
    private val entries = object : LinkedHashMap<TranslationCacheKey, String>(
        maxEntries,
        0.75f,
        true
    ) {
        override fun removeEldestEntry(
            eldest: MutableMap.MutableEntry<TranslationCacheKey, String>?
        ): Boolean = size > maxEntries
    }

    fun get(source: AppLanguage, target: AppLanguage, text: String): String? {
        val key = buildKey(source, target, text)
        return synchronized(lock) { entries[key] }
    }

    fun put(source: AppLanguage, target: AppLanguage, text: String, translated: String) {
        val key = buildKey(source, target, text)
        synchronized(lock) { entries[key] = translated }
    }

    fun size(): Int = synchronized(lock) { entries.size }

    fun clear() {
        synchronized(lock) { entries.clear() }
    }

    private fun buildKey(
        source: AppLanguage,
        target: AppLanguage,
        text: String
    ): TranslationCacheKey = TranslationCacheKey(
        source = source,
        target = target,
        normalizedText = text.trim()
    )

    companion object {
        const val DEFAULT_MAX_ENTRIES = 250
    }
}
