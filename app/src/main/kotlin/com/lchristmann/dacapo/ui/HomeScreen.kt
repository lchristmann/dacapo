package com.lchristmann.dacapo.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import com.lchristmann.dacapo.R
import com.lchristmann.dacapo.domain.Library
import com.lchristmann.dacapo.domain.Status
import com.lchristmann.dacapo.ui.components.StatusNote
import com.lchristmann.dacapo.ui.instruments.InstrumentsScreen
import com.lchristmann.dacapo.ui.setlists.SetlistsScreen
import com.lchristmann.dacapo.ui.theme.LocalWorld
import com.lchristmann.dacapo.ui.theme.WorldScreen
import com.lchristmann.dacapo.ui.today.TodayScreen
import kotlinx.coroutines.launch

enum class Tab(val label: Int) {
    TODAY(R.string.tab_today),
    INSTRUMENTS(R.string.tab_instruments),
    SETLISTS(R.string.tab_setlists)
}

@Composable
fun HomeScreen(library: Library, viewModel: LibraryViewModel, backup: BackupViewModel, open: (NavKey) -> Unit) {
    var tab by rememberSaveable { mutableStateOf(Tab.TODAY) }
    // One page more than there are instruments: the last one is where a new instrument comes from.
    val pager = rememberPagerState { library.instruments.size + 1 }
    val scope = rememberCoroutineScope()
    val style = library.instruments.getOrNull(pager.currentPage)?.style.takeIf { tab == Tab.INSTRUMENTS }
    BackHandler(tab != Tab.TODAY) { tab = Tab.TODAY }

    WorldScreen(style) {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f)) {
                when (tab) {
                    Tab.TODAY -> TodayScreen(
                        library = library,
                        viewModel = viewModel,
                        backup = backup,
                        open = open,
                        onAddInstrument = {
                            tab = Tab.INSTRUMENTS
                            scope.launch { pager.scrollToPage(library.instruments.size) }
                        }
                    )

                    Tab.INSTRUMENTS -> InstrumentsScreen(library, pager, viewModel, open)

                    Tab.SETLISTS -> SetlistsScreen(library, viewModel, open)
                }
            }
            TabBar(tab) { tab = it }
        }
    }
}

/** The tabs stand on a line, and a note sits on it where you are. */
@Composable
private fun TabBar(selected: Tab, onSelect: (Tab) -> Unit) {
    val world = LocalWorld.current
    BoxWithConstraints(Modifier.fillMaxWidth().background(world.background).navigationBarsPadding()) {
        val width = maxWidth / Tab.entries.size
        val x by animateDpAsState(width * selected.ordinal + width / 2 - 13.dp, label = "note")
        HorizontalDivider(Modifier.padding(top = 18.dp), color = world.line)
        StatusNote(
            Status.PLAYABLE,
            world.accent,
            Modifier.offset { IntOffset(x.roundToPx(), (-2).dp.roundToPx()) }.size(26.dp).clearAndSetSemantics {}
        )
        Row(Modifier.selectableGroup().padding(top = 18.dp)) {
            Tab.entries.forEach { tab ->
                Box(
                    Modifier
                        .weight(1f)
                        .height(52.dp)
                        .selectable(tab == selected, role = Role.Tab) { onSelect(tab) },
                    Alignment.Center
                ) {
                    Text(
                        stringResource(tab.label),
                        style = MaterialTheme.typography.titleSmall,
                        color = if (tab == selected) world.ink else world.muted
                    )
                }
            }
        }
    }
}
