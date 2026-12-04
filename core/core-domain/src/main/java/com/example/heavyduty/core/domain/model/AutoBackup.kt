package com.example.heavyduty.core.domain.model

import com.example.heavyduty.core.domain.repository.AutoBackupRepository
import com.example.heavyduty.core.domain.repository.BackupFolder
import com.example.heavyduty.core.domain.repository.BackupRepository
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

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

/**
 * Only names like [backupFileName]'s count as ours — also with the " (1)" a folder adds to a name
 * that's taken, so such a copy is cleaned up too. Anything else in the folder is the user's.
 */
fun isAutoBackupFile(name: String): Boolean = BACKUP_FILE.matches(name)

/** Our copies beyond the [keep] newest — the only files the cleanup ever removes. */
fun backupsToDelete(names: List<String>, keep: Int = BACKUPS_KEPT): List<String> =
    names.filter(::isAutoBackupFile).sortedDescending().drop(keep)

/** Home suggests the backup once someone has trained a few times and hasn't turned it on. */
fun shouldSuggestAutoBackup(finishedWorkouts: Int, state: AutoBackupState): Boolean =
    !state.isEnabled && !state.suggestionDismissed && finishedWorkouts >= SUGGEST_AFTER_WORKOUTS

/**
 * Days since the last good copy once that's [OVERDUE_AFTER_MS] or more; null otherwise. The daily
 * check never ran — a phone that stops apps in the background — so nothing "failed", yet the user
 * isn't protected: they must hear about it.
 */
fun overdueDays(now: Long, state: AutoBackupState): Int? {
    val last = state.lastSuccessAt ?: return null
    val elapsed = now - last
    return if (state.isEnabled && elapsed >= OVERDUE_AFTER_MS) (elapsed / MS_PER_DAY).toInt() else null
}

/** What the backup has to tell the user on Home: a problem first, the one-time suggestion last. */
sealed interface BackupAttention {
    data class Failed(val reason: BackupFailureReason) : BackupAttention
    data class Overdue(val days: Int) : BackupAttention
    data object Suggest : BackupAttention
}

/** A problem shows until the next good copy, unless closed (Profile keeps showing it). */
fun backupAttention(now: Long, state: AutoBackupState, finishedWorkouts: Int): BackupAttention? {
    val failure = state.lastFailure?.takeIf { state.isEnabled }
    val overdue = overdueDays(now, state)
    return when {
        !state.failureNoticeDismissed && failure != null -> BackupAttention.Failed(failure.reason)
        !state.failureNoticeDismissed && overdue != null -> BackupAttention.Overdue(overdue)
        shouldSuggestAutoBackup(finishedWorkouts, state) -> BackupAttention.Suggest
        else -> null
    }
}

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
): AutoBackupResult = oneAtATime.withLock {
    // Read inside the lock: a run that waited behind another sees the copy it just made.
    val state = autoBackups.state.first()
    val folderUri = state.folderUri ?: return@withLock AutoBackupResult.NotDue
    val now = clock.nowMillis()
    if (!force && !isBackupDue(now, state)) return@withLock AutoBackupResult.NotDue
    val name = backupFileName(LocalDateTime.ofInstant(Instant.ofEpochMilli(now), zone))
    try {
        folder.write(folderUri, name, backup.exportSnapshot())
        autoBackups.update { it.copy(lastSuccessAt = now, lastFailure = null, failureNoticeDismissed = false) }
        pruneOldCopies(folder, folderUri)
        AutoBackupResult.Saved(name)
    } catch (e: BackupFolderException) {
        autoBackups.update { it.copy(lastFailure = BackupFailure(now, e.reason), failureNoticeDismissed = false) }
        AutoBackupResult.Failed(e.reason)
    }
}

/**
 * Turns the backup on with [folderUri] (or moves it there): keeps access to the folder, drops the
 * old one, starts the daily check and makes the first copy right away. Throws
 * BackupFolderException when the folder can't be used — then nothing changes.
 */
suspend fun enableAutoBackup(
    folderUri: String,
    backup: BackupRepository,
    folder: BackupFolder,
    autoBackups: AutoBackupRepository,
    clock: Clock,
    zone: ZoneId
): AutoBackupResult {
    val name = folder.adopt(folderUri)
    val previous = autoBackups.state.first().folderUri
    if (previous != null && previous != folderUri) folder.release(previous)
    autoBackups.update { it.copy(folderUri = folderUri, folderName = name, lastFailure = null, failureNoticeDismissed = false) }
    autoBackups.scheduleChecks(enabled = true)
    return runAutoBackup(backup, folder, autoBackups, clock, zone, force = true)
}

/** Turns the backup off: no more copies; the ones already made stay where they are. */
suspend fun disableAutoBackup(folder: BackupFolder, autoBackups: AutoBackupRepository) {
    autoBackups.state.first().folderUri?.let { folder.release(it) }
    autoBackups.update { it.copy(folderUri = null, folderName = null, lastFailure = null, failureNoticeDismissed = false) }
    autoBackups.scheduleChecks(enabled = false)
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
private val BACKUP_FILE = Regex("""HeavyDuty-respaldo-\d{4}-\d{2}-\d{2}-\d{6}( \(\d+\))?\.json""")

/**
 * One copy at a time in the app: turning the backup on and the daily check starting together
 * wrote two copies in the same second.
 */
private val oneAtATime = Mutex()
private const val SUGGEST_AFTER_WORKOUTS = 3
private const val DAYS_BETWEEN_COPIES = 7L
private const val MS_PER_DAY = 86_400_000L
const val BACKUP_INTERVAL_MS = DAYS_BETWEEN_COPIES * MS_PER_DAY

/** A weekly copy plus a few days' grace: later than this, something's stopping it. */
private const val OVERDUE_AFTER_DAYS = 10L
const val OVERDUE_AFTER_MS = OVERDUE_AFTER_DAYS * MS_PER_DAY
