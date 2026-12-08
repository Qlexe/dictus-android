package dev.pivisolutions.dictus.ime.bilingual

import dev.pivisolutions.dictus.ime.language.SupportedLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private val nonEnglish = ShippedDictionaries.ukrainian
private val english = ShippedDictionaries.english
private val nonEnglishFirst = KeyboardLanguagePair(SupportedLanguage.UKRAINIAN, SupportedLanguage.ENGLISH)

private fun vote(word: String, previous: String? = null) = WordLanguageVote.vote(word, previous, nonEnglish, english)

/** Types [message] word by word into [window] and returns the language each word was decided in. */
private fun type(message: String, window: LanguageWindow): List<SupportedLanguage> {
    var previous: String? = null
    return message.split(" ").map { word ->
        window.push(vote(word, previous))
        previous = word
        window.language
    }
}

/** iOS `WordLanguageVoteTests` (dictus-ios `LanguageDetectionTests.swift`, #1010). */
class WordLanguageVoteTest {

    @Test
    fun `a word only one language has votes it at the clip`() {
        assertEquals(4.0, vote("oui"), 0.0)
        assertEquals(-4.0, vote("tomorrow"), 0.0)
    }

    @Test
    fun `a word both languages have votes near zero`() {
        assertEquals(-0.15, vote("table"), 0.01)
        assertEquals(0.45, vote("on"), 0.01)
    }

    @Test
    fun `French words vote French on the shared scale`() {
        assertTrue(vote("projet") > 3)
        assertEquals(-0.64, vote("client"), 0.01)
    }

    /** iOS: French typos the English keyboard turned into `Oki` and `judge`. */
    @Test
    fun `a typo votes for the language whose correction is more likely`() {
        assertEquals(4.0, vote("Oji"), 0.0)
        assertEquals(2.55, vote("jusge"), 0.01)
    }

    /** iOS device session of 2026-11-23: `Test bug` from a fresh French window. */
    @Test
    fun `a rare word the primary has votes near zero for the secondary`() {
        assertEquals(-1.0, vote("Test"), 0.0)
        assertEquals(-1.0, vote("bug", "Test"), 0.0)
        assertEquals(-4.0, vote("us"), 0.0)
        assertTrue(vote("projet") > 3)
    }

    /** `Jaihate`: English reads `navigate`, French `lainage`, both rare. `Oji` keeps its vote. */
    @Test
    fun `a rare correction both languages reach votes near zero`() {
        assertEquals(-1.0, vote("Jaihate"), 0.0)
        assertEquals(4.0, vote("Oji"), 0.0)
    }

    @Test
    fun `a word reached only by correction counts below its correction`() {
        assertEquals(-4.07 - 3, WordLanguageVote.evidence("jusge", null, nonEnglish), 1e-9)
    }

    @Test
    fun `a word a language cannot reach scores the floor`() {
        assertEquals(-16.0, WordLanguageVote.evidence("tomorrow", null, nonEnglish), 0.0)
    }

    @Test
    fun `an elision counts for the language that has it`() {
        val bare = WordLanguageVote.evidence("est", null, nonEnglish)
        assertEquals(bare + 3, WordLanguageVote.evidence("c'est", null, nonEnglish), 1e-9)
        assertEquals(bare + 3, WordLanguageVote.evidence("c’est", null, nonEnglish), 1e-9)
        assertEquals(WordLanguageVote.evidence("est", null, english), WordLanguageVote.evidence("c'est", null, english), 0.0)
    }

    @Test
    fun `a contraction the language expands counts as an elision`() {
        assertEquals(-0.64 + 3, WordLanguageVote.evidence("cest", null, nonEnglish), 1e-9)
    }

    @Test
    fun `the bigram after the previous word adds up to two`() {
        val alone = WordLanguageVote.evidence("soir", null, nonEnglish)
        assertEquals(alone + 2 * 0.76, WordLanguageVote.evidence("soir", "ce", nonEnglish), 1e-9)
    }

    @Test
    fun `the previous word is the one before the cursor's, none after a full stop`() {
        assertEquals("you", WordLanguageVote.previousWord("see You "))
        assertEquals("c'est", WordLanguageVote.previousWord("c'est "))
        assertNull(WordLanguageVote.previousWord("Fini. "))
        assertNull(WordLanguageVote.previousWord(""))
    }

    /** CodeRabbit on #468: a line break ends the previous word's context, as a full stop does. */
    @Test
    fun `no previous word across a line break`() {
        assertNull(WordLanguageVote.previousWord("ce\n"))
        assertNull(WordLanguageVote.previousWord("ce \n "))
        assertNull(WordLanguageVote.previousWord("ce\r\n"))
        assertEquals("ce", WordLanguageVote.previousWord("bonne soirée\nce \t"))
    }
}

/** iOS `LanguageWindowTests` (dictus-ios `LanguageDetectionTests.swift`, #1010). */
class LanguageWindowTest {

    @Test
    fun `a new window is in the primary language`() {
        assertEquals(SupportedLanguage.UKRAINIAN, LanguageWindow(nonEnglishFirst).language)
        assertEquals(
            SupportedLanguage.ENGLISH,
            LanguageWindow(KeyboardLanguagePair(SupportedLanguage.ENGLISH, SupportedLanguage.UKRAINIAN)).language,
        )
    }

    @Test
    fun `one clearly secondary word does not flip the window and two do`() {
        val window = LanguageWindow(nonEnglishFirst)
        window.push(-4.0)
        assertEquals(SupportedLanguage.UKRAINIAN, window.language)
        window.push(-4.0)
        assertEquals(SupportedLanguage.ENGLISH, window.language)
    }

    @Test
    fun `the window comes back only past the threshold toward the primary`() {
        val window = LanguageWindow(nonEnglishFirst)
        window.push(-4.0)
        window.push(-4.0)
        window.push(4.0)
        assertEquals(SupportedLanguage.ENGLISH, window.language)
        window.push(4.0)
        assertEquals(SupportedLanguage.UKRAINIAN, window.language)
    }

    @Test
    fun `English inserts do not flip a French sentence`() {
        for (sentence in listOf("c'est trop cool", "on se fait un call demain matin", "le meeting est décalé")) {
            assertEquals(sentence, setOf(SupportedLanguage.UKRAINIAN), type(sentence, LanguageWindow(nonEnglishFirst)).toSet())
        }
    }

    /** iOS device session of 2026-11-23: `Test bug` flipped a fresh keyboard to English. */
    @Test
    fun `French words and a French typo keep a fresh French window`() {
        assertEquals(setOf(SupportedLanguage.UKRAINIAN), type("Test bug Jaihate", LanguageWindow(nonEnglishFirst)).toSet())
    }

    /** iOS's mixed run, sentences 11 and 12: the third English word is decided English. */
    @Test
    fun `an English message after a French one flips by its third word`() {
        val window = LanguageWindow(nonEnglishFirst)
        assertEquals(setOf(SupportedLanguage.UKRAINIAN), type("oui je regarde ça ce soir", window).toSet())
        assertEquals(
            listOf(
                SupportedLanguage.UKRAINIAN, SupportedLanguage.UKRAINIAN, SupportedLanguage.ENGLISH,
                SupportedLanguage.ENGLISH, SupportedLanguage.ENGLISH,
            ),
            type("sounds good see you tomorrow", window),
        )
    }

    /** The Android engine reads the next word's vote only when the window could flip on it. */
    @Test
    fun `the window says when no vote can flip it, and what one would do without pushing it`() {
        val window = LanguageWindow(nonEnglishFirst)
        assertFalse(window.mayFlip())
        assertEquals(SupportedLanguage.UKRAINIAN, window.languageAfter(-4.0))
        window.push(-4.0)
        assertTrue(window.mayFlip())
        assertEquals(SupportedLanguage.ENGLISH, window.languageAfter(-4.0))
        assertEquals(SupportedLanguage.UKRAINIAN, window.language)
    }
}

/** iOS `BilingualKeepRuleTests` (dictus-ios `LanguageDetectionTests.swift`, #1010). */
class BilingualKeepRuleTest {

    @Test
    fun `a common English word keeps over a French correction`() {
        assertTrue(BilingualKeepRule.keepsTyped("call", "camp", nonEnglish, english))
        assertTrue(BilingualKeepRule.keepsTyped("The", "Thé", nonEnglish, english))
    }

    @Test
    fun `an English word rarer than the French correction is corrected`() {
        assertFalse(BilingualKeepRule.keepsTyped("telephone", "téléphone", nonEnglish, english))
    }

    @Test
    fun `a word the active language has is not the rule's to keep`() {
        assertFalse(BilingualKeepRule.keepsTyped("table", "tablé", nonEnglish, english))
    }

    @Test
    fun `a word neither language has is corrected`() {
        assertFalse(BilingualKeepRule.keepsTyped("forard", "forage", nonEnglish, english))
    }
}
