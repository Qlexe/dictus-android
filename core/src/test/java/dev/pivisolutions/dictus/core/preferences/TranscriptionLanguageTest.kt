package dev.pivisolutions.dictus.core.preferences

import org.junit.Assert.assertEquals
import org.junit.Test

class TranscriptionLanguageTest {

    @Test
    fun `settings offer follow keyboard first, then auto, English, Ukrainian and Russian`() {
        assertEquals(listOf("follow", "auto", "en", "uk", "ru"), TranscriptionLanguage.SUPPORTED)
    }

    @Test
    fun `Ukrainian and Russian reach the engine unchanged, whatever the keyboard`() {
        assertEquals("uk", TranscriptionLanguage.engineLanguage("uk", keyboardLanguage = "en"))
        assertEquals("ru", TranscriptionLanguage.engineLanguage("ru", keyboardLanguage = "en"))
    }

    @Test
    fun `English reaches the engine unchanged, whatever the keyboard`() {
        assertEquals("en", TranscriptionLanguage.engineLanguage("en", keyboardLanguage = "uk"))
    }

    @Test
    fun `auto lets whisper detect the language instead of following the keyboard`() {
        assertEquals("auto", TranscriptionLanguage.engineLanguage("auto", keyboardLanguage = "uk"))
    }

    @Test
    fun `follow hands the keyboard language to the engine`() {
        assertEquals("uk", TranscriptionLanguage.engineLanguage("follow", keyboardLanguage = "uk"))
        assertEquals("en", TranscriptionLanguage.engineLanguage("follow", keyboardLanguage = "en"))
    }

    // Migration (#186): only a missing or unknown value moves to follow, as on iOS.

    @Test
    fun `missing preference resolves to follow keyboard`() {
        assertEquals("follow", TranscriptionLanguage.resolve(null))
        assertEquals("en", TranscriptionLanguage.engineLanguage(null, keyboardLanguage = "en"))
    }

    @Test
    fun `explicit auto stays auto`() {
        assertEquals("auto", TranscriptionLanguage.resolve("auto"))
    }

    @Test
    fun `explicit languages are kept`() {
        listOf("en", "uk", "ru").forEach { stored ->
            assertEquals(stored, TranscriptionLanguage.resolve(stored))
        }
    }

    @Test
    fun `unknown or corrupted preference resolves to follow keyboard`() {
        listOf("", "zh", "it", "french", "xx-YY", "  ", "fr", "es", "de").forEach { stored ->
            assertEquals(stored, "follow", TranscriptionLanguage.resolve(stored))
            assertEquals(stored, "uk", TranscriptionLanguage.engineLanguage(stored, keyboardLanguage = "uk"))
        }
    }

    @Test
    fun `stored value is normalized for case and whitespace`() {
        assertEquals("uk", TranscriptionLanguage.resolve(" UK "))
        assertEquals("ru", TranscriptionLanguage.resolve("Ru"))
        assertEquals("auto", TranscriptionLanguage.resolve(" AUTO"))
    }
}
