package com.lchristmann.dacapo.ui.settings

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lchristmann.dacapo.BuildConfig
import com.lchristmann.dacapo.R
import com.lchristmann.dacapo.domain.Library
import com.lchristmann.dacapo.ui.BackupViewModel
import com.lchristmann.dacapo.ui.LibraryViewModel
import com.lchristmann.dacapo.ui.components.ConfirmDialog
import com.lchristmann.dacapo.ui.components.ReorderableNames
import com.lchristmann.dacapo.ui.components.SectionTitle
import com.lchristmann.dacapo.ui.components.TopActions
import com.lchristmann.dacapo.ui.theme.LocalWorld
import com.lchristmann.dacapo.ui.theme.WorldScreen
import java.time.LocalDate

@Composable
fun SettingsScreen(library: Library, viewModel: LibraryViewModel, backup: BackupViewModel, onBack: () -> Unit) {
    val resolver = LocalContext.current.contentResolver
    val export = rememberLauncherForActivityResult(CreateDocument("application/json")) { uri ->
        if (uri != null) backup.export { resolver.openOutputStream(uri, "wt") }
    }
    WorldScreen(null) {
        val world = LocalWorld.current
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            TopActions(onBack)
            Column(
                Modifier
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                Arrangement.spacedBy(12.dp)
            ) {
                Text(stringResource(R.string.settings), style = MaterialTheme.typography.displayMedium)
                if (library.instruments.isNotEmpty()) {
                    SectionTitle(stringResource(R.string.tab_instruments), Modifier.padding(top = 20.dp))
                    ReorderableNames(library.instruments, { it.id }, viewModel::orderInstruments) {
                        Text(it.name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    }
                }
                SectionTitle(stringResource(R.string.settings_backup), Modifier.padding(top = 20.dp))
                Text(stringResource(R.string.settings_backup_hint), color = world.muted)
                Button({ export.launch("dacapo-${LocalDate.now()}.dacapo.json") }) {
                    Text(stringResource(R.string.settings_export))
                }
                RestoreFlow(library, backup) { pick ->
                    OutlinedButton(pick) { Text(stringResource(R.string.settings_restore)) }
                }
                Text(
                    stringResource(R.string.settings_about, BuildConfig.VERSION_NAME),
                    Modifier.padding(top = 32.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = world.muted
                )
            }
        }
    }
}

/** Pick a file, see what is in it, confirm. [trigger] draws whatever starts this. */
@Composable
fun RestoreFlow(library: Library, backup: BackupViewModel, trigger: @Composable (pick: () -> Unit) -> Unit) {
    val context = LocalContext.current
    val state by backup.state.collectAsStateWithLifecycle()
    val import = rememberLauncherForActivityResult(OpenDocument()) { uri ->
        if (uri != null) backup.read { context.contentResolver.openInputStream(uri) }
    }
    // File managers disagree on the type of a JSON file, so every file may be picked; the content is checked anyway.
    trigger { import.launch(arrayOf("*/*")) }

    state.message?.let { message ->
        LaunchedEffect(message) {
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            backup.messageShown()
        }
    }
    state.pending?.let { pending ->
        val count = pending.instruments.sumOf { i -> i.collections.sumOf { it.pieces.size } }
        val inFile = pluralStringResource(R.plurals.pieces_count, count, count)
        val inApp = pluralStringResource(R.plurals.pieces_count, library.placed.size, library.placed.size)
        ConfirmDialog(
            title = stringResource(R.string.settings_restore_question),
            text = stringResource(R.string.settings_restore_hint, inFile, inApp),
            action = stringResource(R.string.settings_restore_action),
            onConfirm = { backup.restore(pending) },
            onDismiss = backup::cancelRestore
        )
    }
}
