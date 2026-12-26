package com.lchristmann.dacapo.ui.piece

import com.lchristmann.dacapo.domain.Difficulty
import com.lchristmann.dacapo.domain.Library
import com.lchristmann.dacapo.domain.Piece
import com.lchristmann.dacapo.domain.PieceLink
import com.lchristmann.dacapo.domain.Status
import com.lchristmann.dacapo.domain.normalizeUrl
import com.lchristmann.dacapo.ui.EditPieceKey
import kotlinx.serialization.Serializable

/** What the form holds while it is open. Serializable, so that it survives rotation and process death. */
@Serializable
data class PieceDraft(
    val id: Long = 0,
    val collectionId: Long,
    val title: String = "",
    val artist: String = "",
    val arranger: String = "",
    val status: Status = Status.WISHED,
    val difficulty: Difficulty = Difficulty.MEDIUM,
    val notes: String = "",
    val urls: List<String> = emptyList()
) {
    val canSave: Boolean get() = title.isNotBlank() && urls.all { it.isBlank() || normalizeUrl(it) != null }

    /** Links that were there before keep their kind, new ones get theirs from the address. */
    fun toPiece(before: Piece?): Piece {
        val kinds = before?.links.orEmpty().associate { it.url to it.kind }
        return Piece(
            id = id,
            collectionId = collectionId,
            title = title.trim(),
            artist = artist.trim(),
            arranger = arranger.trim(),
            status = status,
            difficulty = difficulty,
            notes = notes.trim(),
            links = urls.mapNotNull(::normalizeUrl).distinct().map { url ->
                kinds[url]?.let { PieceLink(url, it) } ?: PieceLink(url)
            }
        )
    }

    companion object {
        /** `null` if there is no collection a new piece could go to. */
        fun of(key: EditPieceKey, library: Library): PieceDraft? {
            val piece = key.id?.let { library.find(it)?.piece }
            if (piece != null) {
                return PieceDraft(
                    id = piece.id,
                    collectionId = piece.collectionId,
                    title = piece.title,
                    artist = piece.artist,
                    arranger = piece.arranger,
                    status = piece.status,
                    difficulty = piece.difficulty,
                    notes = piece.notes,
                    urls = piece.links.map { it.url }
                )
            }
            val collectionId = key.collectionId ?: library.instruments.flatMap { it.collections }.firstOrNull()?.id
            return collectionId?.let {
                PieceDraft(collectionId = it, title = key.title, urls = listOf(key.url).filter(String::isNotEmpty))
            }
        }
    }
}
