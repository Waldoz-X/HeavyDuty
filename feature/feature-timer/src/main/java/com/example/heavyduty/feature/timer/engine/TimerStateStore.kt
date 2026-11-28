package com.example.heavyduty.feature.timer.engine

import android.content.Context
import androidx.core.content.edit
import com.example.heavyduty.feature.timer.domain.model.TimerMode
import com.example.heavyduty.feature.timer.presentation.TimerUiState
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** A timer as it was when it last changed, and when that was on [TimerClock]. */
data class SavedTimer(val state: TimerUiState, val savedAtMillis: Long)

/**
 * Where [TimerEngine] keeps its timer, so a rest under way outlives the app being closed by the
 * system: the engine lives in memory, and losing it lost the rest with it.
 */
interface TimerStateStore {
    fun save(timer: SavedTimer)
    fun load(): SavedTimer?
}

class PrefsTimerStateStore @Inject constructor(@param:ApplicationContext context: Context) : TimerStateStore {
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    override fun save(timer: SavedTimer) {
        val state = timer.state
        prefs.edit {
            putString(KEY_MODE, state.mode.name)
            putInt(KEY_TOTAL, state.totalSeconds)
            putInt(KEY_REMAINING, state.remainingSeconds)
            putInt(KEY_ELAPSED, state.elapsedSeconds)
            putBoolean(KEY_RUNNING, state.isRunning)
            putBoolean(KEY_PAUSED, state.isPaused)
            putInt(KEY_ROUNDS, state.rounds)
            putInt(KEY_ROUND, state.currentRound)
            putLong(KEY_SAVED_AT, timer.savedAtMillis)
        }
    }

    override fun load(): SavedTimer? {
        val mode = prefs.getString(KEY_MODE, null)?.let { name -> TimerMode.entries.find { it.name == name } } ?: return null
        val state = TimerUiState(
            mode = mode,
            totalSeconds = prefs.getInt(KEY_TOTAL, 0),
            remainingSeconds = prefs.getInt(KEY_REMAINING, 0),
            elapsedSeconds = prefs.getInt(KEY_ELAPSED, 0),
            isRunning = prefs.getBoolean(KEY_RUNNING, false),
            isPaused = prefs.getBoolean(KEY_PAUSED, false),
            rounds = prefs.getInt(KEY_ROUNDS, 1),
            currentRound = prefs.getInt(KEY_ROUND, 1)
        )
        return SavedTimer(state, prefs.getLong(KEY_SAVED_AT, 0L))
    }

    private companion object {
        const val PREFS = "timer_state"
        const val KEY_MODE = "mode"
        const val KEY_TOTAL = "total"
        const val KEY_REMAINING = "remaining"
        const val KEY_ELAPSED = "elapsed"
        const val KEY_RUNNING = "running"
        const val KEY_PAUSED = "paused"
        const val KEY_ROUNDS = "rounds"
        const val KEY_ROUND = "round"
        const val KEY_SAVED_AT = "savedAt"
    }
}

/**
 * The timer [saved] describes, [now] on the same clock: a running one with the time that went by
 * since. One whose time ran out meanwhile — or saved before the phone restarted, when the clock
 * starts again from zero — is back at its start: alerting late, long after, helps nobody.
 */
internal fun SavedTimer.resumedAt(now: Long): TimerUiState {
    if (!state.isRunning) return state
    val passedMillis = now - savedAtMillis
    if (passedMillis < 0) return state.stoppedAtStart()
    return if (state.mode == TimerMode.STOPWATCH) {
        state.copy(elapsedSeconds = state.elapsedSeconds + (passedMillis / MILLIS_PER_SECOND).toInt())
    } else {
        val leftMillis = state.remainingSeconds * MILLIS_PER_SECOND - passedMillis
        if (leftMillis <=
            0
        ) {
            state.stoppedAtStart()
        } else {
            state.copy(remainingSeconds = ((leftMillis + MILLIS_PER_SECOND - 1) / MILLIS_PER_SECOND).toInt())
        }
    }
}

private fun TimerUiState.stoppedAtStart() =
    copy(remainingSeconds = totalSeconds, elapsedSeconds = 0, isRunning = false, isPaused = false, currentRound = 1)

/** What makes a timer worth saving again: everything but the seconds ticking by. */
internal fun TimerUiState.shape(): TimerUiState = copy(remainingSeconds = 0, elapsedSeconds = 0)
