package com.example.heavyduty.feature.workout.presentation

import androidx.annotation.StringRes
import com.example.heavyduty.core.domain.model.Exercise
import com.example.heavyduty.core.domain.model.Prescription
import com.example.heavyduty.core.domain.model.Routine
import com.example.heavyduty.core.domain.model.RoutineExercise
import com.example.heavyduty.core.domain.model.WeightUnit
import com.example.heavyduty.core.domain.model.WorkoutSet
import com.example.heavyduty.core.domain.model.displayUnit
import com.example.heavyduty.core.domain.model.isUnusuallyHeavy
import com.example.heavyduty.core.domain.model.kgShownIn
import com.example.heavyduty.core.domain.model.toKgFrom
import com.example.heavyduty.core.domain.repository.RestTimerState

/**
 * Immutable UI state for the active workout screen.
 *
 * [completedSets] always mirrors the database (the ViewModel observes the active session), so
 * every screen showing the workout agrees on it. Everything that depends on it — the current
 * set number, per-exercise progress — is derived below instead of stored, so switching
 * exercises can never leave a stale count behind.
 */
data class ActiveWorkoutUiState(
    val sessionId: Long? = null,
    val sessionName: String = "",
    val routineExercises: List<RoutineExercise> = emptyList(),
    val completedSets: List<WorkoutSet> = emptyList(),
    val currentExerciseIndex: Int = 0,
    val repsInput: String = "",
    val weightInput: String = "",
    val isWarmupInput: Boolean = false,
    val effortInput: String = "",
    /** From user preferences — off by default, see feature-profile's "Esfuerzo percibido" card. */
    val effortTrackingEnabled: Boolean = false,
    /** "RIR" or "RPE" — which scale [effortInput] is interpreted in. */
    val preferredEffortScale: String = "RIR",
    /** Per-set toggle for holds/carries — logs durationSecs instead of reps. See [isWorkTimerRunning]. */
    val isTimedInput: Boolean = false,
    val isWorkTimerRunning: Boolean = false,
    val workTimerElapsedSecs: Int = 0,
    val elapsedSeconds: Int = 0,
    val sessionStartTime: Long? = null,
    val isLoading: Boolean = true,
    val isActive: Boolean = false,
    /** True for free workouts, where exercises aren't fixed by a routine and can be added on the fly. */
    val allowAddingExercises: Boolean = false,
    val isPickingExercise: Boolean = false,
    val exercisePickerQuery: String = "",
    val exercisePickerResults: List<Exercise> = emptyList(),
    /** Suggested weight/reps for the current exercise's next set, from prior sessions only. */
    val suggestedPrescription: Prescription? = null,
    /** The current exercise's sets from its last previous session, by set number. */
    val previousSets: Map<Int, WorkoutSet> = emptyMap(),
    /** The shared rest countdown, shown on this screen while it runs. */
    val restTimer: RestTimerState? = null,
    /** Routines the start screen offers to begin. */
    val routines: List<Routine> = emptyList(),
    /** True while a set is being saved, so a double tap can't log it twice. */
    val isLoggingSet: Boolean = false,
    /** A set held back to confirm its weight, far above the exercise's best (see [isUnusuallyHeavy]). */
    val unusualWeight: UnusualWeight? = null
) {
    val currentExercise: RoutineExercise? get() = routineExercises.getOrNull(currentExerciseIndex)

    /** kg or lb of the equipment used for the current exercise (see [RoutineExercise.displayUnit]). */
    val currentUnit: WeightUnit get() = currentExercise?.displayUnit ?: WeightUnit.KG

    /** Number of the next set to log for the current exercise. */
    val currentSetNumber: Int get() = nextSetNumber(currentExercise?.exerciseId, completedSets)

    fun setsFor(exerciseId: Long): List<WorkoutSet> = completedSets.filter { it.exerciseId == exerciseId }

    /** Sets planned by the routine (0 for a free workout, which has no plan). */
    val plannedSetCount: Int get() = routineExercises.sumOf { it.targetSets }

    /** Planned sets already done — extra sets beyond an exercise's target don't count twice. */
    val completedPlannedSetCount: Int
        get() = routineExercises.sumOf { exercise ->
            setsFor(exercise.exerciseId).count { !it.isWarmup }.coerceAtMost(exercise.targetSets)
        }

    /** Values the current set is pre-filled with when the lifter logs it without typing. */
    val currentSetHint: SetHint
        get() {
            val exercise = currentExercise ?: return SetHint()
            val previous = previousSets[currentSetNumber]
            val suggestion = suggestedPrescription
            // Last resort for the load: the working set just done. The first time an exercise is
            // done there's no suggestion, last time or planned weight, and the next row offered
            // 0 kg — one tap on ✓ logged an empty bar. Reps keep the plan as their target.
            val lastToday = setsFor(exercise.exerciseId).filter { !it.isWarmup }.maxByOrNull { it.completedAt ?: 0L }
            // 0 kg means "no weight planned/used", not a load to repeat. Each source says the unit
            // its weight was typed in; a suggestion that changes the load was computed, not typed.
            val (weightKg, typedIn) = suggestion?.weightKg?.takeIf { it > 0f }?.let { kg ->
                kg to previous?.takeIf { it.weight == kg }?.weightUnit
            }
                ?: previous?.weight?.takeIf { it > 0f }?.let { it to previous.weightUnit }
                ?: exercise.targetWeight.takeIf { it > 0f }?.let { it to exercise.displayUnit }
                ?: lastToday?.weight?.takeIf { it > 0f }?.let { it to lastToday.weightUnit }
                ?: (null to null)
            return SetHint(
                reps = suggestion?.reps ?: previous?.reps ?: exercise.targetReps.takeIf { it > 0 },
                weightKg = weightKg,
                weightTypedIn = typedIn,
                durationSecs = suggestion?.durationSecs ?: previous?.durationSecs
                    ?: exercise.targetDurationSecs.takeIf { it > 0 }
                    ?: lastToday?.durationSecs
            )
        }
}

/** The weight about to be logged and the best it's being compared with, both in kg, shown in [unit]. */
data class UnusualWeight(val weightKg: Float, val bestKg: Float, val unit: WeightUnit)

/**
 * Reps/weight/time a set falls back to when its input is left empty. Weight is in kg; [weightTypedIn]
 * is the unit it was typed in, null when it was computed (a progression step).
 */
data class SetHint(
    val reps: Int? = null,
    val weightKg: Float? = null,
    val durationSecs: Int? = null,
    val weightTypedIn: WeightUnit? = null
) {
    /** The weight as the input shows it in [unit] — see kgShownIn. */
    fun weightIn(unit: WeightUnit): Float? = weightKg?.kgShownIn(unit, weightTypedIn)

    /**
     * What logging the shown weight stores: the hinted kg itself when it's shown exactly as typed
     * (repeating 17.5 lb stores 17.5 lb, not a rounded 18), else the shown value.
     */
    fun weightKgToLog(unit: WeightUnit): Float? = if (weightTypedIn == unit) weightKg else weightIn(unit)?.toKgFrom(unit)
}

/** Next set number for [exerciseId]: one past both the count and the highest number logged. */
internal fun nextSetNumber(exerciseId: Long?, completedSets: List<WorkoutSet>): Int {
    if (exerciseId == null) return 1
    val setsForExercise = completedSets.filter { it.exerciseId == exerciseId }
    val maxSet = setsForExercise.maxOfOrNull { it.setNumber } ?: 0
    return maxOf(setsForExercise.size, maxSet) + 1
}

/**
 * User-initiated events from the active workout screen.
 */
sealed interface ActiveWorkoutUiEvent {
    data class OnRepsChange(val reps: String) : ActiveWorkoutUiEvent
    data class OnWeightChange(val weight: String) : ActiveWorkoutUiEvent
    data object OnToggleWarmupInput : ActiveWorkoutUiEvent
    data class OnEffortInputChange(val value: String) : ActiveWorkoutUiEvent
    data object OnToggleTimedInput : ActiveWorkoutUiEvent
    data object OnToggleWorkTimer : ActiveWorkoutUiEvent
    data object OnLogSet : ActiveWorkoutUiEvent
    data class OnDeleteSet(val set: WorkoutSet) : ActiveWorkoutUiEvent

    /** Puts back a set just deleted, from the snackbar's "Deshacer". */
    data class OnUndoDeleteSet(val set: WorkoutSet) : ActiveWorkoutUiEvent
    data class OnSelectExercise(val index: Int) : ActiveWorkoutUiEvent
    data object OnCompleteWorkout : ActiveWorkoutUiEvent

    /** Throws the workout away — session and sets — as if it had never been started. */
    data object OnDiscardWorkout : ActiveWorkoutUiEvent
    data object OnStartFreeWorkout : ActiveWorkoutUiEvent
    data class OnStartRoutine(val routineId: Long) : ActiveWorkoutUiEvent
    data object OnNavigateToRoutines : ActiveWorkoutUiEvent
    data object OnToggleExercisePicker : ActiveWorkoutUiEvent
    data class OnExercisePickerQueryChange(val query: String) : ActiveWorkoutUiEvent
    data class OnAddExercise(val exercise: Exercise) : ActiveWorkoutUiEvent
    data object OnUseSuggestion : ActiveWorkoutUiEvent
    data class OnAdjustRest(val deltaSeconds: Int) : ActiveWorkoutUiEvent
    data object OnSkipRest : ActiveWorkoutUiEvent

    /** Switches the current exercise between kg and lb — the machine or plates in use. */
    data object OnToggleUnit : ActiveWorkoutUiEvent

    /** Log the set held back by [ActiveWorkoutUiState.unusualWeight] as typed. */
    data object OnConfirmUnusualWeight : ActiveWorkoutUiEvent

    /** Don't log it: back to the inputs to correct the weight. */
    data object OnDismissUnusualWeight : ActiveWorkoutUiEvent
}

/**
 * One-shot effects for the active workout screen.
 */
sealed interface ActiveWorkoutUiEffect {
    data object NavigateToRoutines : ActiveWorkoutUiEffect
    data class ShowMessage(@param:StringRes val messageResId: Int) : ActiveWorkoutUiEffect

    /** Carries the finished session, so its summary can be shown. */
    data class WorkoutCompleted(val sessionId: Long) : ActiveWorkoutUiEffect
    data object WorkoutDiscarded : ActiveWorkoutUiEffect

    /** A set was deleted — offer to undo it. */
    data class SetDeleted(val set: WorkoutSet) : ActiveWorkoutUiEffect

    /** The set just logged beats every earlier set of the exercise (by estimated 1RM). */
    data class PersonalRecord(val exerciseName: String, val estimatedOneRepMaxKg: Float, val unit: WeightUnit) : ActiveWorkoutUiEffect
}
