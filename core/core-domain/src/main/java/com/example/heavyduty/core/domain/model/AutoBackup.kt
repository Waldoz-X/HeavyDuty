package com.example.heavyduty.core.domain.model

import com.example.heavyduty.core.domain.repository.AutoBackupRepository
import com.example.heavyduty.core.domain.repository.BackupFolder
import com.example.heavyduty.core.domain.repository.BackupRepository
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.flow.first

/**
 * The automatic backup's memory on this phone: the folder the user chose (none = off), the last
 * good copy, the last failure, and which notices they've closed. Never part of Exportar.
 */
data class AutoBackupState(
    val folderUri: String? = null,
    val folderName: String? = null,
    val lastSuccessAt: Long? = null,
    val lastFailure: BackupFailure? = null,
    val failureNoticeDismissed: Boolean = false,
    val suggestionDismissed: Boolean = false
) {
    val isEnabled: Boolean get() = folderUri != null
}

data class BackupFailure(val at: Long, val reason: BackupFailureReason)

/** Why a copy couldn't be written, in terms the user can act on. */
enum class BackupFailureReason { FOLDER_MISSING, NO_PERMISSION, NO_SPACE, OTHER }

/** What the backup folder reports when it can't do what was asked. */
class BackupFolderException(val reason: BackupFailureReason, cause: Throwable? = null) : Exception(reason.name, cause)

/** What one run did. */
sealed interface AutoBackupResult {
    data object NotDue : AutoBackupResult
    data class Saved(val fileName: String) : AutoBackupResult
    data class Failed(val reason: BackupFailureReason) : AutoBackupResult
}

/** A copy is due once a week; right away when there's never been a good one. Never without a folder. */
fun isBackupDue(now: Long, state: AutoBackupState): Boolean {
    if (!state.isEnabled) return false
    val last = state.lastSuccessAt ?: return true
    return now - last >= BACKUP_INTERVAL_MS
}

/** "HeavyDuty-respaldo-2026-12-01-093015.json": sorts by date and says what it is. */
fun backupFileName(at: LocalDateTime): String = "%s%04d-%02d-%02d-%02d%02d%02d.json".format(
    BACKUP_PREFIX,
    at.year,
    at.monthValue,
    at.dayOfMonth,
    at.hour,
    at.minute,
    at.second
)

/** Only names exactly like [backupFileName]'s count as ours; anything else in the folder is the user's. */
fun isAutoBackupFile(name: String): Boolean = BACKUP_FILE.matches(name)

/** Our copies beyond the [keep] newest — the only files the cleanup ever removes. */
fun backupsToDelete(names: List<String>, keep: Int = BACKUPS_KEPT): List<String> =
    names.filter(::isAutoBackupFile).sortedDescending().drop(keep)

/** Home suggests the backup once someone has trained a few times and hasn't turned it on. */
fun shouldSuggestAutoBackup(finishedWorkouts: Int, state: AutoBackupState): Boolean =
    !state.isEnabled && !state.suggestionDismissed && finishedWorkouts >= SUGGEST_AFTER_WORKOUTS

/** Home's failure notice: until the next good copy, unless closed. */
fun showBackupFailureNotice(state: AutoBackupState): Boolean = state.isEnabled && state.lastFailure != null && !state.failureNoticeDismissed

/**
 * Writes a copy if one is due ([force] = "Hacer copia ahora" or a new folder), keeps the newest
 * [BACKUPS_KEPT] and remembers how it went. It only reads the user's data — the same snapshot as
 * Exportar — and only ever deletes its own older copies.
 */
suspend fun runAutoBackup(
    backup: BackupRepository,
    folder: BackupFolder,
    autoBackups: AutoBackupRepository,
    clock: Clock,
    zone: ZoneId,
    force: Boolean
): AutoBackupResult {
    val state = autoBackups.state.first()
    val folderUri = state.folderUri ?: return AutoBackupResult.NotDue
    val now = clock.nowMillis()
    if (!force && !isBackupDue(now, state)) return AutoBackupResult.NotDue
    val name = backupFileName(LocalDateTime.ofInstant(Instant.ofEpochMilli(now), zone))
    return try {
        folder.write(folderUri, name, backup.exportSnapshot())
        autoBackups.update { it.copy(lastSuccessAt = now, lastFailure = null, failureNoticeDismissed = false) }
        pruneOldCopies(folder, folderUri)
        AutoBackupResult.Saved(name)
    } catch (e: BackupFolderException) {
        autoBackups.update { it.copy(lastFailure = BackupFailure(now, e.reason), failureNoticeDismissed = false) }
        AutoBackupResult.Failed(e.reason)
    }
}

/** The copy is already safe; a cleanup that fails just leaves an extra old file until next time. */
private suspend fun pruneOldCopies(folder: BackupFolder, folderUri: String) {
    try {
        backupsToDelete(folder.list(folderUri)).forEach { folder.delete(folderUri, it) }
    } catch (_: BackupFolderException) {
        // Nothing to undo: next week's run tries again.
    }
}

const val BACKUPS_KEPT = 5
private const val BACKUP_PREFIX = "HeavyDuty-respaldo-"
private val BACKUP_FILE = Regex("""HeavyDuty-respaldo-\d{4}-\d{2}-\d{2}-\d{6}\.json""")
private const val SUGGEST_AFTER_WORKOUTS = 3
private const val DAYS_BETWEEN_COPIES = 7L
private const val MS_PER_DAY = 86_400_000L
const val BACKUP_INTERVAL_MS = DAYS_BETWEEN_COPIES * MS_PER_DAY
