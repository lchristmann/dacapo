package com.lchristmann.dacapo.ui.theme

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.lchristmann.dacapo.R
import com.lchristmann.dacapo.domain.InstrumentStyle

val Serif = FontFamily(
    Font(R.font.instrument_serif),
    Font(R.font.instrument_serif_italic, style = FontStyle.Italic)
)

private val Sans = FontFamily(
    listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold).map {
        Font(R.font.instrument_sans, it, variationSettings = FontVariation.Settings(FontVariation.weight(it.weight)))
    }
)

private fun serif(size: Int, line: Int) = TextStyle(fontFamily = Serif, fontSize = size.sp, lineHeight = line.sp)

private fun sans(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) =
    TextStyle(fontFamily = Sans, fontSize = size.sp, lineHeight = line.sp, fontWeight = weight)

private val DacapoTypography = Typography(
    displayLarge = serif(52, 54),
    displayMedium = serif(42, 44),
    displaySmall = serif(34, 38),
    headlineLarge = serif(30, 34),
    headlineMedium = serif(26, 30),
    headlineSmall = serif(23, 28),
    titleLarge = serif(23, 28),
    titleMedium = sans(17, 22, FontWeight.Medium),
    titleSmall = sans(15, 20, FontWeight.Medium),
    bodyLarge = sans(16, 24),
    bodyMedium = sans(14, 20),
    bodySmall = sans(13, 18),
    labelLarge = sans(15, 20, FontWeight.SemiBold),
    labelMedium = sans(13, 18, FontWeight.Medium),
    labelSmall = sans(12, 16, FontWeight.Medium)
)

/** Applies the [World] of an instrument, or paper when there is none. Nest it to show one world within another. */
@Composable
fun DacapoTheme(style: InstrumentStyle? = null, content: @Composable () -> Unit) {
    val world = worldOf(style, isSystemInDarkTheme())
    val base = if (world.isLight) lightColorScheme() else darkColorScheme()
    val colors = base.copy(
        primary = world.accent,
        onPrimary = world.onAccent,
        primaryContainer = world.accent,
        onPrimaryContainer = world.onAccent,
        secondaryContainer = world.accent,
        onSecondaryContainer = world.onAccent,
        background = world.background,
        onBackground = world.ink,
        surface = world.background,
        onSurface = world.ink,
        onSurfaceVariant = world.muted,
        surfaceContainerLowest = world.surface,
        surfaceContainerLow = world.surface,
        surfaceContainer = world.surface,
        surfaceContainerHigh = world.surface,
        surfaceContainerHighest = world.surface,
        outline = world.muted,
        outlineVariant = world.line
    )
    MaterialTheme(colorScheme = colors, typography = DacapoTypography) {
        CompositionLocalProvider(LocalWorld provides world, LocalContentColor provides world.ink, content = content)
    }
}

/** A full screen in one world, with system bar icons that stay readable on it. */
@Composable
fun WorldScreen(style: InstrumentStyle?, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    DacapoTheme(style) {
        val world = LocalWorld.current
        SystemBarIcons(dark = world.isLight)
        Box(modifier.fillMaxSize().background(world.background), content = content)
    }
}

@Composable
fun SystemBarIcons(dark: Boolean) {
    val view = LocalView.current
    val window = (view.context as? Activity)?.window ?: return
    SideEffect {
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = dark
            isAppearanceLightNavigationBars = dark
        }
    }
}
