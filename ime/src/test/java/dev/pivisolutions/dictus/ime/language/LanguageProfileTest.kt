package dev.pivisolutions.dictus.ime.language

import dev.pivisolutions.dictus.trie.TrieKeyboardLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class LanguageProfileTest {

    @Test
    fun `supported languages bind one-to-one in toolbar cycle order`() {
        assertEquals(listOf("en", "uk", "ru"), SupportedLanguage.entries.map { it.code })
        assertSame(englishLanguageProfile, SupportedLanguage.ENGLISH.profile)
        assertSame(ukrainianLanguageProfile, SupportedLanguage.UKRAINIAN.profile)
        assertSame(russianLanguageProfile, SupportedLanguage.RUSSIAN.profile)
        assertEquals(
            SupportedLanguage.entries.size,
            SupportedLanguage.entries.map { it.profile.code }.toSet().size,
        )
        SupportedLanguage.entries.forEach { language ->
            assertEquals(language.code, language.profile.code)
        }
    }

    @Test
    fun `unknown persisted language codes fall back to English`() {
        assertEquals(SupportedLanguage.ENGLISH, SupportedLanguage.fromCodeOrDefault(null))
        assertEquals(SupportedLanguage.ENGLISH, SupportedLanguage.fromCodeOrDefault(""))
        assertEquals(SupportedLanguage.ENGLISH, SupportedLanguage.fromCodeOrDefault("fr"))
        assertEquals(SupportedLanguage.UKRAINIAN, SupportedLanguage.fromCodeOrDefault("uk"))
        assertEquals(SupportedLanguage.RUSSIAN, SupportedLanguage.fromCodeOrDefault("ru"))
    }

    @Test
    fun `toolbar cycle follows registry order and wraps`() {
        assertEquals(SupportedLanguage.UKRAINIAN, SupportedLanguage.ENGLISH.next())
        assertEquals(SupportedLanguage.RUSSIAN, SupportedLanguage.UKRAINIAN.next())
        assertEquals(SupportedLanguage.ENGLISH, SupportedLanguage.RUSSIAN.next())
        assertEquals(SupportedLanguage.RUSSIAN, SupportedLanguage.ENGLISH.previous())
        assertEquals(SupportedLanguage.UKRAINIAN, SupportedLanguage.RUSSIAN.previous())
        assertEquals(SupportedLanguage.ENGLISH, SupportedLanguage.UKRAINIAN.previous())
    }

    @Test
    fun `English profile matches the iOS reference contract`() {
        assertEquals("en", englishLanguageProfile.code)
        assertEquals("English", englishLanguageProfile.displayName)
        assertEquals("EN", englishLanguageProfile.shortCode)
        assertEquals(KeyboardLayout.QWERTY, englishLanguageProfile.defaultLayout)
        assertEquals("space", englishLanguageProfile.spaceLabel)
        assertEquals("return", englishLanguageProfile.returnLabel)
        assertEquals("dict_en.txt", englishLanguageProfile.dictionaryAssetName)
        assertEquals("en_spellcheck.dict", englishLanguageProfile.nativeDictionaryAssetName)
        assertTrue(englishLanguageProfile.supportsAutocorrect)
        assertTrue(englishLanguageProfile.autocorrectEnabledByDefault)
        assertTrue(englishLanguageProfile.accentMap.isEmpty())
        assertTrue(englishLanguageProfile.contractionPrefixes.isEmpty())
        assertTrue(englishLanguageProfile.collapseRules.isEmpty())
        assertTrue(englishLanguageProfile.seedBigrams.isEmpty())
    }

    @Test
    fun `Ukrainian profile contract`() {
        assertEquals("uk", ukrainianLanguageProfile.code)
        assertEquals("Українська", ukrainianLanguageProfile.displayName)
        assertEquals("UA", ukrainianLanguageProfile.shortCode)
        assertEquals(KeyboardLayout.JCUKEN, ukrainianLanguageProfile.defaultLayout)
        assertEquals("пробіл", ukrainianLanguageProfile.spaceLabel)
        assertEquals("ввід", ukrainianLanguageProfile.returnLabel)
        assertEquals("dict_uk.txt", ukrainianLanguageProfile.dictionaryAssetName)
        assertEquals("uk_spellcheck.dict", ukrainianLanguageProfile.nativeDictionaryAssetName)
        assertTrue(ukrainianLanguageProfile.supportsAutocorrect)
        assertTrue(ukrainianLanguageProfile.autocorrectEnabledByDefault)
        assertEquals(
            mapOf("шо" to "що", "незнаю" to "не знаю", "назащо" to "навіщо"),
            ukrainianLanguageProfile.overrides,
        )
        assertTrue(ukrainianLanguageProfile.accentMap.isEmpty())
        assertTrue(ukrainianLanguageProfile.contractionPrefixes.isEmpty())
        assertTrue(ukrainianLanguageProfile.collapseRules.isEmpty())
        assertTrue(ukrainianLanguageProfile.seedBigrams.isEmpty())
    }

    @Test
    fun `Russian profile contract`() {
        assertEquals("ru", russianLanguageProfile.code)
        assertEquals("Русский", russianLanguageProfile.displayName)
        assertEquals("RU", russianLanguageProfile.shortCode)
        assertEquals(KeyboardLayout.JCUKEN, russianLanguageProfile.defaultLayout)
        assertEquals("пробел", russianLanguageProfile.spaceLabel)
        assertEquals("ввод", russianLanguageProfile.returnLabel)
        assertEquals("dict_ru.txt", russianLanguageProfile.dictionaryAssetName)
        assertEquals("ru_spellcheck.dict", russianLanguageProfile.nativeDictionaryAssetName)
        assertTrue(russianLanguageProfile.supportsAutocorrect)
        assertTrue(russianLanguageProfile.autocorrectEnabledByDefault)
        assertTrue(russianLanguageProfile.overrides.isNotEmpty())
        assertTrue(russianLanguageProfile.accentMap.isEmpty())
        assertTrue(russianLanguageProfile.contractionPrefixes.isEmpty())
        assertTrue(russianLanguageProfile.collapseRules.isEmpty())
        assertTrue(russianLanguageProfile.seedBigrams.isEmpty())
    }

    @Test
    fun `IME layouts map explicitly to native trie layouts`() {
        assertEquals(TrieKeyboardLayout.QWERTY, KeyboardLayout.QWERTY.toNativeTrieLayout())
        assertEquals(TrieKeyboardLayout.JCUKEN, KeyboardLayout.JCUKEN.toNativeTrieLayout())
    }
}
