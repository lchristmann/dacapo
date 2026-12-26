package com.lchristmann.dacapo.data

import androidx.room.withTransaction
import com.lchristmann.dacapo.domain.Instrument
import com.lchristmann.dacapo.domain.InstrumentStyle
import com.lchristmann.dacapo.domain.Library
import com.lchristmann.dacapo.domain.Piece
import com.lchristmann.dacapo.domain.PieceCollection
import com.lchristmann.dacapo.domain.PieceLink
import com.lchristmann.dacapo.domain.PracticeSession
import com.lchristmann.dacapo.domain.Setlist
import com.lchristmann.dacapo.domain.Status
import java.time.Clock
import java.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first

/** The only door to the database: one [library] to observe, and one function per thing a user can do. */
class LibraryRepository(private val database: DacapoDatabase, private val clock: Clock) {
    private val dao = database.dao()

    private val pieces: Flow<List<Piece>> =
        combine(dao.pieces(), dao.links(), dao.sessions()) { pieces, links, sessions ->
            val linksByPiece = links.groupBy { it.pieceId }
            val sessionsByPiece = sessions.groupBy { it.pieceId }
            pieces.map { it.toDomain(linksByPiece[it.id].orEmpty(), sessionsByPiece[it.id].orEmpty()) }
        }

    private val instruments: Flow<List<Instrument>> =
        combine(dao.instruments(), dao.collections(), pieces) { instruments, collections, pieces ->
            val piecesByCollection = pieces.groupBy { it.collectionId }
            val collectionsByInstrument = collections.groupBy({ it.instrumentId }) {
                PieceCollection(it.id, it.name, piecesByCollection[it.id].orEmpty())
            }
            instruments.map { Instrument(it.id, it.name, it.style, collectionsByInstrument[it.id].orEmpty()) }
        }

    private val setlists: Flow<List<Setlist>> =
        combine(dao.setlists(), dao.setlistPieces()) { setlists, entries ->
            val piecesBySetlist = entries.groupBy({ it.setlistId }, { it.pieceId })
            setlists.map { Setlist(it.id, it.name, piecesBySetlist[it.id].orEmpty()) }
        }

    val library: Flow<Library> = combine(instruments, setlists, ::Library)

    suspend fun addInstrument(name: String, style: InstrumentStyle): Long =
        database.withTransaction { dao.insert(InstrumentEntity(0, name, style, dao.nextInstrumentPosition())) }

    suspend fun updateInstrument(id: Long, name: String, style: InstrumentStyle) = dao.updateInstrument(id, name, style)

    suspend fun deleteInstrument(id: Long) = dao.deleteInstrument(id)

    suspend fun orderInstruments(ids: List<Long>) = inOrder(ids, dao::placeInstrument)

    suspend fun addCollection(instrumentId: Long, name: String): Long = database.withTransaction {
        dao.insert(CollectionEntity(0, instrumentId, name, dao.nextCollectionPosition(instrumentId)))
    }

    suspend fun renameCollection(id: Long, name: String) = dao.renameCollection(id, name)

    suspend fun deleteCollection(id: Long) = dao.deleteCollection(id)

    suspend fun orderCollections(ids: List<Long>) = inOrder(ids, dao::placeCollection)

    /** Inserts a piece with id 0, updates any other. A piece that changes collection goes to the end of the new one. */
    suspend fun savePiece(piece: Piece): Long = database.withTransaction {
        val id = if (piece.id == 0L) {
            dao.insert(piece.toEntity(dao.nextPiecePosition(piece.collectionId), clock.instant()))
        } else {
            with(piece) { dao.updatePiece(id, title, artist, arranger, status, difficulty, notes) }
            if (dao.collectionOf(piece.id) != piece.collectionId) {
                dao.placePiece(piece.id, piece.collectionId, dao.nextPiecePosition(piece.collectionId))
            }
            piece.id
        }
        dao.deleteLinksOf(id)
        dao.insertLinks(piece.links.toEntities(id))
        id
    }

    suspend fun addLink(pieceId: Long, link: PieceLink) = database.withTransaction {
        val urls = dao.urlsOf(pieceId)
        if (link.url !in urls) dao.insertLinks(listOf(LinkEntity(0, pieceId, link.url, link.kind, urls.size)))
    }

    suspend fun setStatus(pieceId: Long, status: Status) = dao.setStatus(pieceId, status)

    suspend fun deletePiece(id: Long) = dao.deletePiece(id)

    /** Takes the complete order of an instrument, see [com.lchristmann.dacapo.domain.arrangement]. */
    suspend fun arrangePieces(arrangement: Map<Long, List<Long>>) = database.withTransaction {
        arrangement.forEach { (collectionId, pieceIds) ->
            pieceIds.forEachIndexed { position, id -> dao.placePiece(id, collectionId, position) }
        }
    }

    suspend fun logPractice(pieceId: Long, seconds: Long): Long =
        dao.insert(SessionEntity(0, pieceId, clock.instant(), seconds))

    suspend fun deleteSession(id: Long) = dao.deleteSession(id)

    suspend fun addSetlist(name: String): Long =
        database.withTransaction { dao.insert(SetlistEntity(0, name, dao.nextSetlistPosition())) }

    suspend fun renameSetlist(id: Long, name: String) = dao.renameSetlist(id, name)

    suspend fun deleteSetlist(id: Long) = dao.deleteSetlist(id)

    suspend fun orderSetlists(ids: List<Long>) = inOrder(ids, dao::placeSetlist)

    suspend fun setSetlistPieces(id: Long, pieceIds: List<Long>) = database.withTransaction {
        dao.clearSetlist(id)
        dao.insertSetlistPieces(
            pieceIds.distinct().mapIndexed { index, pieceId ->
                SetlistPieceEntity(id, pieceId, index)
            }
        )
    }

    suspend fun exportBackup(): Backup = Backup.of(library.first(), clock.instant())

    /** Replaces everything. Runs in one transaction, so a backup that turns out to be broken changes nothing. */
    suspend fun restoreBackup(backup: Backup) = database.withTransaction {
        dao.deleteAllInstruments()
        dao.deleteAllSetlists()
        val newIds = mutableMapOf<Long, Long>()
        backup.instruments.forEachIndexed { index, instrument ->
            val style = instrument.style ?: InstrumentStyle.guess(instrument.name)
            val instrumentId = dao.insert(InstrumentEntity(0, instrument.name, style, index))
            instrument.collections.forEachIndexed { position, collection ->
                val collectionId = dao.insert(CollectionEntity(0, instrumentId, collection.name, position))
                collection.pieces.forEachIndexed { place, saved ->
                    val piece = saved.toDomain(collectionId)
                    val id = dao.insert(piece.toEntity(place, piece.addedAt))
                    newIds[saved.id] = id
                    dao.insertLinks(piece.links.toEntities(id))
                    piece.sessions.forEach { dao.insert(SessionEntity(0, id, it.at, it.seconds)) }
                }
            }
        }
        backup.setlists.forEachIndexed { index, setlist ->
            val id = dao.insert(SetlistEntity(0, setlist.name, index))
            dao.insertSetlistPieces(
                setlist.pieces.map(newIds::getValue).mapIndexed { place, piece ->
                    SetlistPieceEntity(id, piece, place)
                }
            )
        }
    }

    private suspend fun inOrder(ids: List<Long>, place: suspend (Long, Int) -> Unit) =
        database.withTransaction { ids.forEachIndexed { position, id -> place(id, position) } }
}

private fun PieceEntity.toDomain(links: List<LinkEntity>, sessions: List<SessionEntity>) = Piece(
    id = id,
    collectionId = collectionId,
    title = title,
    artist = artist,
    arranger = arranger,
    status = status,
    difficulty = difficulty,
    notes = notes,
    links = links.map { PieceLink(it.url, it.kind) },
    addedAt = addedAt,
    sessions = sessions.map { PracticeSession(it.id, it.pieceId, it.at, it.seconds) }
)

private fun Piece.toEntity(position: Int, addedAt: Instant) =
    PieceEntity(id, collectionId, title, artist, arranger, status, difficulty, notes, position, addedAt)

private fun List<PieceLink>.toEntities(pieceId: Long) =
    mapIndexed { position, link -> LinkEntity(0, pieceId, link.url, link.kind, position) }
