package com.example.heavyduty.core.domain.usecase

import com.example.heavyduty.core.domain.model.AutoBackupResult
import com.example.heavyduty.core.domain.model.AutoBackupState
import com.example.heavyduty.core.domain.model.BACKUPS_KEPT
import com.example.heavyduty.core.domain.model.BackupFailure
import com.example.heavyduty.core.domain.model.BackupFailureReason
import com.example.heavyduty.core.domain.model.BackupFolderException
import com.example.heavyduty.core.domain.model.Clock
import com.example.heavyduty.core.domain.model.backupFileName
import com.example.heavyduty.core.domain.model.isAutoBackupFile
import com.example.heavyduty.core.domain.repository.AutoBackupRepository
import com.example.heavyduty.core.domain.repository.BackupFolder
import com.example.heavyduty.core.domain.repository.BackupImportResult
import com.example.heavyduty.core.domain.repository.BackupRepository
import java.time.LocalDateTime
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** One backup run: what it writes, what it remembers, and that it never touches the user's data. */
class RunAutoBackupTest {

    private val now = LocalDateTime.of(2026, 12, 1, 9, 30, 15).toInstant(ZoneOffset.UTC).toEpochMilli()
    private val clock = Clock { now }

    private class Backups : BackupRepository {
        var imports = 0
        override suspend fun exportSnapshot() = """{"routines":[]}"""
        override suspend fun importSnapshot(json: String): BackupImportResult {
            imports++
            return BackupImportResult(0, 0, 0, 0, skippedReferences = 0)
        }
    }

    private class Folder(var failWith: BackupFailureReason? = null) : BackupFolder {
        val files = linkedMapOf<String, String>()
        override suspend fun adopt(folderUri: String) = "Respaldos"
        override suspend fun release(folderUri: String) = Unit
        override suspend fun list(folderUri: String) = files.keys.toList().also { fail() }
        override suspend fun write(folderUri: String, name: String, content: String) {
            fail()
            files[name] = content
        }
        override suspend fun delete(folderUri: String, name: String) {
            files -= name
        }
        private fun fail() = failWith?.let { throw BackupFolderException(it) }
    }

    private class State(initial: AutoBackupState) : AutoBackupRepository {
        override val state = MutableStateFlow(initial)
        override suspend fun update(change: (AutoBackupState) -> AutoBackupState) = state.update(change)
        override fun scheduleChecks(enabled: Boolean) = Unit
    }

    private val backups = Backups()
    private val folder = Folder()
    private val state = State(AutoBackupState(folderUri = "content://tree/Respaldos"))

    private fun run(force: Boolean = false) = runBlocking { RunAutoBackupUseCase(backups, folder, state, clock)(force, ZoneOffset.UTC) }

    @Test
    fun aDueCopyIsWrittenAndRemembered() {
        assertEquals(AutoBackupResult.Saved("HeavyDuty-respaldo-2026-12-01-093015.json"), run())
        assertEquals("""{"routines":[]}""", folder.files["HeavyDuty-respaldo-2026-12-01-093015.json"])
        assertEquals(now, state.state.value.lastSuccessAt)
        assertEquals(0, backups.imports)
    }

    @Test
    fun aCopyThatIsntDueWaitsUnlessForced() {
        state.state.update { it.copy(lastSuccessAt = now - 1_000) }

        assertEquals(AutoBackupResult.NotDue, run())
        assertTrue(folder.files.isEmpty())
        assertTrue(run(force = true) is AutoBackupResult.Saved)
    }

    @Test
    fun withoutAFolderNothingHappens() {
        state.state.value = AutoBackupState()

        assertEquals(AutoBackupResult.NotDue, run(force = true))
    }

    @Test
    fun aFailureIsRememberedWithItsReasonAndKeepsTheLastGoodDate() {
        state.state.update { it.copy(lastSuccessAt = 1L, failureNoticeDismissed = true) }
        folder.failWith = BackupFailureReason.NO_PERMISSION

        assertEquals(AutoBackupResult.Failed(BackupFailureReason.NO_PERMISSION), run())
        assertEquals(1L, state.state.value.lastSuccessAt)
        assertEquals(BackupFailure(now, BackupFailureReason.NO_PERMISSION), state.state.value.lastFailure)
        assertEquals(false, state.state.value.failureNoticeDismissed)

        folder.failWith = null
        run()
        assertNull(state.state.value.lastFailure)
    }

    @Test
    fun onlyTheFiveNewestCopiesStayAndOtherFilesAreLeftAlone() {
        (1..6).forEach { folder.files[backupFileName(LocalDateTime.of(2026, 11, it, 8, 0))] = "{}" }
        folder.files["mis-notas.txt"] = "hola"

        run()

        assertEquals(BACKUPS_KEPT, folder.files.keys.count(::isAutoBackupFile))
        assertEquals("hola", folder.files["mis-notas.txt"])
        assertTrue("HeavyDuty-respaldo-2026-12-01-093015.json" in folder.files)
    }

    @Test
    fun twoRunsAtOnceMakeOneCopy() {
        runBlocking {
            listOf(
                async(Dispatchers.Default) { RunAutoBackupUseCase(backups, folder, state, clock)(force = false, zone = ZoneOffset.UTC) },
                async(Dispatchers.Default) { RunAutoBackupUseCase(backups, folder, state, clock)(force = false, zone = ZoneOffset.UTC) }
            ).awaitAll()
        }

        assertEquals(1, folder.files.size)
    }
}
