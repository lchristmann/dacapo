package com.lchristmann.dacapo.ui.piece

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.lchristmann.dacapo.R
import com.lchristmann.dacapo.domain.Difficulty
import com.lchristmann.dacapo.domain.Library
import com.lchristmann.dacapo.domain.LinkKind
import com.lchristmann.dacapo.domain.Piece
import com.lchristmann.dacapo.domain.normalizeUrl
import com.lchristmann.dacapo.ui.EditPieceKey
import com.lchristmann.dacapo.ui.components.Choice
import com.lchristmann.dacapo.ui.components.ConfirmDialog
import com.lchristmann.dacapo.ui.components.EmptyHint
import com.lchristmann.dacapo.ui.components.IconAction
import com.lchristmann.dacapo.ui.components.Icons
import com.lchristmann.dacapo.ui.components.SectionTitle
import com.lchristmann.dacapo.ui.components.StatusChoice
import com.lchristmann.dacapo.ui.components.TopActions
import com.lchristmann.dacapo.ui.components.label
import com.lchristmann.dacapo.ui.theme.WorldScreen
import kotlinx.serialization.json.Json

private val draftSaver = Saver<PieceDraft?, String>({ Json.encodeToString(it) }, { Json.decodeFromString(it) })

@Composable
fun EditPieceScreen(
    library: Library,
    key: EditPieceKey,
    onSave: (Piece) -> Unit,
    onDelete: (Long) -> Unit,
    onBack: () -> Unit
) {
    val initial = rememberSaveable(stateSaver = draftSaver) { mutableStateOf(PieceDraft.of(key, library)) }.value
    if (initial == null) {
        WorldScreen(null) {
            Column(Modifier.statusBarsPadding()) {
                TopActions(onBack)
                EmptyHint(stringResource(R.string.welcome_hint))
            }
        }
        return
    }
    var draft by rememberSaveable(stateSaver = draftSaver) { mutableStateOf(initial) }
    val form = draft ?: return
    var confirming by remember { mutableStateOf<Confirmation?>(null) }
    val leave = { if (form == initial) onBack() else confirming = Confirmation.DISCARD }
    val style = library.instruments.firstOrNull { it.collections.any { c -> c.id == form.collectionId } }?.style
    BackHandler(form != initial) { confirming = Confirmation.DISCARD }

    WorldScreen(style) {
        Column(Modifier.fillMaxSize().statusBarsPadding().imePadding()) {
            TopActions(leave) {
                if (form.id != 0L) {
                    IconAction(Icons.Delete, R.string.piece_delete, { confirming = Confirmation.DELETE })
                }
                Button(
                    onClick = { onSave(form.toPiece(library.find(form.id)?.piece)) },
                    modifier = Modifier.padding(end = 16.dp),
                    enabled = form.canSave
                ) {
                    Text(stringResource(R.string.save))
                }
            }
            PieceForm(library, form) { draft = it }
        }
    }
    when (confirming) {
        Confirmation.DELETE -> ConfirmDialog(
            title = stringResource(R.string.piece_delete),
            text = stringResource(R.string.piece_delete_hint, initial.title),
            action = stringResource(R.string.delete),
            onConfirm = { onDelete(form.id) },
            onDismiss = { confirming = null }
        )

        Confirmation.DISCARD -> ConfirmDialog(
            title = stringResource(R.string.piece_discard),
            text = null,
            action = stringResource(R.string.piece_discard_action),
            onConfirm = onBack,
            onDismiss = { confirming = null }
        )

        null -> Unit
    }
}

private enum class Confirmation { DELETE, DISCARD }

@Composable
private fun PieceForm(library: Library, form: PieceDraft, onChange: (PieceDraft) -> Unit) {
    val sentences = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
    val words = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 40.dp),
        Arrangement.spacedBy(16.dp)
    ) {
        Text(
            stringResource(if (form.id == 0L) R.string.piece_new else R.string.piece_edit),
            style = MaterialTheme.typography.displaySmall
        )
        Field(form.title, R.string.piece_title, sentences) { onChange(form.copy(title = it)) }
        Field(form.artist, R.string.piece_artist, words) { onChange(form.copy(artist = it)) }
        Field(form.arranger, R.string.piece_arranger, words) { onChange(form.copy(arranger = it)) }
        CollectionPicker(library, form.collectionId) { onChange(form.copy(collectionId = it)) }
        StatusChoice(form.status, { onChange(form.copy(status = it)) })
        Choice(
            Difficulty.entries,
            form.difficulty,
            { stringResource(it.label) },
            { onChange(form.copy(difficulty = it)) }
        )
        SectionTitle(stringResource(R.string.piece_links), Modifier.padding(top = 8.dp))
        LinkFields(form.urls) { onChange(form.copy(urls = it)) }
        OutlinedTextField(
            form.notes,
            { onChange(form.copy(notes = it)) },
            Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.piece_notes)) },
            placeholder = { Text(stringResource(R.string.piece_notes_hint)) },
            minLines = 5
        )
    }
}

@Composable
private fun Field(value: String, label: Int, options: KeyboardOptions, onChange: (String) -> Unit) {
    OutlinedTextField(
        value,
        onChange,
        Modifier.fillMaxWidth(),
        label = { Text(stringResource(label)) },
        keyboardOptions = options,
        singleLine = true
    )
}

@Composable
private fun LinkFields(urls: List<String>, onChange: (List<String>) -> Unit) {
    urls.forEachIndexed { index, url ->
        val valid = url.isBlank() || normalizeUrl(url) != null
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                url,
                { onChange(urls.toMutableList().apply { set(index, it) }) },
                Modifier.weight(1f),
                label = {
                    val kind = LinkKind.guess(normalizeUrl(url).orEmpty())
                    Text(stringResource(if (valid) kind.label else R.string.piece_link_invalid))
                },
                isError = !valid,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                singleLine = true
            )
            IconAction(Icons.Close, R.string.remove, { onChange(urls.filterIndexed { i, _ -> i != index }) })
        }
    }
    TextButton({ onChange(urls + "") }) {
        Icon(Icons.Add, null)
        Text(stringResource(R.string.piece_link_add))
    }
}

@Composable
private fun CollectionPicker(library: Library, selected: Long, onSelect: (Long) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val options = library.instruments.flatMap { instrument ->
        instrument.collections.map { it.id to "${instrument.name} · ${it.name}" }
    }
    Box {
        OutlinedButton({ expanded = true }, Modifier.fillMaxWidth()) {
            Text(options.firstOrNull { it.first == selected }?.second.orEmpty(), Modifier.weight(1f))
            Icon(Icons.Expand, stringResource(R.string.piece_collection))
        }
        DropdownMenu(expanded, { expanded = false }) {
            options.forEach { (id, name) ->
                DropdownMenuItem(
                    { Text(name) },
                    onClick = {
                        expanded = false
                        onSelect(id)
                    }
                )
            }
        }
    }
}
