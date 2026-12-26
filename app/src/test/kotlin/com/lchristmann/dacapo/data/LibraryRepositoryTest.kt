package com.lchristmann.dacapo.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.lchristmann.dacapo.domain.InstrumentStyle
import com.lchristmann.dacapo.domain.Library
import com.lchristmann.dacapo.domain.LinkKind
import com.lchristmann.dacapo.domain.Piece
import com.lchristmann.dacapo.domain.PieceLink
import com.lchristmann.dacapo.domain.Status
import com.lchristmann.dacapo.inMemoryDatabase
import com.lchristmann.dacapo.now
import com.lchristmann.dacapo.repositoryOn
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LibraryRepositoryTest {
    private val database = inMemoryDatabase()
    private val repository = repositoryOn(database)

    @After
    fun close() = database.close()

    private suspend fun library(): Library = repository.library.first()

    private suspend fun collection(name: String = "Classical"): Long {
        val instrument =
            library().instruments.firstOrNull()?.id ?: repository.addInstrument("Piano", InstrumentStyle.KEYS)
        return repository.addCollection(instrument, name)
    }

    private suspend fun add(collectionId: Long, title: String) = repository.savePiece(Piece(0, collectionId, title))

    private suspend fun titles() = library().instruments.single().collections.map { c -> c.pieces.map { it.title } }

    @Test
    fun `new things go to the end and get the current time`() = runTest {
        val collection = collection()
        add(collection, "One")
        add(collection, "Two")
        assertEquals(listOf(listOf("One", "Two")), titles())
        assertEquals(now, library().placed.first().piece.addedAt)
    }

    @Test
    fun `saving a piece again replaces its links but keeps place, date and history`() = runTest {
        val collection = collection()
        val id = repository.savePiece(Piece(0, collection, "One", links = listOf(PieceLink("https://a.org"))))
        add(collection, "Two")
        repository.logPractice(id, 90)
        repository.savePiece(Piece(id, collection, "Uno", links = listOf(PieceLink("https://youtu.be/x"))))

        val piece = library().find(id)!!.piece
        assertEquals(listOf(listOf("Uno", "Two")), titles())
        assertEquals(listOf(PieceLink("https://youtu.be/x", LinkKind.VIDEO)), piece.links)
        assertEquals(now, piece.addedAt)
        assertEquals(90L, piece.sessions.single().seconds)
    }

    @Test
    fun `a piece that changes collection goes to the end of the new one`() = runTest {
        val first = collection("A")
        val second = collection("B")
        val moving = add(first, "Moving")
        add(second, "Resident")
        repository.savePiece(Piece(moving, second, "Moving"))
        assertEquals(listOf(emptyList(), listOf("Resident", "Moving")), titles())
    }

    @Test
    fun `arranging reorders within and between collections`() = runTest {
        val first = collection("A")
        val second = collection("B")
        val (one, two, three) = listOf("One", "Two", "Three").map { add(first, it) }
        repository.arrangePieces(mapOf(first to listOf(three), second to listOf(two, one)))
        assertEquals(listOf(listOf("Three"), listOf("Two", "One")), titles())
    }

    @Test
    fun `a shared link is attached once`() = runTest {
        val id = add(collection(), "One")
        repeat(2) { repository.addLink(id, PieceLink("https://youtu.be/x")) }
        repository.addLink(id, PieceLink("https://musescore.com/x"))
        assertEquals(listOf(LinkKind.VIDEO, LinkKind.SHEET), library().find(id)!!.piece.links.map { it.kind })
    }

    @Test
    fun `deleting an instrument takes everything in it along, also out of setlists`() = runTest {
        val id = add(collection(), "One")
        val setlist = repository.addSetlist("Evening")
        repository.setSetlistPieces(setlist, listOf(id))
        repository.logPractice(id, 60)
        repository.deleteInstrument(library().instruments.single().id)
        assertTrue(library().instruments.isEmpty())
        assertEquals(emptyList<Long>(), library().setlists.single().pieceIds)
    }

    @Test
    fun `setlists keep their order and ignore repetitions`() = runTest {
        val collection = collection()
        val (one, two) = listOf(add(collection, "One"), add(collection, "Two"))
        val evening = repository.addSetlist("Evening")
        val morning = repository.addSetlist("Morning")
        repository.setSetlistPieces(evening, listOf(two, one, two))
        repository.orderSetlists(listOf(morning, evening))
        repository.renameSetlist(evening, "Night")
        assertEquals(
            listOf("Morning" to emptyList(), "Night" to listOf(two, one)),
            library().setlists.map {
                it.name to
                    it.pieceIds
            }
        )
        repository.deleteSetlist(morning)
        assertEquals(1, library().setlists.size)
    }

    @Test
    fun `instruments and collections can be renamed, ordered and removed`() = runTest {
        val piano = repository.addInstrument("Piano", InstrumentStyle.KEYS)
        val drums = repository.addInstrument("Drums", InstrumentStyle.STAVE)
        val (a, b) = listOf(repository.addCollection(piano, "A"), repository.addCollection(piano, "B"))
        repository.orderInstruments(listOf(drums, piano))
        repository.updateInstrument(drums, "Cello", InstrumentStyle.STRINGS)
        repository.orderCollections(listOf(b, a))
        repository.renameCollection(b, "First")
        repository.deleteCollection(a)
        val (cello, second) = library().instruments
        assertEquals("Cello" to InstrumentStyle.STRINGS, cello.name to cello.style)
        assertEquals(listOf("First"), second.collections.map { it.name })
    }

    @Test
    fun `observers see every change`() = runTest {
        val id = add(collection(), "One")
        repository.library.test {
            assertEquals(Status.WISHED, awaitItem().find(id)!!.piece.status)
            repository.setStatus(id, Status.PLAYABLE)
            assertEquals(Status.PLAYABLE, awaitItem().find(id)!!.piece.status)
            val session = repository.logPractice(id, 60)
            assertEquals(now, awaitItem().find(id)!!.piece.lastPractised)
            repository.deleteSession(session)
            assertEquals(null, awaitItem().find(id)!!.piece.lastPractised)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `a backup restores the same library and replaces what was there`() = runTest {
        val collection = collection()
        val one = repository.savePiece(Piece(0, collection, "One", "Artist", "Me", Status.LEARNING, notes = "capo: 3"))
        val two = repository.savePiece(Piece(0, collection, "Two", links = listOf(PieceLink("https://youtu.be/x"))))
        repository.setSetlistPieces(repository.addSetlist("Evening"), listOf(two, one))
        repository.logPractice(one, 300)
        val backup = repository.exportBackup()

        repository.deleteInstrument(library().instruments.single().id)
        repository.addInstrument("Something else", InstrumentStyle.VOICE)
        repository.restoreBackup(Backup.decode(backup.encode()))

        val restored = repository.exportBackup()
        assertEquals(backup.withoutIds(), restored.withoutIds())
        val setlist = library().setlists.single()
        assertEquals(listOf("Two", "One"), library().piecesOf(setlist).map { it.piece.title })
    }

    @Test
    fun `a failing restore leaves everything as it was`() = runTest {
        add(collection(), "One")
        val before = library()
        val broken = repository.exportBackup().copy(setlists = listOf(SavedSetlist("Broken", listOf(99))))
        assertThrows(NoSuchElementException::class.java) {
            kotlinx.coroutines.runBlocking { repository.restoreBackup(broken) }
        }
        assertEquals(before, library())
    }

    private fun Backup.withoutIds() = instruments.map { i ->
        i.copy(collections = i.collections.map { c -> c.copy(pieces = c.pieces.map { it.copy(id = 0) }) })
    }
}
