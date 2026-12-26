package com.lchristmann.dacapo.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.lchristmann.dacapo.domain.InstrumentStyle

/**
 * The colours of a place in the app. Instruments are physical things, so their worlds look the same day and night:
 * lacquer and ivory, rosewood and bronze, dusk and breath. Only paper follows the system's light or dark setting.
 */
@Immutable
data class World(
    val background: Color,
    val surface: Color,
    val ink: Color,
    val muted: Color,
    val accent: Color,
    val onAccent: Color,
    val line: Color,
    val isLight: Boolean = false
)

val LocalWorld = staticCompositionLocalOf<World> { error("No World provided, wrap the content in DacapoTheme") }

val Paper = World(
    background = Color(0xFFF5F7F6),
    surface = Color(0xFFFFFFFF),
    ink = Color(0xFF15181D),
    muted = Color(0xFF5B616A),
    accent = Color(0xFF2B45C8),
    onAccent = Color(0xFFFFFFFF),
    line = Color(0xFFC5CACF),
    isLight = true
)

val PaperAtNight = World(
    background = Color(0xFF14161A),
    surface = Color(0xFF1F2227),
    ink = Color(0xFFECEEF1),
    muted = Color(0xFFA3A9B2),
    accent = Color(0xFF9AABFF),
    onAccent = Color(0xFF0D1440),
    line = Color(0xFF3B4048)
)

/** Black lacquer, ivory, and the red felt that lies behind the keys. */
private val Lacquer = World(
    background = Color(0xFF101013),
    surface = Color(0xFF1D1D22),
    ink = Color(0xFFF4F1E8),
    muted = Color(0xFFAAA69B),
    accent = Color(0xFFE25A6C),
    onAccent = Color(0xFF1C0509),
    line = Color(0xFF37373F)
)

/** A rosewood fretboard with bronze strings. */
private val Rosewood = World(
    background = Color(0xFF2A1812),
    surface = Color(0xFF3B251B),
    ink = Color(0xFFF8EBD6),
    muted = Color(0xFFCBB193),
    accent = Color(0xFFE9AC52),
    onAccent = Color(0xFF2A1812),
    line = Color(0xFF6E4E3B)
)

/** Evening air, and the warmth of a voice in it. */
private val Breath = World(
    background = Color(0xFF0B2A32),
    surface = Color(0xFF143944),
    ink = Color(0xFFE9F6F4),
    muted = Color(0xFF9DC2C3),
    accent = Color(0xFFFF9678),
    onAccent = Color(0xFF2B0F07),
    line = Color(0xFF2B5560)
)

fun worldOf(style: InstrumentStyle?, dark: Boolean): World = when (style) {
    InstrumentStyle.KEYS -> Lacquer
    InstrumentStyle.STRINGS -> Rosewood
    InstrumentStyle.VOICE -> Breath
    InstrumentStyle.STAVE, null -> if (dark) PaperAtNight else Paper
}

object Ivory {
    val key = Color(0xFFF4F1E8)
    val pressed = Color(0xFFE2DDCE)
    val seam = Color(0xFFB9B4A5)
    val ink = Color(0xFF17171A)
    val muted = Color(0xFF625E55)
    val felt = Color(0xFFB02A3E)
}
