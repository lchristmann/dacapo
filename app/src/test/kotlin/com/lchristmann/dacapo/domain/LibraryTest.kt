package com.lchristmann.dacapo.domain

import com.lchristmann.dacapo.libraryOf
import com.lchristmann.dacapo.piece
import org.junit.Assert.assertEquals
import org.junit.Test

class LibraryTest {
    private val riverside = piece(
        1,
        "Riverside",
        Status.PLAYABLE
    ).copy(artist = "Agnes Obel", difficulty = Difficulty.EASY)
    private val gymnopedie = piece(2, "Gymnopédie", Status.LEARNING).copy(artist = "Satie", notes = "verse: Em, C")
    private val library = libraryOf(riverside, gymnopedie)

    private fun found(filter: SearchFilter) = library.search(filter).map { it.piece }

    @Test
    fun `search matches words in any order and ignores accents and case`() {
        assertEquals(listOf(riverside), found(SearchFilter("OBEL river")))
        assertEquals(listOf(gymnopedie), found(SearchFilter("gymnopedie")))
        assertEquals(listOf(gymnopedie), found(SearchFilter("verse")))
        assertEquals(listOf(riverside, gymnopedie), found(SearchFilter("piano classical")))
        assertEquals(emptyList<Piece>(), found(SearchFilter("obel satie")))
    }

    @Test
    fun `search combines text with filters`() {
        assertEquals(listOf(riverside, gymnopedie), found(SearchFilter()))
        assertEquals(listOf(gymnopedie), found(SearchFilter(status = Status.LEARNING)))
        assertEquals(listOf(riverside), found(SearchFilter(difficulty = Difficulty.EASY)))
        assertEquals(emptyList<Piece>(), found(SearchFilter("satie", difficulty = Difficulty.EASY)))
    }

    @Test
    fun `only pieces being learned are offered, in the order of the library`() {
        val library = libraryOf(
            piece(3, status = Status.LEARNING),
            piece(1, status = Status.PLAYABLE),
            piece(2, status = Status.LEARNING),
            piece(4)
        )
        assertEquals(listOf(3L, 2L), library.learning.map { it.piece.id })
    }

    @Test
    fun `guesses the style of an instrument in both languages`() {
        val expected = mapOf(
            "Piano" to InstrumentStyle.KEYS,
            "Klavier" to InstrumentStyle.KEYS,
            "E-Gitarre" to InstrumentStyle.STRINGS,
            "Gesang" to InstrumentStyle.VOICE,
            "Vocal" to InstrumentStyle.VOICE,
            "Saxophone" to InstrumentStyle.STAVE,
            "" to InstrumentStyle.STAVE
        )
        expected.forEach { (name, style) -> assertEquals(name, style, InstrumentStyle.guess(name)) }
    }

    @Test
    fun `a setlist takes the style of most of its pieces and skips missing ones`() {
        val setlist = Setlist(1, "Campfire", listOf(2, 99, 1))
        assertEquals(listOf(2L, 1L), library.piecesOf(setlist).map { it.piece.id })
        assertEquals(InstrumentStyle.KEYS, library.styleOf(setlist))
        assertEquals(InstrumentStyle.STAVE, library.styleOf(Setlist(2, "Empty")))
    }

    @Test
    fun `dropping a piece below another header moves it there`() {
        val a = PieceCollection(1, "A", listOf(piece(1), piece(2)))
        val b = PieceCollection(2, "B", listOf(piece(3)))
        val rows = Instrument(1, "Piano", InstrumentStyle.KEYS, listOf(a, b)).rows(emptySet())
        assertEquals(listOf("collection-1", "piece-1", "piece-2", "collection-2", "piece-3"), rows.map { it.key })

        val moved = listOf(rows[0], rows[2], rows[3], rows[4], rows[1])
        assertEquals(mapOf(1L to listOf(2L), 2L to listOf(3L, 1L)), moved.arrangement(emptySet()))
    }

    @Test
    fun `pieces in a collapsed collection are not lost when something is dropped there`() {
        val a = PieceCollection(1, "A", listOf(piece(1), piece(2)))
        val b = PieceCollection(2, "B", listOf(piece(3)))
        val collapsed = setOf(1L)
        val rows = Instrument(1, "Piano", InstrumentStyle.KEYS, listOf(a, b)).rows(collapsed)
        val moved = listOf(rows[0], rows[2], rows[1])
        assertEquals(mapOf(1L to listOf(1L, 2L, 3L), 2L to emptyList()), moved.arrangement(collapsed))
    }
}
