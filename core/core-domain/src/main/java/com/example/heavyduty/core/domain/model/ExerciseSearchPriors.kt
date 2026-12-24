package com.example.heavyduty.core.domain.model

import java.util.Locale

// What the search knows beyond the words themselves (see ExerciseSearch.kt): which muscles a word
// names, and which version of an exercise is the everyday one.

/**
 * The muscles a search names ("curl bíceps", "press hombro"): exercises for those muscles come
 * first. "bíceps" also means "curl" (so it finds curls on its own), which let a forearm curl
 * satisfy "curl bíceps" twice over and come first.
 */
internal fun impliedMuscles(query: String): Set<MuscleGroup> = queryWords(query).flatMap(::musclesOf).toSet()

internal fun musclesOf(word: String): Set<MuscleGroup> = MUSCLE_WORDS[word] ?: MUSCLE_WORDS[word.singular()].orEmpty()

/**
 * The plain, everyday version of an exercise, as a tie-break among its variants: with the same
 * equipment and similar names, "fondos" listed "Fondos coreanos" first just alphabetically.
 */
internal fun Exercise.classicRank(): Int = CLASSICS.indexOf(nameEn.lowercase(Locale.ROOT)).takeIf { it >= 0 } ?: CLASSICS.size

private val MUSCLE_WORDS: Map<String, Set<MuscleGroup>> = mapOf(
    "bicep" to setOf(MuscleGroup.BICEPS),
    "tricep" to setOf(MuscleGroup.TRICEPS),
    "pecho" to setOf(MuscleGroup.CHEST),
    "pectoral" to setOf(MuscleGroup.CHEST),
    "espalda" to setOf(MuscleGroup.BACK, MuscleGroup.LATS, MuscleGroup.TRAPS),
    "dorsal" to setOf(MuscleGroup.LATS),
    "hombro" to setOf(MuscleGroup.SHOULDERS),
    "deltoide" to setOf(MuscleGroup.SHOULDERS),
    "antebrazo" to setOf(MuscleGroup.FOREARMS),
    "cuadricep" to setOf(MuscleGroup.QUADRICEPS),
    "femoral" to setOf(MuscleGroup.HAMSTRINGS),
    "isquiotibial" to setOf(MuscleGroup.HAMSTRINGS),
    "gluteo" to setOf(MuscleGroup.GLUTES),
    "gemelo" to setOf(MuscleGroup.CALVES),
    "pantorrilla" to setOf(MuscleGroup.CALVES),
    "abdominal" to setOf(MuscleGroup.ABS, MuscleGroup.OBLIQUES),
    "abdomen" to setOf(MuscleGroup.ABS, MuscleGroup.OBLIQUES),
    "oblicuo" to setOf(MuscleGroup.OBLIQUES),
    "trapecio" to setOf(MuscleGroup.TRAPS)
)

/**
 * The catalog's everyday versions, by their stable English name, most common first within each
 * family — "sentadilla" lists the full squat before the front squat (see Exercise.classicRank).
 */
private val CLASSICS = listOf(
    // Chest
    "barbell bench press", "dumbbell bench press", "barbell incline bench press", "dumbbell incline bench press",
    "push-up", "dumbbell fly", "chest dip",
    // Back
    "pull-up", "chin-up", "cable pulldown", "barbell bent over row", "dumbbell bent over row", "cable seated row",
    // Arms before legs: "curl" alone means a biceps curl before a leg curl.
    "barbell curl", "dumbbell biceps curl", "dumbbell hammer curl",
    "cable pushdown", "triceps dip", "barbell lying triceps extension skull crusher",
    // Shoulders: "elevación" means a lateral raise before a calf raise.
    "dumbbell lateral raise", "dumbbell seated shoulder press", "barbell seated overhead press",
    // Legs
    "barbell full squat", "barbell front squat", "dumbbell goblet squat", "barbell deadlift", "barbell romanian deadlift",
    "barbell lunge", "dumbbell lunge", "sled 45в° leg press", "lever leg extension", "lever lying leg curl",
    "lever seated leg curl", "barbell glute bridge", "barbell standing calf raise", "lever seated calf raise",
    // Traps and abs
    "barbell shrug", "dumbbell shrug", "crunch floor"
)
