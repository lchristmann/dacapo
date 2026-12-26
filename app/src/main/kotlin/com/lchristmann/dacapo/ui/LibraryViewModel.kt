package com.lchristmann.dacapo.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lchristmann.dacapo.data.LibraryRepository
import com.lchristmann.dacapo.domain.InstrumentStyle
import com.lchristmann.dacapo.domain.Library
import com.lchristmann.dacapo.domain.Piece
import com.lchristmann.dacapo.domain.PieceLink
import com.lchristmann.dacapo.domain.Status
import com.lchristmann.dacapo.domain.Today
import java.time.Clock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * One snapshot to read from and one function per user action, shared by all screens. Changes run in [writes], which
 * outlives the screen: attaching a shared link closes the activity right away and must be saved nevertheless.
 */
class LibraryViewModel(
    private val repository: LibraryRepository,
    private val clock: Clock,
    private val writes: CoroutineScope
) : ViewModel() {
    /** `null` until the database has answered for the first time. */
    val library: StateFlow<Library?> = repository.library.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun today(library: Library): Today = Today.plan(library, clock.instant(), clock.zone)

    /** New instruments start with one collection, so that a piece can be added straight away. */
    fun createInstrument(name: String, style: InstrumentStyle, firstCollection: String) = launch {
        repository.addCollection(repository.addInstrument(name.trim(), style), firstCollection)
    }

    fun updateInstrument(id: Long, name: String, style: InstrumentStyle) = launch {
        if (name.isNotBlank()) repository.updateInstrument(id, name.trim(), style)
    }

    fun deleteInstrument(id: Long) = launch { repository.deleteInstrument(id) }

    fun orderInstruments(ids: List<Long>) = launch { repository.orderInstruments(ids) }

    fun addCollection(instrumentId: Long, name: String) = launch { repository.addCollection(instrumentId, name.trim()) }

    fun renameCollection(id: Long, name: String) = launch {
        if (name.isNotBlank()) repository.renameCollection(id, name.trim())
    }

    fun deleteCollection(id: Long) = launch { repository.deleteCollection(id) }

    fun orderCollections(ids: List<Long>) = launch { repository.orderCollections(ids) }

    fun savePiece(piece: Piece) = launch { repository.savePiece(piece) }

    fun deletePiece(id: Long) = launch { repository.deletePiece(id) }

    fun setStatus(pieceId: Long, status: Status) = launch { repository.setStatus(pieceId, status) }

    fun arrangePieces(arrangement: Map<Long, List<Long>>) = launch { repository.arrangePieces(arrangement) }

    fun addLink(pieceId: Long, url: String) = launch { repository.addLink(pieceId, PieceLink(url)) }

    fun logPractice(pieceId: Long, seconds: Long) = launch { repository.logPractice(pieceId, seconds) }

    fun deleteSession(id: Long) = launch { repository.deleteSession(id) }

    fun addSetlist(name: String) = launch { repository.addSetlist(name.trim()) }

    fun renameSetlist(id: Long, name: String) = launch {
        if (name.isNotBlank()) repository.renameSetlist(id, name.trim())
    }

    fun deleteSetlist(id: Long) = launch { repository.deleteSetlist(id) }

    fun orderSetlists(ids: List<Long>) = launch { repository.orderSetlists(ids) }

    fun setSetlistPieces(id: Long, pieceIds: List<Long>) = launch { repository.setSetlistPieces(id, pieceIds) }

    private fun launch(action: suspend () -> Unit) {
        writes.launch { action() }
    }
}
