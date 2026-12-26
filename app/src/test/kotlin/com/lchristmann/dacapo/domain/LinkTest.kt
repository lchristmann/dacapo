package com.lchristmann.dacapo.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LinkTest {
    @Test
    fun `recognises what a link leads to`() {
        assertEquals(LinkKind.SHEET, LinkKind.guess("https://musescore.com/user/1/scores/2"))
        assertEquals(LinkKind.TABS, LinkKind.guess("https://tabs.ultimate-guitar.com/tab/x"))
        assertEquals(LinkKind.LYRICS, LinkKind.guess("https://www.songtexte.com/songtext/x.html"))
        assertEquals(LinkKind.VIDEO, LinkKind.guess("https://youtu.be/x"))
        assertEquals(LinkKind.OTHER, LinkKind.guess("https://example.org"))
    }

    @Test
    fun `is not fooled by similar hosts`() {
        assertEquals(LinkKind.OTHER, LinkKind.guess("https://notyoutube.com/x"))
        assertEquals(LinkKind.OTHER, LinkKind.guess("https://example.org/youtube.com"))
    }

    @Test
    fun `completes addresses and refuses everything but the web`() {
        assertEquals("https://imslp.org/wiki", normalizeUrl(" imslp.org/wiki "))
        assertEquals("http://example.org", normalizeUrl("http://example.org"))
        listOf("", "word", "two words.de", "javascript://x.y", "file:///sdcard/a.b", "intent://a.b").forEach {
            assertNull(it, normalizeUrl(it))
        }
    }

    @Test
    fun `shows the host even of malformed addresses`() {
        assertEquals("youtube.com", hostOf("https://www.youtube.com/watch?v=x"))
        assertEquals("example.org", hostOf("https://www.example.org/a|b c"))
    }

    @Test
    fun `understands what browsers and YouTube share`() {
        assertEquals(SharedLink("https://youtu.be/x", "Riverside"), SharedLink.parse("https://youtu.be/x", "Riverside"))
        assertEquals(SharedLink("https://a.org/b", "Riverside"), SharedLink.parse("Riverside\nhttps://a.org/b", null))
        assertNull(SharedLink.parse("just text", "Subject"))
        assertNull(SharedLink.parse(null, null))
    }
}
