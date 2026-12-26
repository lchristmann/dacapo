package com.lchristmann.dacapo.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChordTest {
    @Test
    fun `knows which notes a chord consists of`() {
        assertEquals(setOf(0, 4, 7), Chord.parse("C")?.tones)
        assertEquals(setOf(9, 0, 4), Chord.parse("Am")?.tones)
        assertEquals(setOf(7, 11, 2, 5), Chord.parse("G7")?.tones)
        assertEquals(setOf(1, 5, 8), Chord.parse("Db")?.tones)
        assertEquals(Chord.parse("C#")?.tones, Chord.parse("Db")?.tones)
    }

    @Test
    fun `keeps the bass of a slash chord apart`() {
        val chord = Chord.parse("D/F#")
        assertEquals(6, chord?.bass)
        assertEquals(setOf(2, 6, 9), chord?.tones)
    }

    @Test
    fun `reads H as the German name of B`() {
        assertEquals(Chord.parse("Bm")?.tones, Chord.parse("Hm")?.tones)
    }

    @Test
    fun `rejects what only looks like a chord`() {
        listOf("", "Hello", "Am I", "X", "c", "Gx", "D/", "Be").forEach { assertNull(it, Chord.parse(it)) }
    }

    @Test
    fun `every guitar shape sounds like the chord it stands for`() {
        val roots = listOf("C", "C#", "Db", "D", "Eb", "E", "F", "F#", "G", "Ab", "A", "Bb", "B")
        val qualities = listOf("", "m", "7", "m7", "maj7", "sus2", "sus4", "5", "add9")
        val slashes = listOf("D/F#", "D/A", "G/B", "C/G", "C/B", "C/E", "Am/G")
        val names = roots.flatMap { root -> qualities.map { root + it } } + slashes
        names.forEach { name ->
            val chord = checkNotNull(Chord.parse(name))
            val shape = GuitarShape.of(chord) ?: return@forEach
            val allowed = chord.tones + setOfNotNull(chord.bass)
            assertTrue("$name sounds a wrong note", allowed.containsAll(shape.tones))
            assertTrue("$name lacks its root", chord.root in shape.tones)
            assertTrue("$name lacks its bass", chord.bass == null || chord.bass in shape.tones)
            val span = shape.frets.filter { it > 0 }.let { it.max() - shape.baseFret }
            assertTrue("$name does not fit the diagram", span < GuitarShape.DIAGRAM_FRETS)
        }
    }

    @Test
    fun `there is a grip for every major and minor chord`() {
        listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B").forEach {
            assertNotNull(it, GuitarShape.of(Chord.parse(it)!!))
            assertNotNull("${it}m", GuitarShape.of(Chord.parse("${it}m")!!))
        }
    }

    @Test
    fun `prefers the open grip and moves barres to where they are`() {
        assertEquals(listOf(0, 2, 2, 0, 0, 0), GuitarShape.of(Chord.parse("Em")!!)?.frets)
        val bFlatMinor = GuitarShape.of(Chord.parse("Bbm")!!)!!
        assertEquals(listOf(-1, 1, 3, 3, 2, 1), bFlatMinor.frets)
        assertEquals(1, bFlatMinor.baseFret)
        assertEquals(4, GuitarShape.of(Chord.parse("C#")!!)?.baseFret)
    }

    @Test
    fun `admits when it knows no grip`() {
        assertNull(GuitarShape.of(Chord.parse("Cdim7")!!))
    }
}
