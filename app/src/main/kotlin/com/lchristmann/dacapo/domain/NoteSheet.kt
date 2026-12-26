package com.lchristmann.dacapo.domain

/** One line of a piece's notes, understood as far as possible. */
sealed interface NoteLine {
    data class Text(val text: String) : NoteLine

    data class Capo(val fret: Int) : NoteLine

    /** `chorus: G, D -> Em` is a labelled line with two phrases. */
    data class Chords(val label: String, val phrases: List<List<Chord>>) : NoteLine
}

/**
 * Notes stay plain text that is typed freely. Lines that happen to be a capo position or a chord progression are
 * recognised so that they can be drawn; everything else is passed through untouched.
 */
data class NoteSheet(val lines: List<NoteLine>) {
    /** Every chord once, in order of appearance. */
    val chords: List<Chord>
        get() = lines.filterIsInstance<NoteLine.Chords>().flatMap { it.phrases.flatten() }.distinctBy { it.name }

    companion object {
        private val capo =
            Regex("""capo\s*:?\s*(\d{1,2})(?:st|nd|rd|th|\.)?\s*(?:fret|bund)?""", RegexOption.IGNORE_CASE)
        private val arrow = Regex("""->|→""")
        private val separator = Regex("""[\s,|]+""")

        fun parse(notes: String): NoteSheet = NoteSheet(notes.trim().lines().map(::parseLine))

        private fun parseLine(line: String): NoteLine {
            val text = line.trim()
            capo.matchEntire(text)?.let { return NoteLine.Capo(it.groupValues[1].toInt()) }

            val label = text.substringBefore(':', "").trim()
            val phrases = text.substringAfter(':').split(arrow).map { phrase ->
                phrase.split(separator).filter(String::isNotEmpty).map { Chord.parse(it) ?: return NoteLine.Text(text) }
            }
            // A lone "A" is far more likely a word than a chord.
            val enough = if (label.isEmpty()) 2 else 1
            return if (phrases.sumOf { it.size } >= enough) NoteLine.Chords(label, phrases) else NoteLine.Text(text)
        }
    }
}
