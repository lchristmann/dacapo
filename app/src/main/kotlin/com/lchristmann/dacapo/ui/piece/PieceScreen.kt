package com.lchristmann.dacapo.ui.piece

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import com.lchristmann.dacapo.R
import com.lchristmann.dacapo.domain.Library
import com.lchristmann.dacapo.domain.PieceLink
import com.lchristmann.dacapo.domain.PracticeSession
import com.lchristmann.dacapo.domain.hostOf
import com.lchristmann.dacapo.ui.EditPieceKey
import com.lchristmann.dacapo.ui.LibraryViewModel
import com.lchristmann.dacapo.ui.PracticeKey
import com.lchristmann.dacapo.ui.SetlistKey
import com.lchristmann.dacapo.ui.components.IconAction
import com.lchristmann.dacapo.ui.components.Icons
import com.lchristmann.dacapo.ui.components.SectionTitle
import com.lchristmann.dacapo.ui.components.StatusChoice
import com.lchristmann.dacapo.ui.components.TopActions
import com.lchristmann.dacapo.ui.components.label
import com.lchristmann.dacapo.ui.components.lastPractised
import com.lchristmann.dacapo.ui.theme.LocalWorld
import com.lchristmann.dacapo.ui.theme.WorldScreen
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun PieceScreen(
    library: Library,
    pieceId: Long,
    viewModel: LibraryViewModel,
    open: (NavKey) -> Unit,
    onBack: () -> Unit
) {
    val placed = library.find(pieceId) ?: return
    val piece = placed.piece
    WorldScreen(placed.instrument.style) {
        val world = LocalWorld.current
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            TopActions(onBack) {
                IconAction(Icons.Edit, R.string.edit, { open(EditPieceKey(piece.id)) })
            }
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 40.dp),
                Arrangement.spacedBy(28.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        piece.title,
                        Modifier.semantics { heading() },
                        style = MaterialTheme.typography.displayLarge
                    )
                    val arranged = piece.arranger.ifEmpty {
                        null
                    }?.let { stringResource(R.string.piece_arranged_by, it) }
                    val credits = listOfNotNull(piece.artist.ifEmpty { null }, arranged)
                    if (credits.isNotEmpty()) {
                        Text(
                            credits.joinToString(", "),
                            style = MaterialTheme.typography.bodyLarge,
                            color = world.muted
                        )
                    }
                    Text(
                        "${placed.instrument.name} · ${placed.collection.name} · ${stringResource(
                            piece.difficulty.label
                        )}",
                        style = MaterialTheme.typography.bodySmall,
                        color = world.muted
                    )
                }
                StatusChoice(piece.status, { viewModel.setStatus(piece.id, it) })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button({ open(PracticeKey(listOf(piece.id))) }) {
                        Icon(Icons.Play, null)
                        Text(stringResource(R.string.today_practise))
                    }
                    TextButton({ viewModel.logPractice(piece.id, 0) }) { Text(stringResource(R.string.piece_played)) }
                }
                if (piece.links.isNotEmpty()) Links(piece.links)
                NoteSheetView(piece.notes, placed.instrument.style)
                History(piece.sessions, lastPractised(piece), viewModel::deleteSession)
                val setlists = library.setlistsWith(piece.id)
                if (setlists.isNotEmpty()) {
                    Column {
                        SectionTitle(stringResource(R.string.piece_setlists))
                        setlists.forEach { TextButton({ open(SetlistKey(it.id)) }) { Text(it.name) } }
                    }
                }
            }
        }
    }
}

@Composable
fun Links(links: List<PieceLink>, modifier: Modifier = Modifier) {
    val world = LocalWorld.current
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    Column(modifier) {
        links.forEach { link ->
            HorizontalDivider(color = world.line)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { uriHandler.openSafely(link.url, context) }
                    .padding(vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(link.kind.label), style = MaterialTheme.typography.titleMedium)
                    Text(hostOf(link.url), style = MaterialTheme.typography.bodySmall, color = world.muted)
                }
                Icon(Icons.Open, null, tint = world.accent)
            }
        }
        HorizontalDivider(color = world.line)
    }
}

private fun UriHandler.openSafely(url: String, context: Context) {
    try {
        openUri(url)
    } catch (_: IllegalArgumentException) {
        Toast.makeText(context, R.string.link_no_app, Toast.LENGTH_SHORT).show()
    }
}

private const val SHOWN_SESSIONS = 5

@Composable
private fun History(sessions: List<PracticeSession>, last: String, onDelete: (Long) -> Unit) {
    val world = LocalWorld.current
    val format = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withZone(ZoneId.systemDefault())
    Column {
        SectionTitle(stringResource(R.string.piece_history))
        if (sessions.isEmpty()) {
            Text(last, color = world.muted)
            return@Column
        }
        val times = pluralStringResource(R.plurals.practised_times, sessions.size, sessions.size)
        val minutes = sessions.sumOf { it.seconds } / 60
        Text(if (minutes > 0) "$times, $minutes min" else times, color = world.muted)
        sessions.take(SHOWN_SESSIONS).forEach { session ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                val length = if (session.seconds >= 60) ", ${session.seconds / 60} min" else ""
                Text(format.format(session.at) + length, Modifier.weight(1f))
                IconAction(Icons.Close, R.string.remove, { onDelete(session.id) })
            }
        }
    }
}
