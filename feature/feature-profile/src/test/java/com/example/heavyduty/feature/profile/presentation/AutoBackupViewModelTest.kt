package com.example.heavyduty.feature.profile.presentation

import com.example.heavyduty.core.domain.model.AutoBackupState
import com.example.heavyduty.core.domain.model.BackupFailureReason
import com.example.heavyduty.core.domain.model.isAutoBackupFile
import com.example.heavyduty.core.domain.usecase.DisableAutoBackupUseCase
import com.example.heavyduty.core.domain.usecase.EnableAutoBackupUseCase
import com.example.heavyduty.core.domain.usecase.RunAutoBackupUseCase
import com.example.heavyduty.core.testing.FakeAutoBackupRepository
import com.example.heavyduty.core.testing.FakeBackupFolder
import com.example.heavyduty.core.testing.FakeBackupRepository
import com.example.heavyduty.core.testing.FakeClock
import com.example.heavyduty.core.testing.MainDispatcherRule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Profile's automatic backup: turning it on, backing up now, a bad folder, turning it off. */
class AutoBackupViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val autoBackups = FakeAutoBackupRepository()
    private val folder = FakeBackupFolder()
    private val backups = FakeBackupRepository()
    private val clock = FakeClock(1_800_000_000_000)

    private val run = RunAutoBackupUseCase(backups, folder, autoBackups, clock)

    private fun viewModel() = AutoBackupViewModel(
        autoBackups,
        EnableAutoBackupUseCase(folder, autoBackups, run),
        DisableAutoBackupUseCase(folder, autoBackups),
        run,
        clock
    )

    private val chosen = "content://tree/Respaldos"

    @Test
    fun choosingAFolderTurnsItOnAndBacksUpAtOnce() {
        viewModel().onFolderChosen(chosen)

        val state = autoBackups.state.value
        assertEquals(chosen, state.folderUri)
        assertEquals("Respaldos", state.folderName)
        assertEquals(clock.now, state.lastSuccessAt)
        assertTrue(autoBackups.scheduled)
        assertEquals(1, folder.files.keys.count(::isAutoBackupFile))
        assertEquals(0, backups.imports)
    }

    @Test
    fun backingOutOfThePickerChangesNothing() {
        viewModel().onFolderChosen(null)

        assertEquals(AutoBackupState(), autoBackups.state.value)
        assertFalse(autoBackups.scheduled)
    }

    @Test
    fun aFolderThatCantBeUsedSaysWhyAndStaysOff() {
        folder.failWith = BackupFailureReason.NO_PERMISSION
        val viewModel = viewModel()
        // The screen collects uiState; so does the test, to read what it would show.
        val screen = CoroutineScope(mainDispatcherRule.testDispatcher).launch { viewModel.uiState.collect {} }

        viewModel.onFolderChosen(chosen)

        assertNull(autoBackups.state.value.folderUri)
        assertEquals(BackupFailureReason.NO_PERMISSION, viewModel.uiState.value.pickFailure)
        screen.cancel()
    }

    @Test
    fun backUpNowMakesAnotherCopy() {
        val viewModel = viewModel()
        viewModel.onFolderChosen(chosen)
        clock.advanceBy(1_000)

        viewModel.onBackupNow()

        assertEquals(2, folder.files.keys.count(::isAutoBackupFile))
        assertEquals(clock.now, autoBackups.state.value.lastSuccessAt)
    }

    @Test
    fun turningItOffKeepsTheCopiesAndStopsTheChecks() {
        val viewModel = viewModel()
        viewModel.onFolderChosen(chosen)

        viewModel.onDisable()

        assertNull(autoBackups.state.value.folderUri)
        assertFalse(autoBackups.scheduled)
        assertFalse(chosen in folder.adopted)
        assertEquals(1, folder.files.size)
    }
}
