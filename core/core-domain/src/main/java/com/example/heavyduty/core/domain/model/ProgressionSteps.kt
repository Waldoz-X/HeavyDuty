package com.example.heavyduty.core.domain.model

import kotlin.math.round

// How a suggested weight moves: in the equipment's own plates (see ProgressionConfig.weightUnit).

/**
 * [kg] plus [steps] of the equipment's step, counted in its own unit (see [ProgressionConfig.weightUnit]).
 * A weight that was logged in the other unit (the machine switched to lb after sets in kg) lands on
 * the step's grid: 60 kg + 5 lb is 135 lb, not an unloadable 137.28 lb.
 */
internal fun ProgressionConfig.heavier(kg: Float, loggedIn: WeightUnit?, steps: Int = 1): Float {
    val step = weightUnit.loadStep
    val next = kg.kgToTyped(weightUnit) + step * steps
    val onGrid = if (loggedIn != null && loggedIn != weightUnit) round(next / step) * step else next
    return onGrid.toKgFrom(weightUnit)
}

/** The unit the heaviest of [sets] was logged in. */
internal fun List<WorkoutSet>.heaviestUnit(): WeightUnit? = maxByOrNull { it.weight ?: 0f }?.weightUnit

/** [kg] minus the deload, on the equipment's step: 135 lb → 120 lb, 100 kg → 90 kg. */
internal fun ProgressionConfig.deloaded(kg: Float): Float {
    val step = weightUnit.loadStep
    return (round(kg.kgTo(weightUnit) * (1f - DELOAD_FRACTION) / step) * step).toKgFrom(weightUnit)
}
