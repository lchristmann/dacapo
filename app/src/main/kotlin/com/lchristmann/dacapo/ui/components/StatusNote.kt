package com.lchristmann.dacapo.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lchristmann.dacapo.R
import com.lchristmann.dacapo.domain.Difficulty
import com.lchristmann.dacapo.domain.LinkKind
import com.lchristmann.dacapo.domain.Status

val Status.label: Int
    get() = when (this) {
        Status.WISHED -> R.string.status_wished
        Status.LEARNING -> R.string.status_learning
        Status.PLAYABLE -> R.string.status_playable
    }

val Difficulty.label: Int
    get() = when (this) {
        Difficulty.EASY -> R.string.difficulty_easy
        Difficulty.MEDIUM -> R.string.difficulty_medium
        Difficulty.HARD -> R.string.difficulty_hard
    }

val LinkKind.label: Int
    get() = when (this) {
        LinkKind.SHEET -> R.string.link_sheet
        LinkKind.TABS -> R.string.link_tabs
        LinkKind.LYRICS -> R.string.link_lyrics
        LinkKind.VIDEO -> R.string.link_video
        LinkKind.OTHER -> R.string.link_other
    }

/**
 * How far a piece has come, as a note that fills up: whole note (wished), half note (learning), quarter note
 * (playable). The same sign everywhere in the app.
 */
@Composable
fun StatusNote(status: Status, color: Color, modifier: Modifier = Modifier, size: Dp = 26.dp) {
    val label = stringResource(status.label)
    Canvas(modifier.size(size).semantics { contentDescription = label }) { drawStatusNote(status, color) }
}

fun DrawScope.drawStatusNote(status: Status, color: Color) {
    val head = Size(size.width * 0.50f, size.height * 0.34f)
    val center = Offset(size.width * 0.44f, size.height * 0.76f)
    val stroke = size.width * 0.085f
    rotate(-22f, center) {
        val topLeft = Offset(center.x - head.width / 2, center.y - head.height / 2)
        if (status == Status.PLAYABLE) {
            drawOval(color, topLeft, head)
        } else {
            drawOval(color, topLeft, head, style = Stroke(stroke))
        }
    }
    if (status != Status.WISHED) {
        val x = center.x + head.width * 0.46f
        drawLine(
            color,
            Offset(x, center.y - head.height * 0.2f),
            Offset(x, size.height * 0.08f),
            stroke,
            StrokeCap.Round
        )
    }
}
