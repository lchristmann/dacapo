package com.lchristmann.dacapo

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.lchristmann.dacapo.data.DacapoDatabase
import com.lchristmann.dacapo.data.LibraryRepository
import com.lchristmann.dacapo.domain.Instrument
import com.lchristmann.dacapo.domain.InstrumentStyle
import com.lchristmann.dacapo.domain.Library
import com.lchristmann.dacapo.domain.Piece
import com.lchristmann.dacapo.domain.PieceCollection
import com.lchristmann.dacapo.domain.PracticeSession
import com.lchristmann.dacapo.domain.Status
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit

/** A Wednesday. */
val now: Instant = Instant.parse("2026-12-23T18:00:00Z")
val clock: Clock = Clock.fixed(now, ZoneOffset.UTC)

fun daysAgo(days: Long): Instant = now.minus(days, ChronoUnit.DAYS)

fun piece(id: Long, title: String = "Piece $id", status: Status = Status.WISHED, vararg playedAt: Instant) = Piece(
    id = id,
    collectionId = 1,
    title = title,
    status = status,
    addedAt = daysAgo(100),
    sessions = playedAt.sortedDescending().map { PracticeSession(0, id, it, 600) }
)

fun libraryOf(vararg pieces: Piece) = Library(
    listOf(Instrument(1, "Piano", InstrumentStyle.KEYS, listOf(PieceCollection(1, "Classical", pieces.toList()))))
)

fun inMemoryDatabase(): DacapoDatabase {
    val context = ApplicationProvider.getApplicationContext<Context>()
    return Room.inMemoryDatabaseBuilder(context, DacapoDatabase::class.java).allowMainThreadQueries().build()
}

fun repositoryOn(database: DacapoDatabase) = LibraryRepository(database, clock)
