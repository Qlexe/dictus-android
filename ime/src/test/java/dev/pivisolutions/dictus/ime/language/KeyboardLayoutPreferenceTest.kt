package dev.pivisolutions.dictus.ime.language

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.mutablePreferencesOf
import dev.pivisolutions.dictus.core.preferences.PreferenceKeys
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Per-language layouts, the inherited/explicit distinction, and the one-time migration off the
 * single layout key (#134). Ported from iOS `KeyboardLayoutPreferenceTests`; the migration's
 * fallback is Android's own (see [KeyboardLayoutPreference.migrateIfNeeded]).
 */
class KeyboardLayoutPreferenceTest {

    // --- Inherited (no explicit choice) ---

    @Test
    fun `every language starts at its default layout`() {
        val preferences = mutablePreferencesOf()
        val expected = mapOf(
            SupportedLanguage.UKRAINIAN to KeyboardLayout.JCUKEN,
            SupportedLanguage.ENGLISH to KeyboardLayout.QWERTY,
            SupportedLanguage.RUSSIAN to KeyboardLayout.JCUKEN,
        )
        expected.forEach { (language, layout) ->
            assertEquals(layout, KeyboardLayoutPreference.layout(preferences, language))
            assertTrue(KeyboardLayoutPreference.isInherited(preferences, language))
        }
    }

    // --- Explicit choice ---

    @Test
    fun `languages remember their layouts independently`() {
        val preferences = migratedFreshInstall()
        KeyboardLayoutPreference.setLayout(preferences, KeyboardLayout.AZERTY, SupportedLanguage.ENGLISH)

        assertEquals(KeyboardLayout.AZERTY, KeyboardLayoutPreference.layout(preferences, SupportedLanguage.ENGLISH))
        assertEquals(KeyboardLayout.AZERTY, KeyboardLayoutPreference.layout(preferences, SupportedLanguage.UKRAINIAN))
        assertEquals(KeyboardLayout.JCUKEN, KeyboardLayoutPreference.layout(preferences, SupportedLanguage.RUSSIAN))
    }

    @Test
    fun `choosing the default layout is still explicit`() {
        val preferences = migratedFreshInstall()
        KeyboardLayoutPreference.setLayout(preferences, KeyboardLayout.QWERTY, SupportedLanguage.RUSSIAN)

        assertFalse(KeyboardLayoutPreference.isInherited(preferences, SupportedLanguage.RUSSIAN))
        assertEquals(
            KeyboardLayout.QWERTY,
            KeyboardLayoutPreference.explicitLayout(preferences, SupportedLanguage.RUSSIAN),
        )
    }

    @Test
    fun `last choice wins for the same language`() {
        val preferences = migratedFreshInstall()
        KeyboardLayoutPreference.setLayout(preferences, KeyboardLayout.AZERTY, SupportedLanguage.ENGLISH)
        KeyboardLayoutPreference.setLayout(preferences, KeyboardLayout.QWERTZ, SupportedLanguage.ENGLISH)

        assertEquals(KeyboardLayout.QWERTZ, KeyboardLayoutPreference.layout(preferences, SupportedLanguage.ENGLISH))
    }

    @Test
    fun `an unreadable stored entry falls back to the language default`() {
        val preferences = mutablePreferencesOf(
            PreferenceKeys.KEYBOARD_LAYOUTS_BY_LANGUAGE to setOf("ru=dvorak", "garbage"),
        )

        assertEquals(KeyboardLayout.JCUKEN, KeyboardLayoutPreference.layout(preferences, SupportedLanguage.RUSSIAN))
        assertTrue(KeyboardLayoutPreference.isInherited(preferences, SupportedLanguage.RUSSIAN))
    }

    @Test
    fun `switching language never rewrites a stored layout`() {
        val preferences = migratedFreshInstall()
        KeyboardLayoutPreference.setLayout(preferences, KeyboardLayout.AZERTY, SupportedLanguage.ENGLISH)

        KeyboardLayoutPreference.activate(preferences, SupportedLanguage.ENGLISH)
        assertEquals(KeyboardLayout.AZERTY, KeyboardLayoutPreference.activeLayout(preferences))
        KeyboardLayoutPreference.activate(preferences, SupportedLanguage.UKRAINIAN)
        KeyboardLayoutPreference.activate(preferences, SupportedLanguage.ENGLISH)

        assertEquals(
            KeyboardLayout.AZERTY,
            KeyboardLayoutPreference.explicitLayout(preferences, SupportedLanguage.ENGLISH),
        )
    }

    // --- Migration ---

    @Test
    fun `migration freezes the stored layout of the active language`() {
        val preferences = legacy(language = "uk", layout = "jcuken")

        KeyboardLayoutPreference.migrateIfNeeded(preferences)

        assertEquals(
            KeyboardLayout.JCUKEN,
            KeyboardLayoutPreference.explicitLayout(preferences, SupportedLanguage.UKRAINIAN),
        )
    }

    /** Nobody's keyboard may change shape on update, not even to Russian's new JCUKEN default. */
    @Test
    fun `migration keeps Russian on the QWERTY it was typing on`() {
        val preferences = legacy(language = "ru", layout = "qwerty")

        assertEquals(KeyboardLayout.QWERTY, KeyboardLayoutPreference.activeLayout(preferences))
        KeyboardLayoutPreference.migrateIfNeeded(preferences)
        assertEquals(
            KeyboardLayout.QWERTY,
            KeyboardLayoutPreference.explicitLayout(preferences, SupportedLanguage.RUSSIAN),
        )
    }

    @Test
    fun `migration leaves the other languages inherited`() {
        val preferences = legacy(language = "ru", layout = "qwerty")

        KeyboardLayoutPreference.migrateIfNeeded(preferences)

        SupportedLanguage.entries.filter { it != SupportedLanguage.RUSSIAN }.forEach { language ->
            assertTrue(language.code, KeyboardLayoutPreference.isInherited(preferences, language))
            assertEquals(language.profile.defaultLayout, KeyboardLayoutPreference.layout(preferences, language))
        }
    }

    /**
     * Android deviation from iOS: the previous resolver fell back to the language's default,
     * not AZERTY, and onboarding stored "numeric" here. Ukrainian's default is JCUKEN now.
     */
    @Test
    fun `migration freezes the previous language default for an unreadable legacy value`() {
        val ukrainian = legacy(language = "uk", layout = "numeric")
        val english = legacy(language = "en", layout = "numeric")

        listOf(ukrainian, english).forEach { KeyboardLayoutPreference.migrateIfNeeded(it) }

        assertEquals(KeyboardLayout.JCUKEN, KeyboardLayoutPreference.explicitLayout(ukrainian, SupportedLanguage.UKRAINIAN))
        assertEquals(KeyboardLayout.QWERTY, KeyboardLayoutPreference.explicitLayout(english, SupportedLanguage.ENGLISH))
    }

    @Test
    fun `migration freezes the previous default for an onboarded install with no stored layout`() {
        val preferences = mutablePreferencesOf(
            PreferenceKeys.KEYBOARD_LANGUAGE to "ru",
            PreferenceKeys.HAS_COMPLETED_ONBOARDING to true,
        )

        KeyboardLayoutPreference.migrateIfNeeded(preferences)

        assertEquals(
            KeyboardLayout.JCUKEN,
            KeyboardLayoutPreference.explicitLayout(preferences, SupportedLanguage.RUSSIAN),
        )
    }

    @Test
    fun `migration freezes nothing on a fresh install`() {
        val preferences = mutablePreferencesOf()

        KeyboardLayoutPreference.migrateIfNeeded(preferences)

        SupportedLanguage.entries.forEach {
            assertTrue(KeyboardLayoutPreference.isInherited(preferences, it))
        }
        assertEquals(emptySet<String>(), preferences[PreferenceKeys.KEYBOARD_LAYOUTS_BY_LANGUAGE])
    }

    /** The empty set is the stamp: without it this install would look like an upgrade on Russian. */
    @Test
    fun `a fresh install that picks Russian after migration still inherits JCUKEN`() {
        val preferences = migratedFreshInstall()
        preferences[PreferenceKeys.HAS_COMPLETED_ONBOARDING] = true

        KeyboardLayoutPreference.activate(preferences, SupportedLanguage.RUSSIAN)

        assertEquals(KeyboardLayout.JCUKEN, KeyboardLayoutPreference.activeLayout(preferences))
        assertTrue(KeyboardLayoutPreference.isInherited(preferences, SupportedLanguage.RUSSIAN))
    }

    @Test
    fun `migration is idempotent and never overwrites a choice`() {
        val preferences = legacy(language = "uk", layout = "jcuken")

        KeyboardLayoutPreference.migrateIfNeeded(preferences)
        KeyboardLayoutPreference.setLayout(preferences, KeyboardLayout.QWERTY, SupportedLanguage.UKRAINIAN)
        KeyboardLayoutPreference.migrateIfNeeded(preferences)

        assertEquals(KeyboardLayout.QWERTY, KeyboardLayoutPreference.layout(preferences, SupportedLanguage.UKRAINIAN))
    }

    /** The keyboard may read before the app's startup migration lands: it gets the same answer. */
    @Test
    fun `a read before migration resolves as if migrated`() {
        val preferences = legacy(language = "ru", layout = "qwerty")

        assertNull(preferences[PreferenceKeys.KEYBOARD_LAYOUTS_BY_LANGUAGE])
        assertEquals(
            KeyboardLayout.QWERTY,
            KeyboardLayoutPreference.explicitLayout(preferences, SupportedLanguage.RUSSIAN),
        )
        assertTrue(KeyboardLayoutPreference.isInherited(preferences, SupportedLanguage.UKRAINIAN))
    }

    @Test
    fun `activation migrates before moving the active language`() {
        val preferences = legacy(language = "uk", layout = "qwerty")

        KeyboardLayoutPreference.activate(preferences, SupportedLanguage.ENGLISH)

        assertEquals(
            KeyboardLayout.QWERTY,
            KeyboardLayoutPreference.explicitLayout(preferences, SupportedLanguage.UKRAINIAN),
        )
        assertTrue(KeyboardLayoutPreference.isInherited(preferences, SupportedLanguage.ENGLISH))
    }

    // --- Legacy mirror (rollback safety) ---

    @Test
    fun `the legacy key mirrors the active language layout`() {
        val preferences = migratedFreshInstall()

        KeyboardLayoutPreference.activate(preferences, SupportedLanguage.RUSSIAN)
        assertEquals("jcuken", preferences[PreferenceKeys.KEYBOARD_LAYOUT])

        KeyboardLayoutPreference.setLayout(preferences, KeyboardLayout.AZERTY, SupportedLanguage.RUSSIAN)
        assertEquals("azerty", preferences[PreferenceKeys.KEYBOARD_LAYOUT])
    }

    @Test
    fun `choosing a layout for another language leaves the mirror alone`() {
        val preferences = migratedFreshInstall()
        KeyboardLayoutPreference.activate(preferences, SupportedLanguage.UKRAINIAN)

        KeyboardLayoutPreference.setLayout(preferences, KeyboardLayout.QWERTY, SupportedLanguage.ENGLISH)

        assertEquals("jcuken", preferences[PreferenceKeys.KEYBOARD_LAYOUT])
    }

    private fun legacy(language: String, layout: String): MutablePreferences = mutablePreferencesOf(
        PreferenceKeys.KEYBOARD_LANGUAGE to language,
        PreferenceKeys.KEYBOARD_LAYOUT to layout,
        PreferenceKeys.HAS_COMPLETED_ONBOARDING to true,
    )

    private fun migratedFreshInstall(): MutablePreferences =
        mutablePreferencesOf().also { KeyboardLayoutPreference.migrateIfNeeded(it) }
}
