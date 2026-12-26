package com.lchristmann.dacapo.ui

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.lchristmann.dacapo.R
import com.lchristmann.dacapo.ui.piece.EditPieceScreen
import com.lchristmann.dacapo.ui.piece.PieceScreen
import com.lchristmann.dacapo.ui.practice.PracticeScreen
import com.lchristmann.dacapo.ui.search.SearchScreen
import com.lchristmann.dacapo.ui.setlists.SetlistScreen
import com.lchristmann.dacapo.ui.settings.SettingsScreen
import com.lchristmann.dacapo.ui.share.ShareScreen
import kotlinx.serialization.Serializable

@Serializable
data object HomeKey : NavKey

@Serializable
data class PieceKey(val id: Long) : NavKey

/** Without an [id] this creates a piece, preselecting [collectionId] and filled with what was shared. */
@Serializable
data class EditPieceKey(
    val id: Long? = null,
    val collectionId: Long? = null,
    val url: String = "",
    val title: String = ""
) : NavKey

@Serializable
data class PracticeKey(val pieceIds: List<Long>) : NavKey

@Serializable
data class SetlistKey(val id: Long) : NavKey

@Serializable
data object SearchKey : NavKey

@Serializable
data object SettingsKey : NavKey

@Serializable
data class ShareKey(val url: String, val title: String) : NavKey

/** [onLeave] ends the activity, which returns to the browser when the app was opened through the share sheet. */
@Composable
fun DacapoNavigation(library: LibraryViewModel, backup: BackupViewModel, start: NavKey, onLeave: () -> Unit) {
    val snapshot by library.library.collectAsStateWithLifecycle()
    val current = snapshot ?: return
    val backStack = rememberNavBackStack(start)
    val context = LocalContext.current
    val resources = LocalResources.current
    val open: (NavKey) -> Unit = { key -> if (backStack.lastOrNull() != key) backStack.add(key) }
    val back: () -> Unit = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) else onLeave() }

    NavDisplay(
        backStack = backStack,
        onBack = back,
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator()
        ),
        entryProvider = entryProvider {
            entry<HomeKey> { HomeScreen(current, library, backup, open) }
            entry<PieceKey> { key -> PieceScreen(current, key.id, library, open, back) }
            entry<EditPieceKey> { key ->
                EditPieceScreen(
                    library = current,
                    key = key,
                    onSave = {
                        library.savePiece(it)
                        if (start is ShareKey) onLeave() else back()
                    },
                    onDelete = {
                        library.deletePiece(it)
                        backStack.removeAll { entry -> entry is EditPieceKey || entry is PieceKey }
                    },
                    onBack = back
                )
            }
            entry<PracticeKey> { key -> PracticeScreen(current, key.pieceIds, library, back) }
            entry<SetlistKey> { key -> SetlistScreen(current, key.id, library, open, back) }
            entry<SearchKey> { SearchScreen(current, open, back) }
            entry<SettingsKey> { SettingsScreen(current, library, backup, back) }
            entry<ShareKey> { key ->
                ShareScreen(
                    library = current,
                    url = key.url,
                    onNew = { open(EditPieceKey(url = key.url, title = key.title)) },
                    onAttach = { piece ->
                        library.addLink(piece.id, key.url)
                        val text = resources.getString(R.string.share_added, piece.title)
                        Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
                        onLeave()
                    },
                    onBack = back
                )
            }
        }
    )
}
