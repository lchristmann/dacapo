package com.lchristmann.dacapo.ui

import androidx.compose.ui.graphics.Color
import com.lchristmann.dacapo.ui.components.hasBlackKeyBelow
import com.lchristmann.dacapo.ui.piece.linked
import org.junit.Assert.assertEquals
import org.junit.Test

class FormattingTest {
    @Test
    fun `the keyboard follows the pattern of a real one`() {
        assertEquals(
            listOf(true, true, false, true, true, true, false, true, true, false),
            List(10, ::hasBlackKeyBelow)
        )
    }

    @Test
    fun `addresses in notes shrink to their host`() {
        val text = linked("Tabs (https://tabs.ultimate-guitar.com/tab/x) and more", Color.Red)
        assertEquals("Tabs (tabs.ultimate-guitar.com) and more", text.text)
        assertEquals(1, text.getLinkAnnotations(0, text.length).size)
    }
}
