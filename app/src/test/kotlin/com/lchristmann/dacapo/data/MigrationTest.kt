package com.lchristmann.dacapo.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.lchristmann.dacapo.domain.Difficulty
import com.lchristmann.dacapo.domain.LinkKind
import com.lchristmann.dacapo.domain.Piece
import com.lchristmann.dacapo.domain.PieceLink
import com.lchristmann.dacapo.domain.Status
import com.lchristmann.dacapo.repositoryOn
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/** Builds a database exactly as an older version of the app left it on the phone, and opens it with the current one. */
@RunWith(AndroidJUnit4::class)
class MigrationTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    private fun JSONArray.objects() = List(length(), ::getJSONObject)

    private fun createOldDatabase(version: Int, fill: SQLiteDatabase.() -> Unit) {
        val file = File("schemas/${DacapoDatabase::class.java.name}/$version.json")
        val schema = JSONObject(file.readText()).getJSONObject("database")
        context.getDatabasePath(NAME).parentFile?.mkdirs()
        context.openOrCreateDatabase(NAME, Context.MODE_PRIVATE, null).use { db ->
            schema.getJSONArray("entities").objects().forEach { entity ->
                val creates = listOf(entity) + (entity.optJSONArray("indices")?.objects().orEmpty())
                creates.forEach {
                    db.execSQL(it.getString("createSql").replace("\${TABLE_NAME}", entity.getString("tableName")))
                }
            }
            val setup = schema.getJSONArray("setupQueries")
            repeat(setup.length()) { db.execSQL(setup.getString(it)) }
            db.fill()
            db.version = version
        }
    }

    @Test
    fun `updating from 1_0 forgets the practice log and dates, and nothing else`() = runTest {
        createOldDatabase(1) {
            execSQL("INSERT INTO instruments VALUES (1, 'Guitar', 'STRINGS', 0)")
            execSQL("INSERT INTO collections VALUES (5, 1, 'Campfire', 0)")
            execSQL(
                "INSERT INTO pieces (id, collectionId, title, artist, arranger, status, difficulty, notes, position, " +
                    "addedAt) VALUES (7, 5, 'One', 'Artist', 'Me', 'LEARNING', 'HARD', 'capo: 4', 0, 1767000000000)"
            )
            execSQL("INSERT INTO links VALUES (1, 7, 'https://youtu.be/x', 'VIDEO', 0)")
            execSQL("INSERT INTO practice_sessions VALUES (1, 7, 1767000000000, 600)")
            execSQL("INSERT INTO setlists VALUES (3, 'Evening', 0)")
            execSQL("INSERT INTO setlist_pieces VALUES (3, 7, 0)")
        }
        val database = Room.databaseBuilder(context, DacapoDatabase::class.java, NAME).allowMainThreadQueries().build()
        try {
            val library = repositoryOn(database).library.first()
            val links = listOf(PieceLink("https://youtu.be/x", LinkKind.VIDEO))
            val expected = Piece(7, 5, "One", "Artist", "Me", Status.LEARNING, Difficulty.HARD, "capo: 4", links)
            assertEquals(listOf(expected), library.placed.map { it.piece })
            assertEquals("Campfire", library.placed.single().collection.name)
            assertEquals(listOf(7L), library.setlists.single().pieceIds)
            val leftovers = "SELECT name FROM sqlite_master WHERE sql LIKE '%practice%' OR sql LIKE '%addedAt%'"
            database.openHelper.readableDatabase.query(leftovers).use { assertEquals(0, it.count) }
        } finally {
            database.close()
        }
    }

    private companion object {
        const val NAME = "migration-test.db"
    }
}
