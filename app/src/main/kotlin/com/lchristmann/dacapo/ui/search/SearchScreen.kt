package com.lchristmann.dacapo.ui.search

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import com.lchristmann.dacapo.R
import com.lchristmann.dacapo.domain.Difficulty
import com.lchristmann.dacapo.domain.Library
import com.lchristmann.dacapo.domain.SearchFilter
import com.lchristmann.dacapo.domain.Status
import com.lchristmann.dacapo.domain.search
import com.lchristmann.dacapo.ui.PieceKey
import com.lchristmann.dacapo.ui.components.EmptyHint
import com.lchristmann.dacapo.ui.components.IconAction
import com.lchristmann.dacapo.ui.components.Icons
import com.lchristmann.dacapo.ui.components.PlainPieceRow
import com.lchristmann.dacapo.ui.components.label
import com.lchristmann.dacapo.ui.theme.WorldScreen

@Composable
fun SearchScreen(library: Library, open: (NavKey) -> Unit, onBack: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var status by rememberSaveable { mutableStateOf<Status?>(null) }
    var difficulty by rememberSaveable { mutableStateOf<Difficulty?>(null) }
    val results =
        remember(library, query, status, difficulty) { library.search(SearchFilter(query, status, difficulty)) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    WorldScreen(null) {
        Column(Modifier.fillMaxSize().statusBarsPadding().imePadding()) {
            Row(
                Modifier.padding(start = 8.dp, end = 24.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconAction(Icons.Back, R.string.back, onBack)
                OutlinedTextField(
                    query,
                    { query = it },
                    Modifier.fillMaxWidth().focusRequester(focus),
                    placeholder = { Text(stringResource(R.string.search_hint)) },
                    singleLine = true
                )
            }
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp),
                Arrangement.spacedBy(8.dp)
            ) {
                Status.entries.forEach {
                    FilterChip(it == status, {
                        status = it.takeIf { it != status }
                    }, { Text(stringResource(it.label)) })
                }
                Difficulty.entries.forEach {
                    FilterChip(
                        it == difficulty,
                        { difficulty = it.takeIf { it != difficulty } },
                        { Text(stringResource(it.label)) }
                    )
                }
            }
            if (results.isEmpty()) EmptyHint(stringResource(R.string.search_empty))
            LazyColumn {
                items(results, key = { it.piece.id }) { PlainPieceRow(it, { open(PieceKey(it.piece.id)) }) }
            }
        }
    }
}
