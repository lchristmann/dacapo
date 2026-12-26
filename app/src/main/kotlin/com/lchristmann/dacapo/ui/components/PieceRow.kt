package com.lchristmann.dacapo.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lchristmann.dacapo.domain.InstrumentStyle
import com.lchristmann.dacapo.domain.Piece
import com.lchristmann.dacapo.domain.Status
import com.lchristmann.dacapo.ui.theme.Ivory
import com.lchristmann.dacapo.ui.theme.LocalWorld
import com.lchristmann.dacapo.ui.theme.World
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/** One piece of an instrument's page, built from what that instrument is made of. */
@Composable
fun PieceRow(
    piece: Piece,
    style: InstrumentStyle,
    index: Int,
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    when (style) {
        InstrumentStyle.KEYS -> KeyRow(piece, index, count, onClick, modifier)
        InstrumentStyle.STRINGS -> StringRow(piece, index, onClick, modifier)
        InstrumentStyle.VOICE -> VoiceRow(piece, onClick, modifier)
        InstrumentStyle.STAVE -> StaveRow(piece, index, onClick, modifier)
    }
}

@Composable
private fun Titles(piece: Piece, ink: Color, muted: Color, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(
            piece.title,
            style = MaterialTheme.typography.titleMedium,
            color = ink,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (piece.artist.isNotEmpty()) {
            Text(
                piece.artist,
                style = MaterialTheme.typography.bodySmall,
                color = muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** No black key between E and F, nor between B and C. */
internal fun hasBlackKeyBelow(index: Int): Boolean = index % 7 !in setOf(2, 6)

/** A keyboard seen from the side of the player's left hand: every piece is a white key. */
@Composable
private fun KeyRow(piece: Piece, index: Int, count: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .drawBehind {
                drawWhiteKey(pressed)
                if (index > 0 && hasBlackKeyBelow(index - 1)) drawBlackKeyHalf(top = true)
                if (index < count - 1 && hasBlackKeyBelow(index)) drawBlackKeyHalf(top = false)
                drawRect(Ivory.felt, size = Size(5.dp.toPx(), size.height))
            }
            .clickable(interaction, indication = null, onClick = onClick)
            .padding(start = 116.dp, end = 32.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Titles(piece, Ivory.ink, Ivory.muted, Modifier.weight(1f))
        Spacer(Modifier.width(12.dp))
        StatusNote(piece.status, if (piece.status == Status.WISHED) Ivory.muted else Ivory.felt)
    }
}

private fun DrawScope.drawWhiteKey(pressed: Boolean) {
    val width = size.width - (if (pressed) 18 else 12).dp.toPx()
    val radius = CornerRadius(7.dp.toPx())
    val key = Path().apply {
        addRoundRect(
            RoundRect(
                Rect(Offset.Zero, Size(width, size.height - 1.dp.toPx())),
                topRight = radius,
                bottomRight = radius
            )
        )
    }
    drawPath(key, if (pressed) Ivory.pressed else Ivory.key)
    drawLine(Ivory.seam, Offset(0f, size.height - 1f), Offset(width - radius.x, size.height - 1f), 1.dp.toPx())
}

private fun DrawScope.drawBlackKeyHalf(top: Boolean) {
    val length = 96.dp.toPx()
    val half = 20.dp.toPx()
    val radius = CornerRadius(5.dp.toPx())
    val y = if (top) 0f else size.height - half
    val rect = Rect(Offset(0f, y), Size(length, half))
    val key = Path().apply {
        addRoundRect(
            RoundRect(
                rect,
                topRight = if (top) CornerRadius.Zero else radius,
                bottomRight = if (top) radius else CornerRadius.Zero
            )
        )
    }
    drawPath(key, Color(0xFF17171A))
    // The lit upper edge gives the key its height; it lies on the half that starts the key.
    if (!top) {
        drawLine(
            Color(0xFF4A4A52),
            Offset(8.dp.toPx(), y + 4.dp.toPx()),
            Offset(length - 9.dp.toPx(), y + 4.dp.toPx()),
            1.5.dp.toPx(),
            StrokeCap.Round
        )
    }
}

/** Every piece is a string, thick ones first. The finger moves up the neck as the piece gets there. */
@Composable
private fun StringRow(piece: Piece, index: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val world = LocalWorld.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val swing = remember { Animatable(0f) }
    LaunchedEffect(pressed) {
        if (pressed) {
            swing.snapTo(1f)
            swing.animateTo(0f, tween(900, easing = LinearEasing))
        }
    }
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 84.dp)
            .drawBehind {
                drawFrets(world)
                drawString(index, swing.value)
                drawFinger(piece.status, world)
            }
            .clickable(interaction, indication = null, onClick = onClick)
            .padding(start = 24.dp, end = 24.dp, top = 14.dp, bottom = 34.dp)
    ) {
        Titles(piece, world.ink, world.muted, Modifier.weight(1f))
    }
}

private val fretPositions = listOf(0.06f, 0.37f, 0.66f, 0.93f)

private fun DrawScope.stringY() = size.height - 18.dp.toPx()

/** Only a band of the neck around the string: whole frets would run through the titles. */
private fun DrawScope.drawFrets(world: World) {
    val reach = 13.dp.toPx()
    fretPositions.forEachIndexed { index, x ->
        val width = (if (index == 0) 5 else 2).dp.toPx()
        drawLine(
            world.line,
            Offset(size.width * x, stringY() - reach),
            Offset(size.width * x, stringY() + reach),
            width,
            StrokeCap.Round
        )
    }
}

private fun DrawScope.drawString(index: Int, swing: Float) {
    val thickness = (4.2f - 0.6f * (index % 6)).dp.toPx()
    val bronze = Brush.verticalGradient(
        listOf(Color(0xFFF3D9A4), Color(0xFFB07A3C)),
        startY = stringY() - thickness,
        endY = stringY() + thickness
    )
    if (swing == 0f) {
        drawLine(bronze, Offset(0f, stringY()), Offset(size.width, stringY()), thickness)
        return
    }
    val amplitude = 7.dp.toPx() * swing * swing * sin(swing * 42f)
    val path = Path().apply {
        moveTo(0f, stringY())
        for (step in 1..40) {
            val x = step / 40f
            lineTo(size.width * x, stringY() + amplitude * sin(x * PI.toFloat()))
        }
    }
    drawPath(path, bronze, style = Stroke(thickness))
}

private fun DrawScope.drawFinger(status: Status, world: World) {
    val fret = status.ordinal
    val center = Offset(size.width * (fretPositions[fret] + fretPositions[fret + 1]) / 2, stringY())
    if (status == Status.WISHED) {
        drawCircle(world.background, 8.dp.toPx(), center)
        drawCircle(world.muted, 8.dp.toPx(), center, style = Stroke(2.dp.toPx()))
    } else {
        drawCircle(world.background, 12.dp.toPx(), center)
        drawCircle(if (status == Status.PLAYABLE) world.accent else world.ink, 9.5.dp.toPx(), center)
    }
}

/** The recording of a piece: as much of it is lit as can already be sung. Each piece has a wave of its own. */
@Composable
private fun VoiceRow(piece: Piece, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val world = LocalWorld.current
    val bars = remember(piece.id) {
        val random = Random(piece.id)
        List(44) { (0.35f + 0.65f * random.nextFloat()) * sin(PI.toFloat() * (it + 1.5f) / 46f) }
    }
    Column(
        modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 24.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Titles(piece, world.ink, world.muted)
        Spacer(
            Modifier.fillMaxWidth().height(30.dp).drawBehind {
                val lit = piece.status.ordinal * bars.size / 2
                val step = size.width / bars.size
                bars.forEachIndexed { index, bar ->
                    val x = step * (index + 0.5f)
                    val half = (size.height / 2 * bar).coerceAtLeast(1.5.dp.toPx())
                    drawLine(
                        if (index < lit) world.accent else world.line,
                        Offset(x, size.height / 2 - half),
                        Offset(x, size.height / 2 + half),
                        3.dp.toPx(),
                        StrokeCap.Round
                    )
                }
            }
        )
    }
}

private val melody = listOf(2, 4, 3, 5, 1, 3, 0, 2)

/** For every other instrument: the note of a piece on a stave. */
@Composable
private fun StaveRow(piece: Piece, index: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val world = LocalWorld.current
    val color = if (piece.status == Status.PLAYABLE) world.accent else world.ink
    Row(
        modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .drawBehind {
                repeat(5) {
                    val y = size.height / 2 + (it - 2) * 8.dp.toPx()
                    drawLine(world.line, Offset(24.dp.toPx(), y), Offset(88.dp.toPx(), y), 1.dp.toPx())
                }
            }
            .heightIn(min = 76.dp)
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val lift = (melody[index % melody.size] - 2) * 4
        StatusNote(piece.status, color, Modifier.padding(start = 16.dp, bottom = (20 + lift).dp), size = 30.dp)
        Spacer(Modifier.width(34.dp))
        Titles(piece, world.ink, world.muted, Modifier.weight(1f))
    }
}
