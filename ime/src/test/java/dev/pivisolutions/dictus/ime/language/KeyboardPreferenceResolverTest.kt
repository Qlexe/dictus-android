package dev.pivisolutions.dictus.ime.language

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class KeyboardPreferenceResolverTest {
    @Test
    fun `absent and unknown language safely resolve to English`() {
        assertEquals(SupportedLanguage.ENGLISH, KeyboardPreferenceResolver.language(null))
        assertEquals(SupportedLanguage.ENGLISH, KeyboardPreferenceResolver.language("auto"))
        assertEquals(SupportedLanguage.UKRAINIAN, KeyboardPreferenceResolver.language("uk"))
        assertEquals(SupportedLanguage.RUSSIAN, KeyboardPreferenceResolver.language("ru"))
    }

    @Test
    fun `french adaptive key is retired`() {
        SupportedLanguage.entries.forEach { language ->
            KeyboardLayout.entries.forEach { layout ->
                assertFalse(
                    KeyboardPreferenceResolver.usesFrenchAdaptiveKey(language, layout),
                )
            }
        }
    }
}
