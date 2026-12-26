package com.lchristmann.dacapo.ui

import com.lchristmann.dacapo.domain.Library
import com.lchristmann.dacapo.domain.LinkKind
import com.lchristmann.dacapo.domain.PieceLink
import com.lchristmann.dacapo.libraryOf
import com.lchristmann.dacapo.piece
import com.lchristmann.dacapo.ui.piece.PieceDraft
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PieceDraftTest {
    @Test
    fun `needs a title and usable links`() {
        val draft = PieceDraft(collectionId = 1)
        assertFalse(draft.canSave)
        assertTrue(draft.copy(title = "One", urls = listOf("", "example.org")).canSave)
        assertFalse(draft.copy(title = "One", urls = listOf("nonsense")).canSave)
    }

    @Test
    fun `tidies up and keeps the kind of links that were there before`() {
        val known = PieceLink("https://example.org/score", LinkKind.SHEET)
        val draft = PieceDraft(
            collectionId = 1,
            title = " One ",
            urls = listOf(known.url, "", "youtu.be/x", "https://youtu.be/x")
        )
        val piece = draft.toPiece(piece(1).copy(links = listOf(known)))
        assertEquals("One", piece.title)
        assertEquals(listOf(known, PieceLink("https://youtu.be/x", LinkKind.VIDEO)), piece.links)
    }

    @Test
    fun `starts from a piece, a shared link or not at all`() {
        val library = libraryOf(piece(5, "Five"))
        assertEquals("Five", PieceDraft.of(EditPieceKey(id = 5), library)?.title)
        val shared = PieceDraft.of(EditPieceKey(url = "https://a.org", title = "Found"), library)
        assertEquals(PieceDraft(collectionId = 1, title = "Found", urls = listOf("https://a.org")), shared)
        assertNull(PieceDraft.of(EditPieceKey(), Library()))
    }
}
