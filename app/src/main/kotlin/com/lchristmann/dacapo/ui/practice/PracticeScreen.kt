package com.lchristmann.dacapo.ui.practice

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.lchristmann.dacapo.R
import com.lchristmann.dacapo.domain.Library
import com.lchristmann.dacapo.ui.LibraryViewModel
import com.lchristmann.dacapo.ui.components.IconAction
import com.lchristmann.dacapo.ui.components.Icons
import com.lchristmann.dacapo.ui.components.StatusChoice
import com.lchristmann.dacapo.ui.piece.Links
import com.lchristmann.dacapo.ui.piece.NoteSheetView
import com.lchristmann.dacapo.ui.theme.LocalWorld
import com.lchristmann.dacapo.ui.theme.WorldScreen
import java.util.Locale
import kotlinx.coroutines.delay

/**
 * The piece and nothing else, with the display kept on. The clock only remembers when it started, so it is right
 * after a detour to a video, a rotation or a killed process. Several pieces are played one after the other.
 */
@Composable
fun PracticeScreen(library: Library, pieceIds: List<Long>, viewModel: LibraryViewModel, onClose: () -> Unit) {
    var index by rememberSaveable { mutableIntStateOf(0) }
    var startedAt by rememberSaveable { mutableLongStateOf(System.currentTimeMillis()) }
    val queue = pieceIds.mapNotNull(library::find)
    val placed = queue.getOrNull(index) ?: return
    val next = queue.getOrNull(index + 1)
    val piece = placed.piece
    KeepScreenOn()

    WorldScreen(placed.instrument.style) {
        val world = LocalWorld.current
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            IconAction(
                Icons.Close,
                R.string.practice_discard,
                onClose,
                Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 12.dp),
                Arrangement.spacedBy(28.dp)
            ) {
                Column {
                    if (queue.size > 1) {
                        Text(
                            stringResource(R.string.practice_position, index + 1, queue.size),
                            style = MaterialTheme.typography.titleSmall,
                            color = world.accent
                        )
                    }
                    Text(piece.title, style = MaterialTheme.typography.displayMedium)
                    if (piece.artist.isNotEmpty()) Text(piece.artist, color = world.muted)
                }
                Elapsed(startedAt)
                NoteSheetView(piece.notes, placed.instrument.style)
                if (piece.links.isNotEmpty()) Links(piece.links)
            }
            Column(Modifier.padding(horizontal = 24.dp, vertical = 16.dp), Arrangement.spacedBy(16.dp)) {
                StatusChoice(piece.status, { viewModel.setStatus(piece.id, it) })
                Button(
                    onClick = {
                        viewModel.logPractice(piece.id, secondsSince(startedAt))
                        if (next == null) {
                            onClose()
                        } else {
                            index++
                            startedAt = System.currentTimeMillis()
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        next?.let { stringResource(R.string.practice_next, it.piece.title) }
                            ?: stringResource(R.string.practice_done),
                        Modifier.padding(vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun Elapsed(startedAt: Long) {
    var seconds by remember(startedAt) { mutableLongStateOf(secondsSince(startedAt)) }
    LaunchedEffect(startedAt) {
        while (true) {
            delay(500)
            seconds = secondsSince(startedAt)
        }
    }
    // Tabular figures keep the digits from dancing.
    val style = MaterialTheme.typography.displaySmall.merge(TextStyle(fontFeatureSettings = "tnum"))
    Text(formatDuration(seconds), style = style, color = LocalWorld.current.accent)
}

private fun secondsSince(startedAt: Long) = ((System.currentTimeMillis() - startedAt) / 1000).coerceAtLeast(0)

internal fun formatDuration(seconds: Long): String = if (seconds < 3600) {
    String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60)
} else {
    String.format(Locale.ROOT, "%d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60)
}

@Composable
private fun KeepScreenOn() {
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
}
