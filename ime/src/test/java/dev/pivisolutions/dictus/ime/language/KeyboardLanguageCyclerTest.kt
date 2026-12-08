package dev.pivisolutions.dictus.ime.language

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import dev.pivisolutions.dictus.core.preferences.PreferenceKeys
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class KeyboardLanguageCyclerTest {
    @get:Rule val tempFolder = TemporaryFolder()

    @Test
    fun `cycle persists registry order while preserving transcription language`() = runTest {
        val store = store("cycle")
        store.edit { preferences ->
            preferences[PreferenceKeys.KEYBOARD_LANGUAGE] = "uk"
            preferences[PreferenceKeys.KEYBOARD_LAYOUT] = "jcuken"
            preferences[PreferenceKeys.TRANSCRIPTION_LANGUAGE] = "ru"
        }

        assertEquals(SupportedLanguage.RUSSIAN, cycleKeyboardLanguage(store))
        assertEquals(SupportedLanguage.ENGLISH, cycleKeyboardLanguage(store))
        assertEquals(SupportedLanguage.UKRAINIAN, cycleKeyboardLanguage(store))

        val persisted = store.data.first()
        assertEquals("uk", persisted[PreferenceKeys.KEYBOARD_LANGUAGE])
        assertEquals("jcuken", persisted[PreferenceKeys.KEYBOARD_LAYOUT])
        assertEquals("ru", persisted[PreferenceKeys.TRANSCRIPTION_LANGUAGE])
    }

    @Test
    fun `negative direction walks the registry backwards`() = runTest {
        val store = store("backwards")
        store.edit { preferences ->
            preferences[PreferenceKeys.KEYBOARD_LANGUAGE] = "en"
        }

        assertEquals(SupportedLanguage.RUSSIAN, cycleKeyboardLanguage(store, -1))
        assertEquals(SupportedLanguage.UKRAINIAN, cycleKeyboardLanguage(store, -1))
        assertEquals(SupportedLanguage.ENGLISH, cycleKeyboardLanguage(store, -1))
    }

    /** #134: each step of the bar's cycle lands on that language's own layout. */
    @Test
    fun `cycle applies each language's layout and mirrors it to the legacy key`() = runTest {
        val store = store("layouts")
        store.edit { preferences ->
            preferences[PreferenceKeys.KEYBOARD_LANGUAGE] = "uk"
            preferences[PreferenceKeys.KEYBOARD_LAYOUT] = "jcuken"
            preferences[PreferenceKeys.HAS_COMPLETED_ONBOARDING] = true
        }
        val seen = mutableListOf<Pair<SupportedLanguage, KeyboardLayout>>()
        repeat(3) {
            val language = cycleKeyboardLanguage(store)
            val preferences = store.data.first()
            val layout = KeyboardLayoutPreference.activeLayout(preferences)
            seen += language to layout
            assertEquals(layout.persistedValue, preferences[PreferenceKeys.KEYBOARD_LAYOUT])
        }

        assertEquals(
            listOf(
                SupportedLanguage.RUSSIAN to KeyboardLayout.JCUKEN,
                SupportedLanguage.ENGLISH to KeyboardLayout.QWERTY,
                SupportedLanguage.UKRAINIAN to KeyboardLayout.JCUKEN,
            ),
            seen,
        )
    }

    /** The freeze belongs to the language the user was typing on, not the one they switch to. */
    @Test
    fun `cycle migrates before moving the language`() = runTest {
        val store = store("migrate")
        store.edit { preferences ->
            preferences[PreferenceKeys.KEYBOARD_LANGUAGE] = "uk"
            preferences[PreferenceKeys.KEYBOARD_LAYOUT] = "qwerty"
        }

        cycleKeyboardLanguage(store)

        val preferences = store.data.first()
        assertEquals(
            KeyboardLayout.QWERTY,
            KeyboardLayoutPreference.explicitLayout(preferences, SupportedLanguage.UKRAINIAN),
        )
        assertTrue(KeyboardLayoutPreference.isInherited(preferences, SupportedLanguage.ENGLISH))
    }

    private fun TestScope.store(name: String) = PreferenceDataStoreFactory.create(
        scope = TestScope(UnconfinedTestDispatcher(testScheduler)),
        produceFile = { File(tempFolder.root, "$name.preferences_pb") },
    )
}
