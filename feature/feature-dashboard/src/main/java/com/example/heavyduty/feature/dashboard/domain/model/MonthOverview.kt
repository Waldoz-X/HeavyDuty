package com.example.heavyduty.feature.dashboard.domain.model

import com.example.heavyduty.core.domain.model.WorkoutSession
import java.time.LocalDate
import java.time.YearMonth

/** A month of the home screen's calendar: every date shown, and the workouts finished on each. */
data class MonthOverview(
    val month: YearMonth,
    val today: LocalDate,
    val days: Map<LocalDate, DayPlanUi> = emptyMap(),
    val workoutsByDate: Map<LocalDate, List<WorkoutSession>> = emptyMap()
)
