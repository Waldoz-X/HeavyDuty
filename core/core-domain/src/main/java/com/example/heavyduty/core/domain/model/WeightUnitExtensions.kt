package com.example.heavyduty.core.domain.model

import kotlin.math.floor
import kotlin.math.roundToInt

private const val KG_PER_LB = 0.45359237f
private const val TYPED_PRECISION = 100f
private const val KG_TYPING_STEP = 0.25f
private const val LB_TYPING_STEP = 0.5f
private const val HALF = 0.5f

/** Converts a kg amount to the given display unit — kg is always the value's canonical unit. */
fun Float.kgTo(unit: WeightUnit): Float = when (unit) {
    WeightUnit.KG -> this
    WeightUnit.LB -> this / KG_PER_LB
}

/** Converts a value already expressed in [unit] back to kg, for storage. */
fun Float.toKgFrom(unit: WeightUnit): Float = when (unit) {
    WeightUnit.KG -> this
    WeightUnit.LB -> this * KG_PER_LB
}

/**
 * A weight as it was typed in [unit]: the kg it's stored as, converted back, with only the float
 * noise of that round trip removed (17.5 lb stays 17.5, 61.25 kg stays 61.25). For a value that
 * was typed in [unit]; one that wasn't would come out as an odd figure like 132.28 lb — see
 * [kgToRounded].
 */
fun Float.kgToTyped(unit: WeightUnit): Float = (kgTo(unit) * TYPED_PRECISION).roundToInt() / TYPED_PRECISION

/**
 * A kg value converted to [unit] and rounded to what a lifter can load or type — 0.25 kg or
 * 0.5 lb, halves rounding up — so a converted suggestion reads "137.5 lb", not "137.79 lb",
 * while a 17.5 lb dumbbell or a 1.25 kg plate keeps its value.
 */
fun Float.kgToRounded(unit: WeightUnit): Float {
    val step = when (unit) {
        WeightUnit.KG -> KG_TYPING_STEP
        WeightUnit.LB -> LB_TYPING_STEP
    }
    return floor(kgTo(unit) / step + HALF) * step
}

/**
 * A weight shown in [unit]: exactly as typed when it was typed in that unit ([typedIn]), else
 * converted to a loadable step. Showing a typed 17.5 lb as "18" — and then saving the 18 when the
 * lifter repeated or edited it — is what this prevents.
 */
fun Float.kgShownIn(unit: WeightUnit, typedIn: WeightUnit?): Float = if (typedIn == unit) kgToTyped(unit) else kgToRounded(unit)

/** The step for − / + weight buttons: the smallest usual pair of plates in that unit. */
val WeightUnit.loadStep: Float
    get() = when (this) {
        WeightUnit.KG -> 2.5f
        WeightUnit.LB -> 5f
    }

val WeightUnit.label: String
    get() = when (this) {
        WeightUnit.KG -> "kg"
        WeightUnit.LB -> "lb"
    }

fun WeightUnit.other(): WeightUnit = if (this == WeightUnit.KG) WeightUnit.LB else WeightUnit.KG
