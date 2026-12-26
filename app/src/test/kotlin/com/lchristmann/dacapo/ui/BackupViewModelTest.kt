package com.lchristmann.dacapo.ui

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.lchristmann.dacapo.R
import com.lchristmann.dacapo.domain.InstrumentStyle
import com.lchristmann.dacapo.inMemoryDatabase
import com.lchristmann.dacapo.repositoryOn
import java.io.ByteArrayOutputStream
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class BackupViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val database = inMemoryDatabase()
    private val repository = repositoryOn(database)
    private val viewModel by lazy { BackupViewModel(repository, dispatcher) }

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() {
        database.close()
        Dispatchers.resetMain()
    }

    @Test
    fun `what is exported can be read, confirmed and restored`() = runTest {
        val piano = repository.addInstrument("Piano", InstrumentStyle.KEYS)
        val file = ByteArrayOutputStream()
        viewModel.export { file }.join()
        assertEquals(R.string.settings_exported, viewModel.state.value.message)
        viewModel.messageShown()
        assertNull(viewModel.state.value.message)

        repository.deleteInstrument(piano)
        viewModel.read { file.toByteArray().inputStream() }.join()
        val pending = viewModel.state.value.pending!!
        assertEquals(0, repository.library.first().instruments.size)

        viewModel.restore(pending).join()
        assertEquals(BackupState(message = R.string.settings_restored), viewModel.state.value)
        assertEquals("Piano", repository.library.first().instruments.single().name)
    }

    @Test
    fun `nothing happens to the library before confirming`() = runTest {
        val file = repository.exportBackup().encode()
        viewModel.read { file.byteInputStream() }.join()
        viewModel.cancelRestore()
        assertEquals(BackupState(), viewModel.state.value)
    }

    @Test
    fun `problems with files are reported, not thrown`() = runTest {
        viewModel.read { "nonsense".byteInputStream() }.join()
        assertEquals(BackupState(message = R.string.settings_restore_failed), viewModel.state.value)
        viewModel.read { null }.join()
        assertEquals(BackupState(message = R.string.settings_restore_failed), viewModel.state.value)
        viewModel.export { throw IOException("Disk full") }.join()
        assertEquals(R.string.settings_export_failed, viewModel.state.value.message)
    }
}
