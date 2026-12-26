package com.lchristmann.dacapo.domain

import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

/** Answers "what should I play now?" from nothing but the library and the clock. */
data class Today(
    /** Pieces being learned, the longest neglected first. */
    val learning: List<PlacedPiece>,
    /** Pieces that can be played but have not been for a while. */
    val fading: List<PlacedPiece>,
    /** Minutes practised on each day of the current week, Monday first. */
    val week: List<Int>
) {
    /** What goes on the music stand, in the order "something else" walks through. */
    val suggestions: List<PlacedPiece> get() = learning + fading

    companion object {
        val fadesAfter: Duration = Duration.ofDays(30)

        fun plan(library: Library, now: Instant, zone: ZoneId): Today {
            val byNeglect = library.placed.sortedBy { it.piece.lastPractised ?: Instant.EPOCH }
            return Today(
                learning = byNeglect.filter { it.piece.status == Status.LEARNING },
                fading = byNeglect.filter { it.piece.isFading(now) },
                week = minutesPerDay(library, now.atZone(zone).toLocalDate(), zone)
            )
        }

        private fun Piece.isFading(now: Instant): Boolean =
            status == Status.PLAYABLE && (lastPractised ?: addedAt) < now - fadesAfter

        private fun minutesPerDay(library: Library, today: LocalDate, zone: ZoneId): List<Int> {
            val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            val secondsByDay = library.placed
                .flatMap { it.piece.sessions }
                .groupBy({ it.at.atZone(zone).toLocalDate() }, { it.seconds })
            return List(DayOfWeek.entries.size) { day ->
                val sessions = secondsByDay[monday.plusDays(day.toLong())].orEmpty()
                // Playing something for ten seconds still counts as having played.
                if (sessions.isEmpty()) 0 else (sessions.sum() / 60).toInt().coerceAtLeast(1)
            }
        }
    }
}
