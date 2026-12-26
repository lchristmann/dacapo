package com.lchristmann.dacapo.domain

import java.time.Instant
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Decides which visual world an instrument lives in, see `ui/theme/World.kt`. */
@Serializable
enum class InstrumentStyle {
    @SerialName("keys")
    KEYS,

    @SerialName("strings")
    STRINGS,

    @SerialName("voice")
    VOICE,

    @SerialName("stave")
    STAVE

    ;

    companion object {
        private val hints = mapOf(
            KEYS to listOf("piano", "klavier", "flügel", "keyboard", "organ", "orgel", "synth", "cembalo", "akkordeon"),
            STRINGS to listOf("guitar", "gitarre", "bass", "ukulele", "banjo", "violin", "geige", "cello", "harp"),
            VOICE to listOf("voc", "voice", "sing", "gesang", "stimme", "chor", "choir")
        )

        /** A sensible preselection while typing the name of a new instrument, in English and German. */
        fun guess(name: String): InstrumentStyle =
            hints.entries.firstOrNull { (_, words) -> words.any { name.contains(it, ignoreCase = true) } }?.key ?: STAVE
    }
}

@Serializable
enum class Status {
    @SerialName("wished")
    WISHED,

    @SerialName("learning")
    LEARNING,

    @SerialName("playable")
    PLAYABLE
}

@Serializable
enum class Difficulty {
    @SerialName("easy")
    EASY,

    @SerialName("medium")
    MEDIUM,

    @SerialName("hard")
    HARD
}

data class PieceLink(val url: String, val kind: LinkKind = LinkKind.guess(url))

data class PracticeSession(val id: Long, val pieceId: Long, val at: Instant, val seconds: Long)

data class Piece(
    val id: Long,
    val collectionId: Long,
    val title: String,
    val artist: String = "",
    val arranger: String = "",
    val status: Status = Status.WISHED,
    val difficulty: Difficulty = Difficulty.MEDIUM,
    val notes: String = "",
    val links: List<PieceLink> = emptyList(),
    val addedAt: Instant = Instant.EPOCH,
    /** Newest first. */
    val sessions: List<PracticeSession> = emptyList()
) {
    val lastPractised: Instant? get() = sessions.firstOrNull()?.at
}

data class PieceCollection(val id: Long, val name: String, val pieces: List<Piece> = emptyList())

data class Instrument(
    val id: Long,
    val name: String,
    val style: InstrumentStyle,
    val collections: List<PieceCollection> = emptyList()
) {
    val pieces: List<Piece> get() = collections.flatMap { it.pieces }
}

data class Setlist(val id: Long, val name: String, val pieceIds: List<Long> = emptyList())

/** A piece together with where it lives; what every list outside the instrument's own page needs. */
data class PlacedPiece(val piece: Piece, val collection: PieceCollection, val instrument: Instrument)

/**
 * Everything the user has, as one immutable snapshot. A personal library is a few hundred pieces at most, so the
 * screens derive what they show from this with plain functions rather than with a query each.
 */
data class Library(val instruments: List<Instrument> = emptyList(), val setlists: List<Setlist> = emptyList()) {
    val placed: List<PlacedPiece> by lazy {
        instruments.flatMap { instrument ->
            instrument.collections.flatMap { collection ->
                collection.pieces.map { PlacedPiece(it, collection, instrument) }
            }
        }
    }

    private val byId by lazy { placed.associateBy { it.piece.id } }

    fun find(pieceId: Long): PlacedPiece? = byId[pieceId]

    fun piecesOf(setlist: Setlist): List<PlacedPiece> = setlist.pieceIds.mapNotNull(::find)

    fun setlistsWith(pieceId: Long): List<Setlist> = setlists.filter { pieceId in it.pieceIds }

    /** The style most of a setlist's pieces share. */
    fun styleOf(setlist: Setlist): InstrumentStyle = piecesOf(setlist)
        .groupingBy { it.instrument.style }
        .eachCount()
        .maxByOrNull { it.value }
        ?.key ?: InstrumentStyle.STAVE
}

fun List<Piece>.playableCount(): Int = count { it.status == Status.PLAYABLE }
