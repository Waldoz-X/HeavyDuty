package com.example.heavyduty.core.domain.repository

/**
 * Exports/imports the user's own training data (custom exercises, routines, workout history,
 * body weight log) as a portable JSON snapshot — no server, no account, just a file the user
 * controls. Import is purely additive: nothing existing is ever deleted or overwritten, so a
 * botched or repeated import can duplicate data but can never destroy it.
 *
 * The calendar travels too: the weekly plan and its changes on single dates, both tied to their
 * routines by name and creation time.
 *
 * Not covered: Programs/ProgramWeeks and user preferences — a session's
 * link back to the routine it came from is also dropped, since the routine is re-created with
 * a new id on import. The session's own data (name, sets, duration) is preserved regardless.
 */
interface BackupRepository {
    suspend fun exportSnapshot(): String
    suspend fun importSnapshot(json: String): BackupImportResult
}

data class BackupImportResult(
    val customExercisesImported: Int,
    val routinesImported: Int,
    val sessionsImported: Int,
    val bodyWeightEntriesImported: Int,
    /** Weekly-plan entries and date changes added. */
    val calendarEntriesImported: Int = 0,
    val skippedReferences: Int,
    /** Routines, workouts and weigh-ins already on this device (e.g. the same backup imported twice), left as they were. */
    val alreadyPresent: Int = 0
)
