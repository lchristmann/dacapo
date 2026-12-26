package com.lchristmann.dacapo.ui

import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.navigation3.runtime.NavKey
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.lchristmann.dacapo.domain.InstrumentStyle
import com.lchristmann.dacapo.domain.Library
import com.lchristmann.dacapo.domain.LinkKind
import com.lchristmann.dacapo.domain.Piece
import com.lchristmann.dacapo.domain.Status
import com.lchristmann.dacapo.inMemoryDatabase
import com.lchristmann.dacapo.repositoryOn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** The whole app on the real database, used the way a person would. Only the activity around it is missing. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h2000dp")
class AppJourneyTest {
    @get:Rule
    val compose = createComposeRule()

    private val database = inMemoryDatabase()
    private val repository = repositoryOn(database)
    private val viewModel by lazy { LibraryViewModel(repository, CoroutineScope(Dispatchers.Main.immediate)) }
    private var left = false

    @After
    fun close() = database.close()

    private fun start(key: NavKey = HomeKey, prepare: suspend () -> Unit = {}) {
        runBlocking { prepare() }
        val backup = BackupViewModel(repository)
        compose.setContent { DacapoNavigation(viewModel, backup, key, onLeave = { left = true }) }
        waitFor { true }
    }

    private suspend fun samplePieces() {
        val guitar = repository.addInstrument("Guitar", InstrumentStyle.STRINGS)
        val collection = repository.addCollection(guitar, "Campfire")
        repository.savePiece(
            Piece(
                0,
                collection,
                "Shadow of the Day",
                "Linkin Park",
                status = Status.LEARNING,
                notes = "capo: 4\nverse: Em, C"
            )
        )
        repository.savePiece(Piece(0, collection, "Misty Mountains", status = Status.WISHED))
    }

    private fun library(): Library = runBlocking { repository.library.first() }

    private fun find(title: String) = library().placed.first { it.piece.title == title }.piece

    /**
     * Waits for the database to fulfil [condition] and for the screen to have received that very state. Robolectric's
     * main looper only moves when told to, and what the database answers arrives through it.
     */
    private fun waitFor(condition: () -> Boolean) {
        compose.waitUntil(TIMEOUT) {
            shadowOf(Looper.getMainLooper()).idle()
            condition() && viewModel.library.value == library()
        }
        compose.waitForIdle()
    }

    private fun tap(text: String) = compose.onAllNodesWithText(text).onFirst().performClick()

    private fun tapIcon(label: String) = compose.onNodeWithContentDescription(label).performClick()

    private fun type(field: String, text: String) =
        compose.onNode(hasSetTextAction() and hasText(field)).performTextInput(text)

    @Test
    fun `from an empty app to the first piece`() {
        start()
        tap("Add an instrument")
        compose.onNodeWithText("Create").assertIsNotEnabled()
        type("Name", "Klavier")
        compose.onNodeWithText("Keys").assertIsSelected()
        tap("Create")
        waitFor { library().instruments.any { it.collections.isNotEmpty() } }
        compose.onNodeWithText("Nothing here yet").assertIsDisplayed()

        tapIcon("Add a piece")
        type("Title", "Riverside")
        type("Artist or composer", "Agnes Obel")
        tap("Add a link")
        type("Link", "youtu.be/x")
        tap("Save")
        waitFor { library().placed.isNotEmpty() }
        compose.onNodeWithText("Riverside").assertIsDisplayed()
        assertEquals(LinkKind.VIDEO, find("Riverside").links.single().kind)
    }

    @Test
    fun `practising the suggestion of the day`() {
        start { samplePieces() }
        tap("Practise")
        compose.onNodeWithText("Capo 4").assertIsDisplayed()
        tap("Can play it")
        waitFor { find("Shadow of the Day").status == Status.PLAYABLE }
        tap("Done")
        compose.waitForIdle()
        compose.onNodeWithText("Nothing is waiting for you").assertIsDisplayed()
    }

    @Test
    fun `practising leaves no trace`() {
        start { samplePieces() }
        val before = library()
        tap("Practise")
        tap("Done")
        compose.waitForIdle()
        tap("Practise")
        tapIcon("Close")
        compose.waitForIdle()
        assertEquals(before, library())
    }

    @Test
    fun `skipping the suggestion walks through what is being learned`() {
        start {
            samplePieces()
            repository.setStatus(find("Misty Mountains").id, Status.LEARNING)
        }
        tap("Something else")
        compose.waitForIdle()
        tap("Practise")
        compose.waitForIdle()
        compose.onNodeWithText("Capo 4").assertDoesNotExist()
        compose.onNodeWithText("Misty Mountains").assertIsDisplayed()
    }

    @Test
    fun `finding, changing and deleting a piece`() {
        start { samplePieces() }
        tapIcon("Search")
        type("Title, artist, chord, anything", "mist")
        tap("Misty Mountains")
        tapIcon("Edit")
        type("Arranged by", "Me")
        tap("Save")
        waitFor { find("Misty Mountains").arranger == "Me" }
        compose.onNodeWithText("arr. Me").assertIsDisplayed()

        tapIcon("Edit")
        tapIcon("Delete piece")
        tap("Delete")
        waitFor { library().placed.size == 1 }
        compose.onNodeWithText("Nothing sounds like that").assertIsDisplayed()
    }

    @Test
    fun `leaving a changed form asks first`() {
        start { samplePieces() }
        tap("Instruments")
        tap("Misty Mountains")
        tapIcon("Edit")
        type("Arranged by", "Me")
        tapIcon("Back")
        compose.onNodeWithText("Discard your changes?").assertIsDisplayed()
        tap("Discard")
        compose.waitForIdle()
        assertEquals("", find("Misty Mountains").arranger)
    }

    @Test
    fun `building a setlist`() {
        start { samplePieces() }
        tap("Setlists")
        type("New setlist", "Campfire night")
        tapIcon("Add")
        waitFor { library().setlists.isNotEmpty() }
        tap("Campfire night")
        tap("Choose pieces")
        compose.waitForIdle()
        tap("Shadow of the Day")
        waitFor { library().setlists.single().pieceIds.size == 1 }
        compose.onAllNodesWithText("Misty Mountains").onFirst().performClick()
        waitFor { library().setlists.single().pieceIds.size == 2 }
        val programme = library().run { piecesOf(setlists.single()) }.map { it.piece.title }
        assertEquals(listOf("Shadow of the Day", "Misty Mountains"), programme)
    }

    @Test
    fun `playing several pieces in a row`() {
        start(PracticeKey(listOf(1, 2))) { samplePieces() }
        compose.onNodeWithText("1 of 2").assertIsDisplayed()
        tap("Next: Misty Mountains")
        compose.waitForIdle()
        compose.onNodeWithText("2 of 2").assertIsDisplayed()
        tap("Done")
        compose.waitForIdle()
        assertTrue(left)
    }

    @Test
    fun `a shared link can be attached to a piece`() {
        start(ShareKey("https://youtu.be/x", "A video")) { samplePieces() }
        compose.onNodeWithText("Video · youtu.be").assertIsDisplayed()
        tap("Misty Mountains")
        waitFor { find("Misty Mountains").links.isNotEmpty() }
        assertTrue(left)
    }

    @Test
    fun `a shared link can become a new piece`() {
        start(ShareKey("https://youtu.be/x", "A video")) { samplePieces() }
        tap("New piece")
        compose.waitForIdle()
        tap("Save")
        waitFor { library().placed.size == 3 }
        assertEquals(LinkKind.VIDEO, find("A video").links.single().kind)
        assertTrue(left)
    }

    @Test
    fun `organising an instrument`() {
        start { samplePieces() }
        tap("Instruments")
        tapIcon("Edit instrument")
        compose.waitForIdle()
        tap("Voice")
        waitFor { library().instruments.single().style == InstrumentStyle.VOICE }
        compose.onNode(hasText("New collection") and hasClickAction()).performScrollTo().performClick()
        waitFor { library().instruments.single().collections.size == 2 }
        compose.onNodeWithText("Delete instrument").performScrollTo().performClick()
        tap("Delete")
        waitFor { library().instruments.isEmpty() }
    }

    @Test
    fun `every style shows its pieces`() {
        start {
            InstrumentStyle.entries.forEach { style ->
                val collection = repository.addCollection(repository.addInstrument(style.name, style), "All")
                Status.entries.forEach { repository.savePiece(Piece(0, collection, "$style $it", status = it)) }
            }
        }
        tap("Instruments")
        InstrumentStyle.entries.forEach { style ->
            tap(style.name)
            compose.waitForIdle()
            Status.entries.forEach { compose.onNodeWithText("$style $it").assertIsDisplayed() }
        }
    }

    @Test
    fun `settings show the instruments and the way to a backup`() {
        start { samplePieces() }
        tapIcon("Settings")
        compose.onNodeWithText("Guitar").assertIsDisplayed()
        compose.onNodeWithText("Save a backup").assertIsDisplayed()
        compose.onNodeWithText("Restore a backup").assertIsDisplayed()
    }

    private companion object {
        const val TIMEOUT = 10_000L
    }
}
