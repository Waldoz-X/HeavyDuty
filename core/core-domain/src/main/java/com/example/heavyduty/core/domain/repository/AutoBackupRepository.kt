package com.example.heavyduty.core.domain.repository

import com.example.heavyduty.core.domain.model.AutoBackupState
import kotlinx.coroutines.flow.Flow

/** The automatic backup's settings and memory on this phone (see AutoBackupState). */
interface AutoBackupRepository {
    val state: Flow<AutoBackupState>

    suspend fun update(change: (AutoBackupState) -> AutoBackupState)

    /** Runs the backup check periodically from now on (folder chosen), or stops it (turned off). */
    fun scheduleChecks(enabled: Boolean)
}

/**
 * The folder the user chose for the copies. Every call throws BackupFolderException, with a reason
 * the user can act on, when the folder is gone, the permission was lost or there's no room.
 */
interface BackupFolder {
    /** Keeps access to [folderUri] across restarts and returns the name to show for it. */
    suspend fun adopt(folderUri: String): String

    /** Gives up the access kept for [folderUri] (turned off or another folder chosen). */
    suspend fun release(folderUri: String)

    suspend fun list(folderUri: String): List<String>

    suspend fun write(folderUri: String, name: String, content: String)

    suspend fun delete(folderUri: String, name: String)
}
