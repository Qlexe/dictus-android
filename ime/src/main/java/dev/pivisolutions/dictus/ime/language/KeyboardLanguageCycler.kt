package dev.pivisolutions.dictus.ime.language

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import dev.pivisolutions.dictus.core.preferences.PreferenceKeys

/**
 * Atomically advances the keyboard language. The layout follows the new language's own one
 * (#134) through [KeyboardLayoutPreference.activate]; ASR remains independent. A negative
 * [direction] walks the registry backwards, so a space bar swipe picks the side it slid to.
 */
suspend fun cycleKeyboardLanguage(
    dataStore: DataStore<Preferences>,
    direction: Int = 1,
): SupportedLanguage {
    var selected = SupportedLanguage.ENGLISH
    dataStore.edit { preferences ->
        val current = SupportedLanguage.fromCodeOrDefault(
            preferences[PreferenceKeys.KEYBOARD_LANGUAGE],
        )
        selected = if (direction < 0) current.previous() else current.next()
        KeyboardLayoutPreference.activate(preferences, selected)
    }
    return selected
}
