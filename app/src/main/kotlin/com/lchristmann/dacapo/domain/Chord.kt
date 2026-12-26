package com.lchristmann.dacapo.domain

/** A chord such as `D/F#`: pitch classes count semitones from C, so C is 0 and B is 11. */
data class Chord(val name: String, val root: Int, val quality: String, val bass: Int? = null) {
    /** The pitch classes that sound, without the bass note of a slash chord. */
    val tones: Set<Int> = qualities.getValue(quality).map { (root + it) % OCTAVE }.toSet()

    companion object {
        const val OCTAVE = 12

        private val qualities = mapOf(
            "" to listOf(0, 4, 7),
            "m" to listOf(0, 3, 7),
            "5" to listOf(0, 7),
            "6" to listOf(0, 4, 7, 9),
            "m6" to listOf(0, 3, 7, 9),
            "7" to listOf(0, 4, 7, 10),
            "m7" to listOf(0, 3, 7, 10),
            "maj7" to listOf(0, 4, 7, 11),
            "9" to listOf(0, 4, 7, 10, 2),
            "m9" to listOf(0, 3, 7, 10, 2),
            "add9" to listOf(0, 4, 7, 2),
            "sus2" to listOf(0, 2, 7),
            "sus4" to listOf(0, 5, 7),
            "dim" to listOf(0, 3, 6),
            "dim7" to listOf(0, 3, 6, 9),
            "m7b5" to listOf(0, 3, 6, 10),
            "aug" to listOf(0, 4, 8)
        )
        private val aliases = mapOf(
            "min" to "m",
            "maj" to "",
            "M7" to "maj7",
            "min7" to "m7",
            "sus" to "sus4",
            "+" to "aug"
        )

        // H is what German musicians call B.
        private val naturals = mapOf('C' to 0, 'D' to 2, 'E' to 4, 'F' to 5, 'G' to 7, 'A' to 9, 'B' to 11, 'H' to 11)
        private val pattern = Regex("""([A-H])([#b♯♭]?)([a-zA-Z0-9+]*)(?:/([A-H])([#b♯♭]?))?""")

        fun parse(text: String): Chord? {
            val (letter, accidental, suffix, bassLetter, bassAccidental) =
                pattern.matchEntire(text)?.destructured ?: return null
            val quality = aliases[suffix] ?: suffix
            if (quality !in qualities) return null
            val bass = if (bassLetter.isEmpty()) null else pitch(bassLetter, bassAccidental)
            return Chord(text, pitch(letter, accidental), quality, bass)
        }

        private fun pitch(letter: String, accidental: String): Int {
            val shift = when (accidental) {
                "#", "♯" -> 1
                "b", "♭" -> -1
                else -> 0
            }
            return (naturals.getValue(letter.single()) + shift).mod(OCTAVE)
        }
    }
}
