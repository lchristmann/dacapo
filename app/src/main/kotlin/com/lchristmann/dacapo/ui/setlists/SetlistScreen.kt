package com.lchristmann.dacapo.ui.setlists

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import com.lchristmann.dacapo.R
import com.lchristmann.dacapo.domain.Library
import com.lchristmann.dacapo.domain.Setlist
import com.lchristmann.dacapo.ui.LibraryViewModel
import com.lchristmann.dacapo.ui.PieceKey
import com.lchristmann.dacapo.ui.PracticeKey
import com.lchristmann.dacapo.ui.components.ConfirmDialog
import com.lchristmann.dacapo.ui.components.IconAction
import com.lchristmann.dacapo.ui.components.Icons
import com.lchristmann.dacapo.ui.components.PlainPieceRow
import com.lchristmann.dacapo.ui.components.ReorderableNames
import com.lchristmann.dacapo.ui.components.TopActions
import com.lchristmann.dacapo.ui.theme.LocalWorld
import com.lchristmann.dacapo.ui.theme.WorldScreen
import kotlinx.coroutines.flow.drop

/** A programme for an occasion. It takes on the world most of its pieces come from. */
@Composable
fun SetlistScreen(
    library: Library,
    setlistId: Long,
    viewModel: LibraryViewModel,
    open: (NavKey) -> Unit,
    onBack: () -> Unit
) {
    val setlist = library.setlists.firstOrNull { it.id == setlistId } ?: return
    val pieces = library.piecesOf(setlist)
    var choosing by rememberSaveable { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }

    WorldScreen(library.styleOf(setlist)) {
        Column(Modifier.fillMaxSize().statusBarsPadding().imePadding()) {
            TopActions(onBack) { IconAction(Icons.Delete, R.string.setlist_delete, { deleting = true }) }
            Column(
                Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 32.dp),
                Arrangement.spacedBy(16.dp)
            ) {
                NameField(setlist) { viewModel.renameSetlist(setlist.id, it) }
                ReorderableNames(
                    pieces,
                    { it.piece.id },
                    { viewModel.setSetlistPieces(setlist.id, it) },
                    Modifier.padding(end = 12.dp)
                ) { placed ->
                    PlainPieceRow(placed, { open(PieceKey(placed.piece.id)) }, Modifier.weight(1f))
                }
                Row(Modifier.padding(horizontal = 24.dp), Arrangement.spacedBy(8.dp)) {
                    if (pieces.isNotEmpty()) {
                        Button({ open(PracticeKey(pieces.map { it.piece.id })) }) {
                            Icon(Icons.Play, null)
                            Text(stringResource(R.string.setlist_play))
                        }
                    }
                    TextButton({ choosing = true }) { Text(stringResource(R.string.setlist_add)) }
                }
            }
        }
        if (choosing) {
            PieceChooser(library, setlist, { viewModel.setSetlistPieces(setlist.id, it) }) { choosing = false }
        }
        if (deleting) {
            ConfirmDialog(
                title = stringResource(R.string.setlist_delete),
                text = stringResource(R.string.setlist_delete_hint, setlist.name),
                action = stringResource(R.string.delete),
                onConfirm = {
                    onBack()
                    viewModel.deleteSetlist(setlist.id)
                },
                onDismiss = { deleting = false }
            )
        }
    }
}

/** The headline is the field: tap it to rename. */
@Composable
private fun NameField(setlist: Setlist, onChange: (String) -> Unit) {
    val world = LocalWorld.current
    val label = stringResource(R.string.setlist_name)
    val name = rememberTextFieldState(setlist.name)
    val currentOnChange by rememberUpdatedState(onChange)
    LaunchedEffect(name) { snapshotFlow { name.text.toString() }.drop(1).collect { currentOnChange(it) } }
    BasicTextField(
        name,
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp)
            .semantics { contentDescription = label },
        textStyle = MaterialTheme.typography.displayLarge.copy(color = world.ink),
        cursorBrush = SolidColor(world.accent)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PieceChooser(library: Library, setlist: Setlist, onChange: (List<Long>) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismiss) {
        LazyColumn {
            items(library.placed, key = { it.piece.id }) { placed ->
                val id = placed.piece.id
                val chosen = id in setlist.pieceIds
                val toggle = { onChange(if (chosen) setlist.pieceIds - id else setlist.pieceIds + id) }
                PlainPieceRow(placed, toggle) { Checkbox(chosen, { toggle() }) }
            }
        }
    }
}
