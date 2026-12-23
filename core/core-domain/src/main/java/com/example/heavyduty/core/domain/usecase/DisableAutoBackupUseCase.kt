package com.example.heavyduty.core.domain.usecase

import com.example.heavyduty.core.domain.repository.AutoBackupRepository
import com.example.heavyduty.core.domain.repository.BackupFolder
import javax.inject.Inject
import kotlinx.coroutines.flow.first

/** Turns the backup off: no more copies; the ones already made stay where they are. */
class DisableAutoBackupUseCase @Inject constructor(private val folder: BackupFolder, private val autoBackups: AutoBackupRepository) {
    suspend operator fun invoke() {
        autoBackups.state.first().folderUri?.let { folder.release(it) }
        autoBackups.update { it.copy(folderUri = null, folderName = null, lastFailure = null, failureNoticeDismissed = false) }
        autoBackups.scheduleChecks(enabled = false)
    }
}
