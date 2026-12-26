package com.lchristmann.dacapo.domain

import com.lchristmann.dacapo.daysAgo
import com.lchristmann.dacapo.libraryOf
import com.lchristmann.dacapo.now
import com.lchristmann.dacapo.piece
import java.time.ZoneId
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TodayTest {
    private fun plan(vararg pieces: Piece) = Today.plan(libraryOf(*pieces), now, ZoneOffset.UTC)

    private fun List<PlacedPiece>.ids() = map { it.piece.id }

    @Test
    fun `suggests the most neglected piece first`() {
        val today = plan(
            piece(1, status = Status.LEARNING, playedAt = arrayOf(daysAgo(1))),
            piece(2, status = Status.LEARNING),
            piece(3, status = Status.LEARNING, playedAt = arrayOf(daysAgo(9)))
        )
        assertEquals(listOf(2L, 3L, 1L), today.learning.ids())
    }

    @Test
    fun `playable pieces fade after a month without practice`() {
        val today = plan(
            piece(1, status = Status.PLAYABLE, playedAt = arrayOf(daysAgo(29))),
            piece(2, status = Status.PLAYABLE, playedAt = arrayOf(daysAgo(31))),
            piece(3, status = Status.PLAYABLE),
            piece(4, status = Status.PLAYABLE).copy(addedAt = daysAgo(3))
        )
        assertEquals(listOf(3L, 2L), today.fading.ids())
    }

    @Test
    fun `wished pieces are never pushed`() {
        assertTrue(plan(piece(1)).suggestions.isEmpty())
    }

    @Test
    fun `learning comes before keeping alive`() {
        val today = plan(piece(1, status = Status.PLAYABLE), piece(2, status = Status.LEARNING))
        assertEquals(listOf(2L, 1L), today.suggestions.ids())
    }

    @Test
    fun `sums up minutes per day from Monday on`() {
        val today = plan(
            piece(1, playedAt = arrayOf(now, daysAgo(2))),
            piece(2, playedAt = arrayOf(now, daysAgo(3)))
        )
        assertEquals(listOf(10, 0, 20, 0, 0, 0, 0), today.week)
    }

    @Test
    fun `a moment of practice still shows`() {
        val played = piece(1).copy(sessions = listOf(PracticeSession(1, 1, now, 0)))
        assertEquals(1, plan(played).week[2])
    }

    @Test
    fun `days follow the local time zone`() {
        // 18:00 on Wednesday in UTC is already Thursday in Auckland.
        val week = Today.plan(libraryOf(piece(1, playedAt = arrayOf(now))), now, ZoneId.of("Pacific/Auckland")).week
        assertEquals(listOf(0, 0, 0, 10, 0, 0, 0), week)
    }
}
