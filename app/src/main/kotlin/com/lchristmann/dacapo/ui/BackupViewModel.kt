package com.lchristmann.dacapo.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lchristmann.dacapo.R
import com.lchristmann.dacapo.data.Backup
import com.lchristmann.dacapo.data.InvalidBackupException
import com.lchristmann.dacapo.data.LibraryRepository
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class BackupState(
    /** A checked file that waits for the user's confirmation. */
    val pending: Backup? = null,
    /** A string resource to show once. */
    val message: Int? = null
)

class BackupViewModel(private val repository: LibraryRepository, private val io: CoroutineDispatcher = Dispatchers.IO) :
    ViewModel() {
    private val mutableState = MutableStateFlow(BackupState())
    val state: StateFlow<BackupState> = mutableState.asStateFlow()

    fun export(open: () -> OutputStream?) = viewModelScope.launch {
        val text = repository.exportBackup().encode()
        val message = try {
            withContext(io) { open()?.use { it.write(text.toByteArray()) } ?: throw IOException("No stream") }
            R.string.settings_exported
        } catch (_: IOException) {
            R.string.settings_export_failed
        }
        mutableState.update { it.copy(message = message) }
    }

    fun read(open: () -> InputStream?) = viewModelScope.launch {
        mutableState.value = try {
            val text = withContext(io) {
                open()?.use { it.readBytes().decodeToString() }
                    ?: throw IOException("No stream")
            }
            BackupState(pending = Backup.decode(text))
        } catch (_: IOException) {
            BackupState(message = R.string.settings_restore_failed)
        } catch (_: InvalidBackupException) {
            BackupState(message = R.string.settings_restore_failed)
        }
    }

    fun restore(backup: Backup) = viewModelScope.launch {
        repository.restoreBackup(backup)
        mutableState.value = BackupState(message = R.string.settings_restored)
    }

    fun cancelRestore() = mutableState.update { it.copy(pending = null) }

    fun messageShown() = mutableState.update { it.copy(message = null) }
}
