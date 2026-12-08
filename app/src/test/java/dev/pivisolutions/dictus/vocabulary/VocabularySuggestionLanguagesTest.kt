package dev.pivisolutions.dictus.vocabulary

import dev.pivisolutions.dictus.ime.language.SupportedLanguage
import org.junit.Assert.assertEquals
import org.junit.Test

/** Which dictionaries count a word as ordinary (#211), iOS `VocabularySuggestionDictionary`. */
class VocabularySuggestionLanguagesTest {

    @Test
    fun `the history's languages, the active one and English always`() {
        assertEquals(
            setOf(SupportedLanguage.UKRAINIAN, SupportedLanguage.RUSSIAN, SupportedLanguage.ENGLISH),
            VocabularySuggestionLanguages.of(listOf("uk", "uk"), SupportedLanguage.RUSSIAN),
        )
    }

    @Test
    fun `a language nobody dictated in is not opened`() {
        assertEquals(
            setOf(SupportedLanguage.UKRAINIAN, SupportedLanguage.ENGLISH),
            VocabularySuggestionLanguages.of(emptyList(), SupportedLanguage.UKRAINIAN),
        )
    }

    @Test
    fun `a dictation in auto-detect opens every language`() {
        assertEquals(SupportedLanguage.entries.toSet(), VocabularySuggestionLanguages.of(listOf("uk", "auto"), SupportedLanguage.UKRAINIAN))
    }
}
