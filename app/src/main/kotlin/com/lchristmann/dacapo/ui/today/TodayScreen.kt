package com.lchristmann.dacapo.ui.today

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import com.lchristmann.dacapo.R
import com.lchristmann.dacapo.domain.Library
import com.lchristmann.dacapo.domain.PlacedPiece
import com.lchristmann.dacapo.ui.BackupViewModel
import com.lchristmann.dacapo.ui.PieceKey
import com.lchristmann.dacapo.ui.PracticeKey
import com.lchristmann.dacapo.ui.SearchKey
import com.lchristmann.dacapo.ui.SettingsKey
import com.lchristmann.dacapo.ui.components.IconAction
import com.lchristmann.dacapo.ui.components.Icons
import com.lchristmann.dacapo.ui.components.PlainPieceRow
import com.lchristmann.dacapo.ui.components.SectionTitle
import com.lchristmann.dacapo.ui.settings.RestoreFlow
import com.lchristmann.dacapo.ui.theme.DacapoTheme
import com.lchristmann.dacapo.ui.theme.LocalWorld

/** Opens with an answer instead of a menu: this piece, now. */
@Composable
fun TodayScreen(library: Library, backup: BackupViewModel, open: (NavKey) -> Unit, onAddInstrument: () -> Unit) {
    if (library.instruments.isEmpty()) {
        Welcome(library, backup, onAddInstrument)
        return
    }
    val learning = library.learning
    var skipped by rememberSaveable { mutableIntStateOf(0) }
    val suggestion = learning.takeIf { it.isNotEmpty() }?.let { it[skipped % it.size] }
    val others = learning.filter { it != suggestion }

    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Row(
                Modifier.fillMaxWidth().padding(start = 24.dp, end = 8.dp, top = 12.dp, bottom = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(R.string.tab_today),
                    Modifier.weight(1f).semantics { heading() },
                    style = MaterialTheme.typography.displayMedium
                )
                IconAction(Icons.Search, R.string.search, { open(SearchKey) })
                IconAction(Icons.Settings, R.string.settings, { open(SettingsKey) })
            }
        }
        item {
            if (suggestion == null) {
                AllQuiet()
            } else {
                MusicStand(
                    placed = suggestion,
                    canSkip = learning.size > 1,
                    onOpen = { open(PieceKey(suggestion.piece.id)) },
                    onPractise = { open(PracticeKey(listOf(suggestion.piece.id))) },
                    onSkip = { skipped++ }
                )
            }
        }
        if (others.isNotEmpty()) {
            item {
                SectionTitle(
                    stringResource(R.string.today_learning),
                    Modifier.padding(start = 24.dp, top = 28.dp, bottom = 6.dp)
                )
            }
            items(others, key = { it.piece.id }) {
                PlainPieceRow(it, { open(PieceKey(it.piece.id)) }, Modifier.animateItem())
            }
        }
    }
}

/** The suggestion, in the world of its instrument. */
@Composable
private fun MusicStand(
    placed: PlacedPiece,
    canSkip: Boolean,
    onOpen: () -> Unit,
    onPractise: () -> Unit,
    onSkip: () -> Unit
) {
    DacapoTheme(placed.instrument.style) {
        val world = LocalWorld.current
        Column(
            Modifier
                .padding(horizontal = 16.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .border(1.dp, world.line, RoundedCornerShape(20.dp))
                .background(if (world.isLight) world.surface else world.background)
                .clickable(onClick = onOpen)
                .padding(24.dp)
        ) {
            Text(placed.instrument.name, style = MaterialTheme.typography.titleSmall, color = world.accent)
            Spacer(Modifier.height(36.dp))
            Text(placed.piece.title, style = MaterialTheme.typography.displayMedium, color = world.ink)
            if (placed.piece.artist.isNotEmpty()) {
                Text(placed.piece.artist, style = MaterialTheme.typography.bodyLarge, color = world.muted)
            }
            Spacer(Modifier.height(28.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(onPractise) {
                    Icon(Icons.Play, null)
                    Text(stringResource(R.string.today_practise), style = MaterialTheme.typography.labelLarge)
                }
                if (canSkip) TextButton(onSkip) { Text(stringResource(R.string.today_something_else)) }
            }
        }
    }
}

@Composable
private fun AllQuiet() {
    Column(Modifier.padding(horizontal = 24.dp, vertical = 32.dp), Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.today_all_quiet), style = MaterialTheme.typography.headlineLarge)
        Text(stringResource(R.string.today_all_quiet_hint), color = LocalWorld.current.muted)
    }
}

@Composable
private fun Welcome(library: Library, backup: BackupViewModel, onAddInstrument: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        Alignment.CenterHorizontally
    ) {
        Text(
            stringResource(R.string.welcome_title),
            style = MaterialTheme.typography.displayMedium,
            textAlign = TextAlign.Center
        )
        Text(stringResource(R.string.welcome_hint), color = LocalWorld.current.muted, textAlign = TextAlign.Center)
        Button(onAddInstrument) { Text(stringResource(R.string.welcome_add)) }
        RestoreFlow(library, backup) { pick ->
            TextButton(pick) { Text(stringResource(R.string.welcome_restore)) }
        }
    }
}
