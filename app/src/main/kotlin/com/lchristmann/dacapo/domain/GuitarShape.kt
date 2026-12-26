package com.lchristmann.dacapo.domain

/** Where the fingers go, from the low E string to the high one. [MUTED] strings are not played, 0 is open. */
data class GuitarShape(val frets: List<Int>) {
    /** The first fret a diagram has to show. */
    val baseFret: Int
        get() = if (frets.max() <= DIAGRAM_FRETS) 1 else frets.filter { it > 0 }.min()

    /** Pitch classes that sound, for checking a shape against the chord it claims to be. */
    val tones: Set<Int>
        get() = frets.zip(tuning).filter { it.first != MUTED }.map { (it.first + it.second) % Chord.OCTAVE }.toSet()

    companion object {
        const val MUTED = -1
        const val DIAGRAM_FRETS = 4

        private val tuning = listOf(4, 9, 2, 7, 11, 4)

        private val open = mapOf(
            "C" to "x32010", "Cmaj7" to "x32000", "C7" to "x32310", "Cadd9" to "x32033", "C/G" to "332010",
            "C/B" to "x2x010", "C/E" to "032010",
            "D" to "xx0232", "Dm" to "xx0231", "D7" to "xx0212", "Dm7" to "xx0211", "Dmaj7" to "xx0222",
            "Dsus2" to "xx0230", "Dsus4" to "xx0233", "D/F#" to "2x0232", "D/A" to "x00232",
            "E" to "022100", "Em" to "022000", "E7" to "020100", "Em7" to "020000", "Esus4" to "022200",
            "Fmaj7" to "xx3210",
            "G" to "320003", "G7" to "320001", "Gmaj7" to "320002", "G/B" to "x20003",
            "A" to "x02220", "Am" to "x02210", "A7" to "x02020", "Am7" to "x02010", "Amaj7" to "x02120",
            "Asus2" to "x02200", "Asus4" to "x02230", "Am/G" to "302210",
            "B7" to "x21202"
        ).mapValues { (_, frets) -> GuitarShape(frets.map { if (it == 'x') MUTED else it.digitToInt() }) }

        /** Barre shapes as offsets from the barre, with the root on the low E or on the A string. */
        private val rootOnE = mapOf(
            "" to listOf(0, 2, 2, 1, 0, 0),
            "m" to listOf(0, 2, 2, 0, 0, 0),
            "7" to listOf(0, 2, 0, 1, 0, 0),
            "m7" to listOf(0, 2, 0, 0, 0, 0),
            "sus4" to listOf(0, 2, 2, 2, 0, 0),
            "5" to listOf(0, 2, 2, null, null, null)
        )
        private val rootOnA = mapOf(
            "" to listOf(null, 0, 2, 2, 2, 0),
            "m" to listOf(null, 0, 2, 2, 1, 0),
            "7" to listOf(null, 0, 2, 0, 2, 0),
            "m7" to listOf(null, 0, 2, 0, 1, 0),
            "maj7" to listOf(null, 0, 2, 1, 2, 0),
            "sus2" to listOf(null, 0, 2, 2, 0, 0),
            "sus4" to listOf(null, 0, 2, 2, 3, 0),
            "5" to listOf(null, 0, 2, 2, null, null)
        )

        /** The usual open shape if there is one, else the barre lowest on the neck, else `null`. */
        fun of(chord: Chord): GuitarShape? = open[chord.name]
            ?: open[chord.name.substringBefore('/')]
            ?: listOfNotNull(barre(rootOnE, 4, chord), barre(rootOnA, 9, chord)).minByOrNull { it.frets.max() }

        private fun barre(shapes: Map<String, List<Int?>>, openPitch: Int, chord: Chord): GuitarShape? {
            val fret = (chord.root - openPitch).mod(Chord.OCTAVE)
            return shapes[chord.quality]?.let { shape ->
                GuitarShape(
                    shape.map {
                        if (it ==
                            null
                        ) {
                            MUTED
                        } else {
                            it + fret
                        }
                    }
                )
            }
        }
    }
}
