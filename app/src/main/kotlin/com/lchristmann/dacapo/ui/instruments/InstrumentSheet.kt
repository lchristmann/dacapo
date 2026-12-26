package com.lchristmann.dacapo.ui.instruments

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lchristmann.dacapo.R
import com.lchristmann.dacapo.domain.Instrument
import com.lchristmann.dacapo.domain.InstrumentStyle
import com.lchristmann.dacapo.domain.PieceCollection
import com.lchristmann.dacapo.ui.LibraryViewModel
import com.lchristmann.dacapo.ui.components.Choice
import com.lchristmann.dacapo.ui.components.ConfirmDialog
import com.lchristmann.dacapo.ui.components.IconAction
import com.lchristmann.dacapo.ui.components.Icons
import com.lchristmann.dacapo.ui.components.ReorderableNames
import com.lchristmann.dacapo.ui.components.SectionTitle

/** Everything about an instrument except its pieces. Changes apply while typing, there is nothing to save. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InstrumentSheet(instrument: Instrument, viewModel: LibraryViewModel, onDismiss: () -> Unit) {
    val newCollection = stringResource(R.string.collection_new)
    var deletingInstrument by remember { mutableStateOf(false) }
    var deletingCollection by remember { mutableStateOf<PieceCollection?>(null) }

    val sheetState = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded))

    ModalBottomSheet(onDismiss, sheetState = sheetState) {
        Column(
            Modifier
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, bottom = 32.dp),
            Arrangement.spacedBy(16.dp)
        ) {
            AutosaveField(
                instrument.id,
                instrument.name,
                R.string.instrument_name,
                { viewModel.updateInstrument(instrument.id, it, instrument.style) },
                Modifier.fillMaxWidth()
            )
            Choice(
                InstrumentStyle.entries,
                instrument.style,
                { stringResource(it.label) },
                { viewModel.updateInstrument(instrument.id, instrument.name, it) }
            )
            SectionTitle(stringResource(R.string.collections), Modifier.padding(top = 8.dp))
            ReorderableNames(instrument.collections, { it.id }, viewModel::orderCollections) { collection ->
                AutosaveField(
                    collection.id,
                    collection.name,
                    null,
                    { viewModel.renameCollection(collection.id, it) },
                    Modifier.weight(1f)
                )
                IconAction(Icons.Delete, R.string.delete, {
                    if (collection.pieces.isEmpty()) {
                        viewModel.deleteCollection(collection.id)
                    } else {
                        deletingCollection = collection
                    }
                })
            }
            TextButton({ viewModel.addCollection(instrument.id, newCollection) }) {
                Icon(Icons.Add, null)
                Text(newCollection)
            }
            TextButton({ deletingInstrument = true }) {
                Icon(Icons.Delete, null)
                Text(stringResource(R.string.instrument_delete))
            }
        }
    }
    if (deletingInstrument) {
        ConfirmDialog(
            title = stringResource(R.string.instrument_delete),
            text = stringResource(R.string.instrument_delete_hint, instrument.name),
            action = stringResource(R.string.delete),
            onConfirm = {
                onDismiss()
                viewModel.deleteInstrument(instrument.id)
            },
            onDismiss = { deletingInstrument = false }
        )
    }
    deletingCollection?.let { collection ->
        val count = pluralStringResource(R.plurals.pieces_count, collection.pieces.size, collection.pieces.size)
        ConfirmDialog(
            title = "${collection.name} ($count)",
            text = stringResource(R.string.instrument_delete_hint, collection.name),
            action = stringResource(R.string.delete),
            onConfirm = { viewModel.deleteCollection(collection.id) },
            onDismiss = { deletingCollection = null }
        )
    }
}

/** Keeps what is typed for itself, so that the round trip through the database never moves the cursor. */
@Composable
private fun AutosaveField(
    id: Long,
    value: String,
    label: Int?,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var text by remember(id) { mutableStateOf(value) }
    OutlinedTextField(
        text,
        {
            text = it
            onChange(it)
        },
        modifier,
        label = label?.let { { Text(stringResource(it)) } },
        isError = text.isBlank(),
        singleLine = true
    )
}
