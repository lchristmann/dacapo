package com.lchristmann.dacapo.ui.today

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import com.lchristmann.dacapo.R
import com.lchristmann.dacapo.domain.Library
import com.lchristmann.dacapo.domain.PlacedPiece
import com.lchristmann.dacapo.ui.BackupViewModel
import com.lchristmann.dacapo.ui.LibraryViewModel
import com.lchristmann.dacapo.ui.PieceKey
import com.lchristmann.dacapo.ui.PracticeKey
import com.lchristmann.dacapo.ui.SearchKey
import com.lchristmann.dacapo.ui.SettingsKey
import com.lchristmann.dacapo.ui.components.IconAction
import com.lchristmann.dacapo.ui.components.Icons
import com.lchristmann.dacapo.ui.components.PlainPieceRow
import com.lchristmann.dacapo.ui.components.SectionTitle
import com.lchristmann.dacapo.ui.components.lastPractised
import com.lchristmann.dacapo.ui.settings.RestoreFlow
import com.lchristmann.dacapo.ui.theme.DacapoTheme
import com.lchristmann.dacapo.ui.theme.LocalWorld
import java.time.LocalDate
import java.time.format.TextStyle

/** Opens with an answer instead of a menu: this piece, now. */
@Composable
fun TodayScreen(
    library: Library,
    viewModel: LibraryViewModel,
    backup: BackupViewModel,
    open: (NavKey) -> Unit,
    onAddInstrument: () -> Unit
) {
    if (library.instruments.isEmpty()) {
        Welcome(library, backup, onAddInstrument)
        return
    }
    val today = remember(library) { viewModel.today(library) }
    var skipped by rememberSaveable { mutableIntStateOf(0) }
    val suggestion = today.suggestions.takeIf { it.isNotEmpty() }?.let { it[skipped % it.size] }
    val learning = today.learning.filter { it != suggestion }
    val fading = today.fading.filter { it != suggestion }

    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Row(
                Modifier.fillMaxWidth().padding(start = 24.dp, end = 8.dp, top = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    LocalDate.now().dayOfWeek.getDisplayName(TextStyle.FULL, LocalLocale.current.platformLocale),
                    Modifier.weight(1f).semantics { heading() },
                    style = MaterialTheme.typography.displayMedium
                )
                IconAction(Icons.Search, R.string.search, { open(SearchKey) })
                IconAction(Icons.Settings, R.string.settings, { open(SettingsKey) })
            }
        }
        item { WeekStave(today.week, Modifier.padding(horizontal = 24.dp, vertical = 12.dp)) }
        item {
            if (suggestion == null) {
                AllQuiet()
            } else {
                MusicStand(
                    placed = suggestion,
                    canSkip = today.suggestions.size > 1,
                    onOpen = { open(PieceKey(suggestion.piece.id)) },
                    onPractise = { open(PracticeKey(listOf(suggestion.piece.id))) },
                    onSkip = { skipped++ }
                )
            }
        }
        pieces(R.string.today_learning, learning, open)
        pieces(R.string.today_fading, fading, open)
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.pieces(
    title: Int,
    pieces: List<PlacedPiece>,
    open: (NavKey) -> Unit
) {
    if (pieces.isEmpty()) return
    item { SectionTitle(stringResource(title), Modifier.padding(start = 24.dp, top = 28.dp, bottom = 6.dp)) }
    items(pieces, key = { "$title-${it.piece.id}" }) {
        PlainPieceRow(it, { open(PieceKey(it.piece.id)) }, Modifier.animateItem(), detail = lastPractised(it.piece))
    }
}

/** The suggestion, in the world of its instrument. */
@Composable
private fun MusicStand(
    placed: PlacedPiece,
    canSkip: Boolean,
    onOpen: () -> Unit,
    onPractise: () -> Unit,
    onSkip: () -> Unit
) {
    DacapoTheme(placed.instrument.style) {
        val world = LocalWorld.current
        Column(
            Modifier
                .padding(horizontal = 16.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .border(1.dp, world.line, RoundedCornerShape(20.dp))
                .background(if (world.isLight) world.surface else world.background)
                .clickable(onClick = onOpen)
                .padding(24.dp)
        ) {
            Text(placed.instrument.name, style = MaterialTheme.typography.titleSmall, color = world.accent)
            Spacer(Modifier.height(36.dp))
            Text(placed.piece.title, style = MaterialTheme.typography.displayMedium, color = world.ink)
            if (placed.piece.artist.isNotEmpty()) {
                Text(placed.piece.artist, style = MaterialTheme.typography.bodyLarge, color = world.muted)
            }
            Spacer(Modifier.height(24.dp))
            Text(lastPractised(placed.piece), style = MaterialTheme.typography.bodyMedium, color = world.muted)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(onPractise) {
                    Icon(Icons.Play, null)
                    Text(stringResource(R.string.today_practise), style = MaterialTheme.typography.labelLarge)
                }
                if (canSkip) TextButton(onSkip) { Text(stringResource(R.string.today_something_else)) }
            }
        }
    }
}

@Composable
private fun AllQuiet() {
    Column(Modifier.padding(horizontal = 24.dp, vertical = 32.dp), Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.today_all_quiet), style = MaterialTheme.typography.headlineLarge)
        Text(stringResource(R.string.today_all_quiet_hint), color = LocalWorld.current.muted)
    }
}

/** Where a day's note sits: the longer the practice, the higher. 0 is the bottom line, 8 the top one. */
internal fun stavePosition(minutes: Int): Int = when {
    minutes < 5 -> 0
    minutes < 10 -> 1
    minutes < 15 -> 2
    minutes < 20 -> 3
    minutes < 30 -> 4
    minutes < 45 -> 5
    minutes < 60 -> 6
    minutes < 90 -> 7
    else -> 8
}

/** The week writes a small melody: one note for each day with practice, none for the others, and no reproach. */
@Composable
private fun WeekStave(week: List<Int>, modifier: Modifier = Modifier) {
    val world = LocalWorld.current
    val total = week.sum()
    Column(modifier, Arrangement.spacedBy(10.dp)) {
        Spacer(
            Modifier.fillMaxWidth().height(58.dp).clearAndSetSemantics {}.drawBehind {
                val gap = 9.dp.toPx()
                val bottom = size.height - 10.dp.toPx()
                repeat(5) {
                    drawLine(
                        world.line,
                        Offset(0f, bottom - it * gap),
                        Offset(size.width, bottom - it * gap),
                        1.dp.toPx()
                    )
                }
                week.forEachIndexed { day, minutes ->
                    if (minutes == 0) return@forEachIndexed
                    val position = stavePosition(minutes)
                    val center = Offset(size.width * (day + 0.5f) / 7, bottom - position * gap / 2)
                    val head = Size(12.dp.toPx(), 8.5.dp.toPx())
                    rotate(-20f, center) {
                        drawOval(world.accent, center - Offset(head.width / 2, head.height / 2), head)
                    }
                    // Stems turn at the middle line, as they do in print.
                    val up = position < 4
                    val x = center.x + (if (up) 1 else -1) * (head.width / 2 - 1.dp.toPx())
                    val end = center.y + (if (up) -1 else 1) * 26.dp.toPx()
                    drawLine(world.accent, Offset(x, center.y), Offset(x, end), 1.6.dp.toPx())
                }
            }
        )
        Text(
            if (total == 0) stringResource(R.string.today_week_empty) else stringResource(R.string.today_week, total),
            style = MaterialTheme.typography.bodySmall,
            color = world.muted
        )
    }
}

@Composable
private fun Welcome(library: Library, backup: BackupViewModel, onAddInstrument: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        Alignment.CenterHorizontally
    ) {
        Text(
            stringResource(R.string.welcome_title),
            style = MaterialTheme.typography.displayMedium,
            textAlign = TextAlign.Center
        )
        Text(stringResource(R.string.welcome_hint), color = LocalWorld.current.muted, textAlign = TextAlign.Center)
        Button(onAddInstrument) { Text(stringResource(R.string.welcome_add)) }
        RestoreFlow(library, backup) { pick ->
            TextButton(pick) { Text(stringResource(R.string.welcome_restore)) }
        }
    }
}
