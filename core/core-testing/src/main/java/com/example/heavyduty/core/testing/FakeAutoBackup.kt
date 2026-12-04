package com.example.heavyduty.core.testing

import com.example.heavyduty.core.domain.model.AutoBackupState
import com.example.heavyduty.core.domain.model.BackupFailureReason
import com.example.heavyduty.core.domain.model.BackupFolderException
import com.example.heavyduty.core.domain.repository.AutoBackupRepository
import com.example.heavyduty.core.domain.repository.BackupFolder
import com.example.heavyduty.core.domain.repository.BackupImportResult
import com.example.heavyduty.core.domain.repository.BackupRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** The automatic backup's memory, in memory; [scheduled] tells whether checks would run. */
class FakeAutoBackupRepository(initial: AutoBackupState = AutoBackupState()) : AutoBackupRepository {
    override val state = MutableStateFlow(initial)
    var scheduled = false

    override suspend fun update(change: (AutoBackupState) -> AutoBackupState) = state.update(change)

    override fun scheduleChecks(enabled: Boolean) {
        scheduled = enabled
    }
}

/** A folder as a map of file names to contents; [failWith] makes every call fail like a real one would. */
class FakeBackupFolder(val files: MutableMap<String, String> = linkedMapOf(), var failWith: BackupFailureReason? = null) : BackupFolder {
    val adopted = mutableSetOf<String>()

    override suspend fun adopt(folderUri: String): String {
        check()
        adopted += folderUri
        return folderUri.substringAfterLast('/')
    }

    override suspend fun release(folderUri: String) {
        adopted -= folderUri
    }

    override suspend fun list(folderUri: String): List<String> {
        check()
        return files.keys.toList()
    }

    override suspend fun write(folderUri: String, name: String, content: String) {
        check()
        files[name] = content
    }

    override suspend fun delete(folderUri: String, name: String) {
        check()
        files -= name
    }

    private fun check() {
        failWith?.let { throw BackupFolderException(it) }
    }
}

/** Exportar as a fixed snapshot; importing is counted, so a test can prove a backup never imports. */
class FakeBackupRepository(var snapshot: String = """{"version":1}""") : BackupRepository {
    var exports = 0
    var imports = 0

    override suspend fun exportSnapshot(): String {
        exports++
        return snapshot
    }

    override suspend fun importSnapshot(json: String): BackupImportResult {
        imports++
        return BackupImportResult(0, 0, 0, 0, skippedReferences = 0)
    }
}
