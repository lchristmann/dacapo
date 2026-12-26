package com.lchristmann.dacapo.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class NoteSheetTest {
    private fun line(text: String) = NoteSheet.parse(text).lines.single()

    private fun names(line: NoteLine) = (line as NoteLine.Chords).phrases.map { phrase -> phrase.map { it.name } }

    @Test
    fun `finds the capo however it is written`() {
        listOf("capo: 4 fret", "capo: 4th fret", "Capo 4", "capo: 4", "Capo 4. Bund").forEach {
            assertEquals(it, NoteLine.Capo(4), line(it))
        }
    }

    @Test
    fun `reads a labelled progression`() {
        val verse = line("verse: Em, D/F#, C, C")
        assertEquals("verse", (verse as NoteLine.Chords).label)
        assertEquals(listOf(listOf("Em", "D/F#", "C", "C")), names(verse))
    }

    @Test
    fun `splits phrases at arrows`() {
        assertEquals(
            listOf(listOf("G", "D", "Em", "C"), listOf("G", "Am", "Em", "C")),
            names(line("chorus: G, D, Em, C -> G, Am, Em, C"))
        )
    }

    @Test
    fun `reads chords without a label and with other separators`() {
        assertEquals(listOf(listOf("Am", "F", "C", "G")), names(line("Am F | C G")))
    }

    @Test
    fun `leaves prose alone`() {
        listOf("From Tokyo Ghoul", "A", "Tabs: https://example.org/a", "Ending: slowly", "verse:", "").forEach {
            assertEquals(NoteLine.Text(it), line(it))
        }
    }

    @Test
    fun `lists every chord once in order of appearance`() {
        val sheet = NoteSheet.parse("capo: 4\nverse: Em, C\nchorus: G, C, Em, D")
        assertEquals(listOf("Em", "C", "G", "D"), sheet.chords.map { it.name })
    }
}
