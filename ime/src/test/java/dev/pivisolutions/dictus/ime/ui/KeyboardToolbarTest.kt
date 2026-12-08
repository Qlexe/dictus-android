package dev.pivisolutions.dictus.ime.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.down
import androidx.compose.ui.test.up
import androidx.compose.ui.test.advanceEventTime
import dev.pivisolutions.dictus.core.theme.DictusTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class KeyboardToolbarTest {
    @get:Rule val composeRule = createComposeRule()

    // The mic has no loading state: a tap while the model loads starts the recording (#247).
    @Test fun `mic is always enabled and a tap reaches the keyboard`() {
        var taps = 0
        composeRule.setContent {
            DictusTheme {
                KeyboardToolbar(
                    isAiAvailable = false,
                    onMicTap = { taps++ },
                )
            }
        }

        composeRule.onNodeWithContentDescription("Microphone").assertIsEnabled().performClick()
        composeRule.runOnIdle { assertEquals(1, taps) }
    }

    // TalkBack gives the reason the mic is greyed, not a model load (#252).
    @Test fun `mic disabled during an app dictation announces it and ignores taps`() {
        var taps = 0
        setDisabledMic { taps++ }

        composeRule.onNodeWithContentDescription("Microphone, dictation in progress in Dictus")
            .assertIsNotEnabled()
            .performClick()
        composeRule.runOnIdle { assertEquals(0, taps) }
    }

    @Config(qualifiers = "fr")
    @Test fun `mic disabled during an app dictation announces it in French`() {
        setDisabledMic()

        composeRule.onNodeWithContentDescription("Microphone, dictée en cours dans Dictus").assertIsNotEnabled()
    }

    private fun setDisabledMic(onMicTap: () -> Unit = {}) {
        composeRule.setContent {
            DictusTheme {
                KeyboardToolbar(
                    isAiAvailable = false,
                    onMicTap = onMicTap,
                    isMicEnabled = false,
                )
            }
        }
    }

    // #139: ☰ keeps the old language control's Android actions until #209 and #191.

    @Config(qualifiers = "fr")

    // #139: one bar, mic right, no language code.
    @Test fun `idle bar shows the mic, without the language code`() {
        setBar()

        composeRule.onNodeWithContentDescription("Microphone").assertIsDisplayed()
        composeRule.onNodeWithText("FR").assertDoesNotExist()
    }

    @Test fun `suggestions take the menu's place in the same bar`() {
        setBar(currentWord = "bonj", suggestions = listOf("bonjour", "bonne"))

        composeRule.onNodeWithText("bonjour").assertIsDisplayed()
        composeRule.onNodeWithText("bonj").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Microphone").assertIsDisplayed()
    }

    // iOS SuggestionState: a word with no completion empties the row.
    @Test fun `a typed word alone does not take the suggestions' place`() {
        setBar(currentWord = "xyzw", suggestions = emptyList())

        composeRule.onNodeWithText("xyzw").assertDoesNotExist()
    }

    // Each key empties the list until its lookup answers, after the next key when the editor answers
    // slowly: the bar keeps the typed word meanwhile (#374).
    @Test fun `a typed word whose completions are pending keeps the typed word`() {
        setBar(currentWord = "Bonj", suggestions = emptyList(), isCompletionPending = true)

        composeRule.onNodeWithText("Bonj").assertIsDisplayed()
    }

    private fun setBar(
        currentWord: String = "",
        suggestions: List<String> = emptyList(),
        isCompletionPending: Boolean = false,
    ) {
        composeRule.setContent {
            DictusTheme {
                KeyboardToolbar(
                    isAiAvailable = false,
                    currentWord = currentWord,
                    suggestions = suggestions,
                    isCompletionPending = isCompletionPending,
                )
            }
        }
    }

    // #358: the halo drawn around the pill came 3dp from the edge, against the left key's 8dp.
    @Test fun `the mic halo keeps the AI buttons' margin to the bar's edge`() {
        composeRule.setContent {
            DictusTheme {
                Box(modifier = Modifier.width(411.dp)) {
                    KeyboardToolbar(isAiAvailable = true)
                }
            }
        }

        val bar = composeRule.onRoot().getUnclippedBoundsInRoot()
        val mic = composeRule.onNodeWithContentDescription("Microphone").getUnclippedBoundsInRoot()
        val fix = composeRule.onNodeWithContentDescription("Fix the whole text with Gemini").getUnclippedBoundsInRoot()

        val haloToEdge = bar.right - (mic.right + MIC_HALO_OUTSET)
        assertEquals(8f, fix.left.value, 0.01f)
        assertEquals(fix.left.value, haloToEdge.value, 0.01f)
    }
}
