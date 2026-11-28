package com.example.heavyduty.feature.dashboard.domain.model

import com.example.heavyduty.core.domain.model.DayStatus
import com.example.heavyduty.core.domain.model.PlanDay
import com.example.heavyduty.core.domain.model.PlannedRoutine
import java.time.LocalDate

/** A day of the home screen's calendar: a [PlanDay] with the letter its column shows. */
data class DayPlanUi(
    val date: LocalDate,
    val dayLetter: String,
    val dayNumber: Int,
    /** Every routine planned for this day — a day can have more than one (e.g. AM + PM). */
    val routines: List<PlannedRoutine>,
    val isToday: Boolean,
    val status: DayStatus,
    val trainedSessions: Int = 0,
    val hasDateChanges: Boolean = false
)

fun PlanDay.toUi(dayLetter: String): DayPlanUi = DayPlanUi(
    date = date,
    dayLetter = dayLetter,
    dayNumber = date.dayOfMonth,
    routines = routines,
    isToday = isToday,
    status = status,
    trainedSessions = trainedSessions,
    hasDateChanges = hasDateChanges
)
