package com.lchristmann.dacapo.domain

import java.text.Normalizer

data class SearchFilter(val query: String = "", val status: Status? = null, val difficulty: Difficulty? = null)

private val marks = Regex("""\p{Mn}+""")

private fun String.folded() = Normalizer.normalize(this, Normalizer.Form.NFD).replace(marks, "").lowercase()

/** Every word has to occur somewhere, in any order: "obel river" finds Riverside by Agnes Obel. */
fun Library.search(filter: SearchFilter): List<PlacedPiece> {
    val words = filter.query.folded().split(' ').filter(String::isNotBlank)
    return placed.filter { (piece, collection, instrument) ->
        val text = listOf(piece.title, piece.artist, piece.arranger, piece.notes, collection.name, instrument.name)
            .joinToString("\n")
            .folded()
        (filter.status == null || piece.status == filter.status) &&
            (filter.difficulty == null || piece.difficulty == filter.difficulty) &&
            words.all { it in text }
    }
}
