package com.traductorflotante.core.cache

import com.traductorflotante.core.model.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TranslationLruCacheTest {

    @Test
    fun getAndPut_normalizesWhitespaceAndSeparatesDirections() {
        val cache = TranslationLruCache(maxEntries = 10)
        cache.put(AppLanguage.ENGLISH, AppLanguage.SPANISH, "  Hello world  ", "Hola mundo")

        assertEquals(
            "Hola mundo",
            cache.get(AppLanguage.ENGLISH, AppLanguage.SPANISH, "Hello world")
        )
        assertNull(
            cache.get(AppLanguage.SPANISH, AppLanguage.ENGLISH, "Hello world")
        )
    }

    @Test
    fun lruEviction_removesLeastRecentlyUsedEntry() {
        val cache = TranslationLruCache(maxEntries = 2)
        cache.put(AppLanguage.ENGLISH, AppLanguage.SPANISH, "one", "uno")
        cache.put(AppLanguage.ENGLISH, AppLanguage.SPANISH, "two", "dos")

        // Acceder a "one" la convierte en la más reciente; "two" debe salir
        assertEquals("uno", cache.get(AppLanguage.ENGLISH, AppLanguage.SPANISH, "one"))

        cache.put(AppLanguage.ENGLISH, AppLanguage.SPANISH, "three", "tres")

        assertEquals(2, cache.size())
        assertEquals("uno", cache.get(AppLanguage.ENGLISH, AppLanguage.SPANISH, "one"))
        assertNull(cache.get(AppLanguage.ENGLISH, AppLanguage.SPANISH, "two"))
        assertEquals("tres", cache.get(AppLanguage.ENGLISH, AppLanguage.SPANISH, "three"))
    }

    @Test
    fun clear_emptiesAllEntries() {
        val cache = TranslationLruCache(maxEntries = 5)
        cache.put(AppLanguage.SPANISH, AppLanguage.ENGLISH, "hola", "hello")
        assertEquals(1, cache.size())

        cache.clear()
        assertEquals(0, cache.size())
        assertNull(cache.get(AppLanguage.SPANISH, AppLanguage.ENGLISH, "hola"))
    }
}
