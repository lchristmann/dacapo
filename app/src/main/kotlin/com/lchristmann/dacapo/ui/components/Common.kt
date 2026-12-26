package com.lchristmann.dacapo.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lchristmann.dacapo.R
import com.lchristmann.dacapo.domain.Piece
import com.lchristmann.dacapo.domain.PlacedPiece
import com.lchristmann.dacapo.domain.Status
import com.lchristmann.dacapo.ui.theme.LocalWorld
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

@Composable
fun IconAction(icon: ImageVector, label: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(onClick, modifier) { Icon(icon, stringResource(label)) }
}

/** Back on the left, whatever the screen needs on the right. Titles belong to the content, where there is room. */
@Composable
fun TopActions(onBack: () -> Unit, modifier: Modifier = Modifier, actions: @Composable RowScope.() -> Unit = {}) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        Arrangement.SpaceBetween,
        Alignment.CenterVertically
    ) {
        IconAction(Icons.Back, R.string.back, onBack)
        Row(verticalAlignment = Alignment.CenterVertically, content = actions)
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier.semantics { heading() },
        style = MaterialTheme.typography.headlineSmall,
        color = LocalWorld.current.ink
    )
}

/** A row of mutually exclusive choices; wraps when the words get long. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> Choice(
    options: List<T>,
    selected: T?,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    leading: @Composable (T, Color) -> Unit = { _, _ -> }
) {
    val world = LocalWorld.current
    FlowRow(
        modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            val content = if (isSelected) world.onAccent else world.ink
            Surface(
                Modifier.selectable(isSelected, role = Role.RadioButton) { onSelect(option) },
                shape = RoundedCornerShape(10.dp),
                color = if (isSelected) world.accent else Color.Transparent,
                contentColor = content,
                border = if (isSelected) null else BorderStroke(1.dp, world.line)
            ) {
                Row(
                    Modifier.heightIn(min = 48.dp).padding(horizontal = 14.dp),
                    Arrangement.spacedBy(6.dp),
                    Alignment.CenterVertically
                ) {
                    Text(label(option), style = MaterialTheme.typography.titleSmall)
                }
            }
        }
    }
}

/** The three stages side by side, so that progress is one tap wherever a piece is shown in full. */
@Composable
fun StatusChoice(status: Status, onSelect: (Status) -> Unit, modifier: Modifier = Modifier) {
    val world = LocalWorld.current
    Row(modifier.fillMaxWidth().selectableGroup(), Arrangement.spacedBy(8.dp)) {
        Status.entries.forEach { option ->
            val isSelected = option == status
            val content = if (isSelected) world.onAccent else world.ink
            Surface(
                Modifier.weight(1f).selectable(isSelected, role = Role.RadioButton) { onSelect(option) },
                shape = RoundedCornerShape(12.dp),
                color = if (isSelected) world.accent else Color.Transparent,
                contentColor = content,
                border = if (isSelected) null else BorderStroke(1.dp, world.line)
            ) {
                Column(
                    Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
                    Arrangement.spacedBy(4.dp),
                    Alignment.CenterHorizontally
                ) {
                    StatusNote(option, content, Modifier.clearAndSetSemantics {}, size = 26.dp)
                    Text(stringResource(option.label), style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
            }
        }
    }
}

/** A piece outside its instrument's page: in today's lists, search results and setlists. */
@Composable
fun PlainPieceRow(
    placed: PlacedPiece,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    detail: String = placed.piece.artist.ifEmpty { placed.collection.name },
    trailing: @Composable RowScope.() -> Unit = {}
) {
    val world = LocalWorld.current
    Row(
        modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 24.dp, vertical = 10.dp),
        Arrangement.spacedBy(14.dp),
        Alignment.CenterVertically
    ) {
        StatusNote(placed.piece.status, world.accent)
        Column(Modifier.weight(1f)) {
            Text(placed.piece.title, style = MaterialTheme.typography.titleMedium)
            Text(
                "$detail · ${placed.instrument.name}",
                style = MaterialTheme.typography.bodySmall,
                color = world.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        trailing()
    }
}

@Composable
fun EmptyHint(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier.fillMaxWidth().padding(horizontal = 40.dp, vertical = 32.dp),
        style = MaterialTheme.typography.headlineSmall,
        color = LocalWorld.current.muted,
        textAlign = TextAlign.Center
    )
}

@Composable
fun ConfirmDialog(title: String, text: String?, action: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = text?.let { { Text(it) } },
        confirmButton = {
            TextButton(
                onClick = {
                    onDismiss()
                    onConfirm()
                }
            ) { Text(action) }
        },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

@Composable
fun lastPractised(piece: Piece): String {
    val zone = ZoneId.systemDefault()
    val days = piece.lastPractised?.let { daysBetween(it, LocalDate.now(zone), zone) }
    return when (days) {
        null -> stringResource(R.string.last_never)
        0 -> stringResource(R.string.last_today)
        1 -> stringResource(R.string.last_yesterday)
        else -> pluralStringResource(R.plurals.last_days, days, days)
    }
}

/** Calendar days, so that last night is "yesterday" even if it is only nine hours ago. */
internal fun daysBetween(then: Instant, today: LocalDate, zone: ZoneId): Int =
    ChronoUnit.DAYS.between(then.atZone(zone).toLocalDate(), today).toInt().coerceAtLeast(0)
