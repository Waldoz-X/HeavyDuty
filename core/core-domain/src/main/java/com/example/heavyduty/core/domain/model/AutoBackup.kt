package com.example.heavyduty.core.domain.model

import java.time.LocalDateTime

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

const val BACKUPS_KEPT = 5
private const val BACKUP_PREFIX = "HeavyDuty-respaldo-"
private val BACKUP_FILE = Regex("""HeavyDuty-respaldo-\d{4}-\d{2}-\d{2}-\d{6}( \(\d+\))?\.json""")

private const val SUGGEST_AFTER_WORKOUTS = 3
private const val DAYS_BETWEEN_COPIES = 7L
private const val MS_PER_DAY = 86_400_000L
const val BACKUP_INTERVAL_MS = DAYS_BETWEEN_COPIES * MS_PER_DAY

/** A weekly copy plus a few days' grace: later than this, something's stopping it. */
private const val OVERDUE_AFTER_DAYS = 10L
const val OVERDUE_AFTER_MS = OVERDUE_AFTER_DAYS * MS_PER_DAY
