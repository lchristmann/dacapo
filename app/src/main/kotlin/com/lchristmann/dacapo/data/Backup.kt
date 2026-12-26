package com.lchristmann.dacapo.data

import com.lchristmann.dacapo.domain.Difficulty
import com.lchristmann.dacapo.domain.InstrumentStyle
import com.lchristmann.dacapo.domain.Library
import com.lchristmann.dacapo.domain.LinkKind
import com.lchristmann.dacapo.domain.Piece
import com.lchristmann.dacapo.domain.PieceLink
import com.lchristmann.dacapo.domain.PracticeSession
import com.lchristmann.dacapo.domain.Status
import java.time.Instant
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

class InvalidBackupException(message: String, cause: Throwable? = null) : Exception(message, cause)

/**
 * The file format for backups, and the way in for data from elsewhere (see `tools/migrate-from-smm`). The order of
 * the lists is the order in the app; piece ids only connect setlists to pieces within the file.
 * Documented in `docs/backup-format.md`.
 */
@Serializable
data class Backup(
    val format: String,
    val version: Int,
    val exportedAt: String,
    val instruments: List<SavedInstrument>,
    val setlists: List<SavedSetlist> = emptyList()
) {
    fun encode(): String = json.encodeToString(serializer(), this)

    companion object {
        const val FORMAT = "dacapo-backup"
        const val VERSION = 1

        private val json = Json {
            prettyPrint = true
            // A default that changes one day must not change the meaning of old files.
            encodeDefaults = true
            ignoreUnknownKeys = true
        }

        fun of(library: Library, now: Instant) = Backup(
            format = FORMAT,
            version = VERSION,
            exportedAt = now.toString(),
            instruments = library.instruments.map { instrument ->
                SavedInstrument(
                    name = instrument.name,
                    style = instrument.style,
                    collections = instrument.collections.map {
                        SavedCollection(it.name, it.pieces.map(SavedPiece::of))
                    }
                )
            },
            setlists = library.setlists.map { SavedSetlist(it.name, it.pieceIds) }
        )

        /** Checks everything that could go wrong later, so that restoring can rely on a sound file. */
        fun decode(text: String): Backup {
            val backup = try {
                json.decodeFromString(serializer(), text)
            } catch (e: SerializationException) {
                throw InvalidBackupException("Not a Dacapo backup", e)
            }
            val pieces = backup.instruments.flatMap { it.collections }.flatMap { it.pieces }
            val ids = pieces.map { it.id }
            val problem = when {
                backup.format != FORMAT -> "Not a Dacapo backup"
                backup.version > VERSION -> "Written by a newer version of Dacapo"
                ids.size != ids.toSet().size -> "Two pieces share an id"
                backup.setlists.any { !ids.containsAll(it.pieces) } -> "A setlist refers to a missing piece"
                backup.setlists.any { it.pieces.size != it.pieces.toSet().size } -> "A setlist repeats a piece"
                pieces.any { !it.hasValidDates() } -> "A date is unreadable"
                else -> null
            }
            problem?.let { throw InvalidBackupException(it) }
            return backup
        }
    }
}

@Serializable
data class SavedInstrument(
    val name: String,
    val style: InstrumentStyle? = null,
    val collections: List<SavedCollection> = emptyList()
)

@Serializable
data class SavedCollection(val name: String, val pieces: List<SavedPiece> = emptyList())

@Serializable
data class SavedLink(val url: String, val kind: LinkKind? = null)

@Serializable
data class SavedSession(val at: String, val seconds: Long)

@Serializable
data class SavedSetlist(val name: String, val pieces: List<Long> = emptyList())

@Serializable
data class SavedPiece(
    val id: Long,
    val title: String,
    val artist: String = "",
    val arranger: String = "",
    val status: Status = Status.WISHED,
    val difficulty: Difficulty = Difficulty.MEDIUM,
    val notes: String = "",
    val links: List<SavedLink> = emptyList(),
    val addedAt: String,
    val sessions: List<SavedSession> = emptyList()
) {
    fun hasValidDates(): Boolean =
        (sessions.map { it.at } + addedAt).all { runCatching { Instant.parse(it) }.isSuccess }

    fun toDomain(collectionId: Long) = Piece(
        id = 0,
        collectionId = collectionId,
        title = title,
        artist = artist,
        arranger = arranger,
        status = status,
        difficulty = difficulty,
        notes = notes,
        links = links.map { PieceLink(it.url, it.kind ?: LinkKind.guess(it.url)) },
        addedAt = Instant.parse(addedAt),
        sessions = sessions.map { PracticeSession(0, 0, Instant.parse(it.at), it.seconds) }
    )

    companion object {
        fun of(piece: Piece) = SavedPiece(
            id = piece.id,
            title = piece.title,
            artist = piece.artist,
            arranger = piece.arranger,
            status = piece.status,
            difficulty = piece.difficulty,
            notes = piece.notes,
            links = piece.links.map { SavedLink(it.url, it.kind) },
            addedAt = piece.addedAt.toString(),
            sessions = piece.sessions.map { SavedSession(it.at.toString(), it.seconds) }
        )
    }
}
