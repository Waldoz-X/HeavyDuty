package com.example.heavyduty.core.domain.usecase

import com.example.heavyduty.core.domain.model.AutoBackupResult
import com.example.heavyduty.core.domain.repository.AutoBackupRepository
import com.example.heavyduty.core.domain.repository.BackupFolder
import javax.inject.Inject
import kotlinx.coroutines.flow.first

/**
 * Turns the backup on with a folder (or moves it there): keeps access to the folder, drops the old
 * one, starts the daily check and makes the first copy right away. Throws BackupFolderException
 * when the folder can't be used — then nothing changes.
 */
class EnableAutoBackupUseCase @Inject constructor(
    private val folder: BackupFolder,
    private val autoBackups: AutoBackupRepository,
    private val runAutoBackup: RunAutoBackupUseCase
) {
    suspend operator fun invoke(folderUri: String): AutoBackupResult {
        val name = folder.adopt(folderUri)
        val previous = autoBackups.state.first().folderUri
        if (previous != null && previous != folderUri) folder.release(previous)
        autoBackups.update { it.copy(folderUri = folderUri, folderName = name, lastFailure = null, failureNoticeDismissed = false) }
        autoBackups.scheduleChecks(enabled = true)
        return runAutoBackup(force = true)
    }
}
