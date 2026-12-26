package com.lchristmann.dacapo.ui

import androidx.compose.ui.graphics.Color
import com.lchristmann.dacapo.ui.components.daysBetween
import com.lchristmann.dacapo.ui.components.hasBlackKeyBelow
import com.lchristmann.dacapo.ui.piece.linked
import com.lchristmann.dacapo.ui.practice.formatDuration
import com.lchristmann.dacapo.ui.today.stavePosition
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Test

class FormattingTest {
    @Test
    fun `durations grow an hour digit when they need it`() {
        assertEquals("0:00", formatDuration(0))
        assertEquals("12:05", formatDuration(725))
        assertEquals("1:01:01", formatDuration(3661))
    }

    @Test
    fun `last night was yesterday`() {
        val night = Instant.parse("2026-12-22T23:50:00Z")
        assertEquals(1, daysBetween(night, LocalDate.of(2026, 12, 23), ZoneOffset.UTC))
        assertEquals(0, daysBetween(night, LocalDate.of(2026, 12, 22), ZoneOffset.UTC))
    }

    @Test
    fun `the keyboard follows the pattern of a real one`() {
        assertEquals(
            listOf(true, true, false, true, true, true, false, true, true, false),
            List(10, ::hasBlackKeyBelow)
        )
    }

    @Test
    fun `more practice sits higher on the stave`() {
        val positions = listOf(1, 5, 10, 15, 20, 30, 45, 60, 90, 300).map(::stavePosition)
        assertEquals(listOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 8), positions)
    }

    @Test
    fun `addresses in notes shrink to their host`() {
        val text = linked("Tabs (https://tabs.ultimate-guitar.com/tab/x) and more", Color.Red)
        assertEquals("Tabs (tabs.ultimate-guitar.com) and more", text.text)
        assertEquals(1, text.getLinkAnnotations(0, text.length).size)
    }
}
