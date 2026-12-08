package dev.pivisolutions.dictus.ime.emoji

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Emoji search follows iOS `EmojiPickerView.performSearch` (#192). */
class EmojiSearchIndexTest {

    private val index = EmojiSearchIndex(EmojiCatalog.allEmojis)

    @Test
    fun `results match the unicode names`() {
        assertTrue(index.search("cat", "en").contains("\uD83D\uDC31"))
        assertTrue(index.search("grinning", "en").contains("\uD83D\uDE00"))
    }

    @Test
    fun `a query no name contains reads nothing`() {
        assertTrue(index.search("chat", "en").isEmpty())
    }

    @Test
    fun `query is case insensitive`() {
        assertEquals(index.search("cat", "en"), index.search("CAT", "en"))
    }

    @Test
    fun `results are capped and never repeat an emoji`() {
        val results = index.search("e", "en")
        assertEquals(EmojiSearchIndex.MAX_RESULTS, results.size)
        assertEquals(results.size, results.toSet().size)
    }

    @Test
    fun `emoji the device cannot render are left out`() {
        val filtered = EmojiSearchIndex(EmojiCatalog.allEmojis, isRenderable = { it != "\uD83D\uDC31" })
        assertFalse(filtered.search("cat", "en").contains("\uD83D\uDC31"))
    }

    @Test
    fun `unicode name is the lowercased name of each code point`() {
        assertEquals("grinning face", EmojiSearchIndex.unicodeName("\uD83D\uDE00"))
    }
}
