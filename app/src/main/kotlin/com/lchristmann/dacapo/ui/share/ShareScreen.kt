package com.lchristmann.dacapo.ui.share

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lchristmann.dacapo.R
import com.lchristmann.dacapo.domain.Library
import com.lchristmann.dacapo.domain.LinkKind
import com.lchristmann.dacapo.domain.Piece
import com.lchristmann.dacapo.domain.SearchFilter
import com.lchristmann.dacapo.domain.hostOf
import com.lchristmann.dacapo.domain.search
import com.lchristmann.dacapo.ui.components.PlainPieceRow
import com.lchristmann.dacapo.ui.components.TopActions
import com.lchristmann.dacapo.ui.components.label
import com.lchristmann.dacapo.ui.theme.LocalWorld
import com.lchristmann.dacapo.ui.theme.WorldScreen

/** A link found in a browser or in YouTube goes to a piece from here, without copying anything. */
@Composable
fun ShareScreen(library: Library, url: String, onNew: () -> Unit, onAttach: (Piece) -> Unit, onBack: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val results = remember(library, query) { library.search(SearchFilter(query)) }
    WorldScreen(null) {
        Column(Modifier.fillMaxSize().statusBarsPadding().imePadding()) {
            TopActions(onBack)
            Column(Modifier.padding(horizontal = 24.dp, vertical = 8.dp), Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.share_title), style = MaterialTheme.typography.displaySmall)
                Text(
                    "${stringResource(LinkKind.guess(url).label)} · ${hostOf(url)}",
                    color = LocalWorld.current.muted
                )
                Button(onNew) { Text(stringResource(R.string.share_new)) }
                OutlinedTextField(
                    query,
                    { query = it },
                    Modifier.fillMaxWidth(),
                    placeholder = { Text(stringResource(R.string.search_hint)) },
                    singleLine = true
                )
            }
            LazyColumn {
                items(results, key = { it.piece.id }) { PlainPieceRow(it, { onAttach(it.piece) }) }
            }
        }
    }
}
