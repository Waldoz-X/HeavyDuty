package com.example.heavyduty.core.domain.usecase

import com.example.heavyduty.core.domain.model.AutoBackupResult
import com.example.heavyduty.core.domain.model.BackupFailure
import com.example.heavyduty.core.domain.model.BackupFolderException
import com.example.heavyduty.core.domain.model.Clock
import com.example.heavyduty.core.domain.model.backupFileName
import com.example.heavyduty.core.domain.model.backupsToDelete
import com.example.heavyduty.core.domain.model.isBackupDue
import com.example.heavyduty.core.domain.repository.AutoBackupRepository
import com.example.heavyduty.core.domain.repository.BackupFolder
import com.example.heavyduty.core.domain.repository.BackupRepository
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Writes a copy if one is due ([force] = "Hacer copia ahora" or a new folder), keeps the newest
 * ones and remembers how it went. It only reads the user's data — the same snapshot as Exportar —
 * and only ever deletes its own older copies. The daily check, Profile and Home all run it.
 */
class RunAutoBackupUseCase @Inject constructor(
    private val backup: BackupRepository,
    private val folder: BackupFolder,
    private val autoBackups: AutoBackupRepository,
    private val clock: Clock
) {
    /** [zone] names the file by local time; a parameter only so tests can pin it. */
    suspend operator fun invoke(force: Boolean, zone: ZoneId = ZoneId.systemDefault()): AutoBackupResult = oneAtATime.withLock {
        // Read inside the lock: a run that waited behind another sees the copy it just made.
        val state = autoBackups.state.first()
        val folderUri = state.folderUri ?: return@withLock AutoBackupResult.NotDue
        val now = clock.nowMillis()
        if (!force && !isBackupDue(now, state)) return@withLock AutoBackupResult.NotDue
        val name = backupFileName(LocalDateTime.ofInstant(Instant.ofEpochMilli(now), zone))
        try {
            folder.write(folderUri, name, backup.exportSnapshot())
            autoBackups.update { it.copy(lastSuccessAt = now, lastFailure = null, failureNoticeDismissed = false) }
            pruneOldCopies(folderUri)
            AutoBackupResult.Saved(name)
        } catch (e: BackupFolderException) {
            autoBackups.update { it.copy(lastFailure = BackupFailure(now, e.reason), failureNoticeDismissed = false) }
            AutoBackupResult.Failed(e.reason)
        }
    }

    /** The copy is already safe; a cleanup that fails just leaves an extra old file until next time. */
    private suspend fun pruneOldCopies(folderUri: String) {
        try {
            backupsToDelete(folder.list(folderUri)).forEach { folder.delete(folderUri, it) }
        } catch (_: BackupFolderException) {
            // Nothing to undo: next week's run tries again.
        }
    }

    private companion object {
        /**
         * One copy at a time in the app, whichever instance runs it: turning the backup on and the
         * daily check starting together wrote two copies in the same second.
         */
        val oneAtATime = Mutex()
    }
}
