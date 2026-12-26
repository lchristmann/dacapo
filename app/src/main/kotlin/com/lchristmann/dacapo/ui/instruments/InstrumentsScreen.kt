package com.lchristmann.dacapo.ui.instruments

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import com.lchristmann.dacapo.R
import com.lchristmann.dacapo.domain.Instrument
import com.lchristmann.dacapo.domain.InstrumentStyle
import com.lchristmann.dacapo.domain.Library
import com.lchristmann.dacapo.domain.Piece
import com.lchristmann.dacapo.domain.PieceCollection
import com.lchristmann.dacapo.domain.Row as PageRow
import com.lchristmann.dacapo.domain.Status
import com.lchristmann.dacapo.domain.arrangement
import com.lchristmann.dacapo.domain.playableCount
import com.lchristmann.dacapo.domain.rows
import com.lchristmann.dacapo.ui.EditPieceKey
import com.lchristmann.dacapo.ui.LibraryViewModel
import com.lchristmann.dacapo.ui.PieceKey
import com.lchristmann.dacapo.ui.SearchKey
import com.lchristmann.dacapo.ui.components.Choice
import com.lchristmann.dacapo.ui.components.IconAction
import com.lchristmann.dacapo.ui.components.Icons
import com.lchristmann.dacapo.ui.components.PieceRow
import com.lchristmann.dacapo.ui.components.label
import com.lchristmann.dacapo.ui.components.moved
import com.lchristmann.dacapo.ui.theme.DacapoTheme
import com.lchristmann.dacapo.ui.theme.LocalWorld
import kotlinx.coroutines.launch
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

val InstrumentStyle.label: Int
    get() = when (this) {
        InstrumentStyle.KEYS -> R.string.style_keys
        InstrumentStyle.STRINGS -> R.string.style_strings
        InstrumentStyle.VOICE -> R.string.style_voice
        InstrumentStyle.STAVE -> R.string.style_stave
    }

/** Swiping sideways leads from one instrument, and its world, to the next. */
@Composable
fun InstrumentsScreen(library: Library, pager: PagerState, viewModel: LibraryViewModel, open: (NavKey) -> Unit) {
    val scope = rememberCoroutineScope()
    val count = library.instruments.size
    var created by rememberSaveable { mutableStateOf(false) }
    // The pager would stay on the page for new instruments, which has just moved one further.
    LaunchedEffect(count) {
        if (created) pager.scrollToPage(count - 1)
        created = false
    }
    Box(Modifier.fillMaxSize()) {
        HorizontalPager(pager, key = { library.instruments.getOrNull(it)?.id ?: -1L }) { page ->
            val instrument = library.instruments.getOrNull(page)
            if (instrument == null) {
                NewInstrumentPage { name, style, collection ->
                    created = true
                    viewModel.createInstrument(name, style, collection)
                }
            } else {
                DacapoTheme(instrument.style) { InstrumentPage(instrument, viewModel, open) }
            }
        }
        InstrumentTabs(
            names = library.instruments.map { it.name },
            selected = pager.currentPage,
            onSelect = { scope.launch { pager.animateScrollToPage(it) } },
            onSearch = { open(SearchKey) }
        )
    }
}

@Composable
private fun InstrumentTabs(names: List<String>, selected: Int, onSelect: (Int) -> Unit, onSearch: () -> Unit) {
    val world = LocalWorld.current
    Row(
        Modifier.fillMaxWidth().background(world.background).statusBarsPadding().padding(end = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            Modifier.weight(1f).horizontalScroll(rememberScrollState()).padding(start = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            names.forEachIndexed { index, name ->
                Text(
                    name,
                    Modifier
                        .selectable(index == selected, role = Role.Tab) { onSelect(index) }
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                    style = MaterialTheme.typography.titleSmall,
                    color = if (index == selected) world.accent else world.muted
                )
            }
            IconAction(Icons.Add, R.string.instrument_new, { onSelect(names.size) })
        }
        IconAction(Icons.Search, R.string.search, onSearch)
    }
}

@Composable
private fun InstrumentPage(instrument: Instrument, viewModel: LibraryViewModel, open: (NavKey) -> Unit) {
    val world = LocalWorld.current
    val haptics = LocalHapticFeedback.current
    var collapsedIds by rememberSaveable { mutableStateOf(emptyList<Long>()) }
    val collapsed = collapsedIds.toSet()
    var editing by rememberSaveable { mutableStateOf(false) }
    var rows by remember(instrument, collapsedIds) { mutableStateOf(instrument.rows(collapsed)) }
    val listState = rememberLazyListState()
    val reorder = rememberReorderableLazyListState(listState) { from, to ->
        val fromIndex = rows.indexOfFirst { it.key == from.key }
        val toIndex = rows.indexOfFirst { it.key == to.key }
        // Nothing may go above the first header: it would belong to no collection.
        if (fromIndex >= 0 && toIndex >= 1) rows = rows.moved(fromIndex, toIndex)
    }

    LazyColumn(
        Modifier.fillMaxSize().background(world.background).statusBarsPadding().padding(top = 48.dp),
        listState,
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        item(key = "title") {
            Row(
                Modifier.fillMaxWidth().padding(start = 24.dp, end = 8.dp, top = 20.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    instrument.name,
                    Modifier.weight(1f).semantics { heading() },
                    style = MaterialTheme.typography.displayLarge
                )
                IconAction(Icons.Edit, R.string.instrument_edit, { editing = true })
            }
        }
        var position = 0
        val placed = rows.map { row -> row to if (row is PageRow.Header) 0.also { position = 0 } else position++ }
        items(placed, key = { it.first.key }) { (row, index) ->
            ReorderableItem(reorder, key = row.key) { dragging ->
                when (row) {
                    is PageRow.Header -> CollectionHeader(
                        collection = row.collection,
                        isCollapsed = row.collection.id in collapsed,
                        onToggle = {
                            val id = row.collection.id
                            collapsedIds = if (id in collapsed) collapsedIds - id else collapsedIds + id
                        },
                        onAdd = { open(EditPieceKey(collectionId = row.collection.id)) }
                    )

                    is PageRow.Entry -> PieceRow(
                        piece = row.piece,
                        style = instrument.style,
                        index = index,
                        count = placed.countFrom(row),
                        onClick = { open(PieceKey(row.piece.id)) },
                        modifier = Modifier
                            .graphicsLayer { alpha = if (dragging) 0.85f else 1f }
                            .longPressDraggableHandle(
                                onDragStarted = { haptics.performHapticFeedback(HapticFeedbackType.LongPress) },
                                onDragStopped = { viewModel.arrangePieces(rows.arrangement(collapsed)) }
                            )
                    )
                }
            }
        }
    }
    if (editing) InstrumentSheet(instrument, viewModel) { editing = false }
}

/** How many pieces the section of [row] shows, so that the keyboard knows where it ends. */
private fun List<Pair<PageRow, Int>>.countFrom(row: PageRow): Int {
    val start = indexOfFirst { it.first == row }
    return drop(start).takeWhile { it.first is PageRow.Entry }.last().second + 1
}

@Composable
private fun CollectionHeader(
    collection: PieceCollection,
    isCollapsed: Boolean,
    onToggle: () -> Unit,
    onAdd: () -> Unit
) {
    val world = LocalWorld.current
    Row(
        Modifier
            .fillMaxWidth()
            .background(world.background)
            .clickable(onClick = onToggle)
            .padding(start = 24.dp, end = 8.dp, top = 24.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    collection.name,
                    Modifier.weight(1f, fill = false).semantics { heading() },
                    style = MaterialTheme.typography.headlineMedium,
                    color = world.ink
                )
                Icon(
                    Icons.Expand,
                    null,
                    Modifier.padding(start = 4.dp).rotate(if (isCollapsed) -90f else 0f),
                    tint = world.muted
                )
            }
            Text(
                if (collection.pieces.isEmpty()) {
                    stringResource(R.string.collection_empty)
                } else {
                    val playable = stringResource(R.string.status_playable)
                    val progress = stringResource(
                        R.string.collection_progress,
                        collection.pieces.playableCount(),
                        collection.pieces.size
                    )
                    "$playable: $progress"
                },
                style = MaterialTheme.typography.bodySmall,
                color = world.muted
            )
        }
        IconAction(Icons.Add, R.string.add_piece, onAdd)
    }
}

/** Typing a name already shows, in a preview, the world the instrument will get. */
@Composable
private fun NewInstrumentPage(onCreate: (String, InstrumentStyle, String) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var chosen by rememberSaveable { mutableStateOf<InstrumentStyle?>(null) }
    val style = chosen ?: InstrumentStyle.guess(name)
    val firstCollection = stringResource(R.string.collection_first)
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, top = 68.dp, bottom = 24.dp),
        Arrangement.spacedBy(20.dp)
    ) {
        Text(stringResource(R.string.instrument_new), style = MaterialTheme.typography.displayMedium)
        OutlinedTextField(
            name,
            { name = it },
            Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.instrument_name)) },
            singleLine = true
        )
        Choice(InstrumentStyle.entries, style, { stringResource(it.label) }, { chosen = it })
        StylePreview(style)
        Button(
            onClick = {
                onCreate(name, style, firstCollection)
                name = ""
                chosen = null
            },
            enabled = name.isNotBlank()
        ) { Text(stringResource(R.string.instrument_create)) }
    }
}

@Composable
private fun StylePreview(style: InstrumentStyle) {
    DacapoTheme(style) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(LocalWorld.current.background)
                .clearAndSetSemantics {}
                .padding(vertical = 16.dp)
        ) {
            Status.entries.forEachIndexed { index, status ->
                val sample = Piece(index.toLong(), 0, stringResource(status.label), status = status)
                PieceRow(sample, style, index, Status.entries.size, {})
            }
        }
    }
}
