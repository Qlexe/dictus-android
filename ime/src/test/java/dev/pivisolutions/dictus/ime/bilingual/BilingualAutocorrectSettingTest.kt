package dev.pivisolutions.dictus.ime.bilingual

import androidx.datastore.preferences.core.mutablePreferencesOf
import dev.pivisolutions.dictus.core.preferences.PreferenceKeys
import dev.pivisolutions.dictus.ime.language.SupportedLanguage.ENGLISH
import dev.pivisolutions.dictus.ime.language.SupportedLanguage.UKRAINIAN
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The setting and its partner rule (#433 part 5), after iOS `KeyboardFeatureSettingsTests` (#1144). */
class BilingualAutocorrectSettingTest {

    @Test
    fun `unset, the check is off and the switch hidden, as develop`() {
        val preferences = mutablePreferencesOf()
        assertFalse(BilingualAutocorrectSetting.isRowVisible(preferences, debuggable = true))
        assertFalse(BilingualAutocorrectSetting.isRequested(preferences, debuggable = true))
    }

    @Test
    fun `visible, the setting is on by default, as on iOS`() {
        val preferences = mutablePreferencesOf(PreferenceKeys.DEBUG_BILINGUAL_SETTING_VISIBLE to true)
        assertTrue(BilingualAutocorrectSetting.isRequested(preferences, debuggable = true))
        preferences[PreferenceKeys.KEYBOARD_BILINGUAL_AUTOCORRECT] = false
        assertFalse(BilingualAutocorrectSetting.isRequested(preferences, debuggable = true))
    }

    @Test
    fun `the debug key is an alias of the setting turned on`() {
        val preferences = mutablePreferencesOf(
            PreferenceKeys.DEBUG_BILINGUAL_AUTOCORRECT to true,
            PreferenceKeys.KEYBOARD_BILINGUAL_AUTOCORRECT to false,
        )
        assertTrue(BilingualAutocorrectSetting.isRequested(preferences, debuggable = true))
    }

    @Test
    fun `a release build reads none of the debug switches`() {
        val preferences = mutablePreferencesOf(
            PreferenceKeys.DEBUG_BILINGUAL_AUTOCORRECT to true,
            PreferenceKeys.DEBUG_BILINGUAL_SETTING_VISIBLE to true,
        )
        assertFalse(BilingualAutocorrectSetting.isRowVisible(preferences, debuggable = false))
        assertFalse(BilingualAutocorrectSetting.isRequested(preferences, debuggable = false))
    }

    /** No shipped language pairs with another, so no keyboard language has a partner. */
    @Test
    fun `no keyboard language has a partner, whatever the store says`() {
        val chosen = mutablePreferencesOf(PreferenceKeys.KEYBOARD_PARTNER_LANGUAGE to "en")
        val dictation = mutablePreferencesOf(PreferenceKeys.TRANSCRIPTION_LANGUAGE to "uk")
        SupportedLanguage.entries.forEach { language ->
            assertNull(BilingualAutocorrectSetting.partnerLanguage(mutablePreferencesOf(), language))
            assertNull(BilingualAutocorrectSetting.partnerLanguage(chosen, language))
            assertNull(BilingualAutocorrectSetting.partnerLanguage(dictation, language))
            assertFalse(BilingualAutocorrectSetting.isEffective(chosen, language))
        }
    }

    @Test
    fun `turning the switch on stores no partner`() {
        val preferences = mutablePreferencesOf(PreferenceKeys.KEYBOARD_BILINGUAL_AUTOCORRECT to false)
        BilingualAutocorrectSetting.set(preferences, on = true, keyboard = ENGLISH)
        assertTrue(preferences[PreferenceKeys.KEYBOARD_BILINGUAL_AUTOCORRECT]!!)
        assertNull(preferences[PreferenceKeys.KEYBOARD_PARTNER_LANGUAGE])
        assertFalse(BilingualAutocorrectSetting.isEffective(preferences, ENGLISH))
        assertFalse(BilingualAutocorrectSetting.isEffective(preferences, UKRAINIAN))
    }
}
