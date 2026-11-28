package com.example.heavyduty.feature.history.domain.usecase

import com.example.heavyduty.core.domain.model.WeightUnit
import com.example.heavyduty.core.domain.model.WorkoutSession
import com.example.heavyduty.core.domain.model.WorkoutSet
import com.example.heavyduty.core.domain.model.toKgFrom
import com.example.heavyduty.core.domain.model.weightIn
import com.example.heavyduty.core.domain.repository.WorkoutHealthMirror
import com.example.heavyduty.core.domain.repository.WorkoutRepository
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull

/** The longest a workout can be set to last: a day. Anything longer is the mistake being fixed. */
val MAX_WORKOUT_MINUTES: Int = TimeUnit.DAYS.toMinutes(1).toInt()

/** The highest rep count accepted for a set — guards against a typo like "800". */
const val MAX_REPS = 999

/** One finished workout with its sets, each carrying its exercise. */
class GetWorkoutDetailUseCase @Inject constructor(private val workoutRepository: WorkoutRepository) {
    operator fun invoke(sessionId: Long): Flow<WorkoutSession?> = workoutRepository.getSessionWithSets(sessionId)
}

/**
 * Corrects how long a workout lasted — e.g. one left open overnight before the app ended
 * forgotten workouts at their last set. The start stays; the end moves to match.
 */
class UpdateWorkoutDurationUseCase @Inject constructor(
    private val workoutRepository: WorkoutRepository,
    private val healthMirror: WorkoutHealthMirror = WorkoutHealthMirror.NONE
) {
    /** False (and nothing saved) for a duration outside 1 minute to a day. */
    suspend operator fun invoke(sessionId: Long, minutes: Int): Boolean {
        val session = workoutRepository.getSessionById(sessionId).firstOrNull()
        if (session == null || minutes !in 1..MAX_WORKOUT_MINUTES) return false
        workoutRepository.updateSession(
            session.copy(
                endTime = session.startTime + TimeUnit.MINUTES.toMillis(minutes.toLong()),
                totalDurationSecs = minutes * SECONDS_PER_MINUTE
            )
        )
        healthMirror.workoutSaved(sessionId)
        return true
    }
}

/** Fixes a logged set's weight (kg) and reps; its time, unit and exercise stay as logged. */
class UpdateLoggedSetUseCase @Inject constructor(private val workoutRepository: WorkoutRepository) {
    /**
     * Saves [weight] in [unit], and [reps]. [unit] may differ from the one the set was logged in:
     * that fixes a set logged with the wrong unit (135 typed with kg on, for a lb machine) — the
     * number stays, what it means changes. A weight left as it was shown, in the same unit, keeps
     * the exact kg stored: the field shows it rounded to two decimals, and saving that back would
     * nudge it. False (and nothing saved) for a negative weight or reps outside 1..[MAX_REPS].
     */
    suspend operator fun invoke(set: WorkoutSet, weight: Float, unit: WeightUnit, reps: Int): Boolean {
        if (weight < 0f || reps !in 1..MAX_REPS) return false
        val sameUnit = (set.weightUnit ?: unit) == unit
        val unchanged = sameUnit && set.weight != null && weight == set.weightIn(unit)
        val weightKg = if (unchanged) set.weight else weight.toKgFrom(unit)
        workoutRepository.updateSet(set.copy(weight = weightKg, reps = reps, weightUnit = unit))
        return true
    }
}

/** Deletes a workout from the history, with all its sets (the database cascades them) — and from Health Connect. */
class DeleteWorkoutUseCase @Inject constructor(
    private val workoutRepository: WorkoutRepository,
    private val healthMirror: WorkoutHealthMirror = WorkoutHealthMirror.NONE
) {
    suspend operator fun invoke(sessionId: Long) {
        val session = workoutRepository.getSessionById(sessionId).firstOrNull() ?: return
        workoutRepository.deleteSession(session)
        healthMirror.workoutDeleted(sessionId)
    }
}

private const val SECONDS_PER_MINUTE = 60
