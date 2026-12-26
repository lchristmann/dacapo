package com.lchristmann.dacapo.ui.piece

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import com.lchristmann.dacapo.R
import com.lchristmann.dacapo.domain.InstrumentStyle
import com.lchristmann.dacapo.domain.NoteLine
import com.lchristmann.dacapo.domain.NoteSheet
import com.lchristmann.dacapo.domain.hostOf
import com.lchristmann.dacapo.ui.components.ChordDiagram
import com.lchristmann.dacapo.ui.theme.LocalWorld

/** Notes, with the chords in them drawn for the instrument and the progressions set large enough to play from. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NoteSheetView(notes: String, style: InstrumentStyle, modifier: Modifier = Modifier) {
    if (notes.isBlank()) return
    val world = LocalWorld.current
    val sheet = remember(notes) { NoteSheet.parse(notes) }
    Column(modifier, Arrangement.spacedBy(12.dp)) {
        if (sheet.chords.isNotEmpty() && style != InstrumentStyle.VOICE) {
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(bottom = 8.dp),
                Arrangement.spacedBy(22.dp)
            ) {
                sheet.chords.forEach { ChordDiagram(it, style) }
            }
        }
        sheet.lines.forEach { line ->
            when (line) {
                is NoteLine.Capo -> Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color.Transparent,
                    contentColor = world.accent,
                    border = BorderStroke(1.dp, world.accent)
                ) {
                    Text(
                        stringResource(R.string.capo, line.fret),
                        Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.titleSmall
                    )
                }

                is NoteLine.Chords -> Column {
                    if (line.label.isNotEmpty()) {
                        Text(line.label, style = MaterialTheme.typography.bodySmall, color = world.muted)
                    }
                    line.phrases.forEach { phrase ->
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                            phrase.forEach { Text(it.name, style = MaterialTheme.typography.headlineMedium) }
                        }
                    }
                }

                is NoteLine.Text -> Text(linked(line.text, world.accent), style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

private val url = Regex("""https?://[^\s)]+""")

/** Web addresses become links that show their host; nobody wants to read the rest. */
internal fun linked(text: String, color: Color): AnnotatedString = buildAnnotatedString {
    var end = 0
    url.findAll(text).forEach { match ->
        append(text.substring(end, match.range.first))
        val style = SpanStyle(color, textDecoration = TextDecoration.Underline)
        withLink(LinkAnnotation.Url(match.value, TextLinkStyles(style))) { append(hostOf(match.value)) }
        end = match.range.last + 1
    }
    append(text.substring(end))
}
