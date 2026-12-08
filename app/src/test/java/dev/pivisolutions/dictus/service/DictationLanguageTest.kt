package dev.pivisolutions.dictus.service

import androidx.datastore.preferences.core.preferencesOf
import dev.pivisolutions.dictus.core.preferences.PreferenceKeys
import org.junit.Assert.assertEquals
import org.junit.Test

class DictationLanguageTest {

    @Test
    fun `follow mode on the Ukrainian keyboard dictates in Ukrainian`() {
        val prefs = preferencesOf(
            PreferenceKeys.TRANSCRIPTION_LANGUAGE to "follow",
            PreferenceKeys.KEYBOARD_LANGUAGE to "uk",
        )
        assertEquals("uk", DictationLanguage.engineLanguage(prefs))
    }

    @Test
    fun `follow mode on the Russian keyboard dictates in Russian`() {
        val prefs = preferencesOf(
            PreferenceKeys.TRANSCRIPTION_LANGUAGE to "follow",
            PreferenceKeys.KEYBOARD_LANGUAGE to "ru",
        )
        assertEquals("ru", DictationLanguage.engineLanguage(prefs))
    }

    @Test
    fun `follow mode without a keyboard language dictates in English, like the keyboard`() {
        val prefs = preferencesOf(PreferenceKeys.TRANSCRIPTION_LANGUAGE to "follow")
        assertEquals("en", DictationLanguage.engineLanguage(prefs))
    }

    @Test
    fun `an install that never chose a dictation language follows the keyboard`() {
        val prefs = preferencesOf(PreferenceKeys.KEYBOARD_LANGUAGE to "uk")
        assertEquals("uk", DictationLanguage.engineLanguage(prefs))
    }

    @Test
    fun `explicit auto ignores the keyboard`() {
        val prefs = preferencesOf(
            PreferenceKeys.TRANSCRIPTION_LANGUAGE to "auto",
            PreferenceKeys.KEYBOARD_LANGUAGE to "uk",
        )
        assertEquals("auto", DictationLanguage.engineLanguage(prefs))
    }

    @Test
    fun `an explicit language ignores the keyboard`() {
        val prefs = preferencesOf(
            PreferenceKeys.TRANSCRIPTION_LANGUAGE to "ru",
            PreferenceKeys.KEYBOARD_LANGUAGE to "en",
        )
        assertEquals("ru", DictationLanguage.engineLanguage(prefs))
    }
}
