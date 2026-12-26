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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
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

/**
 * The piece and nothing else, with the display kept on. Several pieces are played one after the other. Nothing about
 * it is measured or remembered.
 */
@Composable
fun PracticeScreen(library: Library, pieceIds: List<Long>, viewModel: LibraryViewModel, onClose: () -> Unit) {
    var index by rememberSaveable { mutableIntStateOf(0) }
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
                R.string.practice_close,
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
                NoteSheetView(piece.notes, placed.instrument.style)
                if (piece.links.isNotEmpty()) Links(piece.links)
            }
            Column(Modifier.padding(horizontal = 24.dp, vertical = 16.dp), Arrangement.spacedBy(16.dp)) {
                StatusChoice(piece.status, { viewModel.setStatus(piece.id, it) })
                Button(
                    onClick = { if (next == null) onClose() else index++ },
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
private fun KeepScreenOn() {
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
}
