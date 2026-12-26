package com.lchristmann.dacapo.domain

/** A row of an instrument's page: a collection's header or one of the pieces beneath it. */
sealed interface Row {
    val key: String

    data class Header(val collection: PieceCollection) : Row {
        override val key = "collection-${collection.id}"
    }

    data class Entry(val piece: Piece) : Row {
        override val key = "piece-${piece.id}"
    }
}

fun Instrument.rows(collapsed: Set<Long>): List<Row> = collections.flatMap { collection ->
    val pieces = if (collection.id in collapsed) emptyList() else collection.pieces
    listOf(Row.Header(collection)) + pieces.map(Row::Entry)
}

/**
 * Reads the order back from the rows after dragging: a piece belongs to the nearest header above it, so one gesture
 * both reorders and moves between collections. Pieces hidden in collapsed collections keep their place in front.
 */
fun List<Row>.arrangement(collapsed: Set<Long>): Map<Long, List<Long>> {
    val result = linkedMapOf<Long, MutableList<Long>>()
    var current: MutableList<Long>? = null
    forEach { row ->
        when (row) {
            is Row.Header -> {
                val hidden = if (row.collection.id in collapsed) row.collection.pieces.map { it.id } else emptyList()
                current = hidden.toMutableList().also { result[row.collection.id] = it }
            }

            is Row.Entry -> current?.add(row.piece.id)
        }
    }
    return result
}
