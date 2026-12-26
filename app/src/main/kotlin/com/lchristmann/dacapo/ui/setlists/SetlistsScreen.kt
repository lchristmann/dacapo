package com.lchristmann.dacapo.ui.setlists

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import com.lchristmann.dacapo.R
import com.lchristmann.dacapo.domain.Library
import com.lchristmann.dacapo.ui.LibraryViewModel
import com.lchristmann.dacapo.ui.SetlistKey
import com.lchristmann.dacapo.ui.components.EmptyHint
import com.lchristmann.dacapo.ui.components.IconAction
import com.lchristmann.dacapo.ui.components.Icons
import com.lchristmann.dacapo.ui.components.ReorderableNames
import com.lchristmann.dacapo.ui.theme.LocalWorld

@Composable
fun SetlistsScreen(library: Library, viewModel: LibraryViewModel, open: (NavKey) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    val create = {
        if (name.isNotBlank()) viewModel.addSetlist(name)
        name = ""
    }
    Column(Modifier.fillMaxSize().statusBarsPadding().imePadding().verticalScroll(rememberScrollState())) {
        Text(
            stringResource(R.string.tab_setlists),
            Modifier.padding(start = 24.dp, top = 12.dp, bottom = 16.dp).semantics { heading() },
            style = MaterialTheme.typography.displayMedium
        )
        if (library.setlists.isEmpty()) EmptyHint(stringResource(R.string.setlists_empty))
        ReorderableNames(library.setlists, {
            it.id
        }, viewModel::orderSetlists, Modifier.padding(end = 12.dp)) { setlist ->
            Column(
                Modifier
                    .weight(1f)
                    .clickable { open(SetlistKey(setlist.id)) }
                    .padding(start = 24.dp, top = 12.dp, bottom = 12.dp)
            ) {
                Text(setlist.name, style = MaterialTheme.typography.headlineLarge)
                val pieces = library.piecesOf(setlist)
                val count = pluralStringResource(R.plurals.pieces_count, pieces.size, pieces.size)
                Text(
                    (listOf(count) + pieces.take(3).map { it.piece.title }).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = LocalWorld.current.muted
                )
            }
        }
        OutlinedTextField(
            name,
            { name = it },
            Modifier.fillMaxWidth().padding(24.dp),
            label = { Text(stringResource(R.string.setlist_new)) },
            trailingIcon = { IconAction(Icons.Add, R.string.add, create) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { create() }),
            singleLine = true
        )
    }
}
