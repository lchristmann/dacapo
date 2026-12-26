package com.lchristmann.dacapo.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.lchristmann.dacapo.domain.Chord
import com.lchristmann.dacapo.domain.GuitarShape
import com.lchristmann.dacapo.domain.InstrumentStyle
import com.lchristmann.dacapo.ui.theme.Ivory
import com.lchristmann.dacapo.ui.theme.LocalWorld
import com.lchristmann.dacapo.ui.theme.World

/** A chord the way the instrument at hand needs it: as a grip on strings, otherwise as keys. */
@Composable
fun ChordDiagram(chord: Chord, style: InstrumentStyle, modifier: Modifier = Modifier) {
    val world = LocalWorld.current
    val shape = if (style == InstrumentStyle.STRINGS) GuitarShape.of(chord) else null
    Column(modifier, Arrangement.spacedBy(6.dp), Alignment.CenterHorizontally) {
        Text(chord.name, style = MaterialTheme.typography.headlineSmall)
        when {
            shape != null -> {
                Canvas(Modifier.size(62.dp, 72.dp)) { drawGrip(shape, world) }
                if (shape.baseFret > 1) {
                    Text("${shape.baseFret}fr", style = MaterialTheme.typography.labelSmall, color = world.muted)
                }
            }

            style != InstrumentStyle.STRINGS -> Canvas(Modifier.size(98.dp, 56.dp)) { drawKeys(chord, world) }
        }
    }
}

private fun DrawScope.drawGrip(shape: GuitarShape, world: World) {
    val top = 12.dp.toPx()
    val side = 6.dp.toPx()
    val stringGap = (size.width - 2 * side) / 5
    val fretGap = (size.height - top) / GuitarShape.DIAGRAM_FRETS
    for (fret in 0..GuitarShape.DIAGRAM_FRETS) {
        val nut = fret == 0 && shape.baseFret == 1
        val y = top + fret * fretGap
        val width = (if (nut) 3 else 1).dp.toPx()
        drawLine(if (nut) world.ink else world.muted, Offset(side, y), Offset(size.width - side, y), width)
    }
    shape.frets.forEachIndexed { string, fret ->
        val x = side + string * stringGap
        drawLine(world.muted, Offset(x, top), Offset(x, size.height), 1.dp.toPx())
        when (fret) {
            GuitarShape.MUTED -> drawCross(Offset(x, top / 2 - 1.dp.toPx()), world.muted)

            0 -> drawCircle(world.ink, 2.8.dp.toPx(), Offset(x, top / 2 - 1.dp.toPx()), style = Stroke(1.2.dp.toPx()))

            else -> drawCircle(
                world.accent,
                4.8.dp.toPx(),
                Offset(x, top + (fret - shape.baseFret + 0.5f) * fretGap)
            )
        }
    }
}

private fun DrawScope.drawCross(center: Offset, color: Color) {
    val arm = 2.6.dp.toPx()
    drawLine(color, center - Offset(arm, arm), center + Offset(arm, arm), 1.2.dp.toPx(), StrokeCap.Round)
    drawLine(color, center + Offset(-arm, arm), center + Offset(arm, -arm), 1.2.dp.toPx(), StrokeCap.Round)
}

private val whiteKeys = listOf(0, 2, 4, 5, 7, 9, 11)

/** One octave from C, with the notes of the chord held down. */
private fun DrawScope.drawKeys(chord: Chord, world: World) {
    val held = chord.tones + setOfNotNull(chord.bass)
    val width = size.width / whiteKeys.size
    val corner = CornerRadius(3.dp.toPx())
    whiteKeys.forEachIndexed { index, pitch ->
        val gap = 1.dp.toPx()
        drawRoundRect(
            if (pitch in held) world.accent else Ivory.key,
            Offset(index * width + gap / 2, 0f),
            Size(width - gap, size.height),
            corner
        )
    }
    whiteKeys.forEachIndexed { index, pitch ->
        if (!hasBlackKeyBelow(index)) return@forEachIndexed
        val x = (index + 1) * width - width * 0.31f
        val black = Size(width * 0.62f, size.height * 0.6f)
        drawRoundRect(Color(0xFF17171A), Offset(x, 0f), black, corner)
        if (pitch + 1 in held) {
            drawRoundRect(
                world.accent,
                Offset(x + 1.5.dp.toPx(), 0f),
                Size(black.width - 3.dp.toPx(), black.height - 1.5.dp.toPx()),
                corner
            )
        }
    }
}
